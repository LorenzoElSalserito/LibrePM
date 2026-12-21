import { test, expect } from '@playwright/test';
import { spawn, spawnSync, fork } from 'node:child_process';
import { once } from 'node:events';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const repo = path.resolve('..');
const api = 'http://127.0.0.1:8080/api';
const version = JSON.parse(fs.readFileSync(path.join(repo, 'desktop/package.json'), 'utf8')).version;
const jar = process.env.LIBREPM_E2E_BACKEND_JAR || path.join(repo, `build/libs/LibrePM-${version}.jar`);
const pause = ms => new Promise(resolve => setTimeout(resolve, ms));

async function enter(page, request) {
    const response = await request.post(`${api}/users`, { data: { username: `bootstrap-${Date.now()}`, displayName: 'Bootstrap QA', password: 'password123' } });
    expect(response.status()).toBe(201);
    const user = await response.json();
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    const close = page.locator('.modal-footer .btn-secondary');
    if (await close.isVisible()) await close.click();
    await page.waitForLoadState('networkidle');
    if (await close.isVisible()) await close.click();
    return user;
}

function command(file, cwd, extraEnv = {}, args = []) {
    return spawnSync(process.execPath, [file, ...args], { cwd, env: { ...process.env, LIBREPM_DATA_PATH: '', ...extraEnv }, encoding: 'utf8' });
}

function fixture() {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-bootstrap-'));
    const scripts = path.join(root, 'desktop/scripts');
    fs.mkdirSync(scripts, { recursive: true });
    const script = path.join(scripts, 'dev-workspace.cjs');
    fs.copyFileSync(path.join(repo, 'desktop/scripts/dev-workspace.cjs'), script);
    return { root, script, data: path.join(root, '.librepm-dev') };
}

async function startBackend(data, fixedPort = 0) {
    fs.mkdirSync(data, { recursive: true });
    const log = fs.openSync(path.join(data, 'qa-backend.log'), 'a');
    const child = spawn('java', [`-Dlibrepm.data.path=${data}`, '-jar', jar, '--server.address=127.0.0.1', `--server.port=${fixedPort}`], { stdio: ['ignore', log, log] });
    fs.closeSync(log);
    const portFile = path.join(data, 'config/backend.port');
    const deadline = Date.now() + 120000;
    while (Date.now() < deadline) {
        if (child.exitCode !== null) throw new Error(`Backend exited: ${child.exitCode}`);
        if (fs.existsSync(portFile)) {
            const raw = fs.readFileSync(portFile, 'utf8').trim();
            const port = Number(raw.startsWith('{') ? JSON.parse(raw).port : raw);
            try {
                if ((await fetch(`http://127.0.0.1:${port}/api/health`)).ok) return { child, url: `http://127.0.0.1:${port}/api` };
            } catch { /* Wait for the real server. */ }
        }
        await pause(200);
    }
    child.kill('SIGKILL');
    throw new Error('Backend startup timed out');
}

async function stopBackend(backend) {
    if (!backend || backend.child.exitCode !== null) return;
    const stopped = once(backend.child, 'exit');
    backend.child.kill('SIGCONT');
    backend.child.kill('SIGTERM');
    await stopped;
}

test('empty shell reports actual storage and network state in Italian and English', async ({ page, request }) => {
    await enter(page, request);
    const status = page.getByTestId('workspace-status');
    await expect(status).toHaveAttribute('data-engine', 'sqlite');
    await expect(status).toContainText('Database locale');
    await expect(status).toContainText('Backend disponibile');
    await expect(status).toContainText('Rete disponibile');
    await page.locator('[data-page="settings"]').click();
    await page.locator('select').filter({ has: page.locator('option[value="en"]') }).selectOption('en');
    await expect(status).toContainText('Local database');
    await expect(status).toContainText('Backend available');
    await expect(status).toContainText('Network available');
});

test('offline browser keeps the shell available and reconnects to the real backend', async ({ page, context, request }) => {
    await enter(page, request);
    const status = page.getByTestId('workspace-status');
    await expect(status).toContainText('Backend disponibile');
    try {
        await context.setOffline(true);
        await expect(status).toContainText('Rete assente');
        await expect(status).toContainText('Backend non disponibile');
        await expect(page.locator('[data-page="planner"]')).toBeVisible();
        await expect(status).toContainText('Database locale');
    } finally { await context.setOffline(false); }
    await expect(status).toContainText('Backend disponibile');
    await expect(status).toContainText('Rete disponibile');
});

test('local work remains possible while outbound Internet traffic is blocked', async ({ page, context, request }) => {
    const user = await enter(page, request);
    await context.route('**/*', route => {
        const hostname = new URL(route.request().url()).hostname;
        return ['127.0.0.1', 'localhost', '[::1]'].includes(hostname) ? route.continue() : route.abort('internetdisconnected');
    });
    expect(await page.evaluate(() => fetch('https://example.invalid/').then(() => false, () => true))).toBe(true);
    await page.locator('[data-page="menu"]').click();
    await page.locator('.jl-header-actions .btn-primary').click();
    const dialog = page.locator('.modal-content').last();
    await dialog.locator('input[type="text"]').fill('Local without Internet');
    const created = page.waitForResponse(response => response.url().endsWith(`/users/${user.id}/projects`) && response.request().method() === 'POST');
    await dialog.getByRole('button', { name: /^(Crea|Create)$/ }).click();
    expect((await created).status()).toBe(201);
    await page.reload();
    await page.locator('[data-page="menu"]').click();
    await expect(page.getByText('Local without Internet', { exact: true }).first()).toBeVisible();
    await expect(page.getByTestId('workspace-status')).toContainText('Backend disponibile');
});

test('React loaders settle and project selection is not reset by header updates', async ({ page, request }) => {
    const user = await enter(page, request);
    for (const name of ['First resource project', 'Second resource project']) {
        expect((await request.post(`${api}/users/${user.id}/projects`, { data: { name } })).status()).toBe(201);
    }
    await page.reload();
    const projects = await (await request.get(`${api}/users/${user.id}/projects`)).json();
    const requests = [];
    page.on('request', request => { if (request.url().includes('/api/')) requests.push(request.url()); });
    await page.locator('[data-page="resources"]').click();
    await page.locator('.jl-header-actions select').selectOption(projects[1].id);
    await expect(page.locator('.jl-header-actions select')).toHaveValue(projects[1].id);
    await page.waitForLoadState('networkidle');
    const settled = requests.length;
    await page.waitForTimeout(1000);
    expect(requests.length - settled).toBeLessThan(3);
    await expect(page.locator('.jl-header-actions select')).toHaveValue(projects[1].id);
    await page.locator('[data-page="templates"]').click();
    await page.waitForLoadState('networkidle');
    const templatesSettled = requests.length;
    await page.waitForTimeout(1000);
    expect(requests.length - templatesSettled).toBeLessThan(3);
});

test('development reset refuses custom paths, symlinks, arguments and active sessions', async () => {
    const f = fixture();
    let owner;
    try {
        const production = path.join(f.root, 'production');
        fs.mkdirSync(production);
        fs.writeFileSync(path.join(production, 'marker'), 'keep');
        expect(command(f.script, f.root, { LIBREPM_DATA_PATH: production }).status).toBe(1);
        expect(command(f.script, f.root, {}, [production]).status).toBe(1);
        fs.symlinkSync(production, f.data, 'dir');
        expect(command(f.script, f.root).status).toBe(1);
        fs.unlinkSync(f.data);
        owner = spawn(process.execPath, ['-e', `require(${JSON.stringify(f.script)}).acquireSession(); console.log('locked'); setInterval(() => {}, 1000)`], { env: { ...process.env, LIBREPM_DATA_PATH: '' }, stdio: ['ignore', 'pipe', 'pipe'] });
        await once(owner.stdout, 'data');
        expect(command(f.script, f.root).status).toBe(1);
        expect(fs.readFileSync(path.join(production, 'marker'), 'utf8')).toBe('keep');
    } finally {
        if (owner && owner.exitCode === null) { const stopped = once(owner, 'exit'); owner.kill(); await stopped; }
        fs.rmSync(f.root, { recursive: true, force: true });
    }
});

test('development reset backs up real SQLite and next backend starts with an empty database', async () => {
    test.setTimeout(180000);
    expect(fs.existsSync(jar)).toBe(true);
    const f = fixture();
    let backend;
    try {
        backend = await startBackend(f.data);
        const created = await fetch(`${backend.url}/users`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: `reset-${Date.now()}`, displayName: 'Preserved in backup', password: 'password123' }) });
        expect(created.status).toBe(201);
        expect(command(f.script, f.root).status).toBe(1);
        await stopBackend(backend); backend = null;
        const reset = command(f.script, f.root);
        expect(reset.status, reset.stderr).toBe(0);
        expect(fs.existsSync(f.data)).toBe(false);
        const backup = fs.readdirSync(f.root).find(name => name.startsWith('.librepm-dev.backup-'));
        expect(backup).toBeTruthy();
        expect(fs.existsSync(path.join(f.root, backup, 'librepm.db'))).toBe(true);
        backend = await startBackend(f.data);
        expect(await (await fetch(`${backend.url}/users`)).json()).toEqual([]);
    } finally { await stopBackend(backend); fs.rmSync(f.root, { recursive: true, force: true }); }
});

test('pre-commit gate rejects invalid source without creating a commit', async () => {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-hook-'));
    try {
        fs.mkdirSync(path.join(root, 'desktop'));
        for (const name of ['package.json', 'desktop/package.json', 'desktop/eslint.config.js']) fs.copyFileSync(path.join(repo, name), path.join(root, name));
        fs.symlinkSync(path.join(repo, 'desktop/node_modules'), path.join(root, 'desktop/node_modules'), 'dir');
        fs.writeFileSync(path.join(root, 'desktop/invalid.js'), 'const = ;');
        expect(spawnSync('git', ['init', '--quiet'], { cwd: root }).status).toBe(0);
        const result = spawnSync('sh', [path.join(repo, '.githooks/pre-commit')], { cwd: root, encoding: 'utf8' });
        expect(result.status).toBe(1);
        expect(result.stdout + result.stderr).toContain('Parsing error');
        expect(spawnSync('git', ['rev-parse', '--verify', 'HEAD'], { cwd: root }).status).not.toBe(0);
    } finally { fs.rmSync(root, { recursive: true, force: true }); }
});


test('shell detects an unresponsive backend and recovers after Java restarts', async ({ page }) => {
    test.setTimeout(180000);
    const f = fixture();
    let backend;
    try {
        backend = await startBackend(f.data);
        const port = Number(new URL(backend.url).port);
        const user = await (await fetch(`${backend.url}/users`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: `recover-${Date.now()}`, displayName: 'Recovery QA', password: 'password123' }) })).json();
        // Supply the real endpoint port through the same bridge used by Electron; API responses are never simulated.
        await page.addInitScript(({ id, port }) => {
            window.librepm = { getBackendPort: async () => port };
            localStorage.setItem('librepm_autologin_enabled', 'true');
            localStorage.setItem('librepm_last_user_id', id);
            localStorage.setItem('librepm_language', 'it');
        }, { id: user.id, port });
        await page.goto('/');
        const status = page.getByTestId('workspace-status');
        await expect(status).toContainText('Backend disponibile');
        backend.child.kill('SIGSTOP');
        await page.evaluate(() => window.dispatchEvent(new Event('online')));
        await expect(status).toContainText('Backend non disponibile', { timeout: 10000 });
        backend.child.kill('SIGCONT');
        await page.evaluate(() => window.dispatchEvent(new Event('online')));
        await expect(status).toContainText('Backend disponibile', { timeout: 10000 });
        await stopBackend(backend); backend = null;
        await page.evaluate(() => window.dispatchEvent(new Event('online')));
        await expect(status).toContainText('Backend non disponibile', { timeout: 10000 });
        await expect(status).toContainText('Rete disponibile');
        backend = await startBackend(f.data, port);
        await page.evaluate(() => window.dispatchEvent(new Event('online')));
        await expect(status).toContainText('Backend disponibile', { timeout: 35000 });
        await expect(status).toContainText('Database locale');
    } finally { await stopBackend(backend); fs.rmSync(f.root, { recursive: true, force: true }); }
});


test('stale lock recovery admits only one concurrent development owner', async () => {
    const f = fixture();
    const children = [];
    try {
        const previous = spawnSync(process.execPath, ['-e', '']);
        fs.writeFileSync(`${f.data}.session.json`, JSON.stringify({ pid: previous.pid }));
        const worker = path.join(f.root, 'worker.cjs');
        fs.writeFileSync(worker, `
            const { acquireSession } = require(${JSON.stringify(f.script)});
            process.on('message', () => {
                try { acquireSession(); process.send('acquired'); }
                catch { process.send('denied'); }
            });
            process.send('ready');
        `);
        const ready = [];
        for (let i = 0; i < 8; i++) {
            const child = fork(worker, [], { env: { ...process.env, LIBREPM_DATA_PATH: '' }, stdio: ['ignore', 'ignore', 'pipe', 'ipc'] });
            children.push(child);
            ready.push(once(child, 'message'));
        }
        await Promise.all(ready);
        const outcomes = children.map(child => once(child, 'message'));
        children.forEach(child => child.send('go'));
        expect((await Promise.all(outcomes)).filter(([message]) => message === 'acquired')).toHaveLength(1);
    } finally {
        await Promise.all(children.map(async child => { if (child.exitCode === null) { const stopped = once(child, 'exit'); child.kill(); await stopped; } }));
        fs.rmSync(f.root, { recursive: true, force: true });
    }
});

test('actual Playwright configuration refuses focused tests', async () => {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-focused-'));
    try {
        const config = path.join(root, 'playwright.config.mjs');
        fs.writeFileSync(config, `import base from ${JSON.stringify(path.join(repo, 'desktop/playwright.config.js'))}; export default { ...base, testDir: ${JSON.stringify(root)}, webServer: undefined, reporter: [['line']] };`);
        fs.writeFileSync(path.join(root, 'focused.spec.cjs'), `const { test } = require(${JSON.stringify(path.join(repo, 'desktop/node_modules/@playwright/test'))}); test.only('focused', () => {});`);
        const result = spawnSync(process.execPath, [path.join(repo, 'desktop/node_modules/@playwright/test/cli.js'), 'test', '--config', config], { cwd: root, encoding: 'utf8' });
        expect(result.status).toBe(1);
        expect(result.stdout + result.stderr).toMatch(/forbidOnly/);
    } finally { fs.rmSync(root, { recursive: true, force: true }); }
});
