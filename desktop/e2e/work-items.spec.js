import { test, expect } from '@playwright/test';

// Sprint 03: task types, relations between tasks, comments and the activity log in the task editor.
const api = 'http://127.0.0.1:8080/api';

async function workspace(request, prefix) {
    const created = await request.post(`${api}/users`, { data: { username: `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`, displayName: 'Work Items', password: 'Sprint03Pass!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Work items' } })).json();
    return { user, project, tasks: `${api}/users/${user.id}/projects/${project.id}/tasks` };
}

async function enterPlanner(page, user) {
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'planner');
        localStorage.setItem('librepm_language', 'it');
    }, { id: user.id });
    await page.goto('/');
    await expect(page.locator('[data-page="planner"]')).toHaveAttribute('aria-current', 'page');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
}

test('a task, a bug and a milestone are created from the same editor', async ({ page, request }) => {
    const { user, tasks } = await workspace(request, 'wi-types');
    await enterPlanner(page, user);

    for (const [title, label, type] of [['Scrivere il piano', 'Task', 'TASK'], ['Crash al salvataggio', 'Bug', 'BUG'], ['Go-live', 'Milestone', 'MILESTONE']]) {
        await page.locator('.jl-header-actions .btn-primary').click();
        const dialog = page.locator('.modal-content');
        await dialog.locator('input[type="text"]').first().fill(title);
        await dialog.getByLabel('Tipo', { exact: true }).selectOption({ label });
        await dialog.getByRole('button', { name: /Crea task|Crea attività/ }).click();
        await expect(dialog).toHaveCount(0);
        await expect(page.locator('#main-content').getByText(title, { exact: true }).first()).toBeVisible();
        const stored = (await (await request.get(tasks)).json()).find(task => task.title === title);
        expect(stored.type).toBe(type);
    }
});

test('a comment and a relation added in the editor appear in the activity of both tasks', async ({ page, request }) => {
    const { user, tasks } = await workspace(request, 'wi-activity');
    const bug = await (await request.post(tasks, { data: { title: 'Login lento', type: 'BUG' } })).json();
    const original = await (await request.post(tasks, { data: { title: 'Login molto lento', type: 'BUG' } })).json();
    await enterPlanner(page, user);

    await page.getByText(bug.title, { exact: true }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifica task' });
    const relations = dialog.getByRole('region', { name: 'Relazioni' });
    await expect(relations.getByText('Nessuna relazione')).toBeVisible();
    await relations.getByLabel('Tipo di relazione').selectOption({ label: 'Duplicato di' });
    await relations.getByLabel('Task collegato').selectOption({ label: original.title });
    await relations.getByRole('button', { name: 'Aggiungi relazione', exact: true }).click();
    await expect(relations.getByRole('listitem')).toHaveCount(1);
    await expect(relations.getByRole('listitem')).toContainText('Duplicato di');
    await expect(relations.getByRole('listitem')).toContainText(original.title);

    await dialog.getByRole('button', { name: /Note & discussione/ }).click();
    await dialog.getByLabel('Scrivi una nota...').fill('Riproducibile solo con VPN');
    await dialog.getByRole('button', { name: 'Invia nota', exact: true }).click();
    await expect(dialog.getByText('Riproducibile solo con VPN')).toBeVisible();

    await dialog.getByRole('button', { name: 'Cronologia', exact: true }).click();
    const activity = dialog.getByRole('list', { name: 'Attività' });
    await expect(activity.getByTestId('task-activity-entry').first()).toContainText('Ha aggiunto una nota');
    await expect(activity).toContainText(`Ha aggiunto la relazione: Duplicato di «${original.title}»`);
    await expect(activity).toContainText('Ha creato il task');
    await expect(activity).toContainText('Work Items');
    await dialog.getByRole('button', { name: 'Chiudi', exact: true }).click();
    await expect(dialog).toHaveCount(0);

    // The original sees the same relation from its side, in its panel and in its activity.
    await page.getByText(original.title, { exact: true }).click();
    const other = page.getByRole('dialog', { name: 'Modifica task' });
    await expect(other.getByRole('region', { name: 'Relazioni' }).getByRole('listitem')).toContainText('Duplicato da');
    await expect(other.getByRole('region', { name: 'Relazioni' }).getByRole('listitem')).toContainText(bug.title);
    await other.getByRole('button', { name: 'Cronologia', exact: true }).click();
    await expect(other.getByRole('list', { name: 'Attività' })).toContainText(`Ha aggiunto la relazione: Duplicato da «${bug.title}»`);
});

test('field changes are listed with old and new value, and a relation can be removed', async ({ page, request }) => {
    const { user, tasks } = await workspace(request, 'wi-fields');
    const task = await (await request.post(tasks, { data: { title: 'Bozza contratto', type: 'TASK' } })).json();
    const other = await (await request.post(tasks, { data: { title: 'Firma contratto' } })).json();
    const relation = await (await request.post(`${tasks}/${task.id}/relations`, { data: { targetTaskId: other.id, type: 'RELATES' } })).json();
    expect(relation.type).toBe('RELATES');
    await enterPlanner(page, user);

    await page.getByText(task.title, { exact: true }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifica task' });
    await dialog.locator('input[type="text"]').first().fill('Contratto definitivo');
    await dialog.getByLabel('Tipo', { exact: true }).selectOption({ label: 'Funzionalità' });
    await dialog.getByRole('button', { name: /Aggiorna/, exact: true }).click();
    await expect(dialog).toHaveCount(0);

    await page.getByText('Contratto definitivo', { exact: true }).click();
    const reopened = page.getByRole('dialog', { name: 'Modifica task' });
    const relations = reopened.getByRole('region', { name: 'Relazioni' });
    await expect(relations.getByRole('listitem')).toContainText('Correlato a');
    await relations.getByRole('button', { name: `Rimuovi la relazione con ${other.title}`, exact: true }).click();
    await page.getByRole('dialog', { name: 'Rimuovere questa relazione?' }).getByRole('button', { name: 'Rimuovi', exact: true }).click();
    await expect(relations.getByText('Nessuna relazione')).toBeVisible();

    await reopened.getByRole('button', { name: 'Cronologia', exact: true }).click();
    const activity = reopened.getByRole('list', { name: 'Attività' });
    await expect(activity).toContainText(`Ha rimosso la relazione: Correlato a «${other.title}»`);
    await expect(activity).toContainText('Ha cambiato Titolo da Bozza contratto a Contratto definitivo');
    await expect(activity).toContainText('Ha cambiato Tipo da Task a Funzionalità');
    expect((await (await request.get(`${tasks}/${other.id}/relations`)).json())).toHaveLength(0);
});
