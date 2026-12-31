import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
// March 2032: the 1st is a Monday. Far from today, so the shared Standard calendar is left alone for other tests.
const HOLIDAY = '2032-03-08';

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Gantt12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project whose second task follows the first, a manual third task, a baseline and a viewer. */
async function plan(request, theme = 'light') {
    const owner = await newUser(request, 'Pianificatore', theme);
    const viewer = await newUser(request, 'Osservatore', theme);
    const headers = { 'X-User-Id': owner.id };
    const base = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(base, { headers, data: { name: 'Cantiere Gantt' } })).json();
    const tasks = `${base}/${project.id}/tasks`;
    const create = async (title, plannedStart, plannedFinish, extra = {}) =>
        (await (await request.post(tasks, { headers, data: { title, plannedStart, plannedFinish, ...extra } })).json());
    const a = await create('Scavo', '2032-03-01T09:00:00', '2032-03-03T17:00:00');
    const b = await create('Fondazioni', '2032-03-04T09:00:00', '2032-03-05T17:00:00');
    const c = await create('Recinzione', '2032-03-04T09:00:00', '2032-03-04T17:00:00', { schedulingMode: 'MANUAL' });
    const linked = await request.post(`${base}/${project.id}/dependencies`, { headers, data: { predecessorId: a.id, successorId: b.id, type: 'FINISH_TO_START', lag: 0 } });
    expect(linked.ok()).toBe(true);
    const baseline = await request.post(`${base}/${project.id}/baselines`, { headers, data: { name: 'Piano approvato' } });
    expect(baseline.ok()).toBe(true);
    expect((await request.post(`${base}/${project.id}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    return { owner, viewer, project, tasks, headers, a, b, c };
}

async function holiday(request, headers) {
    const standard = (await (await request.get(`${api}/calendars`, { headers })).json()).find((calendar) => calendar.name === 'Standard');
    const added = await request.post(`${api}/calendars/${standard.id}/exceptions`, { headers, data: { date: HOLIDAY, isWorkingDay: false, description: 'Festivo' } });
    expect(added.ok()).toBe(true);
    const id = (await added.json()).id;
    return () => request.delete(`${api}/calendars/${standard.id}/exceptions/${id}`, { headers });
}

async function openGantt(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await page.locator('[data-page="gantt"]').click();
    await expect(page.locator('.gantt .bar-wrapper')).toHaveCount(3);
}

/** Where a bar is once the chart has stopped scrolling to it. */
async function settledBox(locator) {
    await locator.scrollIntoViewIfNeeded();
    let previous = null;
    await expect.poll(async () => {
        const box = await locator.boundingBox();
        const same = previous && box && Math.abs(box.x - previous.x) < 0.5;
        previous = box;
        return same;
    }).toBe(true);
    return previous;
}

async function drag(page, bar, dx) {
    const box = await settledBox(bar);
    const y = box.y + box.height / 2;
    await page.mouse.move(box.x + box.width / 2, y);
    await page.mouse.down();
    await page.mouse.move(box.x + box.width / 2 + dx / 2, y, { steps: 4 });
    await page.mouse.move(box.x + box.width / 2 + dx, y, { steps: 4 });
    await page.mouse.up();
}

const stored = async (request, context, task) =>
    (await (await request.get(`${context.tasks}/${task.id}`, { headers: context.headers })).json());

test('dragging a bar saves its days and pushes the automatic follower past the weekend and the holiday', async ({ page, request }) => {
    const context = await plan(request);
    const removeHoliday = await holiday(request, context.headers);
    try {
        await openGantt(page, context.owner);
        await expect(page.getByRole('button', { name: 'Aggiungi task' })).toBeVisible();
        await page.locator('[data-view-mode="Day"]').click();
        // The days off of the Standard calendar are shaded: weekend and holiday, not the next Tuesday.
        for (const day of ['2032-03-06', '2032-03-07', HOLIDAY]) await expect(page.locator(`.non-working-day[data-date="${day}"]`)).toHaveCount(1);
        await expect(page.locator('.non-working-day[data-date="2032-03-09"]')).toHaveCount(0);
        await expect(page.getByRole('list', { name: 'Legenda' })).toContainText('Giorno non lavorativo');

        // Two day columns to the right: Scavo now ends on Friday.
        await drag(page, page.locator(`.bar-wrapper[data-id="${context.a.id}"] .bar`), 88);
        await expect.poll(async () => (await stored(request, context, context.a)).plannedStart).toBe('2032-03-03T09:00:00');
        expect((await stored(request, context, context.a)).plannedFinish).toBe('2032-03-05T17:00:00');
        // Saturday, Sunday and the Monday holiday are skipped; the follower keeps its two working days.
        await expect.poll(async () => (await stored(request, context, context.b)).plannedStart).toBe('2032-03-09T09:00:00');
        expect((await stored(request, context, context.b)).plannedFinish).toBe('2032-03-10T17:00:00');
        // The manual task stays where it was put.
        expect((await stored(request, context, context.c)).plannedStart).toBe('2032-03-04T09:00:00');

        // The approved plan shows under each bar, and the follower's popup says how late it is.
        await page.getByLabel('Confronta con la baseline').selectOption({ label: 'Piano approvato' });
        await expect(page.locator('.baseline-bar')).toHaveCount(3);
        await expect(page.getByRole('list', { name: 'Legenda' })).toContainText('Baseline');
        await page.locator(`.bar-wrapper[data-id="${context.b.id}"] .bar`).click();
        await expect(page.getByTestId('gantt-slippage')).toContainText('+5');
    } finally {
        await removeHoliday();
    }
});

test('predecessors are added from the task detail, with a loop refused', async ({ page, request }) => {
    const context = await plan(request);
    await openGantt(page, context.owner);
    await page.locator('[data-view-mode="Day"]').click();

    await page.locator(`.bar-wrapper[data-id="${context.b.id}"] .bar`).dblclick();
    let dialog = page.getByRole('dialog');
    const predecessors = dialog.getByTestId('task-predecessors');
    await expect(predecessors).toContainText('Scavo');
    await expect(predecessors).toContainText('Fine-inizio');
    await expect(dialog.getByLabel('Modalità di pianificazione')).toHaveValue('AUTO');
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);

    // Scavo after Fondazioni would close a loop: the server refuses and says why.
    await page.locator(`.bar-wrapper[data-id="${context.a.id}"] .bar`).dblclick();
    dialog = page.getByRole('dialog');
    await dialog.getByLabel('Predecessore', { exact: true }).selectOption({ label: 'Fondazioni' });
    await dialog.getByRole('button', { name: 'Aggiungi predecessore' }).click();
    await expect(page.getByText('Con questo collegamento le attività si aspetterebbero a vicenda')).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);

    // Recinzione starts with Scavo, one working day later. Its bar (9:00 to 17:00 of one day) is narrower than its
    // two resize handles: a double click on them opens the task as on the bar. A forced click does not wait for the
    // plan, drawn again when the dialog closes.
    const narrow = page.locator(`.bar-wrapper[data-id="${context.c.id}"] .bar`);
    await settledBox(narrow);
    await narrow.dblclick({ force: true });
    dialog = page.getByRole('dialog');
    await expect(dialog.getByLabel('Modalità di pianificazione')).toHaveValue('MANUAL');
    await dialog.getByLabel('Predecessore', { exact: true }).selectOption({ label: 'Scavo' });
    await dialog.getByLabel('Tipo di collegamento').selectOption('START_TO_START');
    await dialog.getByLabel('Ritardo in giorni lavorativi').fill('1');
    await dialog.getByRole('button', { name: 'Aggiungi predecessore' }).click();
    await expect(dialog.getByTestId('task-predecessors').getByRole('listitem')).toContainText(['Inizio-inizio']);
    await expect(dialog.getByTestId('task-predecessors')).toContainText('+1');

    const links = await (await request.get(`${api}/users/${context.owner.id}/projects/${context.project.id}/dependencies`, { headers: context.headers })).json();
    expect(links.filter((link) => link.successorId === context.c.id)).toEqual([
        expect.objectContaining({ predecessorId: context.a.id, type: 'START_TO_START', lag: 480 }),
    ]);
});

test('a viewer sees the plan but cannot move bars or add tasks', async ({ page, request }) => {
    const context = await plan(request);
    await openGantt(page, context.viewer);
    await expect(page.getByRole('note')).toHaveText(/Puoi vedere le attività di questo progetto ma non modificarle/);
    await expect(page.getByRole('button', { name: 'Aggiungi task' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Attività', exact: true })).toHaveCount(0);
    await expect(page.locator('.gantt-readonly')).toHaveCount(1);

    const writes = [];
    page.on('request', (sent) => { if (sent.method() !== 'GET') writes.push(sent.url()); });
    await page.locator('[data-view-mode="Day"]').click();
    const bar = page.locator(`.bar-wrapper[data-id="${context.a.id}"] .bar`);
    const before = await settledBox(bar);
    await drag(page, bar, 88);
    expect((await bar.boundingBox()).x).toBeCloseTo(before.x, 0);
    expect(writes).toEqual([]);
    expect((await stored(request, context, context.a)).plannedStart).toBe('2032-03-01T09:00:00');
});

test('the chart is exported as a PNG image and as a PDF page', async ({ page, request }) => {
    const context = await plan(request);
    await openGantt(page, context.owner);

    const [png] = await Promise.all([page.waitForEvent('download'), page.getByRole('button', { name: 'Esporta in PNG' }).click()]);
    expect(png.suggestedFilename()).toMatch(/^cantiere-gantt-gantt-\d{4}-\d{2}-\d{2}\.png$/);
    const image = readFileSync(await png.path());
    expect([...image.subarray(0, 8)]).toEqual([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
    expect(image.length).toBeGreaterThan(2000);

    const [pdf] = await Promise.all([page.waitForEvent('download'), page.getByRole('button', { name: 'Esporta in PDF' }).click()]);
    expect(pdf.suggestedFilename()).toMatch(/^cantiere-gantt-gantt-\d{4}-\d{2}-\d{2}\.pdf$/);
    const document = readFileSync(await pdf.path()).toString('latin1');
    expect(document.startsWith('%PDF-1.4')).toBe(true);
    expect(document).toContain('/Filter /DCTDecode');
    expect(document.trimEnd().endsWith('%%EOF')).toBe(true);
});

for (const theme of ['light', 'dark']) {
    test(`Gantt toolbar, legend, baseline and task detail pass axe (${theme})`, async ({ page, request }) => {
        const context = await plan(request, theme);
        await openGantt(page, context.owner, theme);
        await page.locator('[data-view-mode="Day"]').click();
        await page.getByLabel('Confronta con la baseline').selectOption({ label: 'Piano approvato' });
        await expect(page.locator('.baseline-bar')).toHaveCount(3);
        let result = await new AxeBuilder({ page }).withTags(TAGS).include('.gantt-page').analyze();
        expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);

        await page.locator(`.bar-wrapper[data-id="${context.b.id}"] .bar`).dblclick();
        await expect(page.getByRole('dialog').getByTestId('task-predecessors')).toContainText('Scavo');
        result = await new AxeBuilder({ page }).withTags(TAGS).include('[data-testid="task-predecessors"]').include('#task-scheduling-mode').analyze();
        expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
    });
}
