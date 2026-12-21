import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const today = isoDay(new Date());

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Timesheet123!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project with two tasks, an editor colleague and a viewer. */
async function workspace(request, theme = 'light') {
    const owner = await newUser(request, 'Coordinatrice', theme);
    const colleague = await newUser(request, 'Collega', theme);
    const viewer = await newUser(request, 'Osservatore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Sportello civico' } })).json();
    const base = `${projects}/${project.id}`;
    const create = async (title, extra = {}) => (await (await request.post(`${base}/tasks`, { headers, data: { title, ...extra } })).json());
    const analysis = await create('Analisi');
    const form = await create('Modulo iscrizione');
    for (const [user, role] of [[colleague, 'EDITOR'], [viewer, 'VIEWER']]) {
        expect((await request.post(`${base}/members`, { headers, data: { userId: user.id, role } })).status()).toBe(200);
    }
    return { owner, colleague, viewer, project, base, headers, analysis, form };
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
const stopDialog = (page) => page.getByRole('dialog', { name: 'Ferma il timer' });
const entries = async (request, s, taskId) =>
    (await request.get(`${api}/time-entries/task/${taskId}`, { headers: s.headers })).json();

test('the timer runs across pages and records only the time the person confirms', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner, 'time-tracking');

    await page.locator('#timer-task').selectOption({ label: 'Analisi' });
    await main(page).getByRole('button', { name: 'Avvia timer' }).click();
    await expect(page.getByTestId('timer-running')).toContainText('Analisi');
    const running = page.getByTestId('running-timer');
    await expect(running).toContainText('Analisi');

    // The timer follows the person to the board, where the task's button shows it running.
    await page.locator('[data-page="kanban"]').click();
    const card = page.locator('.kanban-card', { hasText: 'Analisi' });
    await expect(card.getByRole('button', { name: 'Ferma timer' })).toHaveAttribute('aria-pressed', 'true');

    // Stopping asks first: keeping it running records nothing; discarding records nothing either.
    await running.click();
    await expect(stopDialog(page)).toContainText('Analisi');
    await stopDialog(page).getByRole('button', { name: 'Lascia in corso' }).click();
    await expect(running).toBeVisible();
    await card.getByRole('button', { name: 'Ferma timer' }).click();
    await stopDialog(page).getByRole('button', { name: 'Scarta il tempo' }).click();
    await expect(page.getByText('Tempo scartato')).toBeVisible();
    await expect(running).toHaveCount(0);
    expect(await entries(request, s, s.analysis.id)).toHaveLength(0);

    // Started from the board, stopped from the header, saved with the corrected minutes and kind of work.
    await page.locator('.kanban-card', { hasText: 'Modulo iscrizione' }).getByRole('button', { name: 'Avvia timer' }).click();
    await expect(running).toContainText('Modulo iscrizione');
    await running.click();
    await stopDialog(page).getByLabel('Minuti').fill('25');
    await stopDialog(page).getByLabel('Tipo di lavoro').selectOption({ label: 'Revisione' });
    await stopDialog(page).getByLabel('Descrizione (opzionale)').fill('Seconda lettura');
    await stopDialog(page).getByRole('button', { name: 'Salva il tempo' }).click();
    await expect(page.getByText('Tempo salvato: 25 min')).toBeVisible();
    const [saved] = await entries(request, s, s.form.id);
    expect(saved).toMatchObject({ type: 'TIMER', activity: 'REVIEW', durationMinutes: 25, entryDate: today, description: 'Seconda lettura' });
    expect((await (await request.get(`${s.base}/tasks/${s.form.id}`, { headers: s.headers })).json()).actualEffort).toBe(25);

    await page.locator('[data-page="time-tracking"]').click();
    const entry = page.getByTestId('time-entry').filter({ hasText: 'Modulo iscrizione' });
    await expect(entry).toContainText('Revisione');
    await expect(entry).toContainText('25 min');
});

test('time is recorded by hand, changed only by its author or the owner, and deleted after confirmation', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${api}/time-entries`, { headers: { 'X-User-Id': s.colleague.id },
        data: { taskId: s.analysis.id, entryDate: today, durationMinutes: 30, activity: 'MEETING', description: 'Riunione di avvio' } });
    await open(page, s.owner, 'time-tracking');

    const form = page.getByRole('region', { name: 'Inserimento manuale' });
    await form.getByLabel('Attività', { exact: true }).selectOption({ label: 'Analisi' });
    await form.getByLabel('Minuti').fill('90');
    await form.getByLabel('Tipo di lavoro').selectOption({ label: 'Trasferta' });
    await form.getByLabel('Descrizione (opzionale)').fill('Sopralluogo');
    await form.getByRole('button', { name: 'Aggiungi' }).click();
    await expect(page.getByText('Registrazione tempo salvata')).toBeVisible();
    await expect(page.getByTestId('time-total')).toHaveText('2 h 00 min');
    const totals = page.locator('.time-totals');
    await expect(totals).toContainText('Trasferta');
    await expect(totals).toContainText('1 h 30 min');
    await expect(totals).toContainText('Riunione');

    // The colleague's entry names its author; the owner manages the project and may correct it.
    const colleagues = page.getByTestId('time-entry').filter({ hasText: 'Riunione di avvio' });
    await expect(colleagues).toContainText('Collega');
    const mine = page.getByTestId('time-entry').filter({ hasText: 'Sopralluogo' });
    await mine.getByRole('button', { name: 'Modifica Analisi' }).click();
    const edit = page.getByRole('form', { name: 'Modifica Analisi' });
    await edit.getByLabel('Minuti').fill('75');
    await edit.getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(page.getByTestId('time-entry').filter({ hasText: 'Sopralluogo' })).toContainText('1 h 15 min');
    expect((await (await request.get(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers })).json()).actualEffortHours).toBe(1.75);

    // Filtered by kind, the total follows the filter.
    await page.getByLabel('Tipo di lavoro', { exact: true }).last().selectOption({ label: 'Riunione' });
    await expect(page.getByTestId('time-entry')).toHaveCount(1);
    await expect(page.getByTestId('time-total')).toHaveText('30 min');
    await page.locator('#time-kind-filter').selectOption('all');

    await page.getByTestId('time-entry').filter({ hasText: 'Sopralluogo' }).getByRole('button', { name: 'Elimina Analisi' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Annulla' }).click();
    await expect(page.getByTestId('time-entry')).toHaveCount(2);
    await page.getByTestId('time-entry').filter({ hasText: 'Sopralluogo' }).getByRole('button', { name: 'Elimina Analisi' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(page.getByTestId('time-entry')).toHaveCount(1);
    expect(await entries(request, s, s.analysis.id)).toHaveLength(1);
});

test('a colleague does not get to change time someone else recorded', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${api}/time-entries`, { headers: s.headers,
        data: { taskId: s.analysis.id, entryDate: today, durationMinutes: 40, description: 'Del titolare' } });
    await open(page, s.colleague, 'time-tracking');
    const others = page.getByTestId('time-entry').filter({ hasText: 'Del titolare' });
    await expect(others).toContainText('Coordinatrice');
    await expect(others.getByRole('button')).toHaveCount(0);
    // The colleague still records their own time.
    await expect(page.getByRole('region', { name: 'Inserimento manuale' })).toBeVisible();
    expect((await request.put(`${api}/time-entries/${(await entries(request, s, s.analysis.id))[0].id}`,
        { headers: { 'X-User-Id': s.colleague.id }, data: { durationMinutes: 400 } })).status()).toBe(403);
});

test('an administrator of the project corrects time someone else recorded', async ({ page, request }) => {
    const s = await workspace(request);
    const admin = await newUser(request, 'Amministratrice');
    expect((await request.post(`${s.base}/members`, { headers: s.headers, data: { userId: admin.id, role: 'ADMIN' } })).status()).toBe(200);
    await request.post(`${api}/time-entries`, { headers: { 'X-User-Id': s.colleague.id },
        data: { taskId: s.form.id, entryDate: today, durationMinutes: 50, description: 'Del collega' } });
    await open(page, admin, 'time-tracking');
    const entry = page.getByTestId('time-entry').filter({ hasText: 'Del collega' });
    await entry.getByRole('button', { name: 'Modifica Modulo iscrizione' }).click();
    const edit = page.getByRole('form', { name: 'Modifica Modulo iscrizione' });
    await edit.getByLabel('Minuti').fill('45');
    await edit.getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(page.getByTestId('time-entry').filter({ hasText: 'Del collega' })).toContainText('45 min');
    expect((await entries(request, s, s.form.id))[0]).toMatchObject({ durationMinutes: 45, userId: s.colleague.id });
});

test('progress is set in the editor and shown by the Gantt bar; recorded time fixes the actual hours', async ({ page, request }) => {
    const s = await workspace(request);
    const start = new Date();
    const finish = new Date(start.getTime() + 4 * 86400000);
    const local = (d) => `${isoDay(d)}T09:00:00`;
    await request.put(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers, data: { plannedStart: local(start), plannedFinish: local(finish) } });
    await request.post(`${api}/time-entries`, { headers: s.headers, data: { taskId: s.analysis.id, entryDate: today, durationMinutes: 90 } });
    await open(page, s.owner, 'gantt');
    await page.locator('.bar-wrapper', { hasText: 'Analisi' }).locator('.bar').dblclick();
    const dialog = page.getByRole('dialog');
    await dialog.getByRole('button', { name: 'Pianificazione avanzata' }).click();
    await expect(dialog.locator('#task-progress')).toBeVisible();
    await dialog.locator('#task-progress').fill('50');
    await expect(dialog.locator('#task-actual-hours')).toHaveValue('1.5');
    await expect(dialog.locator('#task-actual-hours')).toHaveAttribute('readonly', '');
    await expect(dialog.getByText('Somma del tempo registrato su questa attività.')).toBeVisible();
    await dialog.getByRole('button', { name: 'Aggiorna', exact: true }).click();
    await expect.poll(async () => (await (await request.get(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers })).json()).progress).toBe(50);

    const bar = page.locator('.bar-wrapper', { hasText: 'Analisi' });
    await expect.poll(async () => {
        const total = Number(await bar.locator('.bar').getAttribute('width'));
        const done = Number(await bar.locator('.bar-progress').getAttribute('width'));
        return total > 0 ? Math.round((done / total) * 100) : -1;
    }).toBeGreaterThanOrEqual(45);

    // Dragging the handle at the end of the coloured part sets the progress too.
    await bar.hover();
    const handle = bar.locator('.handle.progress');
    await expect(handle).toBeVisible();
    const from = await handle.boundingBox();
    const width = Number(await bar.locator('.bar').getAttribute('width'));
    await page.mouse.move(from.x + from.width / 2, from.y + from.height / 2);
    await page.mouse.down();
    await page.mouse.move(from.x + from.width / 2 + width * 0.3, from.y + from.height / 2, { steps: 8 });
    await page.mouse.up();
    await expect.poll(async () => (await (await request.get(`${s.base}/tasks/${s.analysis.id}`, { headers: s.headers })).json()).progress)
        .toBeGreaterThan(65);
});

test('costs are recorded, corrected onto another line and deleted, with the actual amounts following', async ({ page, request }) => {
    const s = await workspace(request);
    const finance = `${api}/projects/${s.project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers: s.headers, data: { name: 'Bilancio 2027' } })).json();
    const line = async (name) => (await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers: s.headers, data: { name, plannedAmount: 1000 } })).json());
    const travel = await line('Trasferte');
    const supplies = await line('Materiali');
    await open(page, s.owner, 'finance');
    await main(page).getByRole('button', { name: 'Costi' }).click();

    const form = page.getByRole('form', { name: 'Registra un costo' });
    await form.getByLabel('Voce di budget').selectOption({ label: 'Trasferte' });
    await form.getByLabel('Importo').fill('120');
    await form.getByLabel('Descrizione').fill('Treno');
    await form.getByRole('button', { name: 'Registra' }).click();
    await expect(page.getByText('Costo registrato')).toBeVisible();
    const row = page.getByTestId('cost-row').filter({ hasText: 'Treno' });
    await expect(row).toContainText('Trasferte');
    await expect(row).toContainText('120');

    await row.getByRole('button', { name: 'Modifica Treno' }).click();
    const edit = page.getByRole('form', { name: 'Modifica Treno' });
    await edit.getByLabel('Voce di budget').selectOption({ label: 'Materiali' });
    await edit.getByLabel('Importo').fill('150');
    await edit.getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(page.getByTestId('cost-row').filter({ hasText: 'Treno' })).toContainText('Materiali');
    const actuals = async () => Object.fromEntries((await (await request.get(`${finance}/budgets/${budget.id}/lines`, { headers: s.headers })).json())
        .map((l) => [l.id, l.actualAmount]));
    expect(await actuals()).toMatchObject({ [travel.id]: 0, [supplies.id]: 150 });

    await page.getByTestId('cost-row').filter({ hasText: 'Treno' }).getByRole('button', { name: 'Elimina Treno' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(page.getByText('Nessun costo registrato.')).toBeVisible();
    expect(await actuals()).toMatchObject({ [supplies.id]: 0 });
});

test('a viewer reads time and costs and changes nothing', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${api}/time-entries`, { headers: s.headers, data: { taskId: s.analysis.id, entryDate: today, durationMinutes: 20, description: 'Lettura' } });
    const finance = `${api}/projects/${s.project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers: s.headers, data: { name: 'Bilancio' } })).json();
    const line = await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers: s.headers, data: { name: 'Varie' } })).json();
    await request.post(`${finance}/costs`, { headers: s.headers, data: { budgetLineId: line.id, amount: 10, costDate: today, description: 'Cancelleria' } });
    await open(page, s.viewer, 'time-tracking');
    await expect(page.getByTestId('time-entry').filter({ hasText: 'Lettura' })).toBeVisible();
    await expect(page.getByRole('region', { name: 'Inserimento manuale' })).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Avvia timer' })).toBeDisabled();
    await expect(page.getByTestId('time-entry').getByRole('button')).toHaveCount(0);

    await page.locator('[data-page="finance"]').click();
    await main(page).getByRole('button', { name: 'Costi' }).click();
    await expect(page.getByTestId('cost-row').filter({ hasText: 'Cancelleria' })).toBeVisible();
    await expect(page.getByRole('form', { name: 'Registra un costo' })).toHaveCount(0);
    await expect(page.getByTestId('cost-row').getByRole('button')).toHaveCount(0);
});

for (const theme of ['light', 'dark']) {
    test(`time, the stop dialog and costs pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await request.post(`${api}/time-entries`, { headers: s.headers, data: { taskId: s.analysis.id, entryDate: today, durationMinutes: 45, activity: 'MEETING' } });
        await request.post(`${api}/users/${s.owner.id}/focus-sessions/tasks/${s.form.id}/start`, { headers: s.headers });
        const finance = `${api}/projects/${s.project.id}/finance`;
        const budget = await (await request.post(`${finance}/budgets`, { headers: s.headers, data: { name: 'Bilancio' } })).json();
        const line = await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers: s.headers, data: { name: 'Varie' } })).json();
        await request.post(`${finance}/costs`, { headers: s.headers, data: { budgetLineId: line.id, amount: 10, costDate: today, description: 'Cancelleria' } });

        await open(page, s.owner, 'time-tracking', theme);
        await expect(page.getByTestId('time-entry')).toHaveCount(1);
        await expect(page.getByTestId('timer-running')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} time`).toEqual([]);
        expect((await new AxeBuilder({ page }).include('[data-testid="running-timer"]').withTags(TAGS).analyze()).violations, `${theme} header timer`).toEqual([]);
        await page.getByTestId('running-timer').click();
        await expect(stopDialog(page)).toBeVisible();
        expect((await new AxeBuilder({ page }).include('[role="dialog"]').withTags(TAGS).analyze()).violations, `${theme} stop dialog`).toEqual([]);
        await stopDialog(page).getByRole('button', { name: 'Lascia in corso' }).click();

        await page.locator('[data-page="finance"]').click();
        await main(page).getByRole('button', { name: 'Costi' }).click();
        await expect(page.getByTestId('cost-row')).toHaveCount(1);
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} costs`).toEqual([]);
    });
}
