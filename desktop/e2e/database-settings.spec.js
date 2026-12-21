import { test, expect, _electron as electron } from '@playwright/test';
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import { once } from 'node:events';
import net from 'node:net';
import { createHash } from 'node:crypto';

const repo = path.resolve('..');
const desktop = path.join(repo, 'desktop');
const packagedBinary = process.env.LIBREPM_E2E_PACKAGED_BINARY;
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));
let root, server, vite, database, jar;
const services = new Set();
const applications = new Map();
async function waitFor(condition, timeout = 120000) {
    const deadline = Date.now() + timeout;
    while (Date.now() < deadline) { const result = await condition(); if (result) return result; await pause(150); }
    throw new Error('Owned test process did not become ready');
}
async function stop(child) {
    if (!child || child.exitCode !== null || child.signalCode !== null) return;
    const done = once(child, 'close');
    const escalation = setTimeout(() => child.kill('SIGKILL'), 15000);
    child.kill();
    try { await done; } finally { clearTimeout(escalation); }
}
function launch(command, args, logName, options = {}) {
    const log = fs.openSync(path.join(root, logName), 'a');
    const child = spawn(command, args, { cwd: desktop, stdio: ['pipe', log, log], ...options });
    fs.closeSync(log);
    return child;
}
async function launchApp(name, beforeLaunch, options = {}) {
    const data = path.join(root, name);
    fs.mkdirSync(data, { recursive: true });
    if (beforeLaunch) beforeLaunch(data);
    const env = Object.fromEntries(Object.entries(process.env).filter(([key]) => !key.startsWith('SPRING_') && !key.startsWith('LIBREPM_DB_') && !key.startsWith('LIBREPM_REMOTE_MIGRATION_')));
    const app = await electron.launch({ ...(packagedBinary ? { executablePath: packagedBinary } : {}),
        args: packagedBinary ? [`--user-data-dir=${path.join(data, 'electron')}`] : [options.entry || desktop],
        env: { ...env, NODE_ENV: packagedBinary ? 'production' : 'development', LIBREPM_DISABLE_GPU: '1',
        LIBREPM_DATA_PATH: data, LIBREPM_DEV_BACKEND_JAR: jar, VITE_API_BASE_URL: '',
        // A contaminated parent environment must never import this SQLite file during GUI initialization.
        LIBREPM_REMOTE_MIGRATION_SOURCE: path.join(data, 'librepm.db'), LIBREPM_REMOTE_MIGRATION_ENABLED: 'true', ...options.environment } });
    applications.set(app, data);
    const errors = [];
    app.on('window', page => page.on('pageerror', error => errors.push(error.message)));
    const log = fs.createWriteStream(path.join(root, `${name}-electron.log`));
    app.process().stdout?.pipe(log); app.process().stderr?.pipe(log);
    await app.evaluate(({ dialog }) => { dialog.showMessageBox = async () => ({ response: 0, checkboxChecked: false }); });
    return { app, data, errors };
}
async function mainPage(application) {
    return waitFor(() => application.app.windows().find(page => packagedBinary ? page.url().startsWith('file:') && new URL(page.url()).pathname.endsWith('/dist/index.html') : page.url().startsWith('http://127.0.0.1:5173/')));
}
async function api(application, pathname, data, method) {
    const metadata = JSON.parse(fs.readFileSync(path.join(application.data, 'config/backend.port'), 'utf8'));
    const response = await fetch(`http://127.0.0.1:${metadata.port}/api${pathname}`, { method: method || (data ? 'POST' : 'GET'),
        headers: data ? { 'Content-Type': 'application/json' } : undefined, body: data ? JSON.stringify(data) : undefined });
    expect(response.ok, `${pathname}: ${response.status} ${await response.clone().text()}`).toBe(true);
    return response.status === 204 ? null : response.json();
}
async function enter(application, user) {
    const page = await mainPage(application);
    await page.evaluate(id => {
        localStorage.setItem('librepm_language', 'it'); localStorage.setItem('librepm_last_user_id', id); localStorage.setItem('librepm_autologin_enabled', 'true');
    }, user.id);
    await page.goto(page.url().split('?')[0]);
    await expect(page.locator('[data-page="settings"]')).toBeVisible({ timeout: 45000 });
    const welcome = page.locator('.modal-footer .btn-secondary');
    if (await welcome.isVisible()) await welcome.click();
    const support = page.locator('.support-popup');
    if (await support.isVisible()) await page.keyboard.press('Escape');
    await page.locator('[data-page="settings"]').click();
    await expect(page.getByTestId('database-settings')).toBeVisible();
    return page;
}
async function remoteForm(page, schema = 'librepm_shared', tls = false) {
    await page.locator('#db-engine').selectOption('mariadb');
    for (const [key, value] of Object.entries({ host: '127.0.0.1', port: String(database.port), database: schema, username: database.username, password: database.password }))
        await page.locator(`#db-${key}`).fill(value);
    await page.locator('#db-tls').setChecked(tls);
    for (const field of ['host', 'port', 'database', 'username', 'password', 'tls']) await expect(page.locator(`#db-${field}`)).toBeEnabled();
}
async function apply(page, application) {
    const remote = await page.locator('#db-engine').inputValue() === 'mariadb';
    await page.getByTestId('database-apply').click();
    const notice = page.getByRole('dialog', { name: /Privacy/ });
    if (remote) {
        await expect(notice).toBeVisible();
        await expect(notice.getByTestId('privacy-acknowledge')).toBeDisabled();
        if (application) {
            const destination = path.join(application.data, 'privacy-template.odt');
            await application.app.evaluate(({ session }, destination) => {
                session.defaultSession.once('will-download', (_event, item) => item.setSavePath(destination));
            }, destination);
            await notice.getByTestId('privacy-template-download').click();
            const expected = '4477ef67fb6979a2e049ec4bdfeae87bde0a2d3cb9ca5866da20f063b00bf474';
            await waitFor(() => fs.existsSync(destination) && createHash('sha256').update(fs.readFileSync(destination)).digest('hex') === expected, 30000);
            test.info().annotations.push({ type: 'privacy-template', description: `${packagedBinary ? 'file:// packaged' : 'development'} download SHA256 ${expected}` });
        }
        await notice.getByRole('checkbox').check();
        await notice.getByTestId('privacy-acknowledge').click();
    }
    await page.waitForURL(url => url.searchParams.get('databaseChanged') === '1', { timeout: 120000 });
    await expect(page.locator('.onboarding-page')).toBeVisible({ timeout: 45000 });
}

test.beforeAll(async () => {
    test.setTimeout(180000);
    root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-remote-e2e-'));
    const version = JSON.parse(fs.readFileSync(path.join(desktop, 'package.json'), 'utf8')).version;
    jar = path.join(root, 'backend.jar');
    fs.copyFileSync(process.env.LIBREPM_E2E_BACKEND_JAR || path.join(repo, `build/libs/LibrePM-${version}.jar`), jar);
    const classpath = fs.readFileSync(path.join(repo, 'build/qa/test-classpath.txt'), 'utf8');
    const databaseDirectory = path.join(root, 'server');
    server = launch('java', ['-cp', classpath, 'com.lorenzodm.librepm.qa.RemoteDatabaseFixture', databaseDirectory], 'mariadb.log');
    await waitFor(() => { if (server.exitCode !== null) throw new Error('MariaDB fixture exited'); return fs.existsSync(path.join(databaseDirectory, 'ready.json')); });
    database = JSON.parse(fs.readFileSync(path.join(databaseDirectory, 'ready.json'), 'utf8'));
    if (!packagedBinary) {
        // Reserve/check the port first; never reuse an unrelated development server.
        const probe = net.createServer();
        await new Promise((resolve, reject) => {
            probe.once('error', reject);
            probe.listen(5173, '127.0.0.1', () => probe.close(resolve));
        });
        vite = launch(process.execPath, [path.join(desktop, 'node_modules/vite/bin/vite.js'), '--host', '127.0.0.1', '--port', '5173', '--strictPort'], 'vite.log', { env: { ...process.env, VITE_API_BASE_URL: '' } });
        await waitFor(async () => { if (vite.exitCode !== null) throw new Error('Vite port unavailable'); try { return (await fetch('http://127.0.0.1:5173/')).ok; } catch { return false; } }, 30000);
    }
});
async function closeApplicationsAndServices() {
    const results = await Promise.allSettled([...applications].map(async ([application, data]) => {
        let pid;
        try { pid = JSON.parse(fs.readFileSync(path.join(data, 'config/backend.port'), 'utf8')).pid; }
        catch { /* Startup recovery can open without a backend process. */ }
        try {
            await application.close();
            if (pid) await waitFor(() => { try { process.kill(pid, 0); return false; } catch { return true; } }, 30000);
        } finally { applications.delete(application); }
    }));
    const stopped = await Promise.allSettled([...services].map(async service => {
        try { service.stdin.end(); await stop(service); }
        finally { services.delete(service); }
    }));
    const errors = [...results, ...stopped].filter(result => result.status === 'rejected').map(result => result.reason);
    if (errors.length) throw new globalThis.AggregateError(errors, 'Owned desktop test processes did not stop cleanly');
}

test.afterEach(async () => { await closeApplicationsAndServices(); });

test.afterAll(async ({ browserName }, testInfo) => {
    void browserName;
    test.setTimeout(90000);
    await closeApplicationsAndServices();
    await stop(vite);
    if (server?.exitCode === null) server.stdin.end();
    await stop(server);
    if (root) {
        for (const name of fs.readdirSync(root).filter(name => name.endsWith('.log'))) await testInfo.attach(name, { path: path.join(root, name), contentType: 'text/plain' });
        fs.rmSync(root, { recursive: true, force: true });
    }
});

test('desktop switches SQLite to real MariaDB, two installations share edits, and SQLite data survives', async () => {
    test.setTimeout(300000);
    const first = await launchApp('first');
    const normalSplash = await first.app.firstWindow();
    await expect(normalSplash.locator('#databaseSettingsBtn')).toBeHidden();
    await expect(normalSplash.locator('img')).toHaveCSS('width', '128px');
    await expect(normalSplash.locator('h1')).toHaveCSS('font-size', '36px');
    await expect(normalSplash.locator('#status')).toHaveCSS('font-size', '16px');
    await mainPage(first);
    const localUser = await api(first, '/users', { username: 'local-qa', displayName: 'Local QA', password: 'password123' });
    await api(first, `/users/${localUser.id}/projects`, { name: 'Preserved SQLite project' });
    let page = await enter(first, localUser);
    await remoteForm(page);
    await page.getByTestId('database-test').click();
    await expect(page.getByTestId('database-initialize')).toBeVisible({ timeout: 30000 });
    await page.getByTestId('database-initialize').click();
    await expect(page.getByTestId('database-settings').getByRole('status')).toContainText(/Connessione verificata|Connection verified/, { timeout: 60000 });
    await apply(page, first);
    const remoteUsers = await api(first, '/users');
    expect(remoteUsers).toHaveLength(0);
    const sharedUser = await api(first, '/users', { username: 'shared-qa', displayName: 'Shared QA', password: 'password123' });
    const sharedProject = await api(first, `/users/${sharedUser.id}/projects`, { name: 'Shared MariaDB project' });
    page = await enter(first, sharedUser);
    await expect(page.getByTestId('database-active')).toContainText('MariaDB');
    await expect(page.getByTestId('settings-export-db')).toBeDisabled();
    const stored = fs.readFileSync(path.join(first.data, 'config/database-connection.json'), 'utf8');
    expect(stored).not.toContain(database.password);
    expect(await page.evaluate(() => window.librepm.database.read().then(value => JSON.stringify(value)))).not.toContain(database.password);
    const second = await launchApp('second');
    await mainPage(second);
    const secondLocalUser = await api(second, '/users', { username: 'second-local', displayName: 'Second local QA', password: 'password123' });
    let other = await enter(second, secondLocalUser);
    await remoteForm(other);
    await other.getByTestId('database-test').click();
    await expect(other.getByTestId('database-settings').getByRole('status')).toContainText(/Connessione verificata|Connection verified/, { timeout: 30000 });
    await apply(other);
    other = await enter(second, sharedUser);
    await expect(other.getByTestId('database-active')).toContainText('MariaDB');
    expect((await api(second, `/users/${sharedUser.id}/projects`)).some(project => project.id === sharedProject.id)).toBe(true);
    await other.locator('[data-page="planner"]').click();
    await other.locator('.jl-header-actions .btn-primary').click();
    const editor = other.locator('.modal-content').last();
    await editor.locator('input[type="text"]').first().fill('Edited on second desktop');
    const created = other.waitForResponse(response => response.url().endsWith(`/projects/${sharedProject.id}/tasks`) && response.request().method() === 'POST');
    await editor.getByRole('button', { name: /Crea task|Create Task|Crea attività/i }).click();
    const taskResponse = await created;
    expect(taskResponse.status()).toBe(201);
    const task = await taskResponse.json();
    await expect(other.getByText('Edited on second desktop', { exact: true }).first()).toBeVisible();
    await page.locator('[data-page="planner"]').click();
    await expect(page.getByText('Edited on second desktop', { exact: true }).first()).toBeVisible();
    await page.getByText('Edited on second desktop', { exact: true }).first().click();
    const edit = page.locator('.modal-content').last();
    await edit.locator('input[type="text"]').first().fill('Corrected on first desktop');
    const updated = page.waitForResponse(response => response.url().endsWith(`/tasks/${task.id}`) && response.request().method() === 'PUT');
    await edit.locator('.modal-footer').getByRole('button', { name: /^(Aggiorna|Update)$/i }).click();
    expect((await updated).status()).toBe(200);
    expect((await api(second, `/users/${sharedUser.id}/projects/${sharedProject.id}/tasks`)).find(item => item.id === task.id).title).toBe('Corrected on first desktop');
    await other.locator('[data-page="kanban"]').click();
    await expect(other.getByText('Corrected on first desktop', { exact: true }).first()).toBeVisible();
    await page.locator('[data-page="settings"]').click();
    const oldPort = JSON.parse(fs.readFileSync(path.join(first.data, 'config/backend.port'), 'utf8')).port;
    const profileFile = path.join(first.data, 'config/database-connection.json');
    const backupProfile = profileFile + '.qa-backup';
    let blockedRename = false;
    const watcher = fs.watch(path.dirname(profileFile), (_event, filename) => {
        if (!blockedRename && /^\.database-.*\.tmp$/.test(String(filename))) {
            blockedRename = true;
            fs.renameSync(profileFile, backupProfile);
            fs.mkdirSync(profileFile); // Force the final atomic rename to fail after Java has restarted.
        }
    });
    try {
        await page.locator('#db-engine').selectOption('sqlite');
        await page.getByTestId('database-apply').click();
        await expect(page.getByTestId('database-settings').getByRole('alert')).toContainText('Impossibile salvare', { timeout: 120000 });
        expect(blockedRename).toBe(true);
    } finally {
        watcher.close();
        if (blockedRename) { fs.rmdirSync(profileFile); fs.renameSync(backupProfile, profileFile); }
    }
    const restoredPort = JSON.parse(fs.readFileSync(path.join(first.data, 'config/backend.port'), 'utf8')).port;
    expect(restoredPort).not.toBe(oldPort);
    await expect(page.getByTestId('workspace-status')).toContainText('Backend disponibile', { timeout: 30000 });
    await page.locator('[data-page="dashboard"]').click();
    await page.locator('[data-page="settings"]').click();
    await expect(page.getByTestId('database-active')).toContainText('MariaDB');
    await page.locator('#db-engine').selectOption('sqlite');
    await apply(page);
    page = await enter(first, localUser);
    await expect(page.getByTestId('database-active')).toContainText('SQLite');
    expect((await api(first, `/users/${localUser.id}/projects`)).map(project => project.name)).toContain('Preserved SQLite project');
    await expect(page.getByTestId('settings-export-db')).toBeEnabled();
    expect(first.errors).toEqual([]); expect(second.errors).toEqual([]);
});

test('wrong credentials and foreign schemas remain correctable; startup recovery restores SQLite', async () => {
    test.setTimeout(180000);
    const application = await launchApp('recovery', data => {
        fs.mkdirSync(path.join(data, 'config'));
        fs.writeFileSync(path.join(data, 'config/database-connection.json'), JSON.stringify({ version: 1, engine: 'mariadb', host: '127.0.0.1', port: 1, database: 'missing', username: 'missing', tls: true, rememberPassword: false, passwordEncrypted: null }));
    });
    const splash = await application.app.firstWindow();
    await expect(splash.locator('body')).toHaveAttribute('data-state', 'error');
    await expect(splash.getByRole('alert')).not.toBeEmpty();
    await expect(splash.locator('#databaseSettingsBtn')).toHaveCSS('background-color', 'rgb(26, 98, 162)');
    await expect(splash.locator('#databaseSettingsBtn')).toHaveAccessibleDescription('Per correggere la connessione o tornare a SQLite.');
    expect(await splash.evaluate(async () => { await document.fonts.ready; return document.fonts.check('13px "LibrePM Sans"'); })).toBe(true);
    for (const selector of ['#status', '#databaseSettingsBtn', '#database-help', '#retryBtn', '#bugBtn']) {
        const bounds = await splash.locator(selector).boundingBox();
        expect(bounds.y, selector).toBeGreaterThanOrEqual(0);
        expect(bounds.y + bounds.height, selector).toBeLessThanOrEqual(600);
    }
    await splash.locator('#databaseSettingsBtn').focus();
    await splash.keyboard.press('Enter');
    const page = await mainPage(application);
    await remoteForm(page, 'librepm_foreign', true);
    await expect(page.locator('#db-remember')).toBeDisabled();
    await page.getByTestId('database-test').click();
    await expect(page.getByRole('alert')).toContainText(/Connessione non riuscita|Connection failed/, { timeout: 30000 });
    await expect(page.locator('#db-tls')).toBeChecked();
    await page.locator('#db-tls').uncheck();
    await page.locator('#db-password').fill('incorrect-password');
    await page.getByTestId('database-test').click();
    await expect(page.getByRole('alert')).toContainText(/Accesso rifiutato|Access denied/, { timeout: 30000 });
    await expect(page.locator('#db-password')).toBeEnabled();
    await page.locator('#db-password').fill(database.password);
    await page.getByTestId('database-test').click();
    await expect(page.getByRole('alert')).toContainText(/Schema estraneo|Unrelated or incompatible schema/, { timeout: 30000 });
    await expect(page.getByTestId('database-initialize')).toHaveCount(0);
    await page.locator('#db-database').fill('librepm_other');
    await page.getByTestId('database-test').click();
    await expect(page.getByTestId('database-initialize')).toBeVisible({ timeout: 30000 });
    for (const field of ['host', 'port', 'database', 'username']) await page.locator(`#db-${field}`).fill('');
    await page.locator('#db-engine').selectOption('sqlite');
    await apply(page);
    expect((await api(application, '/users'))).toHaveLength(0);
    expect(application.errors).toEqual([]);
});


test('protected Linux keyring reconnects real MariaDB after a full app restart without re-entering the password', async () => {
    test.setTimeout(180000);
    const directory = path.join(root, 'keyring-service');
    fs.mkdirSync(directory, { recursive: true });
    const service = launch('dbus-run-session', ['--', process.execPath, path.join(desktop, 'e2e/fixtures/keyring-session.cjs'), directory], 'keyring-service.log');
    services.add(service);
    await waitFor(() => { if (service.exitCode !== null) throw new Error('Isolated keyring service exited'); return fs.existsSync(path.join(directory, 'ready.json')); }, 30000);
    const environment = JSON.parse(fs.readFileSync(path.join(directory, 'ready.json'), 'utf8'));
    const options = { entry: path.join(desktop, 'e2e/fixtures/keyring-main.cjs'), environment };
    const first = await launchApp('keyring', undefined, options);
    await mainPage(first);
    const localUser = await api(first, '/users', { username: 'keyring-local', displayName: 'Keyring local', password: 'password123' });
    let page = await enter(first, localUser);
    await remoteForm(page, 'librepm_other');
    await expect(page.locator('#db-remember')).toBeEnabled();
    await page.locator('#db-remember').check();
    await page.getByTestId('database-test').click();
    await expect(page.getByTestId('database-initialize')).toBeVisible({ timeout: 30000 });
    await page.getByTestId('database-initialize').click();
    await expect(page.getByTestId('database-settings').getByRole('status')).toContainText(/Connessione verificata|Connection verified/, { timeout: 60000 });
    await apply(page);
    const user = await api(first, '/users', { username: 'keyring-shared', displayName: 'Keyring shared', password: 'password123' });
    await enter(first, user);
    const profile = path.join(first.data, 'config/database-connection.json');
    const saved = fs.readFileSync(profile, 'utf8');
    expect(JSON.parse(saved).passwordEncrypted).toBeTruthy();
    expect(saved).not.toContain(database.password);
    const oldPid = JSON.parse(fs.readFileSync(path.join(first.data, 'config/backend.port'), 'utf8')).pid;
    await first.app.close();
    applications.delete(first.app);
    await waitFor(() => { try { process.kill(oldPid, 0); return false; } catch { return true; } }, 30000);
    const reopened = await launchApp('keyring', undefined, options);
    await mainPage(reopened);
    expect((await api(reopened, '/users')).some(item => item.id === user.id)).toBe(true);
    page = await enter(reopened, user);
    await expect(page.getByTestId('database-active')).toContainText('MariaDB');
    await expect(page.locator('#db-password')).toHaveValue('');
    await expect(page.locator('#db-remember')).toBeChecked();
    const metadata = await page.evaluate(() => window.librepm.database.read());
    expect(metadata.configuration.hasPassword).toBe(true);
    expect(metadata.configuration.passwordEncrypted).toBeUndefined();
    expect(JSON.stringify(metadata)).not.toContain(database.password);
    expect(fs.readFileSync(profile, 'utf8')).toBe(saved);
    expect(JSON.parse(fs.readFileSync(path.join(first.data, 'config/backend.port'), 'utf8')).pid).not.toBe(oldPid);
    expect(first.errors).toEqual([]); expect(reopened.errors).toEqual([]);
});
