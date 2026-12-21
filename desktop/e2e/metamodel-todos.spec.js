import { test, expect } from '@playwright/test';

// Sprint 01: schema-driven task validation, template initial status and the task list fix,
// exercised through the real renderer and backend.
const api = 'http://127.0.0.1:8080/api';

async function workspace(request, prefix) {
    const created = await request.post(`${api}/users`, { data: { username: `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`, displayName: 'Sprint 01', password: 'Sprint01Pass!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const result = await request.post(`${api}/users/${user.id}/projects`, { data: { name: `${prefix} workspace` } });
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

test('task title limit comes from the schema and blocks the request before it leaves the renderer', async ({ page, request }) => {
    const { user, project } = await workspace(request, 'schema-title');
    await enter(page, user, 'planner');
    const endpoint = `/api/users/${user.id}/projects/${project.id}/tasks`;
    let posts = 0;
    page.on('request', req => { if (req.method() === 'POST' && new URL(req.url()).pathname === endpoint) posts++; });

    await page.locator('.jl-header-actions .btn-primary').click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    const title = dialog.getByRole('textbox', { name: 'Titolo', exact: true });
    await title.fill('x'.repeat(501));
    await dialog.getByRole('button', { name: /Crea task|Create Task|Crea attività/ }).click();
    await expect(title).toHaveAttribute('aria-invalid', 'true');
    await expect(title).toHaveAccessibleDescription('Il titolo non può superare i 500 caratteri');
    expect(posts).toBe(0);

    await title.fill('x'.repeat(500));
    await dialog.getByRole('button', { name: /Crea task|Create Task|Crea attività/ }).click();
    await expect(dialog).toHaveCount(0);
    expect(posts).toBe(1);
    const listed = await (await request.get(`${api}${endpoint.slice(4)}`)).json();
    expect(listed.map(task => task.title)).toContain('x'.repeat(500));
});

test('template instantiation applies the chosen initial status and lists tasks without priority', async ({ page, request }) => {
    const { user } = await workspace(request, 'template-status');
    const name = `Sprint 01 template ${Date.now()}`;
    const blueprint = { phases: [{ name: 'Fase uno', tasks: [{ title: 'Senza priorità' }, { title: 'Seconda attività' }] }] };
    const template = await request.post(`${api}/templates`, { data: { name, structureJson: JSON.stringify(blueprint) } });
    expect(template.status()).toBe(201);

    await enter(page, user, 'templates');
    await page.locator('.template-card').filter({ hasText: name }).getByRole('button').click();
    const dialog = page.getByRole('dialog', { name: `Usa template: ${name}` });
    await expect(dialog).toBeVisible();
    const projectName = `Da modello ${Date.now()}`;
    await dialog.getByLabel('Nome progetto').fill(projectName);
    await dialog.getByLabel('Stato iniziale delle attività').selectOption({ label: 'In corso' });
    const created = page.waitForResponse(res => res.url().includes('/projects/from-template/') && res.request().method() === 'POST');
    await dialog.getByRole('button', { name: 'Crea progetto' }).click();
    const response = await created;
    expect(response.status()).toBe(201);
    const project = await response.json();

    const tasks = await (await request.get(`${api}/users/${user.id}/projects/${project.id}/tasks`)).json();
    expect(tasks.map(task => task.title).sort()).toEqual(['Fase uno', 'Seconda attività', 'Senza priorità']);
    expect(new Set(tasks.map(task => task.statusName))).toEqual(new Set(['IN_PROGRESS']));
    expect(tasks.every(task => !task.priorityName)).toBe(true);

    await page.locator('[data-page="planner"]').click();
    await expect(page.getByText('Senza priorità')).toBeVisible();
    await expect(page.getByText('Seconda attività')).toBeVisible();
});

test('modal dialogs are named, keep Tab inside and give focus back to the opener', async ({ page, request }) => {
    const { user } = await workspace(request, 'modal-focus');
    const name = `Focus template ${Date.now()}`;
    const template = await request.post(`${api}/templates`, { data: { name, structureJson: '{}' } });
    expect(template.status()).toBe(201);

    await enter(page, user, 'templates');
    const opener = page.locator('.template-card').filter({ hasText: name }).getByRole('button');
    await opener.click();
    const dialog = page.getByRole('dialog', { name: `Usa template: ${name}` });
    await expect(dialog).toHaveAttribute('aria-modal', 'true');
    const close = dialog.getByRole('button', { name: 'Chiudi', exact: true });
    await close.focus();
    await page.keyboard.press('Shift+Tab');
    await expect(dialog.locator(':focus')).toHaveCount(1);
    await page.keyboard.press('Tab');
    await expect(close).toBeFocused();

    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(opener).toBeFocused();
});

test('calendar exceptions drive task planning on the Standard calendar', async ({ request }) => {
    const { user, project } = await workspace(request, 'calendar-exception');
    const calendars = await (await request.get(`${api}/calendars`)).json();
    const standard = calendars.find(calendar => calendar.name === 'Standard');
    expect(standard, 'Standard calendar seeded by Flyway').toBeTruthy();
    const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    const plannedFinish = async (title, plannedStart) => {
        const created = await request.post(tasks, { data: { title, plannedStart, estimatedEffort: 120 } });
        expect(created.status()).toBe(201);
        const stored = await (await request.get(`${tasks}/${(await created.json()).id}`)).json();
        return stored.plannedFinish.slice(0, 16);
    };
    // Far-future dates keep the shared calendar untouched for every other test.
    const exceptions = [];
    try {
        for (const data of [{ date: '2031-03-15', isWorkingDay: true, description: 'Sabato lavorativo' },
            { date: '2031-03-18', isWorkingDay: false, description: 'Festivo' }]) {
            const added = await request.post(`${api}/calendars/${standard.id}/exceptions`, { data });
            expect(added.ok()).toBe(true);
            exceptions.push((await added.json()).id);
        }
        // Saturday is not a working day by rule; the exception opens it with the default hours.
        expect(await plannedFinish('Sabato', '2031-03-15T09:00:00')).toBe('2031-03-15T11:00');
        // The Tuesday holiday is skipped: one hour on Monday, the second on Wednesday morning.
        expect(await plannedFinish('Festivo', '2031-03-17T16:00:00')).toBe('2031-03-19T10:00');
    } finally {
        for (const id of exceptions) await request.delete(`${api}/calendars/${standard.id}/exceptions/${id}`);
    }
});
