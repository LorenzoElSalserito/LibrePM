import { test, expect } from '@playwright/test';

// What was typed is never lost by leaving it, and what could not be read is never shown, or saved, as empty.
const api = 'http://127.0.0.1:8080/api';

async function signIn(page, request, lastPage) {
    const headers = {};
    const send = async (method, url, data) => {
        const response = await request[method](`${api}${url}`, { headers, data });
        expect(response.ok(), `${url}: ${response.status()}`).toBe(true);
        return response.json();
    };
    const post = (url, data) => send('post', url, data);
    const user = await post('/users', { username: `testi${Date.now()}`, displayName: 'Ada', password: 'Testi12345!' });
    headers['X-User-Id'] = user.id;
    const project = await post(`/users/${user.id}/projects`, { name: 'Biblioteche' });
    await page.addInitScript(([id, first]) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_lastPage', first);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, [user.id, lastPage]);
    return { project, shared: `/projects/${project.id}`, own: `/users/${user.id}/projects/${project.id}`, post, put: (url, data) => send('put', url, data), read: (url) => send('get', url) };
}

const main = (page) => page.locator('#main-content');
const open = (page, id) => page.locator(`[data-page="${id}"]`).click();
const alert = (page, text) => page.getByRole('alert').filter({ hasText: text });
/** The server refuses the requests to `url` with one of these methods. */
const refuse = (page, url, methods) => page.route(url, (route) => methods.includes(route.request().method()) ? route.fulfill({ status: 500, json: { message: 'Disco pieno' } }) : route.fallback());

test('a charter that could not be read is not offered as an empty one', async ({ page, request }) => {
    const { own, put, read } = await signIn(page, request, 'planner');
    await put(`${own}/charter`, { sponsor: 'Comune', objectives: 'Tre sale' });
    await page.goto('/');
    await refuse(page, /\/dashboard(\?|$)|\/charter$/, ['GET']);
    await open(page, 'charter');
    await expect(alert(page, 'Errore caricamento dashboard')).toBeVisible();
    await expect(main(page).getByRole('heading', { name: 'Charter di progetto' })).toHaveCount(0);
    await page.unrouteAll({ behavior: 'wait' });
    await main(page).getByRole('button', { name: 'Riprova' }).click();
    await expect(main(page).getByText('Tre sale')).toBeVisible();

    // One section saves only its own fields.
    const card = main(page).locator('.card').filter({ has: page.getByRole('heading', { name: 'Charter di progetto' }) });
    await card.getByRole('button', { name: 'Modifica' }).click();
    await card.getByLabel('Sponsor').fill('Regione');
    await put(`${own}/charter`, { businessCase: 'Meno code' });
    await card.getByRole('button', { name: 'Salva' }).click();
    await expect(card.getByText('Regione')).toBeVisible();
    expect(await read(`${own}/charter`)).toMatchObject({ sponsor: 'Regione', objectives: 'Tre sale', businessCase: 'Meno code' });
});

test('a section of the charter keeps its text when saving fails, and is saved by leaving the page', async ({ page, request }) => {
    const { own, read } = await signIn(page, request, 'charter');
    await page.goto('/');
    const section = main(page).locator('.card').filter({ has: page.getByRole('heading', { name: 'Business case' }) });
    const text = section.locator('.w-md-editor-text-input');
    await section.getByRole('button', { name: 'Modifica', exact: true }).click();
    await text.fill('Aprire la sera');
    await refuse(page, /\/charter$/, ['PUT']);
    await section.getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(alert(page, 'Disco pieno').first()).toBeVisible();
    await expect(text).toHaveValue('Aprire la sera');

    // Leaving tries again; refused, the text is there on the way back.
    await open(page, 'planner');
    await expect(alert(page, 'È conservato')).toBeVisible();
    await open(page, 'charter');
    await expect(text).toHaveValue('Aprire la sera');
    await page.unrouteAll({ behavior: 'wait' });
    await text.fill('Aprire la sera e la domenica');
    await open(page, 'planner');
    await expect.poll(async () => (await read(`${own}/charter`)).businessCase).toBe('Aprire la sera e la domenica');
    await open(page, 'charter');
    await expect(section.getByText('Aprire la sera e la domenica')).toBeVisible();
});

test('the limits of the board cannot be edited until they are read', async ({ page, request }) => {
    const { own, put, read } = await signIn(page, request, 'planner');
    await put(`${own}/board/wip-limits`, { 'ts-in-progress': 3 });
    await refuse(page, /\/board\/wip-limits$/, ['GET']);
    await page.goto('/');
    await open(page, 'kanban');
    await expect(alert(page, 'Errore nel caricamento dei dati')).toBeVisible();
    await expect(main(page).getByRole('button', { name: 'Limiti WIP' })).toBeDisabled();
    await page.unrouteAll({ behavior: 'wait' });
    await open(page, 'planner');
    await open(page, 'kanban');
    await main(page).getByRole('button', { name: 'Limiti WIP' }).click();
    await expect(main(page).getByRole('form', { name: 'Limiti WIP' }).getByLabel('In corso')).toHaveValue('3');
    expect(Object.values(await read(`${own}/board/wip-limits`))).toEqual([3]);
});

test('settings that could not be read are not replaced by the defaults', async ({ page, request }) => {
    const { put, read } = await signIn(page, request, 'planner');
    await put('/settings', { theme: 'dark' });
    await page.goto('/');
    await expect(main(page)).toBeVisible();
    await refuse(page, /\/api\/settings$/, ['GET']);
    await open(page, 'settings');
    await expect(alert(page, 'Errore nel caricamento dei dati')).toBeVisible();
    await main(page).getByLabel('Tema', { exact: true }).selectOption('dark');
    await expect(main(page).getByRole('button', { name: 'Salva modifiche' })).toBeDisabled();
    await page.unrouteAll({ behavior: 'wait' });
    await main(page).getByRole('button', { name: 'Riprova' }).click();
    await expect(alert(page, 'Errore nel caricamento dei dati')).toHaveCount(0);
    expect((await read('/settings')).theme).toBe('dark');
});

test('a section of the charter can be left as it was, and figures that could not be read are not shown as zeros', async ({ page, request }) => {
    const { own, put, read } = await signIn(page, request, 'charter');
    await put(`${own}/charter`, { businessCase: 'Meno code' });
    await page.goto('/');
    const section = main(page).locator('.card').filter({ has: page.getByRole('heading', { name: 'Business case' }) });
    await expect(main(page).getByText('Rischi alti')).toBeVisible();
    await section.getByRole('button', { name: 'Modifica', exact: true }).click();
    await section.locator('.w-md-editor-text-input').fill('Sbagliato');
    await section.getByRole('button', { name: 'Annulla', exact: true }).click();
    await expect(section.getByText('Meno code')).toBeVisible();

    await refuse(page, /\/dashboard(\?|$)/, ['GET']);
    await open(page, 'planner');
    await open(page, 'charter');
    await expect(section.getByText('Meno code')).toBeVisible();
    await expect(alert(page, 'Errore nel caricamento')).toBeVisible();
    await expect(main(page).getByText('Rischi alti')).toHaveCount(0);
    expect((await read(`${own}/charter`)).businessCase).toBe('Meno code');
});

test('looking at an old version of a frozen note changes nothing, and the note can still be unfrozen', async ({ page, request }) => {
    const { shared, post, put, read } = await signIn(page, request, 'notes');
    const note = await post(`${shared}/notes`, { title: 'Verbale', content: 'Prima', noteType: 'MEMO' });
    await put(`/notes/${note.id}`, { content: 'Seconda' });
    await put(`/notes/${note.id}`, { frozen: true });
    await page.goto('/');
    await main(page).locator('.note-card').filter({ hasText: 'Verbale' }).click();
    await main(page).getByTitle('Revisioni').click();
    await main(page).locator('.revisions-panel .card').last().click();
    await expect(main(page).locator('.w-md-editor-preview')).toContainText('Prima');
    await main(page).getByTitle('Scongela nota').click();
    await expect.poll(async () => (await read(`/notes/${note.id}`)).frozen).toBe(false);
    expect((await read(`/notes/${note.id}`)).content).toBe('Seconda');
    await expect(main(page).getByLabel('Testo della nota')).toHaveValue('Seconda');
});

test('a note keeps what is typed when its type changes, another note opens or the page is left', async ({ page, request }) => {
    const { shared, post, read } = await signIn(page, request, 'notes');
    const first = await post(`${shared}/notes`, { title: 'Verbale', content: 'Prima riga', noteType: 'MEMO' });
    const second = await post(`${shared}/notes`, { title: 'Spese', content: 'Carta', noteType: 'MEMO' });
    const saved = (id) => read(`/notes/${id}`);
    await page.goto('/');
    const card = (title) => main(page).locator('.note-card').filter({ hasText: title });
    const text = main(page).getByLabel('Testo della nota');
    await card('Verbale').click();
    await text.fill('Prima riga e seconda');
    await main(page).getByRole('combobox', { name: 'Tipo' }).last().selectOption('DECISION');
    await expect.poll(async () => (await saved(first.id)).noteType).toBe('DECISION');
    await expect(text).toHaveValue('Prima riga e seconda');
    expect((await saved(first.id)).content).toBe('Prima riga e seconda');

    // Another note.
    await text.fill('Terza versione');
    await card('Spese').click();
    await expect(text).toHaveValue('Carta');
    await expect.poll(async () => (await saved(first.id)).content).toBe('Terza versione');

    // A save that fails keeps the text for when the note opens again.
    await refuse(page, /\/notes\//, ['PUT', 'PATCH']);
    await text.fill('Carta e penne');
    await card('Verbale').click();
    await expect(alert(page, 'È conservato')).toBeVisible();
    await expect(text).toHaveValue('Terza versione');
    await card('Spese').click();
    await expect(text).toHaveValue('Carta e penne');
    await page.unrouteAll({ behavior: 'wait' });

    // Another page.
    await open(page, 'planner');
    await expect.poll(async () => (await saved(second.id)).content).toBe('Carta e penne');
    await open(page, 'notes');
    await card('Spese').click();
    await expect(text).toHaveValue('Carta e penne');
    await expect(main(page).getByRole('button', { name: 'Salva', exact: true })).toHaveCount(0);
});

test('a wiki page left while it is written is saved, and never over someone else’s text', async ({ page, request }) => {
    const { shared, post, put, read } = await signIn(page, request, 'notes');
    const wiki = `${shared}/wiki`;
    const guide = await post(wiki, { title: 'Guida', content: 'Orari' });
    await post(wiki, { title: 'Regole', content: 'Silenzio' });
    await page.goto('/');
    await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Wiki', exact: true }).click();
    const choose = (name) => main(page).locator('.wiki-tree').getByRole('button', { name, exact: true }).click();
    const text = main(page).getByLabel('Testo della pagina');
    await choose('Guida');
    await main(page).getByRole('button', { name: 'Modifica', exact: true }).click();
    await text.fill('Orari estivi');
    await choose('Regole');
    await expect(main(page).locator('.wiki-content')).toContainText('Silenzio');
    await expect.poll(async () => (await read(`${wiki}/${guide.id}`)).content).toBe('Orari estivi');
    await choose('Guida');
    await expect(main(page).locator('.wiki-content')).toContainText('Orari estivi');

    // Changed elsewhere meanwhile: leaving does not overwrite it, and the text comes back with the notice.
    await main(page).getByRole('button', { name: 'Modifica', exact: true }).click();
    await text.fill('Orari invernali');
    const { revision } = await read(`${wiki}/${guide.id}`);
    await put(`${wiki}/${guide.id}`, { title: 'Guida', content: 'Orari nuovi', baseRevision: revision });
    await choose('Regole');
    await expect(alert(page, 'È conservato')).toBeVisible();
    await choose('Guida');
    await expect(text).toHaveValue('Orari invernali');
    await expect(alert(page, 'Qualcuno ha salvato questa pagina')).toBeVisible();
    expect((await read(`${wiki}/${guide.id}`)).content).toBe('Orari nuovi');
    await main(page).getByRole('button', { name: 'Ricarica la pagina' }).click();
    await expect(main(page).locator('.wiki-content')).toContainText('Orari nuovi');
});

test('a programme never shows the projects of the one chosen before', async ({ page, request }) => {
    const { project, post } = await signIn(page, request, 'planner');
    const stamp = Date.now();
    const full = await post('/programmes', { name: `Pieno ${stamp}` });
    const empty = await post('/programmes', { name: `Vuoto ${stamp}` });
    await post(`/programmes/${full.id}/projects`, { projectId: project.id });
    await page.goto('/');
    await open(page, 'portfolio');
    const choose = (name) => main(page).getByRole('button', { name: new RegExp(`${name} ${stamp}`) }).click();
    const row = main(page).getByRole('button', { name: 'Rimuovi Biblioteche dal programma' });
    await choose('Pieno');
    await expect(row).toBeVisible();
    await refuse(page, new RegExp(`/programmes/${empty.id}/overview`), ['GET']);
    await choose('Vuoto');
    await expect(alert(page, 'Errore nel caricamento dei dati')).toBeVisible();
    await expect(row).toHaveCount(0);
    await page.unrouteAll({ behavior: 'wait' });
    await main(page).getByRole('button', { name: 'Riprova' }).click();
    await expect(main(page).getByText('Nessun progetto in questo programma')).toBeVisible();

    // A late answer for the programme left behind changes nothing.
    let answer;
    await page.route(new RegExp(`/programmes/${full.id}/overview`), async (route) => { await new Promise((resolve) => { answer = resolve; }); await route.continue(); });
    await choose('Pieno');
    await expect.poll(() => Boolean(answer)).toBe(true);
    await choose('Vuoto');
    await expect(main(page).getByText('Nessun progetto in questo programma')).toBeVisible();
    const late = page.waitForResponse(new RegExp(`/programmes/${full.id}/overview`));
    answer();
    await (await late).finished();
    await expect(main(page).getByText('Nessun progetto in questo programma')).toBeVisible();
    await expect(row).toHaveCount(0);

    // A new name saved by choosing another programme does not bring the renamed one back.
    const name = main(page).getByRole('textbox', { name: 'Nome', exact: true });
    await name.fill(`Raro ${stamp}`);
    const renamed = page.waitForResponse((response) => response.request().method() === 'PUT' && response.url().endsWith(empty.id));
    await page.unrouteAll({ behavior: 'wait' });
    await choose('Pieno');
    await (await renamed).finished();
    await expect(main(page).getByRole('button', { name: new RegExp(`Raro ${stamp}`) })).toBeVisible();
    await expect(name).toHaveValue(`Pieno ${stamp}`);
});

test('a late answer for the project left behind does not fill the board of the one on screen', async ({ page, request }) => {
    const { project, own, post } = await signIn(page, request, 'kanban');
    const other = await post(own.slice(0, own.lastIndexOf('/')), { name: 'Musei' });
    await post(`${own}/tasks`, { title: 'Catalogo' });
    await post(`/users/${own.split('/')[2]}/projects/${other.id}/tasks`, { title: 'Biglietti' });
    await page.goto('/');
    const choose = (name) => page.locator('.kanban-header-field').first().selectOption({ label: name });
    const card = (title) => main(page).locator('.kanban-card').filter({ hasText: title });
    await choose('Musei');
    await expect(card('Biglietti')).toBeVisible();

    let answer;
    const tasks = new RegExp(`/projects/${project.id}/tasks`);
    await page.route(tasks, async (route) => { await new Promise((resolve) => { answer = resolve; }); await route.continue(); });
    await choose('Biblioteche');
    await expect.poll(() => Boolean(answer)).toBe(true);
    await choose('Musei');
    await expect(card('Biglietti')).toBeVisible();
    const late = page.waitForResponse(tasks);
    answer();
    await (await late).finished();
    await expect(card('Biglietti')).toBeVisible();
    await expect(card('Catalogo')).toHaveCount(0);
});

test('a search that fails says so', async ({ page, request }) => {
    await signIn(page, request, 'dashboard');
    await page.goto('/');
    await expect(main(page)).toBeVisible();
    await refuse(page, /\/search(\?|\/)/, ['GET']);
    await page.keyboard.press('Control+k');
    await page.getByRole('dialog', { name: 'Comandi e ricerca' }).getByRole('combobox').fill('Biblio');
    await expect(alert(page, 'Errore nel caricamento')).toBeVisible();
});

test('a confirmation says which thing it deletes', async ({ page, request }) => {
    const { shared, post } = await signIn(page, request, 'notes');
    await post(`${shared}/wiki`, { title: 'Bozza da togliere', content: '' });
    await page.goto('/');
    await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Wiki', exact: true }).click();
    await main(page).locator('.wiki-tree').getByRole('button', { name: 'Bozza da togliere' }).click();
    await main(page).getByRole('button', { name: 'Elimina', exact: true }).click();
    const question = page.getByRole('dialog', { name: 'Eliminare questa pagina?' });
    await expect(question).toContainText('Bozza da togliere');
    await question.getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(main(page).getByText('Bozza da togliere')).toHaveCount(0);
});

test('signing out saves the text being written', async ({ page, request }) => {
    const { shared, post, read } = await signIn(page, request, 'notes');
    const note = await post(`${shared}/notes`, { title: 'Promemoria', content: 'Prima', noteType: 'MEMO' });
    await page.goto('/');
    await main(page).locator('.note-card').filter({ hasText: 'Promemoria' }).click();
    await main(page).getByLabel('Testo della nota').fill('Dopo');
    const signOut = async () => {
        await page.getByRole('button', { name: 'Ada, AD' }).click();
        await page.getByRole('menuitem', { name: 'Esci' }).click();
        await page.getByRole('dialog', { name: 'Esci' }).getByRole('button', { name: 'Esci' }).click();
    };
    await refuse(page, /\/notes\//, ['PUT']);
    await signOut();
    await expect(alert(page, 'la sessione è rimasta aperta')).toBeVisible();
    await expect(main(page).getByLabel('Testo della nota')).toHaveValue('Dopo');
    await page.unrouteAll({ behavior: 'wait' });
    await signOut();
    await expect(main(page)).toHaveCount(0);
    expect((await read(`/notes/${note.id}`)).content).toBe('Dopo');
});
