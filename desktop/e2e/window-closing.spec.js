import { test, expect, _electron as electron } from '@playwright/test';
import { mkdtemp, rm } from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';

const api = 'http://127.0.0.1:8080/api';

async function call(request, method, url, userId, data) {
    const response = await request[method](`${api}${url}`, { headers: { 'X-User-Id': userId ?? '' }, ...(data ? { data } : {}) });
    expect(response.ok(), `${method} ${url}: ${response.status()}`).toBe(true);
    return response.json();
}

test('the window saves the field being edited before it closes, and stays open when it cannot', async ({ request }) => {
    const user = await call(request, 'post', '/users', null, { username: `closing-${Date.now()}`, displayName: 'Closing QA', password: 'Closing12345!' });
    const project = await call(request, 'post', `/users/${user.id}/projects`, user.id, { name: 'Closing project' });
    const requests = `/projects/${project.id}/changes/requests`;
    await call(request, 'post', requests, user.id, { title: 'New entrance' });
    const saved = async () => (await call(request, 'get', requests, user.id))[0].description;

    const open = async (work) => {
        const profile = await mkdtemp(path.join(os.tmpdir(), 'librepm-closing-e2e-'));
        const app = await electron.launch({ args: ['--no-sandbox', path.resolve('e2e/fixtures/electron-close.cjs')], env: { ...process.env, LIBREPM_E2E_PROFILE_DIR: profile } });
        try {
            const page = await app.firstWindow();
            await page.waitForURL('file:///**');
            await page.evaluate((id) => {
                localStorage.setItem('librepm_autologin_enabled', 'true');
                localStorage.setItem('librepm_last_user_id', id);
                localStorage.setItem('librepm_lastPage', 'change-control');
                localStorage.setItem('librepm_language', 'en');
                localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
                localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
            }, user.id);
            await page.reload();
            await page.locator('#main-content').getByText('New entrance').first().click();
            const close = () => app.evaluate(({ BrowserWindow }) => BrowserWindow.getAllWindows()[0].close());
            await work({ app, page, close, description: page.getByRole('textbox', { name: 'Description', exact: true }) });
        } finally {
            await app.close().catch(() => {});
            await rm(profile, { recursive: true, force: true });
        }
    };

    await open(async ({ app, description, close }) => {
        await description.fill('A ramp beside the stairs');
        const closed = app.waitForEvent('close', { timeout: 8_000 });
        await close();
        await closed;
    });
    expect(await saved()).toBe('A ramp beside the stairs');

    await open(async ({ app, page, description, close }) => {
        await page.route('**/changes/requests/*', (route) => (route.request().method() === 'PUT' ? route.abort() : route.continue()));
        await description.fill('A lift');
        await close();
        await expect(page.getByText('Some changes could not be saved, so LibrePM stayed open.')).toBeVisible();
        // A double click is not a second try: it leaves only after a second.
        await close();
        await page.waitForTimeout(1_200);
        const closed = app.waitForEvent('close', { timeout: 8_000 });
        await close();
        await closed;
    });
    expect(await saved()).toBe('A ramp beside the stairs');
});
