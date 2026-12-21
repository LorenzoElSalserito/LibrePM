import { test, expect } from '@playwright/test';

/**
 * In the browser, what a task shows depends on who can read the project: the owner picker offers only members who
 * read it (an Auditor does not), and the activity of a task does not name a related task the reader cannot open.
 */
const api = 'http://127.0.0.1:8080/api';

async function newUser(request, displayName) {
    const username = `${displayName.toLowerCase().replace(/\W/g, '')}${Date.now()}${Math.random().toString(16).slice(2, 6)}`;
    const created = await request.post(`${api}/users`, { data: { username, displayName, password: 'Lettori12345!' } });
    expect(created.status()).toBe(201);
    return created.json();
}

async function project(request, owner, name) {
    return (await request.post(`${api}/users/${owner.id}/projects`, { headers: { 'X-User-Id': owner.id }, data: { name } })).json();
}

async function addMember(request, owner, projectId, user, systemRoleId) {
    const members = `${api}/users/${owner.id}/projects/${projectId}/members`;
    const headers = { 'X-User-Id': owner.id };
    expect((await request.post(members, { headers, data: { userId: user.id, role: 'EDITOR' } })).status()).toBe(200);
    if (systemRoleId) {
        expect((await request.patch(`${members}/${user.id}/role`, { headers, data: { role: 'EDITOR', systemRoleId } })).status()).toBe(200);
    }
}

async function enterPlanner(page, user) {
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'planner');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id });
    await page.goto('/');
    await expect(page.locator('[data-page="planner"]')).toHaveAttribute('aria-current', 'page');
}

test('the owner picker of a new task offers only the members who read the project', async ({ page, request }) => {
    const owner = await newUser(request, 'Coordinatrice');
    const member = await newUser(request, 'Redattore');
    const auditor = await newUser(request, 'Revisora esterna');
    const shared = await project(request, owner, 'Piano condiviso');
    await addMember(request, owner, shared.id, member);
    // An Auditor is on the team but cannot read the project: the server refuses to give them a task.
    await addMember(request, owner, shared.id, auditor, 'role-auditor');

    await enterPlanner(page, owner);
    await page.locator('.jl-header-actions .btn-primary').click();
    const dialog = page.locator('.modal-content');
    const picker = dialog.getByLabel('Proprietario', { exact: true });
    await expect(picker.locator('option', { hasText: 'Redattore' })).toHaveCount(1);
    await expect(picker.locator('option', { hasText: 'Coordinatrice' })).toHaveCount(1);
    await expect(picker.locator('option', { hasText: 'Revisora esterna' })).toHaveCount(0);
});

test('the activity of a task does not name a related task of a project the reader left', async ({ page, request }) => {
    const owner = await newUser(request, 'Titolare');
    const member = await newUser(request, 'Collaboratrice');
    const shared = await project(request, owner, 'Progetto aperto');
    const secret = await project(request, owner, 'Progetto riservato');
    await addMember(request, owner, shared.id, member);
    await addMember(request, owner, secret.id, member);
    const headers = { 'X-User-Id': owner.id };
    const tasks = (id) => `${api}/users/${owner.id}/projects/${id}/tasks`;
    const open = await (await request.post(tasks(shared.id), { headers, data: { title: 'Piano pubblico' } })).json();
    const hidden = await (await request.post(tasks(secret.id), { headers, data: { title: 'Nome in codice Falco' } })).json();
    expect((await request.post(`${tasks(shared.id)}/${open.id}/relations`, { headers, data: { targetTaskId: hidden.id, type: 'RELATES' } })).status()).toBe(201);
    expect((await request.delete(`${api}/users/${owner.id}/projects/${secret.id}/members/${member.id}`, { headers })).status()).toBe(204);

    await enterPlanner(page, member);
    await page.getByText('Piano pubblico', { exact: true }).click();
    const dialog = page.getByRole('dialog', { name: 'Modifica task' });
    await dialog.getByRole('button', { name: 'Cronologia', exact: true }).click();
    const activity = dialog.getByRole('list', { name: 'Attività' });
    await expect(activity).toContainText('Ha aggiunto la relazione: Correlato a un task che non puoi aprire');
    await expect(activity).not.toContainText('Falco');
});
