import { test, expect, _electron as electron } from '@playwright/test';
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';
import net from 'node:net';
import { once } from 'node:events';

// Upgrading a data folder left by an older release: a failed upgrade offers the restore of the
// automatic copy; the next upgrade succeeds and "Complete the data" asks where an unlinked sponsor goes.
const repo = path.resolve('..');
const desktop = path.join(repo, 'desktop');
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));
let root, vite, jar, classpath;
const applications = new Set();

async function waitFor(condition, timeout = 120000) {
    const deadline = Date.now() + timeout;
    while (Date.now() < deadline) { const result = await condition(); if (result) return result; await pause(150); }
    throw new Error('Condition not reached in time');
}
async function stop(child) {
    if (!child || child.exitCode !== null || child.signalCode !== null) return;
    const done = once(child, 'close');
    const escalation = setTimeout(() => child.kill('SIGKILL'), 15000);
    child.kill();
    try { await done; } finally { clearTimeout(escalation); }
}
function run(command, args) {
    return new Promise((resolve, reject) => {
        const log = fs.openSync(path.join(root, 'fixture.log'), 'a');
        const child = spawn(command, args, { cwd: desktop, stdio: ['ignore', log, log] });
        fs.closeSync(log);
        child.on('error', reject);
        child.on('close', code => code === 0 ? resolve() : reject(new Error(`${command} exited with ${code}`)));
    });
}
async function launchApp(data, dialogResponses) {
    const env = Object.fromEntries(Object.entries(process.env).filter(([key]) => !key.startsWith('SPRING_') && !key.startsWith('LIBREPM_DB_') && !key.startsWith('LIBREPM_REMOTE_MIGRATION_')));
    const app = await electron.launch({ args: [desktop], env: { ...env, NODE_ENV: 'development', LIBREPM_DISABLE_GPU: '1',
        LIBREPM_DATA_PATH: data, LIBREPM_DEV_BACKEND_JAR: jar, VITE_API_BASE_URL: '', LANG: 'en_US.UTF-8' } });
    applications.add(app);
    // Native dialogs cannot be clicked: record them and answer in order.
    await app.evaluate(({ dialog }, responses) => {
        globalThis.__dialogs = [];
        const queue = [...responses];
        dialog.showMessageBox = async (...args) => {
            const options = args.find(a => a && typeof a === 'object' && 'buttons' in a) || args[args.length - 1];
            globalThis.__dialogs.push({ message: options.message, detail: options.detail, buttons: options.buttons });
            // Leave the test time to read what was shown before the app quits.
            await new Promise(resolve => setTimeout(resolve, 1500));
            return { response: queue.length ? queue.shift() : (options.cancelId ?? 0), checkboxChecked: false };
        };
    }, dialogResponses);
    return app;
}

test.beforeAll(async () => {
    test.setTimeout(180000);
    root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-upgrade-e2e-'));
    const version = JSON.parse(fs.readFileSync(path.join(desktop, 'package.json'), 'utf8')).version;
    jar = path.join(root, 'backend.jar');
    fs.copyFileSync(process.env.LIBREPM_E2E_BACKEND_JAR || path.join(repo, `build/libs/LibrePM-${version}.jar`), jar);
    classpath = fs.readFileSync(path.join(repo, 'build/qa/test-classpath.txt'), 'utf8');
    const probe = net.createServer();
    await new Promise((resolve, reject) => { probe.once('error', reject); probe.listen(5173, '127.0.0.1', () => probe.close(resolve)); });
    const log = fs.openSync(path.join(root, 'vite.log'), 'a');
    vite = spawn(process.execPath, [path.join(desktop, 'node_modules/vite/bin/vite.js'), '--host', '127.0.0.1', '--port', '5173', '--strictPort'],
        { cwd: desktop, stdio: ['ignore', log, log], env: { ...process.env, VITE_API_BASE_URL: '' } });
    fs.closeSync(log);
    await waitFor(async () => { if (vite.exitCode !== null) throw new Error('Vite port unavailable'); try { return (await fetch('http://127.0.0.1:5173/')).ok; } catch { return false; } }, 30000);
});

// eslint-disable-next-line no-empty-pattern
test.afterAll(async ({}, testInfo) => {
    test.setTimeout(90000);
    for (const app of applications) await app.close().catch(() => {});
    await stop(vite);
    if (root) {
        for (const name of fs.readdirSync(root).filter(name => name.endsWith('.log'))) await testInfo.attach(name, { path: path.join(root, name), contentType: 'text/plain' });
        fs.rmSync(root, { recursive: true, force: true });
    }
});

test('a failed upgrade restores the automatic copy, and the next upgrade asks where an unlinked sponsor goes', async () => {
    test.setTimeout(420000);
    const data = path.join(root, 'legacy');
    await run('java', ['-cp', classpath, 'com.lorenzodm.librepm.qa.LegacyDatabaseFixture', data]);
    const legacy = JSON.parse(fs.readFileSync(path.join(data, 'legacy.json'), 'utf8'));
    const database = path.join(data, 'librepm.db');
    const original = fs.readFileSync(database);

    // 1. The upgrade cannot write: the copy is made, the migration fails, the recovery window opens.
    fs.chmodSync(database, 0o444);
    const failing = await launchApp(data, [0, 0, 0]);
    // Keep the child process: Playwright drops its handle once the app has quit.
    const child = failing.process();
    const exited = () => child.exitCode !== null || child.signalCode !== null;
    let dialogs = [];
    await waitFor(async () => {
        try { dialogs = await failing.evaluate(() => globalThis.__dialogs); } catch { /* the app has quit */ }
        return dialogs.length >= 3 || exited();
    }, 240000);
    await waitFor(exited, 60000);
    applications.delete(failing);
    expect(dialogs[0].message).toBe('LibrePM could not update your data to the new version. Your data has not been permanently changed.');
    expect(dialogs[0].buttons).toEqual(['Restore the copy', 'Open the log folder', 'Export diagnostics', 'Quit']);
    expect(dialogs[0].detail).toContain('Data version: 68');
    expect(dialogs[0].detail).toMatch(/Safety copy: pre-migration_v68_\d{8}_\d{6}\.db/);
    expect(dialogs[1].message).toBe('Restore the copy made before the update?');
    expect(dialogs[1].buttons).toEqual(['Restore', 'Cancel']);
    expect(dialogs[2].message).toBe('Copy restored.');
    expect(dialogs[2].detail).toMatch(/failed-upgrade_\d{8}_\d{6}\.db/);
    const backups = fs.readdirSync(path.join(data, 'backups'));
    const copy = backups.find(name => /^pre-migration_v68_\d{8}_\d{6}\.db$/.test(name));
    const kept = backups.find(name => /^failed-upgrade_\d{8}_\d{6}\.db$/.test(name));
    expect(copy).toBeTruthy();
    expect(kept).toBeTruthy();
    expect(fs.existsSync(path.join(data, 'config/startup-failure.json'))).toBe(false);
    // The live database is now the safety copy, and the database that failed to update is kept untouched.
    expect(fs.readFileSync(database).equals(fs.readFileSync(path.join(data, 'backups', copy)))).toBe(true);
    expect(fs.readFileSync(path.join(data, 'backups', kept)).equals(original)).toBe(true);

    // 2. The next start upgrades for real and lists the sponsor the upgrade had to place on its own.
    const app = await launchApp(data, []);
    const page = await waitFor(() => app.windows().find(p => p.url().startsWith('http://127.0.0.1:5173/')), 240000);
    await page.evaluate(id => {
        localStorage.setItem('librepm_language', 'it'); localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_autologin_enabled', 'true'); localStorage.setItem('librepm_lastPage', 'data-review');
    }, legacy.userId);
    await page.goto(page.url().split('?')[0]);
    const review = page.getByTestId('data-review');
    await expect(review).toBeVisible({ timeout: 60000 });
    const support = page.locator('.support-popup');
    if (await support.isVisible()) await page.keyboard.press('Escape');
    await expect(review.getByRole('heading', { name: '2 casi richiedono la tua conferma' })).toBeVisible();
    // The navigation tells how many cases wait, also to screen readers.
    const badge = page.getByTestId('nav-badge-data-review');
    await expect(badge).toHaveText('2');
    await expect(page.locator('[data-page="data-review"]')).toHaveAttribute('aria-label', 'Completa i dati, 2 da rivedere');
    await review.getByRole('button', { name: 'Inizia', exact: true }).click();
    await expect(review.getByText('Caso 1 di 2')).toBeVisible();
    await expect(review.locator('#data-review-case')).toBeFocused();

    await review.getByRole('button', { name: 'Più tardi', exact: true }).click();
    await expect(review.getByText('Caso 2 di 2')).toBeVisible();
    await review.getByRole('button', { name: 'Più tardi', exact: true }).click();
    await expect(review.getByText('Caso 1 di 2')).toBeVisible();

    const caseName = await review.getByTestId('data-review-name').innerText();
    const target = review.getByLabel('Progetto', { exact: true });
    await expect(target).toHaveValue(legacy.oldestProjectId);
    await target.selectOption(legacy.newerProjectId);
    await review.getByRole('button', { name: 'Sposta qui', exact: true }).click();
    await expect(review.getByText('Caso 1 di 1')).toBeVisible();
    // The next case takes the focus: it is never lost after an action.
    await expect(review.locator('#data-review-case')).toBeFocused();
    await expect(badge).toHaveText('1');
    await expect(review.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '1');
    await expect(review.getByRole('button', { name: 'Conferma', exact: true })).toBeVisible();
    await review.getByRole('button', { name: 'Conferma', exact: true }).click();
    await expect(review.getByText('Niente da completare: tutti i tuoi dati sono al loro posto.')).toBeVisible();
    await expect(review.getByRole('status').filter({ hasText: 'Niente da completare' })).toBeFocused();
    await expect(badge).toHaveCount(0);
    const history = review.getByRole('region', { name: 'Casi risolti' });
    await expect(history).toContainText(`${caseName} · Spostato · Progetto recente`);
    await expect(history).toContainText('Confermato');

    const port = JSON.parse(fs.readFileSync(path.join(data, 'config/backend.port'), 'utf8')).port;
    const open = await (await fetch(`http://127.0.0.1:${port}/api/v1/data-review/count`, { headers: { 'X-User-Id': legacy.userId } })).json();
    expect(open).toEqual({ open: 0 });
    await app.close();
    applications.delete(app);
});
