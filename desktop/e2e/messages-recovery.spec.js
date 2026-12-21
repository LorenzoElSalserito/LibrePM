import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

test('message composer preserves a failed draft and retries without showing an unconfirmed message', async ({ page, request }) => {
    const createdUser = await request.post(`${api}/users`, { data: { username: `message-recovery-${Date.now()}`, displayName: 'Message recovery', password: 'Recovery123!' } });
    expect(createdUser.status()).toBe(201);
    const user = await createdUser.json();
    const createdProject = await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Message recovery' } });
    expect(createdProject.status()).toBe(201);
    const project = await createdProject.json();
    const endpoint = `/api/users/${user.id}/projects/${project.id}/messages`;
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'messages');
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
    const composer = page.getByLabel('Nuovo messaggio', { exact: true });
    await expect(composer).toBeVisible();
    const feed = page.locator('ol[aria-label]');
    const draft = `  Recovery draft ${Date.now()} <b>literal</b>  `;
    let release, intercepted;
    const pending = new Promise(resolve => { release = resolve; });
    const received = new Promise(resolve => { intercepted = resolve; });
    let attempts = 0;
    await page.route(url => url.pathname === endpoint, async route => {
        if (route.request().method() !== 'POST' || attempts++ > 0) return route.continue();
        intercepted();
        await pending;
        await route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Temporary message service failure' }) });
    });
    try {
        await composer.fill(draft);
        await page.getByRole('button', { name: 'Invia messaggio', exact: true }).click();
        await received;
        await expect(composer).toBeEmpty();
        await expect(composer).toBeDisabled();
        await expect(page.locator('select.form-select.w-auto')).toBeDisabled();
        await expect(feed.getByText(draft.trim(), { exact: true })).toHaveCount(0);
        release();
        await expect(page.locator('#main-content').getByRole('alert')).toContainText('Temporary message service failure');
        await expect(composer).toHaveValue(draft);
        await expect(composer).toBeEnabled();
        await expect(page.locator('select.form-select.w-auto')).toBeEnabled();
        await page.getByRole('button', { name: 'Invia messaggio', exact: true }).click();
        await expect(feed.getByText(draft.trim(), { exact: true })).toBeVisible();
        await expect(composer).toBeEmpty();
        const stored = await request.get(`${api}/users/${user.id}/projects/${project.id}/messages`);
        expect(stored.status()).toBe(200);
        expect((await stored.json()).filter(message => message.content === draft.trim())).toHaveLength(1);
        await page.reload();
        await expect(feed.getByText(draft.trim(), { exact: true })).toBeVisible();
        await expect(feed.locator('b')).toHaveCount(0);
    } finally { release(); }
});
