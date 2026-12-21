import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { crc32 } from 'node:zlib';
import { createHash } from 'node:crypto';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

function seed({ id, theme }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', 'integrations');
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

/** A ZIP with stored (uncompressed) entries: enough for a test, no library needed. */
function zip(files) {
    const locals = [];
    const centrals = [];
    let offset = 0;
    for (const [name, text] of Object.entries(files)) {
        const nameBytes = Buffer.from(name);
        const data = Buffer.from(text);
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
    end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(Object.keys(files).length, 8); end.writeUInt16LE(Object.keys(files).length, 10);
    end.writeUInt32LE(directory.length, 12); end.writeUInt32LE(offset, 16);
    return Buffer.concat([...locals, directory, end]);
}

const axe = async (page) => {
    const result = await new AxeBuilder({ page }).include('[data-testid="workspace-package"]').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

/** A workspace package as LibrePM writes it: the document and a manifest with its counts and fingerprint. */
function workspacePackage(doc, change = (text) => text) {
    const text = JSON.stringify(doc);
    const manifest = {
        format: 'librepm-workspace-package', formatVersion: 1, appVersion: 'test',
        counts: { projects: doc.projects.length, tasks: doc.projects.reduce((n, p) => n + p.tasks.length, 0) },
        files: [{ name: 'workspace.json', bytes: Buffer.byteLength(text), sha256: createHash('sha256').update(text).digest('hex') }],
    };
    return zip({ 'manifest.json': JSON.stringify(manifest), 'workspace.json': change(text) });
}

for (const theme of ['light', 'dark']) {
    test(`${theme}: a workspace package is checked whole, then each difference is corrected one at a time`, async ({ page, request }) => {
        test.setTimeout(120000);
        const stamp = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
        const create = async (username, displayName) => (await (await request.post(`${api}/users`,
            { data: { username, displayName, password: 'Segreteria12345!' } })).json());
        const owner = await create(`pkgowner${stamp}`, 'Tesoreria');
        const tag = `riservato${stamp}`;
        await request.post(`${api}/tags`, { headers: { 'X-User-Id': owner.id }, data: { name: tag, color: '#336699' } });
        const user = await create(`pkg${stamp}`, 'Segreteria');
        const headers = { 'X-User-Id': user.id };
        await request.put(`${api}/settings`, { headers, data: { theme } });
        const projects = async () => (await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json());
        const longName = `Bilancio ${'consuntivo '.repeat(25)}2026`;
        const doc = { format: 'librepm-workspace', formatVersion: 1,
            projects: [{ ref: 'p1', name: longName, tasks: [{ ref: 't1', title: 'Verifica dei conti', tags: [tag] }] }] };

        await page.addInitScript(seed, { id: user.id, theme });
        await page.goto('/');
        await expect(page.locator('[data-page="integrations"]')).toHaveAttribute('aria-current', 'page');
        const card = page.getByTestId('workspace-package');
        await expect(card.getByRole('heading', { name: 'Pacchetto del workspace' })).toBeVisible();
        await axe(page);

        const download = page.waitForEvent('download');
        await card.getByRole('button', { name: 'Esporta il pacchetto' }).click();
        expect((await download).suggestedFilename()).toMatch(/^LibrePM-workspace-.*\.zip$/);

        // Changed after the export: refused, nothing written.
        const input = card.getByLabel('Importa un pacchetto');
        await input.setInputFiles({ name: 'modificato.zip', mimeType: 'application/zip',
            buffer: workspacePackage(doc, (text) => text.replace('Verifica', 'Verifiche')) });
        await expect(page.getByText('Un file del pacchetto è stato modificato dopo l’esportazione', { exact: false })).toBeVisible();
        expect(await projects()).toHaveLength(0);

        await input.setInputFiles({ name: 'bilancio.zip', mimeType: 'application/zip', buffer: workspacePackage(doc) });
        const result = card.getByTestId('workspace-package-result');
        await expect(result).toContainText('Aggiunti 1 progetto e 1 attività.');
        await expect(result).toContainText('2 differenze fra il file e i dati salvati');
        const recovery = card.getByTestId('import-recovery');
        await expect(recovery).toContainText('2 aperte');
        await expect(recovery).toContainText('Differenza 1 di 2');
        await axe(page);

        const value = recovery.getByLabel('Valore corretto');
        const confirm = recovery.getByRole('button', { name: 'Conferma e ricontrolla' });
        const fix = async () => {
            if (await recovery.getByText('Nome del progetto:').isVisible()) {
                await expect(value).toHaveValue(longName);
                await expect(recovery).toContainText('Accorcia il testo per confermare.');
                await expect(confirm).toBeDisabled();
                await value.fill('Bilancio consuntivo 2026');
            } else {
                await expect(recovery).toContainText('Etichetta:');
                await expect(value).toHaveValue(tag);
                await value.fill(`${tag}-segreteria`);
            }
            await confirm.click();
            await expect(page.getByText('Corretto e ricontrollato.').last()).toBeVisible();
        };
        await fix();
        await expect(recovery).toContainText('Differenza 1 di 1');

        // Later keeps the case open; it can be taken up again.
        await recovery.getByRole('button', { name: 'Più tardi' }).click();
        await expect(recovery).toContainText('Le differenze restano aperte');
        expect((await (await request.get(`${api}/import-recovery`, { headers })).json())).toHaveLength(1);
        await axe(page);
        await recovery.getByRole('button', { name: 'Riprendi la verifica' }).click();
        await fix();
        await expect(recovery).toHaveCount(0);

        const saved = await projects();
        expect(saved.map((p) => p.name)).toEqual(['Bilancio consuntivo 2026']);
        const tasks = await (await request.get(`${api}/users/${user.id}/projects/${saved[0].id}/tasks`, { headers })).json();
        const list = Array.isArray(tasks) ? tasks : tasks.content;
        expect(list[0].tags.map((t) => t.name)).toEqual([`${tag}-segreteria`]);
        expect((await (await request.get(`${api}/import-recovery`, { headers })).json())).toHaveLength(0);
    });
}
