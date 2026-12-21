import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';
const taskToast = page => page.locator('.Toastify__toast--success').filter({ hasText: /Task creato|Task aggiornato|Task created|Task updated/ });

async function workspace(request) {
    const created = await request.post(`${api}/users`, { data: { username: `task-recovery-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`, displayName: 'Task Recovery', password: 'Recovery123!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const result = await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Task recovery workspace' } });
    expect(result.status()).toBe(201);
    return { user, project: await result.json() };
}

async function enter(page, user, surface) {
    await page.addInitScript(({ id, surface }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', surface);
        localStorage.setItem('librepm_language', 'it');
    }, { id: user.id, surface });
    await page.goto('/');
    await expect(page.locator(`[data-page="${surface}"]`)).toHaveAttribute('aria-current', 'page');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
}

async function openNew(page, surface) {
    if (surface === 'calendar') await page.locator('.rbc-day-bg.rbc-today').click();
    else await page.locator('.jl-header-actions .btn-primary').click();
    const dialog = page.locator('.modal-content');
    await expect(dialog).toBeVisible();
    return dialog;
}

for (const surface of ['planner', 'kanban', 'gantt', 'calendar']) {
    test(`${surface}: failed task creation preserves its draft and retries with one confirmed success`, async ({ page, request }) => {
        const { user, project } = await workspace(request);
        await enter(page, user, surface);
        const dialog = await openNew(page, surface);
        const title = `Retry ${surface} ${Date.now()}`;
        const description = '  Keep this draft <b>literal</b>\nwith detail  ';
        await dialog.locator('input[type="text"]').first().fill(title);
        await dialog.locator('textarea').first().fill(description);
        const endpoint = `/api/users/${user.id}/projects/${project.id}/tasks`;
        let attempts = 0, release, received;
        const pending = new Promise(resolve => { release = resolve; });
        const started = new Promise(resolve => { received = resolve; });
        await page.route(url => url.pathname === endpoint, async route => {
            if (route.request().method() !== 'POST') return route.continue();
            attempts++;
            if (attempts > 1) return route.continue();
            received();
            await pending;
            return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Save rejected' }) });
        });
        try {
            await dialog.getByRole('button', { name: /Crea task|Create Task|Crea attività/ }).click();
            await started;
            await expect(dialog.locator('input[type="text"]').first()).toBeDisabled();
            await expect(dialog.getByRole('button', { name: 'Chiudi', exact: true })).toBeDisabled();
            await page.keyboard.press('Escape');
            await expect(dialog).toBeVisible();
            release();
            await expect(dialog.getByRole('alert')).toContainText('Save rejected');
            await expect(dialog.locator('input[type="text"]').first()).toHaveValue(title);
            await expect(dialog.locator('textarea').first()).toHaveValue(description);
            await expect(taskToast(page)).toHaveCount(0);
            const before = await request.get(`${api}/users/${user.id}/projects/${project.id}/tasks`);
            expect(before.status()).toBe(200);
            expect(await before.json()).toHaveLength(0);

            const savedResponse = page.waitForResponse(response => new URL(response.url()).pathname === endpoint && response.request().method() === 'POST');
            await dialog.getByRole('button', { name: /Crea task|Create Task|Crea attività/ }).click();
            const response = await savedResponse;
            expect(response.status()).toBe(201);
            const saved = await response.json();
            await expect(dialog).toHaveCount(0);
            await expect(taskToast(page)).toHaveCount(1);
            await expect(page.locator('#main-content').getByText(title, { exact: true }).filter({ visible: true }).first()).toBeVisible();
            const stored = await request.get(`${api}/users/${user.id}/projects/${project.id}/tasks`);
            expect(stored.status()).toBe(200);
            const tasks = await stored.json();
            expect(tasks).toHaveLength(1);
            expect(tasks[0]).toMatchObject({ id: saved.id, title, description: description.trim() });
            if (surface === 'calendar') {
                expect(saved.plannedStart).toBeTruthy();
                expect(saved.plannedFinish).toBeTruthy();
                expect(saved.deadline).toBeTruthy();
            }
            expect(attempts).toBe(2);
        } finally { release(); }
    });
}

test('failed task update keeps the editor open and preserves backend data until retry succeeds', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const created = await request.post(base, { data: { title: 'Original task title' } });
    expect(created.status()).toBe(201);
    const task = await created.json();
    await enter(page, user, 'planner');
    await page.getByText('Original task title', { exact: true }).click();
    const dialog = page.locator('.modal-content');
    const title = `Updated task ${Date.now()}`;
    await dialog.locator('input[type="text"]').first().fill(title);
    let attempts = 0;
    await page.route(url => url.pathname === `/api/users/${user.id}/projects/${project.id}/tasks/${task.id}`, async route => {
        if (route.request().method() !== 'PUT' || ++attempts > 1) return route.continue();
        return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Update rejected' }) });
    });
    await dialog.getByRole('button', { name: /Aggiorna|Update/, exact: true }).click();
    await expect(dialog.getByRole('alert')).toContainText('Update rejected');
    await expect(dialog.locator('input[type="text"]').first()).toHaveValue(title);
    await expect(taskToast(page)).toHaveCount(0);
    expect((await (await request.get(`${base}/${task.id}`)).json()).title).toBe('Original task title');
    await dialog.getByRole('button', { name: /Aggiorna|Update/, exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await expect(taskToast(page)).toHaveCount(1);
    const stored = await request.get(`${base}/${task.id}`);
    expect(stored.status()).toBe(200);
    expect((await stored.json()).title).toBe(title);
    expect(attempts).toBe(2);
});

test('partial attachment failure retries only pending files on the same created task', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    await enter(page, user, 'planner');
    const dialog = await openNew(page, 'planner');
    const title = `Partial upload ${Date.now()}`;
    await dialog.locator('input[type="text"]').first().fill(title);
    await dialog.locator('textarea').first().fill('Draft must survive an attachment error');
    await dialog.locator('input[type="file"]').setInputFiles([
        { name: 'confirmed-first.txt', mimeType: 'text/plain', buffer: Buffer.from('First attachment') },
        { name: 'retry-second.txt', mimeType: 'text/plain', buffer: Buffer.from('Second attachment') }
    ]);
    await expect(dialog.getByText('confirmed-first.txt', { exact: true })).toBeVisible();
    await expect(dialog.getByText('retry-second.txt', { exact: true })).toBeVisible();
    await expect(taskToast(page)).toHaveCount(0);
    let creates = 0, updates = 0, uploads = 0;
    await page.route(url => url.pathname === `/api/users/${user.id}/projects/${project.id}/tasks` || url.pathname.startsWith(`/api/users/${user.id}/projects/${project.id}/tasks/`), async route => {
        if (route.request().method() === 'POST') creates++;
        if (route.request().method() === 'PUT') updates++;
        return route.continue();
    });
    await page.route(url => /^\/api\/tasks\/[^/]+\/assets$/.test(url.pathname), async route => {
        if (route.request().method() !== 'POST') return route.continue();
        uploads++;
        if (uploads === 2) return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Second attachment rejected' }) });
        return route.continue();
    });
    await dialog.getByRole('button', { name: /Crea task|Create Task|Crea attività/ }).click();
    await expect(dialog.getByRole('alert')).toContainText('Second attachment rejected');
    await expect(dialog.locator('input[type="text"]').first()).toHaveValue(title);
    await expect(dialog.locator('textarea').first()).toHaveValue('Draft must survive an attachment error');
    await expect(dialog.getByText('confirmed-first.txt', { exact: true })).toHaveCount(0);
    await expect(dialog.getByText('retry-second.txt', { exact: true })).toBeVisible();
    await expect(taskToast(page)).toHaveCount(0);
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    const savedId = tasks[0].id;
    const assetsUrl = `${api}/tasks/${savedId}/assets`;
    const firstAssets = await request.get(assetsUrl, { headers: { 'X-User-Id': user.id } });
    expect(firstAssets.status()).toBe(200);
    expect((await firstAssets.json()).map(asset => asset.fileName)).toEqual(['confirmed-first.txt']);

    const revised = `${title} revised before retry`;
    await dialog.locator('input[type="text"]').first().fill(revised);
    await dialog.getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(dialog).toHaveCount(0);
    await expect(taskToast(page)).toHaveCount(1);
    const stored = await (await request.get(base)).json();
    expect(stored).toHaveLength(1);
    expect(stored[0]).toMatchObject({ id: savedId, title: revised });
    const assets = await request.get(assetsUrl, { headers: { 'X-User-Id': user.id } });
    expect(assets.status()).toBe(200);
    expect((await assets.json()).map(asset => asset.fileName).sort()).toEqual(['confirmed-first.txt', 'retry-second.txt']);
    expect({ creates, updates, uploads }).toEqual({ creates: 1, updates: 1, uploads: 3 });
});

async function addChecklist(dialog, text) {
    const input = dialog.getByPlaceholder(/Add checklist item|Aggiungi.*checklist/);
    await input.fill(text);
    await input.press('Enter');
}

async function addTag(dialog, text) {
    const input = dialog.getByPlaceholder(/Add tag|Aggiungi tag/);
    await input.fill(text);
    await input.press('Enter');
}

const saveButton = dialog => dialog.getByRole('button', { name: /^(Crea task|Create Task|Crea attività|Aggiorna|Update|Salva|Save)$/ });

// Real commits are performed before dropping the response: replay must not duplicate data or notifications.
test('lost task, checklist and attachment acknowledgements reconcile frozen requests before applying draft edits', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    const colleagueResponse = await request.post(`${api}/users`, { data: { username: `recovery-recipient-${Date.now()}`, displayName: 'Recovery Recipient', password: 'Recovery123!' } });
    expect(colleagueResponse.status()).toBe(201);
    const colleague = await colleagueResponse.json();
    expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/members`, { data: { userId: colleague.id, role: 'EDITOR' } })).status()).toBe(200);
    await enter(page, user, 'planner');
    const dialog = await openNew(page, 'planner');
    await dialog.locator('input[type="text"]').first().fill('Task before uncertain response');
    await expect(dialog.locator('select').nth(2).locator(`option[value="${colleague.id}"]`)).toHaveCount(1);
    await dialog.locator('select').nth(2).selectOption(colleague.id);
    await addChecklist(dialog, 'Checklist before uncertain response');
    await dialog.locator('input[type="checkbox"]').first().check();
    await dialog.locator('input[type="file"]').setInputFiles({ name: 'uncertain.txt', mimeType: 'text/plain', buffer: Buffer.from('Committed once only') });
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const posted = { task: [], checklist: [], asset: [] };
    await page.route(url => url.pathname.startsWith('/api/'), async route => {
        const req = route.request();
        if (req.method() !== 'POST') return route.continue();
        const path = new URL(req.url()).pathname;
        const kind = path === new URL(base).pathname ? 'task' : /\/tasks\/[^/]+\/checklist$/.test(path) ? 'checklist' : /\/tasks\/[^/]+\/assets$/.test(path) ? 'asset' : null;
        if (!kind) return route.continue();
        posted[kind].push({ key: req.headers()['idempotency-key'], body: kind === 'asset' ? null : req.postDataJSON() });
        if (posted[kind].length !== 1) return route.continue();
        const committed = await route.fetch();
        expect(committed.status()).toBe(201);
        await route.abort('failed');
    });
    await saveButton(dialog).click();
    await expect(dialog.getByRole('alert')).toBeVisible();
    let tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    const taskId = tasks[0].id;
    expect(tasks[0].title).toBe('Task before uncertain response');
    await expect(taskToast(page)).toHaveCount(0);

    await dialog.locator('input[type="text"]').first().fill('Task revised after lost response');
    await saveButton(dialog).click();
    await expect.poll(() => posted.checklist.length).toBe(1);
    await expect(saveButton(dialog)).toBeEnabled();
    tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    expect(tasks[0]).toMatchObject({ id: taskId, title: 'Task revised after lost response' });
    expect(tasks[0].checklistItems).toHaveLength(1);
    await expect(taskToast(page)).toHaveCount(0);

    await saveButton(dialog).click();
    await expect.poll(() => posted.asset.length).toBe(1);
    await expect(saveButton(dialog)).toBeEnabled();
    const assetsUrl = `${api}/tasks/${taskId}/assets`;
    expect(await (await request.get(assetsUrl, { headers: { 'X-User-Id': user.id } })).json()).toHaveLength(1);
    await expect(dialog.getByText('uncertain.txt', { exact: true })).toBeVisible();
    await expect(taskToast(page)).toHaveCount(0);

    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    await expect(taskToast(page)).toHaveCount(1);
    tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    expect(tasks[0]).toMatchObject({ id: taskId, title: 'Task revised after lost response' });
    expect(tasks[0].checklistItems).toMatchObject([{ text: 'Checklist before uncertain response', done: true, sortOrder: 0 }]);
    expect(await (await request.get(assetsUrl, { headers: { 'X-User-Id': user.id } })).json()).toHaveLength(1);
    for (const attempts of Object.values(posted)) {
        expect(attempts).toHaveLength(2);
        expect(attempts[0].key).toMatch(/^[0-9a-f-]{36}$/);
        expect(attempts[1]).toEqual(attempts[0]);
    }
    const notifications = await (await request.get(`${api}/notifications/unread`, { headers: { 'X-User-Id': colleague.id } })).json();
    expect(notifications.filter(item => item.type === 'TASK_ASSIGNED' && item.referenceId === taskId)).toHaveLength(1);
    expect(notifications.filter(item => item.type === 'FILE_ADDED' && item.referenceId === taskId)).toHaveLength(1);
});

test('tags and checklist persist, reopen without crashes and support updates and removals', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    await enter(page, user, 'planner');
    let dialog = await openNew(page, 'planner');
    const title = `Persisted task details ${Date.now()}`;
    const firstTag = `task-tag-${Date.now()}`;
    await dialog.locator('input[type="text"]').first().fill(title);
    await addTag(dialog, firstTag);
    await addChecklist(dialog, 'Keep checklist item');
    await addChecklist(dialog, 'Remove checklist item');
    await dialog.locator('#checklist-item-0').check();
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    let tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    const original = tasks[0];
    expect(original.tags).toMatchObject([{ name: firstTag }]);
    expect(original.checklistItems).toMatchObject([{ text: 'Keep checklist item', done: true, sortOrder: 0 }, { text: 'Remove checklist item', done: false, sortOrder: 1 }]);
    await page.getByText(title, { exact: true }).click();
    dialog = page.locator('.modal-content');
    await expect(dialog.getByText(firstTag, { exact: true })).toBeVisible();
    await expect(dialog.getByText('Keep checklist item', { exact: true })).toBeVisible();
    await expect(dialog.locator('#checklist-item-0')).toBeChecked();
    await dialog.locator('#checklist-item-0').uncheck();
    await dialog.getByRole('button', { name: /Remove Remove checklist item|Rimuovi Remove checklist item/ }).click();
    await dialog.getByRole('button', { name: new RegExp(`^(Remove|Rimuovi) ${firstTag}$`) }).click();
    const replacement = `${firstTag}-replacement`;
    await addTag(dialog, replacement);
    await addChecklist(dialog, 'New checklist item');
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    tasks = await (await request.get(base)).json();
    expect(tasks).toHaveLength(1);
    expect(tasks[0].tags).toMatchObject([{ name: replacement }]);
    expect(tasks[0].checklistItems).toMatchObject([{ id: original.checklistItems[0].id, text: 'Keep checklist item', done: false, sortOrder: 0 }, { text: 'New checklist item', done: false, sortOrder: 1 }]);
    await page.getByText(title, { exact: true }).click();
    dialog = page.locator('.modal-content');
    await expect(dialog.getByText(replacement, { exact: true })).toBeVisible();
    await expect(dialog.getByText(firstTag, { exact: true })).toHaveCount(0);
    await expect(dialog.getByText('Remove checklist item', { exact: true })).toHaveCount(0);
    await expect(dialog.getByText('New checklist item', { exact: true })).toBeVisible();
    await expect(dialog.locator('#checklist-item-0')).not.toBeChecked();
});

for (const timezoneId of ['Pacific/Kiritimati', 'America/Los_Angeles']) {
    test.describe(`task dates in ${timezoneId}`, () => {
        test.use({ timezoneId });
        test('local dates and times survive save and reopen; explicit clears persist with numeric zero', async ({ page, request }) => {
            const { user, project } = await workspace(request);
            await enter(page, user, 'planner');
            let dialog = await openNew(page, 'planner');
            const title = `Local calendar ${timezoneId} ${Date.now()}`;
            await dialog.locator('input[type="text"]').first().fill(title);
            for (const [id, value] of [['deadline', '12/12/2026'], ['planned-start', '08/12/2026 10:30'], ['planned-finish', '09/12/2026 12:45']]) {
                await dialog.locator(`#task-${id}`).fill(value);
                await dialog.locator(`#task-${id}`).press('Tab');
            }
            await dialog.locator('#task-estimated-effort').fill('0');
            await dialog.getByRole('button', { name: /Pianificazione avanzata|Advanced Planning/ }).click();
            for (const [id, value] of [['actual-start', '08/12/2026'], ['actual-end', '09/12/2026'], ['estimated-hours', '0'], ['actual-hours', '0']]) {
                await dialog.locator(`#task-${id}`).fill(value);
                await dialog.locator(`#task-${id}`).press('Tab');
            }
            await saveButton(dialog).click();
            await expect(dialog).toHaveCount(0);
            await expect(page.getByText('12/12/2026', { exact: true })).toBeVisible();
            const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
            let saved = (await (await request.get(base)).json())[0];
            expect(saved).toMatchObject({ deadline: '2026-12-12', plannedStart: '2026-12-08T10:30:00', plannedFinish: '2026-12-09T12:45:00', actualStart: '2026-12-08', actualEnd: '2026-12-09', estimatedEffort: 0, estimatedEffortHours: 0, actualEffortHours: 0 });
            await page.getByText(title, { exact: true }).click();
            dialog = page.locator('.modal-content');
            for (const [id, value] of [['deadline', '12/12/2026'], ['planned-start', '08/12/2026 10:30'], ['planned-finish', '09/12/2026 12:45'], ['actual-start', '08/12/2026'], ['actual-end', '09/12/2026'], ['estimated-effort', '0'], ['estimated-hours', '0'], ['actual-hours', '0']]) {
                await expect(dialog.locator(`#task-${id}`)).toHaveValue(value);
                await dialog.locator(`#task-${id}`).fill('');
                await dialog.locator(`#task-${id}`).press('Tab');
            }
            // Clearing dates can trigger effort auto-calculation; clear all scheduling inputs together.
            await dialog.locator('#task-estimated-effort').fill('');
            await saveButton(dialog).click();
            await expect(dialog).toHaveCount(0);
            saved = (await (await request.get(base)).json())[0];
            for (const field of ['deadline', 'plannedStart', 'plannedFinish', 'actualStart', 'actualEnd', 'estimatedEffort', 'estimatedEffortHours', 'actualEffortHours']) expect(saved[field]).toBeNull();
            await page.getByText(title, { exact: true }).click();
            dialog = page.locator('.modal-content');
            for (const id of ['deadline', 'planned-start', 'planned-finish', 'actual-start', 'actual-end', 'estimated-effort', 'estimated-hours', 'actual-hours']) await expect(dialog.locator(`#task-${id}`)).toHaveValue('');
        });
    });
}

test('late member metadata does not overwrite the owner selected by the user', async ({ page, request }) => {
    const { user } = await workspace(request);
    let release, received;
    const pending = new Promise(resolve => { release = resolve; });
    const started = new Promise(resolve => { received = resolve; });
    await enter(page, user, 'planner');
    await page.route(url => /\/projects\/[^/]+\/members$/.test(url.pathname), async route => {
        received();
        await pending;
        return route.continue();
    });
    try {
        const dialog = await openNew(page, 'planner');
        await started;
        await dialog.locator('input[type="text"]').first().fill('Draft remains after delayed member metadata');
        await dialog.locator('select').nth(2).selectOption('');
        const response = page.waitForResponse(item => /\/projects\/[^/]+\/members$/.test(new URL(item.url()).pathname));
        release();
        await response;
        await expect(dialog.locator('select').nth(2).locator(`option[value="${user.id}"]`)).toHaveCount(1);
        await expect(dialog.locator('select').nth(2)).toHaveValue('');
        await expect(dialog.locator('input[type="text"]').first()).toHaveValue('Draft remains after delayed member metadata');
    } finally { release(); }
});

test('a scheduling constraint rejects an impossible clear without closing or discarding the draft', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const created = await request.post(base, { data: { title: 'Scheduled task clear validation', plannedStart: '2026-12-08T09:00:00', estimatedEffort: 480 } });
    expect(created.status()).toBe(201);
    const original = await created.json();
    await enter(page, user, 'planner');
    await page.getByText(original.title, { exact: true }).click();
    const dialog = page.locator('.modal-content');
    await dialog.locator('input[type="text"]').first().fill('Keep this draft after rejected schedule');
    await dialog.locator('#task-planned-finish').fill('');
    await dialog.locator('#task-planned-finish').press('Tab');
    const rejected = page.waitForResponse(response => new URL(response.url()).pathname === `${new URL(base).pathname}/${original.id}` && response.request().method() === 'PUT');
    await saveButton(dialog).click();
    expect((await rejected).status()).toBe(400);
    await expect(dialog.getByRole('alert')).toBeVisible();
    await expect(dialog.locator('input[type="text"]').first()).toHaveValue('Keep this draft after rejected schedule');
    await expect(dialog.locator('#task-planned-finish')).toHaveValue('');
    await expect(taskToast(page)).toHaveCount(0);
    const unchanged = await (await request.get(`${base}/${original.id}`)).json();
    expect(unchanged).toMatchObject({ title: original.title, plannedFinish: original.plannedFinish });
    for (const id of ['planned-start', 'planned-finish', 'estimated-effort']) {
        await dialog.locator(`#task-${id}`).fill('');
        await dialog.locator(`#task-${id}`).press('Tab');
    }
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    await expect(taskToast(page)).toHaveCount(1);
    expect(await (await request.get(`${base}/${original.id}`)).json()).toMatchObject({ title: 'Keep this draft after rejected schedule', plannedStart: null, plannedFinish: null, estimatedEffort: null });
});

test('all remaining editor fields map to persisted task data and empty markdown does not revive legacy notes', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    const statuses = await (await request.get(`${api}/task-statuses`)).json();
    const priorities = await (await request.get(`${api}/task-priorities`)).json();
    expect(statuses.length).toBeGreaterThan(1);
    expect(priorities.length).toBeGreaterThan(1);
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const created = await request.post(base, { data: {
        title: 'Complete editor field mapping', description: 'Original description', notes: 'Legacy notes remain separate', markdownNotes: '# Existing markdown',
        assignedToId: user.id, owner: user.displayName, statusId: statuses[0].id, priorityId: priorities[0].id,
        planningEnabled: true, financeEnabled: true, phaseId: 'existing-phase', deliverableId: 'existing-deliverable', stakeholderId: 'existing-stakeholder', fundingContext: 'Original funding context'
    } });
    expect(created.status()).toBe(201);
    const original = await created.json();
    await enter(page, user, 'planner');
    await page.getByText(original.title, { exact: true }).click();
    let dialog = page.locator('.modal-content');
    await dialog.locator('input[type="text"]').first().fill('Mapped task updated');
    await dialog.locator('textarea').first().fill('Updated description');
    await dialog.locator('select').nth(0).selectOption(statuses[1].id);
    await dialog.locator('select').nth(1).selectOption(priorities[1].id);
    await dialog.locator('select').nth(2).selectOption('');
    await dialog.locator('select').nth(3).selectOption('REVIEW_TASK');
    await dialog.getByPlaceholder(/Scrivi le tue note in Markdown|Write your notes in Markdown/).fill('');
    await dialog.getByPlaceholder(/ID deliverable collegato|Linked deliverable ID/).fill('');
    await dialog.getByPlaceholder(/ID stakeholder collegato|Linked stakeholder ID/).fill('');
    await dialog.getByPlaceholder(/Grant XYZ/).fill('');
    await dialog.getByRole('button', { name: /Contesto finanziario|Finance Context/ }).click();
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    const stored = await (await request.get(`${base}/${original.id}`)).json();
    expect(stored).toMatchObject({
        title: 'Mapped task updated', description: 'Updated description', statusId: statuses[1].id, priorityId: priorities[1].id,
        assignedToId: null, owner: '', type: 'REVIEW_TASK', markdownNotes: '', notes: 'Legacy notes remain separate', planningEnabled: true, financeEnabled: false,
        phaseId: 'existing-phase', deliverableId: null, stakeholderId: null, fundingContext: ''
    });
    await page.getByText('Mapped task updated', { exact: true }).click();
    dialog = page.locator('.modal-content');
    await expect(dialog.getByPlaceholder(/Scrivi le tue note in Markdown|Write your notes in Markdown/)).toHaveValue('');
    await expect(dialog.locator('select').nth(2)).toHaveValue('');
    await expect(dialog.locator('select').nth(3)).toHaveValue('REVIEW_TASK');
    await expect(dialog.getByPlaceholder(/ID deliverable collegato|Linked deliverable ID/)).toHaveValue('');
    await expect(dialog.getByPlaceholder(/ID stakeholder collegato|Linked stakeholder ID/)).toHaveValue('');
    await expect(dialog.getByRole('button', { name: /Contesto finanziario|Finance Context/ })).toHaveAttribute('aria-expanded', 'false');
});

test('editing from Gantt loads the complete task and does not persist inferred chart dates or erase omitted fields', async ({ page, request }) => {
    const { user, project } = await workspace(request);
    const headers = { 'X-User-Id': user.id };
    const tagResponse = await request.post(`${api}/tags`, { headers, data: { name: `gantt-preserved-tag-${Date.now()}`, color: '#3498db' } });
    expect(tagResponse.status()).toBe(201);
    const tag = await tagResponse.json();
    const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const created = await request.post(base, { data: {
        title: 'Gantt complete editor task', description: 'Preserve full description', markdownNotes: '# Preserve markdown', owner: user.displayName, assignedToId: user.id,
        planningEnabled: true, financeEnabled: true, phaseId: 'phase-preserved', deliverableId: 'deliverable-preserved', stakeholderId: 'stakeholder-preserved', fundingContext: 'Funding preserved',
        estimatedEffortHours: 3.5, actualEffortHours: 1, tagIds: [tag.id]
    } });
    expect(created.status()).toBe(201);
    const original = await created.json();
    expect((await request.post(`${base}/${original.id}/checklist`, { data: { text: 'Checklist preserved', sortOrder: 0 } })).status()).toBe(201);
    await enter(page, user, 'gantt');
    await page.locator('.gantt .bar-wrapper .bar').first().dblclick();
    const dialog = page.locator('.modal-content');
    await expect(dialog).toBeVisible();
    await expect(dialog.locator('textarea').first()).toHaveValue('Preserve full description');
    await expect(dialog.getByPlaceholder(/Scrivi le tue note in Markdown|Write your notes in Markdown/)).toHaveValue('# Preserve markdown');
    await expect(dialog.getByText(tag.name, { exact: true })).toBeVisible();
    await expect(dialog.getByText('Checklist preserved', { exact: true })).toBeVisible();
    await expect(dialog.locator('#task-planned-start')).toHaveValue('');
    await expect(dialog.locator('#task-planned-finish')).toHaveValue('');
    await dialog.locator('input[type="text"]').first().fill('Gantt title changed without data loss');
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    const stored = await (await request.get(`${base}/${original.id}`)).json();
    expect(stored).toMatchObject({
        title: 'Gantt title changed without data loss', description: 'Preserve full description', markdownNotes: '# Preserve markdown', assignedToId: user.id,
        planningEnabled: true, financeEnabled: true, phaseId: 'phase-preserved', deliverableId: 'deliverable-preserved', stakeholderId: 'stakeholder-preserved', fundingContext: 'Funding preserved',
        estimatedEffortHours: 3.5, actualEffortHours: 1, plannedStart: null, plannedFinish: null,
        tags: [{ id: tag.id, name: tag.name }], checklistItems: [{ text: 'Checklist preserved' }]
    });
});

for (const context of ['project', 'existing task']) {
    test(`${context}: attachment queue preserves failed files and recovers a lost acknowledgement with one resource and notification`, async ({ page, request }) => {
        const { user, project } = await workspace(request);
        const colleagueResponse = await request.post(`${api}/users`, { data: { username: `panel-recipient-${Date.now()}`, displayName: 'Panel Recipient', password: 'Recovery123!' } });
        expect(colleagueResponse.status()).toBe(201);
        const colleague = await colleagueResponse.json();
        expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/members`, { data: { userId: colleague.id, role: 'EDITOR' } })).status()).toBe(200);
        const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
        const created = await request.post(base, { data: { title: `Panel task ${context}` } });
        expect(created.status()).toBe(201);
        const task = await created.json();
        const isTask = context === 'existing task';
        await enter(page, user, isTask ? 'planner' : 'dashboard');
        let panel, dialog;
        if (isTask) {
            await page.getByText(task.title, { exact: true }).click();
            dialog = page.locator('.modal-content');
            await dialog.locator('input[type="text"]').first().fill('Editor draft survives attachment failures');
            panel = dialog.locator('.lp-attachments');
        } else {
            await page.locator('.card select').filter({ has: page.locator(`option[value="${project.id}"]`) }).selectOption(project.id);
            panel = page.getByTestId('project-files-card').locator('.lp-attachments');
        }
        const endpoint = isTask ? `/api/tasks/${task.id}/assets` : `/api/projects/${project.id}/assets`;
        let release, received;
        const pending = new Promise(resolve => { release = resolve; });
        const started = new Promise(resolve => { received = resolve; });
        const attempts = [];
        await page.route(url => url.pathname === endpoint, async route => {
            if (route.request().method() !== 'POST') return route.continue();
            attempts.push(route.request().headers()['idempotency-key']);
            if (attempts.length === 1) {
                received();
                await pending;
                return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Attachment rejected' }) });
            }
            if (attempts.length === 2) {
                const committed = await route.fetch();
                expect(committed.status()).toBe(201);
                return route.abort('failed');
            }
            return route.continue();
        });
        try {
            await panel.getByTestId('attachments-input').setInputFiles({ name: 'recover-panel.txt', mimeType: 'text/plain', buffer: Buffer.from('Same logical file operation') });
            await started;
            if (isTask) {
                await expect(dialog.getByRole('button', { name: 'Chiudi', exact: true })).toBeDisabled();
                await expect(saveButton(dialog)).toBeDisabled();
                await page.keyboard.press('Escape');
                await expect(dialog).toBeVisible();
            }
            release();
            const queue = panel.getByTestId('pending-attachments');
            await expect(queue.getByRole('alert')).toContainText('Attachment rejected');
            expect(await (await request.get(`http://127.0.0.1:8080${endpoint}`, { headers: { 'X-User-Id': user.id } })).json()).toHaveLength(0);
            const retry = queue.getByRole('button', { name: /Riprova recover-panel.txt|Retry recover-panel.txt/ });
            await expect(retry).toBeEnabled();
            if (isTask) {
                await expect(saveButton(dialog)).toBeDisabled();
                await expect(dialog.locator('input[type="text"]').first()).toHaveValue('Editor draft survives attachment failures');
            }
            await retry.click();
            await expect.poll(() => attempts.length).toBe(2);
            await expect(retry).toBeEnabled();
            await expect(queue.getByRole('alert')).toBeVisible();
            expect(await (await request.get(`http://127.0.0.1:8080${endpoint}`, { headers: { 'X-User-Id': user.id } })).json()).toHaveLength(1);
            await retry.click();
            await expect(queue).toHaveCount(0);
            await expect(panel.getByTestId('attachments-list').getByText('recover-panel.txt', { exact: true })).toBeVisible();
            const stored = await (await request.get(`http://127.0.0.1:8080${endpoint}`, { headers: { 'X-User-Id': user.id } })).json();
            expect(stored).toHaveLength(1);
            expect(attempts).toHaveLength(3);
            expect(attempts[0]).toMatch(/^[0-9a-f-]{36}$/);
            expect(new Set(attempts).size).toBe(1);
            const notifications = await (await request.get(`${api}/notifications/unread`, { headers: { 'X-User-Id': colleague.id } })).json();
            expect(notifications.filter(item => item.type === 'FILE_ADDED' && item.referenceId === (isTask ? task.id : project.id))).toHaveLength(1);
            if (isTask) {
                await expect(saveButton(dialog)).toBeEnabled();
                await saveButton(dialog).click();
                await expect(dialog).toHaveCount(0);
                expect(await (await request.get(`${base}/${task.id}`)).json()).toMatchObject({ title: 'Editor draft survives attachment failures' });
            }
        } finally { release(); }
    });
}

for (const scenario of ['existing task', 'partially created task', 'recovered task creation', 'uncertain task update']) {
    test(`${scenario}: clear uses the last confirmed task after a later checklist failure`, async ({ page, request }) => {
        const { user, project } = await workspace(request);
        const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
        const originalTitle = `Confirmed baseline ${scenario}`;
        const existing = scenario === 'existing task' || scenario === 'uncertain task update';
        if (existing) {
            const created = await request.post(base, { data: { title: originalTitle } });
            expect(created.status()).toBe(201);
            expect((await created.json()).deadline).toBeNull();
        }
        await enter(page, user, 'planner');
        let dialog;
        if (existing) {
            await page.getByText(originalTitle, { exact: true }).click();
            dialog = page.locator('.modal-content');
        } else {
            dialog = await openNew(page, 'planner');
            await dialog.locator('input[type="text"]').first().fill(originalTitle);
        }
        await addChecklist(dialog, 'Checklist postponed until final save');
        let failures = scenario === 'uncertain task update' ? 0 : scenario === 'partially created task' ? 2 : 1;
        await page.route(url => /\/tasks\/[^/]+\/checklist$/.test(url.pathname), async route => {
            if (route.request().method() !== 'POST' || failures-- <= 0) return route.continue();
            return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Checklist temporarily rejected' }) });
        });
        if (scenario === 'recovered task creation') {
            let lost = false;
            await page.route(url => url.pathname === new URL(base).pathname, async route => {
                if (route.request().method() !== 'POST' || lost) return route.continue();
                lost = true;
                const committed = await route.fetch();
                expect(committed.status()).toBe(201);
                return route.abort('failed');
            });
        }
        if (scenario === 'uncertain task update') {
            let lost = false;
            await page.route(url => url.pathname.startsWith(`${new URL(base).pathname}/`) && !url.pathname.endsWith('/checklist'), async route => {
                if (route.request().method() !== 'PUT' || lost) return route.continue();
                lost = true;
                const committed = await route.fetch();
                expect(committed.status()).toBe(200);
                return route.abort('failed');
            });
        }
        if (!existing) {
            await saveButton(dialog).click();
            await expect(dialog.getByRole('alert')).toBeVisible();
            await expect(saveButton(dialog)).toBeEnabled();
            const first = await (await request.get(base)).json();
            expect(first).toHaveLength(1);
            expect(first[0].deadline).toBeNull();
        }
        await dialog.locator('#task-deadline').fill('12/12/2026');
        await dialog.locator('#task-deadline').press('Tab');
        await saveButton(dialog).click();
        if (scenario === 'uncertain task update') await expect(dialog.getByRole('alert')).toBeVisible();
        else await expect(dialog.getByRole('alert')).toContainText('Checklist temporarily rejected');
        await expect(saveButton(dialog)).toBeEnabled();
        const intermediate = await (await request.get(base)).json();
        expect(intermediate).toHaveLength(1);
        expect(intermediate[0].deadline).toBe('2026-12-12');
        await expect(taskToast(page)).toHaveCount(0);

        await dialog.locator('#task-deadline').fill('');
        await dialog.locator('#task-deadline').press('Tab');
        if (scenario === 'uncertain task update') {
            let rejected = false;
            await page.route(url => url.pathname === `${new URL(base).pathname}/${intermediate[0].id}`, route => {
                if (route.request().method() !== 'GET' || rejected) return route.fallback();
                rejected = true;
                return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Reconciliation unavailable' }) });
            });
            await saveButton(dialog).click();
            await expect(dialog.getByRole('alert')).toContainText('Reconciliation unavailable');
            await expect(dialog.locator('#task-deadline')).toHaveValue('');
            await expect(taskToast(page)).toHaveCount(0);
            expect((await (await request.get(`${base}/${intermediate[0].id}`)).json()).deadline).toBe('2026-12-12');
        }
        const updatedResponse = page.waitForResponse(response => new URL(response.url()).pathname === `${new URL(base).pathname}/${intermediate[0].id}` && response.request().method() === 'PUT');
        await saveButton(dialog).click();
        const updated = await updatedResponse;
        expect(updated.status()).toBe(200);
        expect(updated.request().headers()['x-librepm-clear-fields'].split(',')).toContain('deadline');
        await expect(dialog).toHaveCount(0);
        await expect(taskToast(page)).toHaveCount(1);
        const final = await (await request.get(base)).json();
        expect(final).toHaveLength(1);
        expect(final[0]).toMatchObject({ id: intermediate[0].id, deadline: null, checklistItems: [{ text: 'Checklist postponed until final save' }] });
        await page.getByText(originalTitle, { exact: true }).click();
        await expect(page.locator('#task-deadline')).toHaveValue('');
    });
}

test('a collaborator preserves an existing owner tag while editing and can replace it with their own tag', async ({ page, request }) => {
    const { user: owner, project } = await workspace(request);
    const createdCollaborator = await request.post(`${api}/users`, { data: { username: `tag-collaborator-${Date.now()}`, displayName: 'Tag Collaborator', password: 'Recovery123!' } });
    expect(createdCollaborator.status()).toBe(201);
    const collaborator = await createdCollaborator.json();
    expect((await request.post(`${api}/users/${owner.id}/projects/${project.id}/members`, { data: { userId: collaborator.id, role: 'EDITOR' } })).status()).toBe(200);
    const ownerTagResponse = await request.post(`${api}/tags`, { headers: { 'X-User-Id': owner.id }, data: { name: `owner-task-tag-${Date.now()}`, color: '#3498db' } });
    expect(ownerTagResponse.status()).toBe(201);
    const ownerTag = await ownerTagResponse.json();
    const ownTagResponse = await request.post(`${api}/tags`, { headers: { 'X-User-Id': collaborator.id }, data: { name: `collaborator-task-tag-${Date.now()}`, color: '#16a085' } });
    expect(ownTagResponse.status()).toBe(201);
    const ownTag = await ownTagResponse.json();
    const createdTask = await request.post(`${api}/users/${owner.id}/projects/${project.id}/tasks`, { data: { title: 'Shared task with owner tag', tagIds: [ownerTag.id] } });
    expect(createdTask.status()).toBe(201);
    const task = await createdTask.json();
    const collaboratorTaskUrl = `${api}/users/${collaborator.id}/projects/${project.id}/tasks/${task.id}`;
    await enter(page, collaborator, 'planner');
    await page.getByText(task.title, { exact: true }).click();
    let dialog = page.locator('.modal-content');
    await expect(dialog.getByText(ownerTag.name, { exact: true })).toBeVisible();
    await dialog.locator('input[type="text"]').first().fill('Collaborator edited title with owner tag preserved');
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    let storedResponse = await request.get(collaboratorTaskUrl);
    expect(storedResponse.status()).toBe(200);
    let stored = await storedResponse.json();
    expect(stored.tags).toMatchObject([{ id: ownerTag.id, name: ownerTag.name, ownerId: owner.id }]);
    expect(stored.title).toBe('Collaborator edited title with owner tag preserved');

    await page.getByText(stored.title, { exact: true }).click();
    dialog = page.locator('.modal-content');
    await dialog.getByRole('button', { name: `Rimuovi ${ownerTag.name}`, exact: true }).click();
    await addTag(dialog, ownTag.name);
    await saveButton(dialog).click();
    await expect(dialog).toHaveCount(0);
    storedResponse = await request.get(collaboratorTaskUrl);
    expect(storedResponse.status()).toBe(200);
    stored = await storedResponse.json();
    expect(stored.tags).toMatchObject([{ id: ownTag.id, name: ownTag.name, ownerId: collaborator.id, color: '#16a085' }]);
    expect(stored.tags).toHaveLength(1);
    const ownerTagsResponse = await request.get(`${api}/tags`, { headers: { 'X-User-Id': owner.id } });
    expect(ownerTagsResponse.status()).toBe(200);
    expect(await ownerTagsResponse.json()).toEqual(expect.arrayContaining([expect.objectContaining({ id: ownerTag.id, ownerId: owner.id })]));
    await page.getByText(stored.title, { exact: true }).click();
    dialog = page.locator('.modal-content');
    await expect(dialog.getByText(ownTag.name, { exact: true })).toBeVisible();
    await expect(dialog.getByText(ownerTag.name, { exact: true })).toHaveCount(0);
});

for (const outcome of ['permanent rejection', 'lost acknowledgement']) {
    test(`discard attachment after ${outcome} preserves the task draft and never deletes a committed file`, async ({ page, request }) => {
        const { user, project } = await workspace(request);
        const createdRecipient = await request.post(`${api}/users`, { data: { username: `discard-recipient-${Date.now()}`, displayName: 'Discard Recipient', password: 'Recovery123!' } });
        expect(createdRecipient.status()).toBe(201);
        const recipient = await createdRecipient.json();
        expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/members`, { data: { userId: recipient.id, role: 'EDITOR' } })).status()).toBe(200);
        const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
        const created = await request.post(base, { data: { title: `Task before attachment ${outcome}` } });
        expect(created.status()).toBe(201);
        const task = await created.json();
        await enter(page, user, 'planner');
        await page.getByText(task.title, { exact: true }).click();
        const dialog = page.locator('.modal-content');
        const panel = dialog.locator('.lp-attachments');
        const revisedTitle = `Preserved draft after ${outcome}`;
        const revisedDescription = 'Task changes must survive discarding a pending upload.';
        await dialog.locator('input[type="text"]').first().fill(revisedTitle);
        await dialog.locator('textarea').first().fill(revisedDescription);
        const endpoint = `/api/tasks/${task.id}/assets`;
        const assetUrl = `http://127.0.0.1:8080${endpoint}`;
        const headers = { 'X-User-Id': user.id };
        const fileName = outcome === 'permanent rejection' ? 'rejected-file.exe' : 'committed-before-discard.txt';
        const bytes = 'File already received must remain unchanged.';
        let release, received, uploads = 0;
        const pending = new Promise(resolve => { release = resolve; });
        const started = new Promise(resolve => { received = resolve; });
        const deletes = [];
        page.on('request', req => { if (req.method() === 'DELETE' && /\/api\/assets\//.test(req.url())) deletes.push(req.url()); });
        await page.route(url => url.pathname === endpoint, async route => {
            if (route.request().method() !== 'POST') return route.continue();
            uploads++;
            received();
            if (outcome === 'permanent rejection') {
                await pending;
                return route.fulfill({ status: 415, contentType: 'application/json', body: JSON.stringify({ message: 'Unsupported attachment type' }) });
            }
            const committed = await route.fetch();
            expect(committed.status()).toBe(201);
            return route.abort('failed');
        });
        try {
            await panel.getByTestId('attachments-input').setInputFiles({ name: fileName, mimeType: 'text/plain', buffer: Buffer.from(bytes) });
            await started;
            const queue = panel.getByTestId('pending-attachments');
            const discard = queue.getByRole('button', { name: `Scarta caricamento ${fileName}`, exact: true });
            if (outcome === 'permanent rejection') {
                await expect(queue).toHaveCount(0);
                await expect(panel.getByText(fileName, { exact: true })).toHaveCount(0);
                await expect(panel.getByRole('status')).toHaveText('Caricamento...');
                await expect(panel.getByRole('button', { name: 'Caricamento...', exact: true })).toBeDisabled();
                release();
                await expect(queue.getByRole('alert')).toContainText('Unsupported attachment type');
            } else await expect(queue.getByRole('alert')).toBeVisible();
            await expect(discard).toBeEnabled();
            await expect(saveButton(dialog)).toBeDisabled();
            await expect(queue.getByText('Scartare elimina solo il caricamento in attesa. I file già ricevuti restano sul server.', { exact: true })).toBeVisible();
            const beforeDiscard = await (await request.get(assetUrl, { headers })).json();
            expect(beforeDiscard).toHaveLength(outcome === 'permanent rejection' ? 0 : 1);
            if (outcome === 'permanent rejection') {
                // A failed refresh must not keep the unrelated task draft trapped in the editor.
                await page.route(url => url.pathname === endpoint, route => route.request().method() === 'GET'
                    ? route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Attachment list unavailable' }) })
                    : route.fallback());
            }
            const refreshed = page.waitForResponse(response => new URL(response.url()).pathname === endpoint && response.request().method() === 'GET');
            await discard.click();
            expect((await refreshed).status()).toBe(outcome === 'permanent rejection' ? 503 : 200);
            await expect(queue).toHaveCount(0);
            await expect(saveButton(dialog)).toBeEnabled();
            await expect(dialog.locator('input[type="text"]').first()).toHaveValue(revisedTitle);
            await expect(dialog.locator('textarea').first()).toHaveValue(revisedDescription);
            if (outcome === 'permanent rejection') await expect(panel.locator('.lp-attachments__empty.text-danger')).toBeVisible();
            else await expect(panel.getByTestId('attachments-list').getByText(fileName, { exact: true })).toBeVisible();
            await saveButton(dialog).click();
            await expect(dialog).toHaveCount(0);
            await expect(taskToast(page)).toHaveCount(1);
            const storedTasks = await (await request.get(base)).json();
            expect(storedTasks).toHaveLength(1);
            expect(storedTasks[0]).toMatchObject({ id: task.id, title: revisedTitle, description: revisedDescription });
            const afterDiscard = await (await request.get(assetUrl, { headers })).json();
            expect(afterDiscard.map(asset => asset.id)).toEqual(beforeDiscard.map(asset => asset.id));
            expect(uploads).toBe(1);
            expect(deletes).toEqual([]);
            const notices = await (await request.get(`${api}/notifications/unread`, { headers: { 'X-User-Id': recipient.id } })).json();
            expect(notices.filter(notice => notice.type === 'FILE_ADDED' && notice.referenceId === task.id)).toHaveLength(outcome === 'permanent rejection' ? 0 : 1);
            if (outcome === 'lost acknowledgement') {
                const downloaded = await request.get(`${api}/assets/${afterDiscard[0].id}/download`, { headers });
                expect(downloaded.status()).toBe(200);
                expect((await downloaded.body()).toString('utf8')).toBe(bytes);
            }
        } finally { release(); }
    });
}

for (const field of ['task description', 'checklist item']) {
    test(`a real validation rejection of ${field} releases only its rejected snapshot so the corrected draft can be saved`, async ({ page, request }) => {
        const { user, project } = await workspace(request);
        const createdRecipient = await request.post(`${api}/users`, { data: { username: `validation-recipient-${Date.now()}`, displayName: 'Validation Recipient', password: 'Recovery123!' } });
        expect(createdRecipient.status()).toBe(201);
        const recipient = await createdRecipient.json();
        expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/members`, { data: { userId: recipient.id, role: 'EDITOR' } })).status()).toBe(200);
        const base = `${api}/users/${user.id}/projects/${project.id}/tasks`;
        expect(await (await request.get(base)).json()).toHaveLength(0);
        await enter(page, user, 'planner');
        const dialog = await openNew(page, 'planner');
        const title = `Recover validation for ${field}`;
        await dialog.locator('input[type="text"]').first().fill(title);
        await expect(dialog.locator('select').nth(2).locator(`option[value="${recipient.id}"]`)).toHaveCount(1);
        await dialog.locator('select').nth(2).selectOption(recipient.id);
        const invalid = field === 'task description' ? 'd'.repeat(5001) : `${'v '.repeat(500)}x`;
        const valid = field === 'task description' ? 'Corrected description survives backend validation.' : 'Corrected checklist item';
        if (field === 'task description') {
            await dialog.locator('textarea').first().fill(invalid);
            await expect(dialog.locator('textarea').first()).toHaveValue(invalid);
        } else {
            await dialog.locator('textarea').first().fill('Keep this task draft while correcting the checklist.');
            await addChecklist(dialog, invalid);
        }
        const attempts = [];
        let taskPosts = 0;
        page.on('request', req => {
            if (req.method() !== 'POST') return;
            const path = new URL(req.url()).pathname;
            if (path === new URL(base).pathname) taskPosts++;
            if ((field === 'task description' && path === new URL(base).pathname) || (field === 'checklist item' && path.startsWith(`${new URL(base).pathname}/`) && path.endsWith('/checklist'))) {
                attempts.push({ key: req.headers()['idempotency-key'], body: req.postDataJSON() });
            }
        });
        const rejected = page.waitForResponse(response => response.request().method() === 'POST' && response.status() === 400 && (field === 'task description'
            ? new URL(response.url()).pathname === new URL(base).pathname
            : new URL(response.url()).pathname.startsWith(`${new URL(base).pathname}/`) && response.url().endsWith('/checklist')));
        await saveButton(dialog).click();
        const validation = await rejected;
        const rejection = await validation.json();
        expect(rejection.error).toBe('VALIDATION_ERROR');
        expect(rejection.details.fields[field === 'task description' ? 'description' : 'text']).toBeTruthy();
        await expect(dialog.getByRole('alert')).toBeVisible();
        await expect(saveButton(dialog)).toBeEnabled();
        await expect(taskToast(page)).toHaveCount(0);
        const partial = await (await request.get(base)).json();
        expect(partial).toHaveLength(field === 'task description' ? 0 : 1);
        if (field === 'checklist item') expect(partial[0].checklistItems).toHaveLength(0);

        if (field === 'task description') await dialog.locator('textarea').first().fill(valid);
        else {
            await dialog.getByRole('button', { name: `Rimuovi ${invalid}`, exact: true }).click();
            await expect(dialog.getByText(invalid, { exact: true })).toHaveCount(0);
            await addChecklist(dialog, valid);
        }
        await saveButton(dialog).click();
        await expect(dialog).toHaveCount(0);
        await expect(taskToast(page)).toHaveCount(1);
        const tasks = await (await request.get(base)).json();
        expect(tasks).toHaveLength(1);
        expect(tasks[0]).toMatchObject({ title, assignedToId: recipient.id });
        if (field === 'task description') expect(tasks[0].description).toBe(valid);
        else {
            expect(tasks[0].id).toBe(partial[0].id);
            expect(tasks[0].description).toBe('Keep this task draft while correcting the checklist.');
            expect(tasks[0].checklistItems).toMatchObject([{ text: valid, done: false, sortOrder: 0 }]);
        }
        expect(taskPosts).toBe(field === 'task description' ? 2 : 1);
        expect(attempts).toHaveLength(2);
        expect(attempts[0].key).toMatch(/^[0-9a-f-]{36}$/);
        expect(attempts[1].key).toMatch(/^[0-9a-f-]{36}$/);
        expect(attempts[1].key).not.toBe(attempts[0].key);
        expect(attempts[0].body[field === 'task description' ? 'description' : 'text']).toBe(invalid);
        expect(attempts[1].body[field === 'task description' ? 'description' : 'text']).toBe(valid);
        const notices = await (await request.get(`${api}/notifications/unread`, { headers: { 'X-User-Id': recipient.id } })).json();
        expect(notices.filter(notice => notice.type === 'TASK_ASSIGNED' && notice.referenceId === tasks[0].id)).toHaveLength(1);
        await page.getByText(title, { exact: true }).click();
        if (field === 'task description') await expect(page.locator('.modal-content').locator('textarea').first()).toHaveValue(valid);
        else await expect(page.locator('.modal-content').getByText(valid, { exact: true })).toBeVisible();
    });
}
