import { test, expect, _electron as electron } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { mkdtemp, readdir, readFile, rm } from 'node:fs/promises';
import { createHash } from 'node:crypto';
import os from 'node:os';
import path from 'node:path';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Knowledge12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project of its owner, with a colleague who edits and a viewer who only reads. */
async function workspace(request, theme = 'light') {
    const owner = await newUser(request, 'Curatrice', theme);
    const colleague = await newUser(request, 'Collega', theme);
    const viewer = await newUser(request, 'Revisore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Archivio della memoria' } })).json();
    for (const [user, role] of [[colleague, 'EDITOR'], [viewer, 'VIEWER']]) {
        expect((await request.post(`${projects}/${project.id}/members`, { headers, data: { userId: user.id, role } })).status()).toBe(200);
    }
    return { owner, colleague, viewer, project, headers, projects, base: `${api}/projects/${project.id}` };
}

/** The signed-in user, language and theme, before the app starts; the notes page opens first. */
function seed({ id, theme }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', 'notes');
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(seed, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="notes"]')).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const mode = (page, name) => main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name, exact: true }).click();
const get = async (request, url, headers) => (await request.get(url, { headers })).json();
const axe = async (page) => {
    const result = await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

test('wiki pages form a tree, link each other, list tasks, keep their versions and never overwrite a concurrent save', async ({ page, request }) => {
    test.setTimeout(120000);
    const s = await workspace(request);
    await request.post(`${s.projects}/${s.project.id}/tasks`, { headers: s.headers, data: { title: 'Digitalizzare i registri', deadline: '2027-04-01' } });
    await open(page, s.owner);
    await mode(page, 'Wiki');
    await expect(main(page).getByText('Ancora nessuna pagina')).toBeVisible();

    await main(page).getByRole('button', { name: 'Nuova pagina' }).click();
    await main(page).getByLabel('Titolo della nuova pagina').fill('Guida del progetto');
    await main(page).getByRole('button', { name: 'Crea', exact: true }).click();
    await main(page).getByLabel('Testo della pagina').fill('# Benvenuti\nVedi [[Procedure]].\n\n{{tasks}}');
    await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(main(page).getByText('Versione 2', { exact: false })).toBeVisible();
    await expect(main(page).locator('.wiki-content').getByRole('cell', { name: 'Digitalizzare i registri' })).toBeVisible();
    await expect(main(page).locator('.wiki-content').getByText('(pagina non trovata)')).toBeVisible();

    await main(page).getByRole('button', { name: 'Nuova sottopagina' }).click();
    await main(page).getByLabel('Titolo della nuova sottopagina').fill('Procedure');
    await main(page).getByRole('button', { name: 'Crea', exact: true }).click();
    await main(page).getByLabel('Testo della pagina').fill('Acquisti e prestiti');
    await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
    const pages = await get(request, `${s.base}/wiki`, s.headers);
    const home = pages.find((p) => p.title === 'Guida del progetto');
    expect(pages.find((p) => p.title === 'Procedure').parentId).toBe(home.id);

    // A link between pages opens the page.
    await main(page).locator('.wiki-tree').getByRole('button', { name: 'Guida del progetto' }).click();
    await main(page).locator('.wiki-content').getByRole('link', { name: 'Procedure' }).click();
    await expect(main(page).getByRole('heading', { level: 2, name: 'Procedure' })).toBeVisible();
    await axe(page);

    // Someone else saves the page while it is being edited: the later save is refused and the text stays on screen.
    await main(page).locator('.wiki-tree').getByRole('button', { name: 'Guida del progetto' }).click();
    await main(page).getByRole('button', { name: 'Modifica', exact: true }).click();
    await main(page).getByLabel('Testo della pagina').fill('La mia versione');
    expect((await request.put(`${s.base}/wiki/${home.id}`, { headers: { 'X-User-Id': s.colleague.id }, data: { content: 'Versione della collega', baseRevision: 2 } })).status()).toBe(200);
    await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(main(page).getByRole('alert')).toContainText('Qualcuno ha salvato questa pagina');
    await expect(main(page).getByLabel('Testo della pagina')).toHaveValue('La mia versione');
    await main(page).getByRole('button', { name: 'Ricarica la pagina' }).click();
    await expect(main(page).locator('.wiki-content')).toContainText('Versione della collega');

    // History: compare two versions, then bring back the first text as a new version.
    await main(page).getByRole('button', { name: 'Cronologia' }).click();
    await main(page).getByLabel('Confronta la versione').selectOption('2');
    await main(page).getByLabel('con la versione').selectOption('3');
    await main(page).getByRole('button', { name: 'Confronta', exact: true }).click();
    const diff = main(page).getByRole('list', { name: 'Differenze tra le due versioni' });
    await expect(diff.locator('.wiki-diff-removed')).toContainText(['# Benvenuti']);
    await expect(diff.locator('.wiki-diff-added')).toContainText(['Versione della collega']);
    await axe(page);
    await main(page).locator('.wiki-versions li').filter({ hasText: 'Versione 2' }).getByRole('button', { name: 'Ripristina' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Ripristina' }).click();
    await expect(main(page).getByText('Versione 4', { exact: false })).toBeVisible();
    expect((await get(request, `${s.base}/wiki/${home.id}`, s.headers)).content).toContain('{{tasks}}');

    // A viewer reads but does not write.
    const viewerPage = await page.context().newPage();
    await open(viewerPage, s.viewer);
    await mode(viewerPage, 'Wiki');
    await main(viewerPage).locator('.wiki-tree').getByRole('button', { name: 'Guida del progetto' }).click();
    await expect(main(viewerPage).getByRole('heading', { level: 2, name: 'Guida del progetto' })).toBeVisible();
    await expect(main(viewerPage).getByRole('button', { name: 'Modifica', exact: true })).toHaveCount(0);
    await expect(main(viewerPage).getByRole('button', { name: 'Nuova pagina' })).toHaveCount(0);
    await viewerPage.close();
});

test('an approved document ticks its grant requirement, in dark theme too', async ({ page, request }) => {
    test.setTimeout(90000);
    const s = await workspace(request, 'dark');
    const call = await (await request.post(`${s.base}/grants/calls`, { headers: s.headers, data: { title: 'Bando cultura 2027' } })).json();
    const requirement = await (await request.post(`${s.base}/grants/calls/${call.id}/requirements`, { headers: s.headers, data: { description: 'Piano di comunicazione' } })).json();
    await open(page, s.owner, 'dark');
    await mode(page, 'Documenti');
    await expect(main(page).getByText('Ancora nessun documento nel registro')).toBeVisible();

    await main(page).getByRole('button', { name: 'Nuovo documento' }).click();
    const form = main(page).getByRole('form', { name: 'Nuovo documento' });
    await form.getByLabel('Titolo').fill('Piano di comunicazione');
    await form.getByLabel('Tipo').selectOption({ label: 'Piano' });
    await form.getByLabel('Versione').fill('1.0');
    await form.getByLabel('Scadenza').fill('2027-05-31');
    await form.getByLabel('Requisito del bando che soddisfa').selectOption({ label: 'Bando cultura 2027 — Piano di comunicazione' });
    await axe(page);
    await form.getByRole('button', { name: 'Salva' }).click();
    const row = main(page).getByRole('row', { name: /Piano di comunicazione/ }).first();
    await expect(row).toContainText('Bozza');
    await expect(row).toContainText('non ancora soddisfatto');

    await row.getByRole('button', { name: 'Modifica Piano di comunicazione' }).click();
    await main(page).getByRole('form', { name: 'Modifica documento' }).getByLabel('Stato').selectOption({ label: 'Approvato' });
    await main(page).getByRole('form', { name: 'Modifica documento' }).getByRole('button', { name: 'Salva' }).click();
    await expect(row).toContainText('Approvato');
    await expect(row).toContainText('soddisfatto');
    const met = (await get(request, `${s.base}/grants/calls/${call.id}/requirements`, s.headers)).find((r) => r.id === requirement.id);
    expect(met.isMet).toBe(true);
    await axe(page);

    // A member whose catalog role does not change grants keeps the requirement as it is.
    expect((await request.patch(`${s.projects}/${s.project.id}/members/${s.colleague.id}/role`, { headers: s.headers, data: { systemRoleId: 'role-member' } })).status()).toBe(200);
    const colleague = await page.context().newPage();
    await open(colleague, s.colleague, 'dark');
    await mode(colleague, 'Documenti');
    await main(colleague).getByRole('button', { name: 'Nuovo documento' }).click();
    await expect(main(colleague).getByLabel('Requisito del bando che soddisfa')).toBeDisabled();
    await expect(main(colleague).getByText('Solo chi modifica i bandi collega un documento a un requisito.')).toBeVisible();
    await colleague.close();
});

test('a note for the project team is not read by a viewer, and its author changes who reads it', async ({ page, request }) => {
    test.setTimeout(90000);
    const s = await workspace(request);
    const note = await (await request.post(`${s.base}/notes`, { headers: s.headers, data: { title: 'Trattativa riservata', content: 'Solo per la squadra' } })).json();
    await open(page, s.owner);
    await main(page).getByText('Trattativa riservata').first().click();
    await main(page).getByRole('button', { name: 'Tutti nel progetto' }).click();
    const panel = main(page).getByRole('group', { name: 'Chi legge questa nota' });
    await panel.getByLabel('Ruoli scelti').check();
    await panel.getByRole('button', { name: 'Salva' }).click();
    await expect(page.getByText('Scegli almeno un ruolo che legge questa nota')).toBeVisible();
    await panel.getByLabel('Squadra del progetto').check();
    await axe(page);
    await panel.getByRole('button', { name: 'Salva' }).click();
    await expect(main(page).getByRole('button', { name: 'Squadra del progetto' })).toBeVisible();
    expect((await get(request, `${api}/notes/${note.id}`, s.headers)).visibility).toBe('PROJECT_MEMBERS');
    expect((await request.get(`${api}/notes/${note.id}`, { headers: { 'X-User-Id': s.viewer.id } })).status()).toBe(404);
    expect((await request.get(`${api}/notes/${note.id}`, { headers: { 'X-User-Id': s.colleague.id } })).status()).toBe(200);

    const viewerPage = await page.context().newPage();
    await open(viewerPage, s.viewer);
    await expect(main(viewerPage).locator('.notes-sidebar')).toBeVisible();
    await expect(main(viewerPage).getByText('Trattativa riservata')).toHaveCount(0);
    await viewerPage.close();
});

test('the file vault lists every file, checks it against its fingerprint and keeps its versions, in dark theme too', async ({ page, request }) => {
    test.setTimeout(90000);
    const s = await workspace(request, 'dark');
    const task = await (await request.post(`${s.projects}/${s.project.id}/tasks`, { headers: s.headers, data: { title: 'Inventario' } })).json();
    for (const [url, name, text] of [[`${s.base}/assets`, 'statuto.txt', 'Prima stesura'], [`${api}/tasks/${task.id}/assets`, 'elenco.csv', 'a;b']]) {
        const upload = await request.post(url, { headers: s.headers, multipart: { file: { name, mimeType: 'text/plain', buffer: Buffer.from(text) } } });
        expect(upload.status()).toBe(201);
    }
    await open(page, s.owner, 'dark');
    await mode(page, 'File');
    const table = main(page).getByRole('region', { name: 'Archivio file' });
    await expect(table.getByRole('row')).toHaveCount(3);
    await expect(table.getByRole('row', { name: /elenco\.csv/ })).toContainText('Allegato di un’attività');

    await main(page).getByRole('button', { name: 'Controlla tutti i file' }).click();
    await expect(table.getByText('Integro')).toHaveCount(2);

    // A new version replaces the content everyone downloads; the first one stays in the history.
    const chooser = page.waitForEvent('filechooser');
    await table.getByRole('button', { name: 'Nuova versione di statuto.txt' }).click();
    await (await chooser).setFiles({ name: 'statuto-v2.txt', mimeType: 'text/plain', buffer: Buffer.from('Seconda stesura') });
    await expect(page.getByText('Versione 2 salvata')).toBeVisible();
    const row = table.getByRole('row', { name: /statuto-v2\.txt/ });
    await row.getByRole('button', { name: 'Versioni' }).click();
    const history = main(page).getByRole('list', { name: 'Versioni di statuto-v2.txt' });
    await expect(history.getByRole('listitem')).toHaveCount(2);
    await expect(history.getByRole('listitem').first()).toContainText('Attuale');
    const download = page.waitForEvent('download');
    await history.getByRole('button', { name: 'Scarica la versione 1' }).click();
    expect((await download).suggestedFilename()).toBe('statuto-v2.txt');
    await row.getByRole('button', { name: 'Controlla statuto-v2.txt' }).click();
    await expect(row.getByText('Integro')).toBeVisible();
    await axe(page);

    // A viewer checks the files but adds no version.
    const viewer = await page.context().newPage();
    await open(viewer, s.viewer, 'dark');
    await mode(viewer, 'File');
    await expect(main(viewer).getByRole('button', { name: 'Versioni' })).toHaveCount(2);
    await expect(main(viewer).getByRole('button', { name: /Nuova versione di/ })).toHaveCount(0);
    await viewer.close();
});

test('raw HTML and script links in a page or a note never run for their readers', async ({ page, request }) => {
    test.setTimeout(90000);
    const s = await workspace(request);
    const hostile = 'Testo visibile\n\n<iframe srcdoc="<script>parent.window.__pwned = 1</script>"></iframe>\n\n'
        + '<img src="x" onerror="window.__pwned = 2"><script>window.__pwned = 3</script>\n\n[clic](javascript:window.__pwned=4)\n\n'
        + '<div style="position:fixed;inset:0;z-index:9999"><svg width="99" height="99"><a xlink:href="javascript:window.__pwned=5"><path d="M0 0h99v99H0z"/></a></svg></div>';
    expect((await request.post(`${s.base}/wiki`, { headers: s.headers, data: { title: 'Pagina ostile', content: hostile } })).status()).toBe(200);
    expect((await request.post(`${s.base}/notes`, { headers: s.headers, data: { title: 'Nota ostile', content: hostile } })).status()).toBe(201);

    await open(page, s.viewer);
    await main(page).getByText('Nota ostile').first().click();
    const note = main(page).locator('.wmde-markdown').first();
    await expect(note).toContainText('Testo visibile');
    await expect(note.locator('iframe, script')).toHaveCount(0);

    await mode(page, 'Wiki');
    await main(page).locator('.wiki-tree').getByRole('button', { name: 'Pagina ostile' }).click();
    const content = main(page).locator('.wiki-content');
    await expect(content).toContainText('Testo visibile');
    await expect(content.locator('iframe, script')).toHaveCount(0);
    // No element of the page keeps a style or any address that is not http(s), relative or an anchor (xlink:href included).
    expect(await content.locator('.wmde-markdown').first().evaluate((root) => [...root.querySelectorAll('*')].flatMap((el) =>
        el.getAttributeNames().filter((name) => name === 'style' || /^on/.test(name)
            || (/href$|src$/.test(name) && /^\s*(javascript|data|vbscript):/i.test(el.getAttribute(name))))
            .map((name) => `${el.tagName} ${name}`)))).toEqual([]);
    expect(await content.getByText('clic').getAttribute('href') ?? '').not.toContain('javascript');
    await content.getByText('clic').click();
    expect(await page.evaluate(() => window.__pwned)).toBeUndefined();
});

test('a catalog role without knowledge is told so', async ({ page, request }) => {
    const s = await workspace(request);
    const sponsor = await newUser(request, 'Sponsor');
    await request.post(`${s.projects}/${s.project.id}/members`, { headers: s.headers, data: { userId: sponsor.id, role: 'EDITOR' } });
    expect((await request.patch(`${s.projects}/${s.project.id}/members/${sponsor.id}/role`, { headers: s.headers, data: { systemRoleId: 'role-sponsor-viewer' } })).status()).toBe(200);
    await open(page, sponsor);
    await mode(page, 'Wiki');
    await expect(main(page).getByText('Il tuo ruolo in questo progetto non comprende wiki e documenti.')).toBeVisible();
    await mode(page, 'Documenti');
    await expect(main(page).getByText('Il tuo ruolo in questo progetto non comprende wiki e documenti.')).toBeVisible();
});

test('in the desktop app an approved document is copied to a synced cloud folder, with its checksum', async ({ request }) => {
    test.setTimeout(120000);
    const s = await workspace(request);
    const upload = await request.post(`${s.base}/assets`, { headers: s.headers,
        multipart: { file: { name: 'piano.txt', mimeType: 'text/plain', buffer: Buffer.from('Piano firmato') } } });
    expect([200, 201]).toContain(upload.status());
    const asset = await upload.json();
    expect((await request.post(`${s.base}/documents`, { headers: s.headers, data: { title: 'Piano di comunicazione', docType: 'PLAN', assetId: asset.id } })).status()).toBe(200);

    const profile = await mkdtemp(path.join(os.tmpdir(), 'librepm-storage-e2e-'));
    const cloud = await mkdtemp(path.join(os.tmpdir(), 'librepm-cloud-e2e-'));
    let application;
    try {
        application = await electron.launch({ args: ['--no-sandbox', path.resolve('e2e/fixtures/electron-storage-main.cjs')], env: { ...process.env, LIBREPM_E2E_PROFILE_DIR: profile } });
        const page = await application.firstWindow();
        await page.waitForURL('file:///**');
        await page.evaluate(seed, { id: s.owner.id, theme: 'light' });
        await page.reload();
        await page.locator('[data-page="settings"]').click();
        const settings = page.getByTestId('remote-storage-settings');
        await settings.getByLabel('Cartella cloud sincronizzata (la cartella dell’app desktop del tuo cloud)').check();
        await settings.getByLabel('Cartella sincronizzata').fill(cloud);
        await settings.getByRole('button', { name: 'Prova la connessione' }).click();
        await expect(settings.getByText('L’archivio risponde e LibrePM può scriverci.')).toBeVisible();
        await settings.getByLabel('Usa l’archivio remoto').check();
        await settings.getByLabel('Copia ogni documento quando viene approvato').check();
        await settings.getByRole('button', { name: 'Salva', exact: true }).click();
        await expect(settings.getByText('Archivio remoto salvato')).toBeVisible();
        const saved = JSON.parse(await readFile(path.join(profile, 'remote-storage.json'), 'utf8'));
        expect(saved).toMatchObject({ enabled: true, provider: 'folder', path: cloud, folder: 'Suite', options: { copyDocuments: true } });

        await page.locator('[data-page="notes"]').click();
        await mode(page, 'Documenti');
        const row = main(page).getByRole('row', { name: /Piano di comunicazione/ }).first();
        await row.getByRole('button', { name: 'Modifica Piano di comunicazione' }).click();
        await main(page).getByRole('form', { name: 'Modifica documento' }).getByLabel('Stato').selectOption({ label: 'Approvato' });
        await main(page).getByRole('form', { name: 'Modifica documento' }).getByRole('button', { name: 'Salva' }).click();
        const folder = path.join(cloud, 'Suite', 'LibrePM');
        await expect.poll(async () => (await readdir(folder).catch(() => [])).length, { timeout: 20000 }).toBe(1);
        const [projectFolder] = await readdir(folder);
        expect(projectFolder.startsWith(`${s.project.id}_`)).toBe(true);
        const year = path.join(folder, projectFolder, 'documents', String(new Date().getUTCFullYear()));
        const files = (await readdir(year)).sort();
        expect(files).toHaveLength(2);
        expect(files[0]).toMatch(/^plan_piano-di-comunicazione_\d{8}_\d{6}\.txt$/);
        expect(files[1]).toBe(`${files[0]}.sha256`);
        expect(await readFile(path.join(year, files[0]), 'utf8')).toBe('Piano firmato');
        const hex = createHash('sha256').update('Piano firmato').digest('hex');
        expect(await readFile(path.join(year, files[1]), 'utf8')).toBe(`${hex}  ${files[0]}\n`);
        await expect(main(page).getByText(/Ultima copia nell’archivio remoto/)).toBeVisible();
    } finally {
        if (application) await application.close();
        await rm(profile, { recursive: true, force: true });
        await rm(cloud, { recursive: true, force: true });
    }
});
