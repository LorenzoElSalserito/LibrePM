import { test, expect } from '@playwright/test';

// Whoever may read less than others finds every page working: what a role does not cover is absent or says so, it is never a failure.
const api = 'http://127.0.0.1:8080/api';
const VIEWER = 'VIEWER';
const ROLES = [VIEWER, 'role-member', 'role-lead', 'role-planner', 'role-finance-mgr', 'role-grant-mgr', 'role-sponsor-viewer', 'role-auditor'];

/** A project with a task and a note, shared with someone who has `role` in it. */
async function sharedWith(request, role) {
    const send = async (method, url, headers, data) => {
        const response = await request[method](`${api}${url}`, { headers, data });
        expect(response.ok(), `${method} ${url}: ${response.status()}`).toBe(true);
        return response.json().catch(() => null);
    };
    const newUser = (name) => send('post', '/users', {}, { username: `${name}${Date.now()}${Math.random().toString(16).slice(2, 6)}`, displayName: name, password: 'Ruoli12345!' });
    const [owner, member] = [await newUser('Titolare'), await newUser('Persona')];
    const headers = { 'X-User-Id': owner.id };
    const project = await send('post', `/users/${owner.id}/projects`, headers, { name: 'Progetto comune' });
    const own = `/users/${owner.id}/projects/${project.id}`;
    await send('post', `${own}/tasks`, headers, { title: 'Relazione finale' });
    await send('post', `${own}/members`, headers, { userId: member.id, role: role === VIEWER ? VIEWER : 'EDITOR' });
    if (role !== VIEWER) await send('patch', `${own}/members/${member.id}/role`, headers, { role: 'EDITOR', systemRoleId: role });
    return member;
}

const signIn = (page, user) => page.addInitScript((id) => {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}, user.id);

async function enter(page) {
    await page.goto('/');
    await expect(page.locator('[data-page="planner"]')).toBeVisible();
}

for (const role of ROLES) {
    test(`every page opens without a failure for ${role}`, async ({ page, request }) => {
        test.setTimeout(120_000);
        const member = await sharedWith(request, role);
        await signIn(page, member);
        const found = new Set();
        let place = '';
        const refused = [];
        page.on('response', (response) => { if (response.status() === 403) refused.push(`${place}: ${new URL(response.url()).pathname}`); });
        page.on('pageerror', (error) => found.add(`${place}: ${error.message}`));
        const look = async (where) => {
            place = where;
            await expect(page.locator('#main-content .spinner-border:visible')).toHaveCount(0, { timeout: 15_000 });
            await page.waitForTimeout(250);
            for (const text of await page.locator('.Toastify__toast--error:visible, .alert-danger:visible, #main-content [role="alert"]:visible').allInnerTexts()) found.add(`${where}: ${text}`);
        };
        await enter(page);
        for (const id of await page.locator('[data-page]').evaluateAll((items) => items.map((item) => item.dataset.page))) {
            place = id;
            await page.locator(`[data-page="${id}"]`).click();
            await look(id);
            const tabs = page.locator('#main-content').locator('[role="tab"]:visible, .nav-link:visible, .jl-mode-switch button:visible');
            for (let i = 0; i < await tabs.count(); i++) {
                const name = (await tabs.nth(i).innerText()).trim();
                await tabs.nth(i).click();
                await look(`${id} › ${name}`);
            }
        }
        if (process.env.LIBREPM_SHOW_REFUSED) console.log(role, [...new Set(refused)]);
        expect([...found]).toEqual([]);
    });
}

test('a page the role does not cover says so, and its tabs are not offered', async ({ page, request }) => {
    await signIn(page, await sharedWith(request, 'role-member'));
    await enter(page);
    for (const id of ['finance', 'grants', 'stakeholders']) {
        await page.locator(`[data-page="${id}"]`).click();
        await expect(page.locator('#main-content').getByText('Il tuo ruolo in questo progetto non comprende questa pagina.')).toBeVisible();
        await expect(page.locator('#main-content .nav-link')).toHaveCount(0);
    }
});

test('a viewer reads the messages and is told they cannot write any', async ({ page, request }) => {
    await signIn(page, await sharedWith(request, VIEWER));
    await enter(page);
    await page.locator('[data-page="messages"]').click();
    await expect(page.getByRole('note')).toHaveText('Puoi leggere i messaggi di questo progetto ma non scriverne.');
    await expect(page.getByRole('textbox', { name: 'Nuovo messaggio' })).toHaveCount(0);
});

test('with a role that does not read the project its pages say so, and the way back to the projects stays', async ({ page, request }) => {
    await signIn(page, await sharedWith(request, 'role-auditor'));
    await enter(page);
    const refused = [];
    page.on('response', (response) => { if (response.status() === 403) refused.push(new URL(response.url()).pathname); });
    for (const id of ['charter', 'planner', 'gantt', 'kanban', 'calendar', 'time-tracking', 'notes', 'change-control', 'finance', 'messages']) {
        await page.locator(`[data-page="${id}"]`).click();
        await expect(page.locator('#main-content').getByText('Il tuo ruolo in questo progetto non comprende questa pagina.')).toBeVisible();
        await expect(page.locator('[data-page][aria-current="page"]')).toHaveAttribute('data-page', id);
    }
    expect(refused).toEqual([]);
});

test('a project the role does not open is only named among the projects, with the reason', async ({ page, request }) => {
    await signIn(page, await sharedWith(request, 'role-auditor'));
    await enter(page);
    await page.locator('[data-page="menu"]').click();
    const card = page.getByTestId('project-card');
    await expect(card).toContainText('Progetto comune');
    await expect(card).toContainText('Il tuo ruolo in questo progetto non ti permette di aprirlo. Chiedi a chi lo gestisce.');
    await expect(card.getByRole('button')).toHaveCount(0);

    // The list has arrived by now: its absence from the choices is not a matter of time.
    await page.locator('[data-page="dashboard"]').click();
    await expect(page.getByLabel('Progetto in evidenza')).toBeVisible();
    await expect(page.getByLabel('Progetto in evidenza').locator('option', { hasText: 'Progetto comune' })).toHaveCount(0);
});
