import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

async function newUser(request, name) {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    return (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Kanban12345!' } })).json();
}

test('a role that records time but cannot edit tasks starts the timer from Kanban and leaves the task where it is', async ({ page, request }) => {
    const owner = await newUser(request, 'Responsabile');
    const timekeeper = await newUser(request, 'Cronometrista');
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Sportello ascolto' } })).json();
    const base = `${projects}/${project.id}`;
    const task = await (await request.post(`${base}/tasks`, { headers, data: { title: 'Colloqui' } })).json();

    const role = await (await request.post(`${api}/roles`, { headers, data: { name: `Solo tempo ${Date.now()}` } })).json();
    for (const permission of ['PROJECT_READ', 'TIME_ENTRY_WRITE']) {
        expect((await request.post(`${api}/roles/${role.id}/permissions`, { headers, data: permission })).status()).toBe(201);
    }
    expect((await request.post(`${base}/members`, { headers, data: { userId: timekeeper.id, role: 'EDITOR' } })).status()).toBe(200);
    expect((await request.patch(`${base}/members/${timekeeper.id}/role`, { headers, data: { role: 'EDITOR', systemRoleId: role.id } })).status()).toBe(200);

    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'kanban');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: timekeeper.id });
    await page.goto('/');
    const card = page.locator('.kanban-card').filter({ hasText: 'Colloqui' });
    await expect(card).toBeVisible();
    await expect(page.locator('#main-content').getByRole('note')).toBeVisible();

    await card.getByRole('button', { name: 'Avvia timer' }).click();
    await expect(page.getByTestId('running-timer')).toBeVisible();
    await expect(card.getByRole('button', { name: 'Ferma timer' })).toBeVisible();
    const after = await (await request.get(`${base}/tasks/${task.id}`, { headers })).json();
    expect(after.statusId).toBe(task.statusId);
});
