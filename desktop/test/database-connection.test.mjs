import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { createDatabaseConnection, connectionEnvironment, normalize } = require('../electron/database-connection.cjs');
const input = { engine: 'mariadb', host: 'localhost', port: 3306, database: 'librepm', username: 'qa', password: 'secret-qa', tls: true };
function fixture(t, options = {}) {
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-db-unit-'));
    t.after(() => fs.rmSync(directory, { recursive: true, force: true }));
    const starts = [], calls = [];
    const manager = createDatabaseConnection({ directory, environment: {}, confirm: async () => true,
        execute: async (flag, env) => { calls.push({ flag, env }); return { ok: true, needsInitialization: false }; },
        restart: async env => { starts.push(env); }, ...options });
    return { manager, directory, file: path.join(directory, 'config/database-connection.json'), starts, calls };
}
test('database settings reject destinations that could change the JDBC URL or inject configuration', () => {
    for (const patch of [{ host: 'host?password=oops' }, { host: 'a/b' }, { port: 0 }, { port: 65536 }, { port: 3.2 }, { database: 'name?sslMode=disable' }, { username: 'a\nb' }])
        assert.throws(() => normalize({ ...input, ...patch }), { code: 'DB_INVALID_CONFIG' });
    const env = connectionEnvironment({ SPRING_CONFIG_IMPORT: 'file:evil', SPRING_DATASOURCE_PASSWORD: 'evil', LIBREPM_REMOTE_MIGRATION_SOURCE: '/private/local.db', LIBREPM_REMOTE_MIGRATION_ENABLED: 'true', JAVA_TOOL_OPTIONS: '-Dspring.config.import=evil', LIBREPM_DB_URL: 'evil', PATH: '/bin' }, input, input.password);
    assert.equal(env.LIBREPM_REMOTE_MIGRATION_SOURCE, undefined);
    assert.equal(env.LIBREPM_REMOTE_MIGRATION_ENABLED, 'false');
    assert.equal(env.SPRING_CONFIG_IMPORT, undefined);
    assert.equal(env.JAVA_TOOL_OPTIONS, undefined);
    assert.equal(env.PATH, '/bin');
    assert.match(env.LIBREPM_DB_URL, /sslMode=verify-full/);
    assert.equal(env.LIBREPM_SERVER_ADDRESS, '127.0.0.1');
});
test('connection failures leave the active profile untouched and allow corrected credentials', async t => {
    let good = false;
    const { manager, starts, file } = fixture(t, { execute: async () => ({ ok: good, code: 'DB_ACCESS_DENIED', needsInitialization: false }) });
    await assert.rejects(manager.apply(input), { code: 'DB_ACCESS_DENIED' });
    assert.equal(starts.length, 0); assert.equal(fs.existsSync(file), false);
    good = true; await manager.apply(input);
    assert.equal(starts.length, 1); assert.equal(manager.read().engine, 'mariadb');
});
test('session credentials stay out of JSON and public metadata; changing host requires re-entry', async t => {
    const { manager, file } = fixture(t, { platform: 'linux', storage: { isEncryptionAvailable: () => true, getSelectedStorageBackend: () => 'basic_text' } });
    assert.equal(manager.read().canRememberPassword, false);
    await assert.rejects(manager.apply({ ...input, rememberPassword: true }), { code: 'DB_KEYRING_UNAVAILABLE' });
    await manager.apply(input);
    assert.equal(JSON.stringify(manager.read()).includes(input.password), false);
    assert.equal(fs.readFileSync(file, 'utf8').includes(input.password), false);
    if (process.platform !== "win32") assert.equal(fs.statSync(file).mode & 0o777, 0o600);
    assert.equal(manager.runtimeEnvironment().LIBREPM_DB_PASSWORD, input.password);
    await assert.rejects(manager.test({ ...input, host: 'other-host', password: '', keepPassword: true }), { code: 'DB_PASSWORD_REQUIRED' });
    assert.equal((await manager.test({ ...input, password: '', keepPassword: true })).ok, true);
});
test('protected keyring persistence requires OS encryption and never returns encrypted bytes to renderer', async t => {
    const storage = { isEncryptionAvailable: () => true, getSelectedStorageBackend: () => 'gnome_libsecret', encryptString: value => Buffer.from([...value].reverse().join('')), decryptString: value => [...value.toString()].reverse().join('') };
    const { manager, file, directory } = fixture(t, { storage, platform: 'linux' });
    await manager.apply({ ...input, rememberPassword: true });
    assert.equal(fs.readFileSync(file, 'utf8').includes(input.password), false);
    assert.equal(manager.read().passwordEncrypted, undefined);
    const reopened = createDatabaseConnection({ directory, storage, platform: 'linux', environment: {} });
    assert.equal(reopened.runtimeEnvironment().LIBREPM_DB_PASSWORD, input.password);
});
test('failed restart restores previous connection and preserves saved configuration', async t => {
    const starts = [];
    const { manager, file } = fixture(t, { restart: async env => { starts.push(env); if (env.SPRING_PROFILES_ACTIVE === 'mariadb') throw Object.assign(new Error('failed'), { code: 'DB_RESTART_FAILED' }); } });
    await manager.apply({ engine: 'sqlite' });
    const original = fs.readFileSync(file, 'utf8');
    await assert.rejects(manager.apply(input), { code: 'DB_RESTART_FAILED' });
    assert.equal(starts.at(-1).SPRING_PROFILES_ACTIVE, 'desktop');
    assert.equal(fs.readFileSync(file, 'utf8'), original);
});
test('empty schemas require separate confirmed initialization and concurrent operations are refused', async t => {
    let finish;
    let empty = true;
    const calls = [];
    const { manager } = fixture(t, { execute: async flag => { calls.push(flag); if (flag === '--provision-mariadb') { empty = false; return { ok: true }; } return { ok: true, needsInitialization: empty }; },
        confirm: async () => new Promise(resolve => { finish = resolve; }) });
    await assert.rejects(manager.apply(input), { code: 'DB_INITIALIZATION_REQUIRED' });
    const pending = manager.initialize(input);
    await new Promise(resolve => setImmediate(resolve));
    await assert.rejects(manager.test(input), { code: 'DB_BUSY' });
    finish(false); await assert.rejects(pending, { code: 'DB_CANCELLED' });
    assert.equal(calls.includes('--provision-mariadb'), false);
    const confirmed = manager.initialize(input);
    await new Promise(resolve => setImmediate(resolve));
    finish(true); assert.equal((await confirmed).needsInitialization, false);
    assert.equal(calls.filter(flag => flag === '--provision-mariadb').length, 1);
    await assert.rejects(manager.initialize(input), { code: 'DB_NOT_EMPTY' });
});
test('broken profiles remain correctable by selecting SQLite', async t => {
    const { manager, directory, file } = fixture(t);
    fs.mkdirSync(path.join(directory, 'config'));
    fs.writeFileSync(file, '{invalid');
    assert.equal(manager.read().problem, 'DB_PROFILE_INVALID');
    await manager.apply({ engine: 'sqlite' });
    assert.equal(manager.read().problem, null);
});

test('SQLite recovery ignores incomplete remote drafts and discards remote secrets', async t => {
    const { manager, file, calls, starts } = fixture(t);
    await manager.apply({ engine: 'sqlite', host: '', port: '', database: '', username: '', password: 'draft-secret', rememberPassword: true });
    assert.equal(manager.read().engine, 'sqlite');
    assert.equal(manager.read().hasPassword, false);
    assert.equal(calls.length, 0);
    assert.equal(starts.at(-1).SPRING_PROFILES_ACTIVE, 'desktop');
    assert.equal(starts.at(-1).LIBREPM_DB_PASSWORD, undefined);
    assert.equal(fs.readFileSync(file, 'utf8').includes('draft-secret'), false);
    assert.equal(JSON.parse(fs.readFileSync(file, 'utf8')).rememberPassword, false);
});
