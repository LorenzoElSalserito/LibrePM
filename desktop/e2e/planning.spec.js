import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const localDateTime = (d) => `${isoDay(d)}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
const today = isoDay(new Date());

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Planning123!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project with two tasks, a milestone due today and a viewer. */
async function planning(request, theme = 'light') {
    const owner = await newUser(request, 'Coordinatrice', theme);
    const viewer = await newUser(request, 'Osservatore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Sportello civico' } })).json();
    const base = `${projects}/${project.id}`;
    const create = async (title, extra = {}) => (await (await request.post(`${base}/tasks`, { headers, data: { title, ...extra } })).json());
    const analysis = await create('Analisi');
    const form = await create('Modulo iscrizione');
    const gate = await create('Collaudo', { type: 'MILESTONE', deadline: today });
    expect((await request.post(`${base}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    return { owner, viewer, project, base, headers, analysis, form, gate };
}

async function open(page, user, surface, theme = 'light') {
    await page.addInitScript(({ id, theme, surface }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', surface);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme, surface });
    await page.goto('/');
    await expect(page.locator(`[data-page="${surface}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const roadmapButton = (page) => main(page).getByRole('button', { name: 'Roadmap', exact: true });
const versionCard = (page, name) => page.getByTestId('version-card').filter({ has: page.locator('strong', { hasText: name }) });

/** HTML5 drag and drop with the events a person's drag fires. */
async function drag(page, source, target) {
    const data = await page.evaluateHandle(() => new DataTransfer());
    await source.dispatchEvent('dragstart', { dataTransfer: data });
    await target.dispatchEvent('dragover', { dataTransfer: data });
    await target.dispatchEvent('drop', { dataTransfer: data });
    await source.dispatchEvent('dragend', { dataTransfer: data });
}

test('a version is created, gathers tasks on the board and in the editor, is released, archived or deleted', async ({ page, request }) => {
    const s = await planning(request);
    await open(page, s.owner, 'calendar');
    await roadmapButton(page).click();
    await expect(roadmapButton(page)).toHaveAttribute('aria-pressed', 'true');

    await main(page).getByRole('button', { name: 'Nuova versione' }).click();
    await page.locator('#version-name').fill('Alfa 1');
    await page.locator('#version-target').fill('2027-03-15');
    await page.locator('#version-description').fill('Prima apertura al pubblico');
    await main(page).getByRole('button', { name: 'Crea versione' }).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('Pianificata');
    await expect(versionCard(page, 'Alfa 1')).toContainText('Prima apertura al pubblico');
    const roadmapItem = page.getByTestId('roadmap-item').filter({ hasText: 'Alfa 1' });
    await expect(roadmapItem).toContainText('Versione');
    await expect(page.getByRole('region', { name: 'marzo 2027' })).toContainText('Alfa 1');
    const [version] = await (await request.get(`${s.base}/versions`, { headers: s.headers })).json();
    expect(version).toMatchObject({ name: 'Alfa 1', targetDate: '2027-03-15', status: 'PLANNED', taskCount: 0 });

    // The release slips: the version is edited where it is listed.
    await versionCard(page, 'Alfa 1').getByRole('button', { name: 'Modifica Alfa 1' }).click();
    const edit = page.getByRole('form', { name: 'Modifica Alfa 1' });
    await edit.getByLabel('Rilascio previsto').fill('2027-04-20');
    await edit.getByLabel('Descrizione').fill('');
    await edit.getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('Prevista per il 20 apr 2027');
    await expect(page.getByRole('region', { name: 'aprile 2027' })).toContainText('Alfa 1');
    expect((await (await request.get(`${s.base}/versions`, { headers: s.headers })).json())[0])
        .toMatchObject({ name: 'Alfa 1', targetDate: '2027-04-20', description: null });

    // On the board by version, a card dropped on the version's column joins it.
    await page.locator('[data-page="kanban"]').click();
    await page.getByLabel('Colonne').selectOption('version');
    const column = (label) => page.locator('.kanban-column', { has: page.locator('.kanban-column-header', { hasText: label }) });
    await drag(page, column('Nessuna versione').locator('.kanban-card', { hasText: 'Analisi' }), column('Alfa 1'));
    await expect(column('Alfa 1').locator('.kanban-card', { hasText: 'Analisi' })).toBeVisible();
    await expect.poll(async () => (await (await request.get(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers })).json()).versionId).toBe(version.id);

    // In the editor, the version is a field of the task.
    await page.locator('[data-page="planner"]').click();
    await page.getByText('Modulo iscrizione', { exact: true }).click();
    const editor = page.locator('.modal-content');
    await editor.locator('#task-version').selectOption({ label: 'Alfa 1' });
    await editor.getByRole('button', { name: /^(Aggiorna|Salva)$/ }).click();
    await expect(editor).toHaveCount(0);
    await expect.poll(async () => (await (await request.get(`${s.base}/tasks/${s.form.id}`, { headers: s.headers })).json()).versionId).toBe(version.id);

    await page.locator('[data-page="calendar"]').click();
    await roadmapButton(page).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('0 su 2 completate');
    await versionCard(page, 'Alfa 1').getByRole('button', { name: 'Rilascia' }).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('Rilasciata');
    await expect(versionCard(page, 'Alfa 1')).toContainText('Rilasciata il');
    await expect(versionCard(page, 'Alfa 1').getByRole('button', { name: /Elimina/ })).toHaveCount(0);
    await versionCard(page, 'Alfa 1').getByRole('button', { name: 'Archivia' }).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('Archiviata');
    expect((await (await request.get(`${s.base}/versions`, { headers: s.headers })).json())[0]).toMatchObject({ status: 'ARCHIVED', releasedOn: today });
    await expect(versionCard(page, 'Alfa 1').getByRole('button', { name: 'Modifica Alfa 1' })).toHaveCount(0);

    // On the board an archived version keeps its tasks but takes no new ones.
    await page.locator('[data-page="kanban"]').click();
    await page.getByLabel('Colonne').selectOption('version');
    await expect(column('Alfa 1').locator('.kanban-card', { hasText: 'Analisi' })).toBeVisible();
    const gate = column('Nessuna versione').locator('.kanban-card', { hasText: 'Collaudo' });
    await gate.getByRole('button', { name: 'Azioni' }).click();
    await expect(gate.getByTestId('kanban-move').filter({ hasText: 'Alfa 1' })).toHaveCount(0);
    await page.keyboard.press('Escape');
    await page.locator('[data-page="calendar"]').click();
    await roadmapButton(page).click();

    // A planned version can be deleted; its tasks stay, without a version.
    await main(page).getByRole('button', { name: 'Nuova versione' }).click();
    await page.locator('#version-name').fill('Beta');
    await main(page).getByRole('button', { name: 'Crea versione' }).click();
    await expect(versionCard(page, 'Beta')).toContainText('Nessuna data prevista');
    await versionCard(page, 'Beta').getByRole('button', { name: 'Elimina Beta' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(versionCard(page, 'Beta')).toHaveCount(0);
    expect(await (await request.get(`${s.base}/versions`, { headers: s.headers })).json()).toHaveLength(1);
});

test('roadmap and calendar show versions, milestones and iterations of one project or of every readable project', async ({ page, request }) => {
    const s = await planning(request);
    await request.post(`${s.base}/versions`, { headers: s.headers, data: { name: 'Alfa 1', targetDate: today } });
    await request.post(`${s.base}/sprints`, { headers: s.headers, data: { name: 'Iterazione di dicembre', startDate: today, endDate: today } });
    // Another person's project the coordinator only reads.
    const partner = await newUser(request, 'Partner');
    const partnerHeaders = { 'X-User-Id': partner.id };
    const other = await (await request.post(`${api}/users/${partner.id}/projects`, { headers: partnerHeaders, data: { name: 'Festa di quartiere' } })).json();
    const otherBase = `${api}/users/${partner.id}/projects/${other.id}`;
    await request.post(`${otherBase}/tasks`, { headers: partnerHeaders, data: { title: 'Inaugurazione', type: 'MILESTONE', deadline: today } });
    expect((await request.post(`${otherBase}/members`, { headers: partnerHeaders, data: { userId: s.owner.id, role: 'VIEWER' } })).status()).toBe(200);
    const current = (await (await request.get(`${api}/users/${s.owner.id}/projects`, { headers: s.headers })).json())[0];
    expect(['Sportello civico', 'Festa di quartiere']).toContain(current.name);
    const [mine, theirs] = current.name === 'Sportello civico' ? ['Collaudo', 'Inaugurazione'] : ['Inaugurazione', 'Collaudo'];

    await open(page, s.owner, 'calendar');
    await page.locator('.rbc-toolbar').getByRole('button', { name: 'Agenda' }).click();
    const agenda = page.locator('.rbc-agenda-view');
    await expect(agenda).toContainText(`◆ ${mine}`);
    await expect(agenda).not.toContainText(theirs);

    await main(page).getByRole('button', { name: 'Tutti i progetti' }).click();
    await expect(agenda).toContainText('◆ Sportello civico: Collaudo');
    await expect(agenda).toContainText('◆ Festa di quartiere: Inaugurazione');
    await expect(agenda).toContainText('Sportello civico: Versione Alfa 1');
    await expect(main(page).getByText('Per aggiungere un\'attività da un giorno, mostra solo il progetto corrente.')).toBeVisible();

    await roadmapButton(page).click();
    await expect(main(page).getByRole('heading', { name: 'Roadmap di tutti i progetti' })).toBeVisible();
    const items = page.getByTestId('roadmap-item');
    await expect(items.filter({ hasText: 'Inaugurazione' })).toContainText('Festa di quartiere');
    await expect(items.filter({ hasText: 'Collaudo' })).toContainText('Da raggiungere');
    await expect(items.filter({ hasText: 'Iterazione di dicembre' })).toContainText('Iterazione');
    await expect(items.filter({ hasText: 'Alfa 1' })).toContainText('Pianificata');
    await expect(page.getByTestId('version-card')).toHaveCount(0);

    await main(page).getByRole('button', { name: 'Questo progetto' }).click();
    await expect(items.filter({ hasText: mine })).toHaveCount(1);
    await expect(items.filter({ hasText: theirs })).toHaveCount(0);
});

test('a due reminder arrives once, in the window and among the notifications; the editor sets it', async ({ page, request }) => {
    const s = await planning(request);
    await request.put(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers,
        data: { reminderEnabled: true, reminderDate: localDateTime(new Date(Date.now() - 60_000)) } });
    await open(page, s.owner, 'planner');
    await expect(page.locator('.Toastify__toast').filter({ hasText: 'Promemoria: Analisi' })).toBeVisible({ timeout: 15000 });
    await expect.poll(async () => (await (await request.get(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers })).json()).reminderEnabled).toBe(false);
    expect(await (await request.post(`${api}/users/${s.owner.id}/reminders/due`, { headers: s.headers })).json()).toEqual([]);
    const unread = await (await request.get(`${api}/notifications/unread`, { headers: s.headers })).json();
    expect(unread.filter((n) => n.message === 'Promemoria: Analisi')).toHaveLength(1);

    await page.getByText('Modulo iscrizione', { exact: true }).click();
    const editor = page.locator('.modal-content');
    await expect(editor.getByLabel('Promemoria', { exact: true })).toHaveValue('');
    await editor.getByLabel('Promemoria', { exact: true }).fill('2027-01-20T09:30');
    await editor.getByRole('button', { name: /^(Aggiorna|Salva)$/ }).click();
    await expect(editor).toHaveCount(0);
    const saved = await (await request.get(`${s.base}/tasks/${s.form.id}`, { headers: s.headers })).json();
    expect(saved).toMatchObject({ reminderEnabled: true, reminderDate: '2027-01-20T09:30:00' });

    // Emptying the field takes the reminder away; one already delivered does not show again.
    await page.getByText('Modulo iscrizione', { exact: true }).click();
    await expect(editor.getByLabel('Promemoria', { exact: true })).toHaveValue('2027-01-20T09:30');
    await editor.getByLabel('Promemoria', { exact: true }).fill('');
    await editor.getByRole('button', { name: /^(Aggiorna|Salva)$/ }).click();
    await expect(editor).toHaveCount(0);
    expect((await (await request.get(`${s.base}/tasks/${s.form.id}`, { headers: s.headers })).json()).reminderEnabled).toBe(false);
    await main(page).getByText('Analisi', { exact: true }).click();
    await expect(editor.getByLabel('Promemoria', { exact: true })).toHaveValue('');
});

test('the calendar feed carries milestones, can be turned off and back on with a new link', async ({ page, request }) => {
    const s = await planning(request);
    await open(page, s.owner, 'settings');
    const card = page.getByTestId('calendar-feed');
    const link = card.getByLabel('Link del calendario');
    await expect(link).toHaveValue(/\/calendar\/feed\/.+\.ics$/);
    const first = await link.inputValue();
    const feed = await request.get(first);
    expect(feed.status()).toBe(200);
    expect(await feed.text()).toContain('◆ Collaudo');

    await card.getByRole('button', { name: 'Disattiva il feed' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Disattiva', exact: true }).click();
    await expect(card.getByRole('status')).toHaveText('Il feed del calendario è disattivato: nessun link funziona.');
    await expect(card.getByLabel('Link del calendario')).toHaveCount(0);
    expect((await request.get(first)).status()).toBe(404);

    // The same feed, seen from Integrations.
    await page.locator('[data-page="integrations"]').click();
    await expect(page.getByTestId('calendar-feed').getByRole('status')).toBeVisible();
    await page.getByTestId('calendar-feed').getByRole('button', { name: 'Attiva con un nuovo link' }).click();
    const renewed = page.getByTestId('calendar-feed').getByLabel('Link del calendario');
    await expect(renewed).toHaveValue(/\/calendar\/feed\/.+\.ics$/);
    const second = await renewed.inputValue();
    expect(second).not.toBe(first);
    expect((await request.get(second)).status()).toBe(200);

    await page.getByTestId('calendar-feed').getByRole('button', { name: 'Rigenera token' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Rigenera token', exact: true }).click();
    await expect(renewed).not.toHaveValue(second);
    expect((await request.get(second)).status()).toBe(404);
});

test('a viewer reads the roadmap and the versions without the controls that would change them', async ({ page, request }) => {
    const s = await planning(request);
    await request.post(`${s.base}/versions`, { headers: s.headers, data: { name: 'Alfa 1', targetDate: today } });
    await open(page, s.viewer, 'calendar');
    await roadmapButton(page).click();
    await expect(versionCard(page, 'Alfa 1')).toContainText('Pianificata');
    await expect(main(page).getByRole('button', { name: 'Nuova versione' })).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Rilascia' })).toHaveCount(0);
    await expect(page.getByTestId('roadmap-item').filter({ hasText: 'Collaudo' })).toBeVisible();
    const viewerHeaders = { 'X-User-Id': s.viewer.id };
    const viewerBase = `${api}/users/${s.viewer.id}/projects/${s.project.id}`;
    expect((await request.post(`${viewerBase}/versions`, { headers: viewerHeaders, data: { name: 'Abusiva' } })).status()).toBe(403);
});

for (const theme of ['light', 'dark']) {
    test(`calendar, roadmap and calendar feed pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await planning(request, theme);
        await request.post(`${s.base}/versions`, { headers: s.headers, data: { name: 'Alfa 1', targetDate: today } });
        await open(page, s.owner, 'calendar', theme);
        await expect(page.locator('.rbc-event.calendar-milestone')).toBeVisible();
        await expect(page.locator('.rbc-event.calendar-version')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} calendar`).toEqual([]);
        await roadmapButton(page).click();
        await main(page).getByRole('button', { name: 'Nuova versione' }).click();
        await expect(page.locator('#version-name')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} roadmap`).toEqual([]);
        await page.locator('[data-page="settings"]').click();
        await expect(page.getByTestId('calendar-feed').getByLabel('Link del calendario')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('[data-testid="calendar-feed"]').withTags(TAGS).analyze()).violations, `${theme} feed`).toEqual([]);
    });
}
