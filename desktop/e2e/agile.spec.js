import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Agile12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project with three tasks (one in progress) and a viewer. */
async function board(request, theme = 'light') {
    const owner = await newUser(request, 'Coordinatrice', theme);
    const viewer = await newUser(request, 'Osservatore', theme);
    const headers = { 'X-User-Id': owner.id };
    const base = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(base, { headers, data: { name: 'Sportello agile' } })).json();
    const tasks = `${base}/${project.id}/tasks`;
    const create = async (title, extra = {}) => (await (await request.post(tasks, { headers, data: { title, estimatedEffort: 60, ...extra } })).json());
    const analysis = await create('Analisi', { statusId: 'ts-in-progress' });
    const form = await create('Modulo iscrizione', { statusId: 'ts-in-progress' });
    const call = await create('Avviso pubblico');
    expect((await request.post(`${base}/${project.id}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    return { owner, viewer, project, base: `${base}/${project.id}`, tasks, headers, analysis, form, call };
}

async function openKanban(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await page.locator('[data-page="kanban"]').click();
    await expect(page.locator('.kanban-card').first()).toBeVisible();
}

/** HTML5 drag and drop with the events a person's drag fires, wherever the columns are scrolled. */
async function drag(page, source, target) {
    const data = await page.evaluateHandle(() => new DataTransfer());
    await source.dispatchEvent('dragstart', { dataTransfer: data });
    await target.dispatchEvent('dragover', { dataTransfer: data });
    await target.dispatchEvent('drop', { dataTransfer: data });
    await source.dispatchEvent('dragend', { dataTransfer: data });
}

const column = (page, label) => page.locator('.kanban-column', { has: page.locator('.kanban-column-header', { hasText: label }) });

test('a card dragged or moved on a board by assignee or priority changes that field of the same task', async ({ page, request }) => {
    const s = await board(request);
    await openKanban(page, s.owner);
    const before = (await (await request.get(s.tasks, { headers: s.headers })).json()).length;

    await page.getByLabel('Colonne').selectOption('assignee');
    await expect(column(page, 'Coordinatrice').locator('.kanban-card')).toHaveCount(0);
    await drag(page, column(page, 'Non assegnata').locator('.kanban-card', { hasText: 'Analisi' }), column(page, 'Coordinatrice'));
    await expect(column(page, 'Coordinatrice').locator('.kanban-card', { hasText: 'Analisi' })).toBeVisible();
    await expect.poll(async () => (await (await request.get(`${s.tasks}/${s.analysis.id}`, { headers: s.headers })).json()).assignedToId).toBe(s.owner.id);

    // Without dragging: the card menu moves it to another priority.
    await page.getByLabel('Colonne').selectOption('priority');
    const card = column(page, 'Media').locator('.kanban-card', { hasText: 'Avviso pubblico' });
    await card.getByRole('button', { name: 'Azioni' }).click();
    await card.getByTestId('kanban-move').filter({ hasText: 'Alta' }).click();
    await expect(column(page, 'Alta').locator('.kanban-card', { hasText: 'Avviso pubblico' })).toBeVisible();
    expect((await (await request.get(`${s.tasks}/${s.call.id}`, { headers: s.headers })).json()).priorityId).toBe('tp-high');

    // Rows by assignee: the same cards, split into rows; dropping in another row changes the assignee too.
    await page.getByLabel('Colonne').selectOption('status');
    await page.getByLabel('Righe').selectOption('assignee');
    await expect(page.locator('.kanban-lane-title')).toHaveText(['Non assegnata', 'Coordinatrice']);
    // The board keeps no copy: the project still has the same tasks.
    expect((await (await request.get(s.tasks, { headers: s.headers })).json()).length).toBe(before);
});

test('a WIP limit marks the column that holds more tasks than it', async ({ page, request }) => {
    const s = await board(request);
    await openKanban(page, s.owner);
    await page.getByRole('button', { name: 'Limiti WIP' }).click();
    const editor = page.getByRole('form', { name: 'Limiti WIP' });
    await editor.getByLabel('In corso').fill('1');
    await editor.getByRole('button', { name: 'Salva i limiti' }).click();
    const inProgress = column(page, 'In corso');
    await expect(inProgress.getByTestId('kanban-count')).toHaveText('2 / 1');
    await expect(inProgress.getByRole('status')).toHaveText('Oltre il limite WIP');
    await expect(inProgress).toHaveClass(/wip-over/);
    const limits = await (await request.get(`${s.base}/board/wip-limits`, { headers: s.headers })).json();
    expect(limits).toEqual({ 'ts-in-progress': 1 });
    // Moving a card out brings the column back on its limit.
    const card = inProgress.locator('.kanban-card', { hasText: 'Analisi' });
    await card.getByRole('button', { name: 'Azioni' }).click();
    await card.getByTestId('kanban-move').filter({ hasText: 'Fatto' }).click();
    await expect(inProgress.getByTestId('kanban-count')).toHaveText('1 / 1');
    await expect(inProgress.getByRole('status')).toHaveCount(0);
});

test('an iteration is planned from the backlog, started and closed with a summary that names nobody', async ({ page, request }) => {
    const s = await board(request);
    await openKanban(page, s.owner);
    await page.getByRole('button', { name: 'Backlog e iterazioni' }).click();
    const backlog = page.getByTestId('backlog');
    await expect(backlog.locator('li')).toHaveCount(3);

    await page.getByRole('button', { name: 'Nuova iterazione' }).click();
    const form = page.getByRole('form', { name: 'Nuova iterazione' });
    await form.getByLabel('Nome').fill('Prima iterazione');
    await form.getByLabel('Obiettivo').fill('Aprire lo sportello');
    await form.getByLabel('Capacità in ore').fill('1.5');
    await form.getByRole('button', { name: 'Crea iterazione' }).click();
    const sprint = page.getByTestId('sprint-card').filter({ hasText: 'Prima iterazione' });
    await expect(sprint).toContainText('Pianificata');

    for (const title of ['Analisi', 'Modulo iscrizione']) {
        await backlog.getByLabel(`Aggiungi ${title} a un'iterazione`).selectOption({ label: 'Prima iterazione' });
        await expect(sprint.getByRole('list').getByText(title)).toBeVisible();
    }
    await expect(backlog.locator('li')).toHaveCount(1);
    await expect(sprint).toContainText('2 h impegnate su 1,5 h');
    await expect(sprint.getByRole('meter')).toHaveAttribute('aria-valuenow', '2');
    await expect(sprint).toContainText('Più lavoro della capacità');

    await sprint.getByRole('button', { name: 'Avvia iterazione' }).click();
    await expect(sprint).toContainText('Attiva');
    // Completing a task on the board updates the iteration's figures.
    await page.getByRole('button', { name: 'Board', exact: true }).click();
    const done = column(page, 'In corso').locator('.kanban-card', { hasText: 'Analisi' });
    await expect(done).toContainText('Prima iterazione');
    await done.getByRole('button', { name: 'Azioni' }).click();
    await done.getByTestId('kanban-move').filter({ hasText: 'Fatto' }).click();
    await expect(column(page, 'Fatto').locator('.kanban-card', { hasText: 'Analisi' })).toBeVisible();
    await page.getByRole('button', { name: 'Backlog e iterazioni' }).click();
    await expect(sprint).toContainText('1 su 2 completate');

    await sprint.getByRole('button', { name: 'Chiudi iterazione' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Chiudi iterazione' }).click();
    await page.getByText('Iterazioni chiuse (1)').click();
    const closed = page.getByTestId('sprint-card').filter({ hasText: 'Prima iterazione' });
    const summary = closed.getByTestId('sprint-summary');
    await expect(summary).toContainText('Attività impegnate2');
    await expect(summary).toContainText('Attività completate1');
    await expect(summary).toContainText('Tornate al backlog1');
    await expect(summary).toContainText('Capacità in ore1,5');
    await expect(summary).toContainText('Periodo');
    await expect(summary).not.toContainText('Coordinatrice');
    // The unfinished task is back in the backlog; the finished one stays in the iteration's record.
    await expect(backlog.getByText('Modulo iscrizione')).toBeVisible();
    expect((await (await request.get(`${s.tasks}/${s.analysis.id}`, { headers: s.headers })).json()).sprintId).not.toBeNull();

    await closed.getByLabel('Retrospettiva').fill('Stime troppo strette');
    await closed.getByRole('button', { name: 'Salva la retrospettiva' }).click();
    await expect.poll(async () => (await (await request.get(`${s.base}/sprints`, { headers: s.headers })).json())[0].retrospective)
        .toBe('Stime troppo strette');
});

test('a task type with a workflow moves only along it, on the board and from Settings', async ({ page, request }) => {
    const s = await board(request);
    const bug = await (await request.post(s.tasks, { headers: s.headers, data: { title: 'Difetto stampa', type: 'BUG' } })).json();
    const transitions = `${api}/workflow/transitions/BUG`;
    try {
        await openKanban(page, s.owner);
        // Settings: from To do only to In progress.
        await page.locator('[data-page="settings"]').click();
        const settings = page.getByTestId('workflow-settings');
        await settings.getByLabel('Tipo di attività').selectOption('BUG');
        await expect(settings.getByRole('status')).toHaveText('Libero: ogni cambio di stato è ammesso.');
        await settings.getByLabel('Da Da fare a In corso').check();
        await settings.getByRole('button', { name: 'Salva il flusso di lavoro' }).click();
        await expect(settings.getByRole('status')).toHaveText('Cambi ammessi: 1');

        await page.locator('[data-page="kanban"]').click();
        const card = column(page, 'Da fare').locator('.kanban-card', { hasText: 'Difetto stampa' });
        await card.getByRole('button', { name: 'Azioni' }).click();
        await expect(card.getByTestId('kanban-move')).toHaveText(['In corso']);
        await page.keyboard.press('Escape');
        await drag(page, card, column(page, 'Fatto'));
        await expect(page.getByText('Questo tipo di attività non può passare a quello stato')).toBeVisible();
        expect((await (await request.get(`${s.tasks}/${bug.id}`, { headers: s.headers })).json()).statusId).toBe('ts-todo');
        expect((await request.patch(`${s.tasks}/${bug.id}/status`, { headers: s.headers, data: { statusId: 'ts-done' } })).status()).toBe(409);
        await drag(page, card, column(page, 'In corso'));
        await expect(column(page, 'In corso').locator('.kanban-card', { hasText: 'Difetto stampa' })).toBeVisible();

        await page.locator('[data-page="settings"]').click();
        await page.getByTestId('workflow-settings').getByRole('button', { name: 'Ammetti ogni cambio' }).click();
        await expect(page.getByTestId('workflow-settings').getByRole('status')).toHaveText('Libero: ogni cambio di stato è ammesso.');
    } finally {
        await request.put(transitions, { data: [] });
    }
});

test('a project that offers only some task types limits the editor; existing tasks keep theirs', async ({ page, request }) => {
    const s = await board(request);
    const meeting = await (await request.post(s.tasks, { headers: s.headers, data: { title: 'Riunione di avvio', type: 'MEETING' } })).json();
    expect((await request.put(s.base, { headers: s.headers, data: { enabledTaskTypes: ['BUG', 'FEATURE'] } })).ok()).toBe(true);
    await openKanban(page, s.owner);
    await page.getByRole('button', { name: 'Attività', exact: true }).click();
    const types = await page.locator('#task-editor-type option').evaluateAll((options) => options.map((option) => option.value));
    expect(types).toEqual(['TASK', 'SUMMARY_TASK', 'BUG', 'FEATURE']);
    expect((await request.post(s.tasks, { headers: s.headers, data: { title: 'Chiamata', type: 'CALL' } })).status()).toBe(400);
    expect((await request.put(`${s.tasks}/${meeting.id}`, { headers: s.headers, data: { title: 'Riunione di avvio 2', type: 'MEETING' } })).status()).toBe(200);
});

test('a viewer reads the board and the iterations without the controls that would change them', async ({ page, request }) => {
    const s = await board(request);
    expect((await request.post(`${s.base}/sprints`, { headers: s.headers, data: { name: 'Iterazione condivisa' } })).status()).toBe(201);
    await request.put(`${s.base}/board/wip-limits`, { headers: s.headers, data: { 'ts-in-progress': 3 } });
    await openKanban(page, s.viewer);
    await expect(page.getByRole('note')).toBeVisible();
    await expect(page.locator('.kanban-card').first()).toHaveAttribute('draggable', 'false');
    await expect(page.getByRole('button', { name: 'Limiti WIP' })).toHaveCount(0);
    await expect(column(page, 'In corso').getByTestId('kanban-count')).toHaveText('2 / 3');
    await page.getByRole('button', { name: 'Backlog e iterazioni' }).click();
    await expect(page.getByTestId('sprint-card')).toContainText('Iterazione condivisa');
    await expect(page.getByRole('button', { name: 'Nuova iterazione' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Avvia iterazione' })).toHaveCount(0);
    await expect(page.getByTestId('backlog').locator('select')).toHaveCount(0);
});

for (const theme of ['light', 'dark']) {
    test(`board, iterations and workflow settings pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await board(request, theme);
        const sprint = await (await request.post(`${s.base}/sprints`, { headers: s.headers, data: { name: 'Iterazione', capacityHours: 1 } })).json();
        await request.put(`${s.tasks}/${s.analysis.id}`, { headers: s.headers, data: { sprintId: sprint.id } });
        await request.put(`${s.base}/board/wip-limits`, { headers: s.headers, data: { 'ts-in-progress': 1 } });
        await openKanban(page, s.owner, theme);
        await page.getByLabel('Righe').selectOption('priority');
        await expect(column(page, 'In corso').first().getByRole('status')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} board`).toEqual([]);
        await page.getByRole('button', { name: 'Backlog e iterazioni' }).click();
        await page.getByRole('button', { name: 'Nuova iterazione' }).click();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} backlog`).toEqual([]);
        await page.locator('[data-page="settings"]').click();
        const settings = page.getByTestId('workflow-settings');
        await settings.scrollIntoViewIfNeeded();
        expect((await new AxeBuilder({ page }).include('[data-testid="workflow-settings"]').withTags(TAGS).analyze()).violations, `${theme} workflow`).toEqual([]);
    });
}
