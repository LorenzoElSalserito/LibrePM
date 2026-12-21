import { test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const recovery = require('../electron/startup-recovery.cjs');

function dataDir(t) {
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-recovery-'));
    t.after(() => fs.rmSync(dir, { recursive: true, force: true }));
    fs.mkdirSync(path.join(dir, 'config'));
    fs.mkdirSync(path.join(dir, 'backups'));
    return dir;
}
const sqlite = (content) => Buffer.concat([Buffer.from('SQLite format 3\0', 'latin1'), Buffer.from(content)]);
function report(dir, extra = {}) {
    const value = { schemaVersion: 1, phase: 'migration', fromVersion: '68', targetVersion: '70',
        backup: path.join(dir, 'backups', 'pre-migration_v68_20261211_120000.db'), error: 'boom', at: '2026-12-11T11:00:00Z', ...extra };
    fs.writeFileSync(path.join(dir, 'config', 'startup-failure.json'), JSON.stringify(value));
    return value;
}

test('a startup failure report is read only when it follows the shared format', (t) => {
    const dir = dataDir(t);
    assert.equal(recovery.readStartupFailure(dir), null);
    report(dir, { phase: 'other' });
    assert.equal(recovery.readStartupFailure(dir), null);
    report(dir);
    assert.equal(recovery.readStartupFailure(dir).fromVersion, '68');
    recovery.clearStartupFailure(dir);
    assert.equal(fs.existsSync(path.join(dir, 'config', 'startup-failure.json')), false);
});

test('only a pre-upgrade SQLite copy inside the backups folder can be restored', (t) => {
    const dir = dataDir(t);
    const good = report(dir);
    assert.equal(recovery.restorableBackup(dir, good), null, 'missing file');
    fs.writeFileSync(good.backup, 'not a database');
    assert.equal(recovery.restorableBackup(dir, good), null, 'not a SQLite file');
    fs.writeFileSync(good.backup, sqlite('copy'));
    assert.equal(recovery.restorableBackup(dir, good), path.join(fs.realpathSync(path.join(dir, 'backups')), path.basename(good.backup)));
    const outside = path.join(dir, 'elsewhere.db');
    fs.writeFileSync(outside, sqlite('x'));
    assert.equal(recovery.restorableBackup(dir, { backup: outside }), null);
    assert.equal(recovery.restorableBackup(dir, { backup: path.join(dir, 'backups', '..', 'elsewhere.db') }), null);
    for (const name of ['notes.txt', 'failed-upgrade_20261211_120000.db', 'other.db']) {
        fs.writeFileSync(path.join(dir, 'backups', name), sqlite('x'));
        assert.equal(recovery.restorableBackup(dir, { backup: path.join(dir, 'backups', name) }), null, name);
    }
    if (process.platform !== 'win32') {
        const link = path.join(dir, 'backups', 'pre-migration_v68_20261211_130000.db');
        fs.symlinkSync(good.backup, link);
        assert.equal(recovery.restorableBackup(dir, { backup: link }), null, 'a link is refused, even to a valid copy');
    }
    assert.equal(recovery.restorableBackup(dir, { backup: null }), null);
});

test('restoring keeps the failed database and its side files, then puts the copy back', (t) => {
    const dir = dataDir(t);
    const value = report(dir);
    fs.writeFileSync(value.backup, sqlite('before-upgrade'));
    const live = recovery.liveDatabase(dir);
    fs.writeFileSync(live, 'half-upgraded');
    fs.writeFileSync(live + '-wal', 'wal');
    fs.writeFileSync(live + '-shm', 'shm');
    const result = recovery.restorePreUpgradeBackup(dir, value, new Date(2026, 11, 11, 13, 5, 9));
    assert.deepEqual(fs.readFileSync(live), sqlite('before-upgrade'));
    assert.equal(fs.existsSync(live + '-wal'), false);
    assert.equal(fs.existsSync(live + '-shm'), false);
    assert.equal(fs.existsSync(live + '.restoring'), false);
    assert.equal(path.basename(result.kept), 'failed-upgrade_20261211_130509.db');
    assert.equal(fs.readFileSync(result.kept, 'utf8'), 'half-upgraded');
    assert.equal(fs.readFileSync(result.kept + '-wal', 'utf8'), 'wal');
    assert.deepEqual(fs.readFileSync(value.backup), sqlite('before-upgrade'), 'the copy itself is kept');
    assert.equal(recovery.readStartupFailure(dir), null);
});

test('a restore that cannot complete leaves the database in place', (t) => {
    const dir = dataDir(t);
    const value = report(dir);
    fs.writeFileSync(value.backup, sqlite('before-upgrade'));
    // The database path cannot be replaced (here: a folder with content), as when a file is held open.
    const live = recovery.liveDatabase(dir);
    fs.mkdirSync(live);
    fs.writeFileSync(path.join(live, 'inside'), 'kept');
    assert.throws(() => recovery.restorePreUpgradeBackup(dir, value));
    assert.equal(fs.readFileSync(path.join(live, 'inside'), 'utf8'), 'kept');
    assert.equal(fs.existsSync(live + '.restoring'), false);
    assert.notEqual(recovery.readStartupFailure(dir), null, 'the report stays for the next attempt');
});

test('the message says who can restore a shared database', () => {
    assert.equal(recovery.failureMessageKey({ phase: 'backup' }, null), 'backupMessage');
    assert.equal(recovery.failureMessageKey({ phase: 'migration', backup: '/d/backups/pre-migration_v8_20261211_120000.db' }, '/d/x.db'), 'migrationMessage');
    assert.equal(recovery.failureMessageKey({ phase: 'migration', backup: '/d/backups/pre-migration_v8_20261211_120000.zip' }, null), 'sharedMigrationMessage');
    assert.equal(recovery.failureMessageKey({ phase: 'migration', backup: null }, null), 'migrationMessage');
});

test('restoring without a valid copy changes nothing', (t) => {
    const dir = dataDir(t);
    const value = report(dir, { phase: 'backup', backup: null });
    fs.writeFileSync(recovery.liveDatabase(dir), 'intact');
    assert.throws(() => recovery.restorePreUpgradeBackup(dir, value));
    assert.equal(fs.readFileSync(recovery.liveDatabase(dir), 'utf8'), 'intact');
    assert.notEqual(recovery.readStartupFailure(dir), null);
});

test('diagnostics keep only relevant lines and remove recognisable personal data', () => {
    const text = recovery.diagnosticsText([
        'INFO started fine',
        'ERROR Flyway migration V70 failed for ada@example.org',
        'WARN user RSSMRA80A01H501U iban IT60X0542811101000000123456 phone 3331234567',
        "ERROR value 'Mario Rossi' in /home/mario/.librepm/librepm.db and C:\\Users\\mario\\data",
        'INFO Flyway Database: jdbc:mariadb://db.office.lan:3306/associazione (MariaDB 10.11)',
        'WARN 2026-12-11 17:35:30.123 caller +39 06 1234 5678 mobile 333 123 4567'
    ], { phase: 'migration', fromVersion: '68', targetVersion: '70', backup: '/home/mario/x.db', at: 'now', error: 'see ada@example.org' });
    assert.ok(!text.includes('started fine'));
    for (const secret of ['ada@example.org', 'RSSMRA80A01H501U', 'IT60X0542811101000000123456', '3331234567', 'Mario Rossi', '/home/mario', 'Users\\mario',
        'db.office.lan', 'associazione', '06 1234 5678', '333 123 4567'])
        assert.ok(!text.includes(secret), secret);
    assert.match(text, /phase: migration/);
    assert.match(text, /backup: yes/);
    assert.match(text, /\[email\]/);
    assert.match(text, /2026-12-11 17:35:30\.123/, 'timestamps stay readable');
});

test('recovery texts exist in every language with the same keys and placeholders', () => {
    const [first, ...others] = Object.values(recovery.MESSAGES);
    for (const table of others) {
        assert.deepEqual(Object.keys(table).sort(), Object.keys(first).sort());
        for (const key of Object.keys(first))
            assert.deepEqual((table[key].match(/\{\{\w+\}\}/g) || []).sort(), (first[key].match(/\{\{\w+\}\}/g) || []).sort(), key);
    }
    assert.equal(recovery.message('it-IT', 'restoreKept', { file: 'x.db' }), "L'archivio non aggiornato è conservato in x.db.");
    assert.equal(recovery.message('de', 'quit'), 'Quit');
});
