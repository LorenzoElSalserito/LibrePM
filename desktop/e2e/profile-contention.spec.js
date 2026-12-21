import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

test('profile selection retries database contention and exposes lasting or unrelated failures', async ({ page, request }) => {
    const created = await request.post(`${api}/users`, { data: { username: `profile-contention-${Date.now()}`, displayName: 'Profile contention', password: 'Contention123!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    expect((await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Profile contention' } })).status()).toBe(201);
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'settings');
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    let mode = 'transient', attempts = 0;
    await page.route(url => url.pathname === `/api/bootstrap/select/${user.id}`, async route => {
        if (route.request().method() !== 'POST') return route.continue();
        attempts++;
        if (mode === 'busy' || (mode === 'transient' && attempts === 1)) {
            return route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify({ status: 409, error: 'DATABASE_BUSY', message: 'Database occupato, riprova' }) });
        }
        if (mode === 'forbidden') {
            return route.fulfill({ status: 403, contentType: 'application/json', body: JSON.stringify({ status: 403, error: 'FORBIDDEN', message: 'Profile selection forbidden' }) });
        }
        if (mode === 'inactive') {
            return route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify({ status: 409, error: 'CONFLICT', message: 'Profilo non attivo' }) });
        }
        return route.continue();
    });
    await page.goto('/');
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    expect(attempts).toBe(2);

    mode = 'busy'; attempts = 0;
    await page.reload();
    await expect(page.locator('.jl-error')).toContainText('Database occupato, riprova');
    expect(attempts).toBe(3);

    mode = 'inactive'; attempts = 0;
    await page.locator('.jl-error button').click();
    await expect(page.locator('.jl-error')).toContainText('Profilo non attivo');
    expect(attempts).toBe(1);

    mode = 'forbidden'; attempts = 0;
    await page.locator('.jl-error button').click();
    await expect(page.locator('.jl-error')).toContainText('Profile selection forbidden');
    expect(attempts).toBe(1);

    mode = 'real'; attempts = 0;
    await page.locator('.jl-error button').click();
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    expect(attempts).toBe(1);
});
