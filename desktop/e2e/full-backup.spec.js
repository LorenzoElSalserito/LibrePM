import { test, expect, _electron as electron } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { mkdtemp, rm, readFile, readdir, writeFile, mkdir } from 'node:fs/promises';
import { existsSync, readdirSync } from 'node:fs';
import { crc32, inflateRawSync } from 'node:zlib';
import os from 'node:os';
import path from 'node:path';

/**
 * Settings › Backup: the full backup (database and attachments, every file fingerprinted) saved through the real
 * Electron handlers, a changed backup refused with nothing restarted, then the real one restored with a backend restart:
 * data and attachments are those of the backup and the replaced ones are kept aside. axe on the section in both themes.
 */

test.describe.configure({ mode: 'serial' });
test.setTimeout(300000);

const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

function findJar() {
    if (process.env.LIBREPM_E2E_BACKEND_JAR) return process.env.LIBREPM_E2E_BACKEND_JAR;
    const libs = path.resolve('..', 'build', 'libs');
    if (!existsSync(libs)) return null;
    const jar = readdirSync(libs).filter(f => /^LibrePM-.*\.jar$/.test(f) && !f.includes('plain')).sort().pop();
    return jar ? path.join(libs, jar) : null;
}

const jar = findJar();

async function api(app, method, apiPath, body, userId) {
    const { port } = await app.evaluate(() => global.__lpmBackend);
    const response = await fetch(`http://127.0.0.1:${port}/api${apiPath}`, {
        method,
        headers: { 'Content-Type': 'application/json', ...(userId ? { 'X-User-Id': userId } : {}) },
        body: body ? JSON.stringify(body) : undefined,
    });
    const text = await response.text();
    if (!response.ok) throw new Error(`${method} ${apiPath} -> ${response.status} ${text}`);
    return text ? JSON.parse(text) : null;
}

async function projectNames(app, userId) {
    const doc = await api(app, 'GET', `/users/${userId}/workspace/export`, null, userId);
    return doc.projects.map(p => p.name).sort();
}

/** The entries of a ZIP, read from its central directory (Java writes sizes after deflated data). */
function readZip(buffer) {
    const end = buffer.lastIndexOf(Buffer.from([0x50, 0x4b, 0x05, 0x06]));
    const count = buffer.readUInt16LE(end + 10);
    let at = buffer.readUInt32LE(end + 16);
    const files = new Map();
    for (let i = 0; i < count; i++) {
        const method = buffer.readUInt16LE(at + 10);
        const size = buffer.readUInt32LE(at + 20);
        const nameLength = buffer.readUInt16LE(at + 28);
        const extra = buffer.readUInt16LE(at + 30) + buffer.readUInt16LE(at + 32);
        const offset = buffer.readUInt32LE(at + 42);
        const name = buffer.subarray(at + 46, at + 46 + nameLength).toString('utf8');
        const start = offset + 30 + buffer.readUInt16LE(offset + 26) + buffer.readUInt16LE(offset + 28);
        const data = buffer.subarray(start, start + size);
        files.set(name, method === 8 ? inflateRawSync(data) : data);
        at += 46 + nameLength + extra;
    }
    return files;
}

/** A ZIP with stored entries, in the given order. */
function writeZip(files) {
    const locals = [];
    const centrals = [];
    let offset = 0;
    for (const [name, data] of files) {
        const nameBytes = Buffer.from(name);
        const crc = crc32(data);
        const local = Buffer.alloc(30);
        local.writeUInt32LE(0x04034b50, 0); local.writeUInt16LE(20, 4); local.writeUInt16LE(0x0800, 6);
        local.writeUInt32LE(crc, 14); local.writeUInt32LE(data.length, 18); local.writeUInt32LE(data.length, 22);
        local.writeUInt16LE(nameBytes.length, 26);
        const central = Buffer.alloc(46);
        central.writeUInt32LE(0x02014b50, 0); central.writeUInt16LE(20, 4); central.writeUInt16LE(20, 6); central.writeUInt16LE(0x0800, 8);
        central.writeUInt32LE(crc, 16); central.writeUInt32LE(data.length, 20); central.writeUInt32LE(data.length, 24);
        central.writeUInt16LE(nameBytes.length, 28); central.writeUInt32LE(offset, 42);
        locals.push(local, nameBytes, data);
        centrals.push(central, nameBytes);
        offset += 30 + nameBytes.length + data.length;
    }
    const directory = Buffer.concat(centrals);
    const end = Buffer.alloc(22);
    end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(files.size, 8); end.writeUInt16LE(files.size, 10);
    end.writeUInt32LE(directory.length, 12); end.writeUInt32LE(offset, 16);
    return Buffer.concat([...locals, directory, end]);
}

async function enterSettings(page, userId, theme) {
    await page.evaluate(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'dashboard');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: userId, theme });
    await page.reload();
    await page.locator('[data-page="settings"]').click();
    await expect(page.getByTestId('full-backup')).toBeVisible({ timeout: 60000 });
}

async function axe(page, theme) {
    // Electron cannot open the extra page AxeBuilder uses by default: legacy mode runs axe in this page.
    const result = await new AxeBuilder({ page }).setLegacyMode().include('[data-testid="full-backup"]').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${theme} ${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
}

test.skip(!jar, 'Backend jar not built: run ./gradlew bootJar -x test');

test('Settings: a full backup is saved, a changed one refused, the real one restored file for file', async () => {
    const scratch = await mkdtemp(path.join(os.tmpdir(), 'librepm-backup-e2e-'));
    const dataDir = path.join(scratch, 'data');
    let app;
    try {
        app = await electron.launch({
            args: ['--no-sandbox', path.resolve('e2e/fixtures/electron-transfer-main.cjs')],
            env: { ...process.env, LIBREPM_E2E_PROFILE_DIR: path.join(scratch, 'profile'), LIBREPM_E2E_DATA_DIR: dataDir, LIBREPM_E2E_BACKEND_JAR: jar },
            timeout: 180000,
        });
        let page = await app.firstWindow({ timeout: 180000 });
        await page.waitForURL('file:///**');
        const user = await api(app, 'POST', '/users', { username: `backup-${Date.now()}`, displayName: 'Archivista', password: 'password123' });
        await api(app, 'POST', `/users/${user.id}/projects`, { name: 'Prima del backup' }, user.id);
        const minutes = path.join(dataDir, 'assets', 'p1', 'verbale.txt');
        await mkdir(path.dirname(minutes), { recursive: true });
        await writeFile(minutes, "Verbale dell'assemblea");

        await enterSettings(page, user.id, 'light');
        await axe(page, 'light');

        // Saved: the manifest first, then the database and the attachment, each with its fingerprint.
        const backupFile = path.join(scratch, 'backup.zip');
        await app.evaluate(({ dialog }, f) => { dialog.showSaveDialog = async () => ({ canceled: false, filePath: f }); }, backupFile);
        await page.getByTestId('settings-export-backup').click();
        await expect(page.locator('.Toastify__toast--success').filter({ hasText: 'Backup completo salvato' })).toBeVisible({ timeout: 120000 });
        const saved = readZip(await readFile(backupFile));
        expect([...saved.keys()]).toEqual(['manifest.json', 'db/librepm.db', 'assets/p1/verbale.txt']);
        const manifest = JSON.parse(saved.get('manifest.json').toString('utf8'));
        expect(manifest.format).toBe('librepm-full-backup');
        expect(manifest.files.map(f => f.name)).toEqual(['db/librepm.db', 'assets/p1/verbale.txt']);

        // Changed after it was saved: refused with the difference named, and the backend is not restarted.
        const changed = new Map(saved);
        changed.set('assets/p1/verbale.txt', Buffer.from('Verbale manomesso!!!!!'));
        const changedFile = path.join(scratch, 'changed.zip');
        await writeFile(changedFile, writeZip(changed));
        await app.evaluate(({ dialog }, f) => { dialog.showOpenDialog = async () => ({ canceled: false, filePaths: [f] }); }, changedFile);
        await page.getByTestId('settings-restore-backup').click();
        await page.locator('.modal-container .btn-primary').click();
        await expect(page.locator('.Toastify__toast--error').filter({ hasText: 'non corrisponde alla sua impronta' })).toBeVisible({ timeout: 120000 });
        expect((await app.evaluate(() => global.__lpmBackend)).starts).toBe(1);

        // After the backup: one more project, the attachment rewritten.
        await api(app, 'POST', `/users/${user.id}/projects`, { name: 'Dopo il backup' }, user.id);
        await writeFile(minutes, 'Riscritto dopo il backup');

        await app.evaluate(({ dialog }, f) => { dialog.showOpenDialog = async () => ({ canceled: false, filePaths: [f] }); }, backupFile);
        await page.getByTestId('settings-restore-backup').click();
        await expect(page.locator('.modal-container')).toContainText('allegati');
        await page.locator('.modal-container .btn-primary').click();
        await expect.poll(async () => (await app.evaluate(() => global.__lpmBackend)).starts, { timeout: 180000 }).toBe(2);
        expect(await projectNames(app, user.id)).toEqual(['Prima del backup']);
        expect(await readFile(minutes, 'utf8')).toBe("Verbale dell'assemblea");
        const aside = (await readdir(path.join(dataDir, 'config', 'backup'))).find(f => f.startsWith('assets-before-import-'));
        expect(aside).toBeTruthy();
        expect(await readFile(path.join(dataDir, 'config', 'backup', aside, 'p1', 'verbale.txt'), 'utf8')).toBe('Riscritto dopo il backup');

        // The renderer reloads on the restarted backend; the section passes axe in the dark theme too.
        await page.waitForLoadState('load');
        page = await app.firstWindow();
        await enterSettings(page, user.id, 'dark');
        await axe(page, 'dark');
    } finally {
        if (app) await app.close();
        await rm(scratch, { recursive: true, force: true });
    }
});
