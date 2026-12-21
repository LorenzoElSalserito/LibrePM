import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { crc32 } from 'node:zlib';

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
    const result = await new AxeBuilder({ page }).include('[data-testid="wiki-import"]').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

for (const theme of ['light', 'dark']) {
    test(`${theme}: a ZIP of Markdown folders is tried without writing, then becomes the wiki tree`, async ({ page, request }) => {
        test.setTimeout(120000);
        const username = `wiki${Date.now()}${Math.floor(Math.random() * 1000)}`;
        const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Redazione', password: 'Redazione12345!' } })).json();
        const headers = { 'X-User-Id': user.id };
        await request.put(`${api}/settings`, { headers, data: { theme } });
        const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Manuali' } })).json();
        const wiki = async () => (await (await request.get(`${api}/projects/${project.id}/wiki`, { headers })).json());
        const file = {
            name: 'manuale.zip', mimeType: 'application/zip',
            buffer: zip({
                'manuale/README.md': '# Manuale d’uso\n\nIntroduzione.',
                'manuale/installazione.md': '# Installazione\n\nPassi.',
                'manuale/avanzate/reti.md': 'Configurare la rete.',
                'foto.png': 'png',
            }),
        };

        await page.addInitScript(seed, { id: user.id, theme });
        await page.goto('/');
        await expect(page.locator('[data-page="integrations"]')).toHaveAttribute('aria-current', 'page');
        const card = page.getByTestId('wiki-import');
        await expect(card.getByRole('heading', { name: 'Pagine wiki da Markdown' })).toBeVisible();
        await card.getByLabel('File Markdown o ZIP').setInputFiles(file);
        const preview = card.getByTestId('wiki-import-preview');
        await expect(preview).toContainText('4 pagine da creare');
        await expect(preview).toContainText('1 file escluso');
        await expect(card.getByTestId('wiki-import-page').filter({ hasText: 'foto.png' })).toContainText('Non è un file Markdown: escluso.');
        await expect(card.getByTestId('wiki-import-page').filter({ hasText: 'manuale/avanzate/reti.md' })).toContainText('Reti');
        expect(await wiki()).toHaveLength(0);
        await axe(page);

        await card.getByRole('button', { name: 'Importa 4 pagine' }).click();
        await expect(card.getByTestId('wiki-import-result')).toContainText('Importate 4 pagine');
        await axe(page);
        const pages = await wiki();
        const byTitle = Object.fromEntries(pages.map((p) => [p.title, p]));
        expect(Object.keys(byTitle).sort()).toEqual(['Avanzate', 'Installazione', 'Manuale d’uso', 'Reti']);
        expect(byTitle.Installazione.parentId).toBe(byTitle['Manuale d’uso'].id);
        expect(byTitle.Reti.parentId).toBe(byTitle.Avanzate.id);
    });
}
