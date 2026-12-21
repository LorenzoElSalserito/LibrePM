import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function newUser(request, name, theme) {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Notifiche12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project of its owner with a colleague who edits it. */
async function workspace(request, theme) {
    const owner = await newUser(request, 'Curatrice', theme);
    const colleague = await newUser(request, 'Collega', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Mostra di primavera' } })).json();
    expect((await request.post(`${projects}/${project.id}/members`, { headers, data: { userId: colleague.id, role: 'EDITOR' } })).status()).toBe(200);
    return { owner, colleague, project, headers, tasks: `${projects}/${project.id}/tasks`, base: `${api}/projects/${project.id}` };
}

function seed({ id, theme, start }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', start);
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

async function open(page, user, theme, start = 'dashboard') {
    await page.addInitScript(seed, { id: user.id, theme, start });
    await page.goto('/');
    await expect(page.locator(`[data-page="${start}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const heading = (page) => page.locator('header.jl-header h1');
const axe = async (page, selector = '#main-content') => {
    const result = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};
const center = async (request, user, query = '') =>
    (await request.get(`${api}/notifications${query}`, { headers: { 'X-User-Id': user.id } })).json();

for (const theme of ['light', 'dark']) {
    test(`${theme}: a mention and a followed change reach the bell and the notification center, which filters, opens, marks and removes them`, async ({ page, request }) => {
        test.setTimeout(120000);
        const s = await workspace(request, theme);
        const task = await (await request.post(s.tasks, { headers: s.headers, data: { title: 'Allestire la sala' } })).json();
        expect((await request.put(`${s.base}/watchers/TASK/${task.id}`, { headers: { 'X-User-Id': s.colleague.id } })).status()).toBe(200);
        await request.put(`${s.tasks}/${task.id}`, { headers: s.headers, data: { title: 'Allestire la sala grande' } });
        const note = await (await request.post(`${s.base}/notes`, { headers: s.headers,
            data: { title: 'Verbale del sopralluogo', content: `Ci vediamo lì, @${s.colleague.username}` } })).json();

        await open(page, s.colleague, theme);
        await page.getByTitle('Notifiche').click();
        await expect(page.getByText('Curatrice ti ha menzionato in «Verbale del sopralluogo»')).toBeVisible();
        await expect(page.getByText('Curatrice ha modificato «Allestire la sala grande»')).toBeVisible();
        await axe(page, '.notification-popover');
        // Escape closes the list and gives the focus back to the bell.
        await page.keyboard.press('Escape');
        await expect(page.locator('.notification-popover')).toHaveCount(0);
        await expect(page.getByTitle('Notifiche')).toBeFocused();
        await page.getByTitle('Notifiche').click();
        await page.getByRole('button', { name: 'Tutte le notifiche' }).click();
        await expect(heading(page)).toHaveText('Notifiche');
        // The center is reached from the bell and the palette, not from the navigation.
        await expect(page.locator('[data-page="notifications"]')).toHaveCount(0);
        const rows = main(page).getByTestId('notification-row');
        await expect(rows).toHaveCount(2);
        await expect(main(page).getByText('2 notifiche')).toBeVisible();
        await axe(page);

        await main(page).getByLabel('Motivo').selectOption({ label: 'Menzione' });
        await expect(rows).toHaveCount(1);
        await rows.first().getByRole('button', { name: 'Segna letta' }).click();
        await expect(rows.first().getByText('Da leggere', { exact: true })).toHaveCount(0);
        await main(page).getByRole('switch', { name: 'Solo da leggere' }).check();
        await expect(main(page).getByText('Nessuna notifica con questi filtri')).toBeVisible();
        await main(page).getByRole('switch', { name: 'Solo da leggere' }).uncheck();
        await rows.first().getByRole('button', { name: 'Segna da leggere' }).click();
        await expect(rows.first().getByText('Da leggere', { exact: true })).toBeVisible();

        await rows.first().getByRole('button', { name: 'Apri', exact: true }).click();
        await expect(page.locator('[data-page="notes"]')).toHaveAttribute('aria-current', 'page');
        // The colleague reads the owner's note: it opens in reading mode, with the mention.
        await expect(main(page).locator('.editor-content')).toContainText(`@${s.colleague.username}`);
        const mention = (await center(request, s.colleague, '?types=MENTION')).items[0];
        expect(mention.read).toBe(true);
        expect(mention.projectId).toBe(s.project.id);

        await page.getByTitle('Notifiche').click();
        await page.getByRole('button', { name: 'Tutte le notifiche' }).click();
        await expect(rows).toHaveCount(2);
        const followed = rows.filter({ hasText: 'Allestire la sala grande' });
        await followed.getByRole('button', { name: /^Elimina la notifica/ }).click();
        await expect(followed.getByText('Eliminare questa notifica?')).toBeVisible();
        await axe(page);
        await followed.getByRole('button', { name: 'Elimina', exact: true }).click();
        await expect(rows).toHaveCount(1);
        expect((await center(request, s.colleague)).total).toBe(1);
        await main(page).getByRole('button', { name: 'Segna tutte lette' }).click();
        await expect.poll(async () => (await center(request, s.colleague, '?unread=true')).total).toBe(0);
        expect(note.id).toBeTruthy();
    });

    test(`${theme}: people follow a wiki page, a document and a task, and name colleagues with «Menziona»`, async ({ page, request }) => {
        test.setTimeout(120000);
        const s = await workspace(request, theme);
        const wikiPage = await (await request.post(`${s.base}/wiki`, { headers: s.headers, data: { title: 'Regole della sala', content: 'Prima versione' } })).json();
        await request.post(`${s.base}/documents`, { headers: s.headers, data: { title: 'Piano di sicurezza' } });
        const task = await (await request.post(s.tasks, { headers: s.headers, data: { title: 'Stampare i cartelli' } })).json();

        await open(page, s.owner, theme, 'notes');
        await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Wiki', exact: true }).click();
        await main(page).getByRole('button', { name: 'Regole della sala' }).click();
        const follow = main(page).getByRole('button', { name: /^Segui/ });
        await expect(follow).toHaveAttribute('aria-pressed', 'false');
        await follow.click();
        await expect(follow).toHaveAttribute('aria-pressed', 'true');
        await expect(follow).toContainText('1');
        expect((await (await request.get(`${s.base}/watchers/WIKI_PAGE/${wikiPage.id}`, { headers: s.headers })).json()).watching).toBe(true);

        await main(page).getByRole('button', { name: 'Modifica', exact: true }).click();
        const picker = main(page).getByRole('button', { name: 'Menziona' });
        await picker.click();
        await expect(picker).toHaveAttribute('aria-expanded', 'true');
        const filter = main(page).getByRole('combobox', { name: 'Cerca una persona' });
        await expect(filter).toBeFocused();
        await expect(main(page).getByRole('option')).toHaveCount(2);
        await axe(page);
        await filter.fill('Collega');
        await expect(main(page).getByRole('option')).toHaveCount(1);
        await filter.press('Enter');
        await expect(picker).toBeFocused();
        await expect(main(page).getByLabel('Testo della pagina')).toHaveValue(`Prima versione @${s.colleague.username} `);
        await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
        await expect.poll(async () => (await center(request, s.colleague, '?types=MENTION')).total).toBe(1);
        // The colleague's change reaches the owner, who follows the page.
        const current = await (await request.get(`${s.base}/wiki/${wikiPage.id}`, { headers: s.headers })).json();
        await request.put(`${s.base}/wiki/${wikiPage.id}`, { headers: { 'X-User-Id': s.colleague.id },
            data: { content: 'Terza versione', baseRevision: current.revision } });
        await expect.poll(async () => (await center(request, s.owner, '?types=WATCHED')).total).toBe(1);

        await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Documenti', exact: true }).click();
        const followDocument = main(page).getByRole('button', { name: 'Segui Piano di sicurezza' });
        await followDocument.click();
        await expect(followDocument).toHaveAttribute('aria-pressed', 'true');
        await axe(page);

        await page.locator('[data-page="planner"]').click();
        await main(page).getByText('Stampare i cartelli', { exact: true }).click();
        const editor = page.locator('.modal-content');
        const followTask = editor.getByRole('button', { name: /^Segui/ });
        await followTask.click();
        await expect(followTask).toHaveAttribute('aria-pressed', 'true');
        expect((await (await request.get(`${s.base}/watchers/TASK/${task.id}`, { headers: s.headers })).json()).watchers).toBe(1);
    });

    test(`${theme}: the command palette creates a task from the typed text, goes anywhere and finds content`, async ({ page, request }) => {
        test.setTimeout(120000);
        const s = await workspace(request, theme);
        const word = `vetrina${Date.now()}`;
        await request.post(`${s.base}/wiki`, { headers: s.headers, data: { title: 'Allestimento vetrine', content: `Parola chiave ${word}` } });
        await request.post(s.tasks, { headers: s.headers, data: { title: 'Luci della vetrina', description: `Montare le luci ${word} prima di sera` } });

        await open(page, s.owner, theme);
        await page.keyboard.press('Control+k');
        const dialog = page.getByRole('dialog', { name: 'Comandi e ricerca' });
        await expect(dialog).toBeVisible();
        const input = dialog.getByRole('combobox');
        await expect(input).toBeFocused();
        await expect(dialog.getByRole('group', { name: 'Azioni' })).toBeVisible();
        await expect(dialog.getByRole('option', { name: 'Vai a Notifiche' })).toBeVisible();
        await expect(dialog.getByRole('option', { name: 'Vai a Riunioni' })).toBeVisible();
        await axe(page, '.cmd-modal');
        await page.keyboard.press('Tab');
        await expect(dialog.getByRole('region', { name: 'Risultati' })).toBeFocused();
        await page.keyboard.press('Shift+Tab');
        await expect(input).toBeFocused();
        await page.keyboard.press('ArrowDown');
        const selected = await input.getAttribute('aria-activedescendant');
        await expect(dialog.locator(`[id="${selected}"]`)).toHaveAttribute('aria-selected', 'true');

        // A task from the typed text in a few seconds: type, Enter, done.
        const started = Date.now();
        await input.fill('Comprare le sedie');
        await expect(dialog.getByRole('option').first()).toHaveText('Crea l’attività «Comprare le sedie»');
        await page.keyboard.press('Enter');
        await expect(page.locator('.Toastify').getByText('Attività «Comprare le sedie» creata')).toBeVisible();
        expect(Date.now() - started).toBeLessThan(5000);
        await expect(page.locator('[data-page="planner"]')).toHaveAttribute('aria-current', 'page');
        const tasks = await (await request.get(s.tasks, { headers: s.headers })).json();
        expect((tasks.content ?? tasks).some((t) => t.title === 'Comprare le sedie')).toBe(true);
        // The planner opens the new task, ready to be completed.
        const editor = page.locator('.modal-content');
        await expect(editor.getByLabel('Titolo')).toHaveValue('Comprare le sedie');
        await editor.getByRole('button', { name: 'Chiudi', exact: true }).click();
        await expect(editor).toHaveCount(0);

        await page.keyboard.press('Control+k');
        await input.fill('notifiche');
        await expect(dialog.getByRole('option', { name: 'Vai a Notifiche' })).toBeVisible();
        await dialog.getByRole('option', { name: 'Vai a Notifiche' }).click();
        await expect(heading(page)).toHaveText('Notifiche');

        await page.keyboard.press('Control+k');
        await input.fill('riunione');
        await dialog.getByRole('option', { name: 'Nuova riunione' }).click();
        await expect(main(page).locator('#new-meeting-name')).toBeVisible();

        await page.keyboard.press('Control+k');
        await input.fill(word);
        const found = dialog.getByRole('group', { name: 'Wiki' }).getByRole('option', { name: /Allestimento vetrine/ });
        await expect(found).toBeVisible();
        // A task found through the full-text index shows its excerpt as plain text, without the index's markers.
        const task = dialog.getByRole('group', { name: 'Attività' }).getByRole('option', { name: /Luci della vetrina/ });
        await expect(task).toContainText('Montare le luci');
        await expect(task).not.toContainText('<mark>');
        await axe(page, '.cmd-modal');
        await found.click();
        await expect(page.locator('[data-page="notes"]')).toHaveAttribute('aria-current', 'page');
        await expect(main(page).getByRole('heading', { name: 'Allestimento vetrine' })).toBeVisible();

        const opener = page.getByRole('button', { name: 'Cerca funzione', exact: true });
        await opener.click();
        await expect(dialog.getByRole('group', { name: 'Recenti' }).getByRole('option', { name: /Allestimento vetrine/ })).toBeVisible();
        await page.keyboard.press('Escape');
        await expect(dialog).toHaveCount(0);
        await expect(opener).toBeFocused();
    });
}
