import { test, expect } from '@playwright/test';
import { createHash } from 'node:crypto';
import fs from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const templateHash = '4477ef67fb6979a2e049ec4bdfeae87bde0a2d3cb9ca5866da20f063b00bf474';
async function createUser(request) {
    const response = await request.post(`${api}/users`, { data: { username: `privacy${Date.now()}${Math.random().toString(16).slice(2, 5)}`, displayName: 'Privacy verification', password: 'Privacy123!' } });
    expect(response.status()).toBe(201);
    const user = await response.json();
    expect((await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Privacy workspace' } })).status()).toBe(201);
    return user;
}
async function enter(page, user) {
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    await expect(page.locator('[data-page="team"]')).toBeVisible();
}

test('people records require an explicit privacy acknowledgement per profile and provide the shared ODT', async ({ page, request }) => {
    const first = await createUser(request), second = await createUser(request);
    await enter(page, first);
    await page.locator('[data-page="team"]').click();
    await expect(page.getByTestId('privacy-gate')).toBeVisible();
    await page.getByTestId('privacy-open').click();
    const notice = page.getByRole('dialog', { name: 'Privacy e informativa' });
    await expect(notice).toBeVisible();
    await expect(notice.getByTestId('privacy-acknowledge')).toBeDisabled();
    await page.keyboard.press('Escape');
    await page.keyboard.press('Control+n');
    await page.keyboard.press('Control+k');
    await page.mouse.click(2, 2);
    await expect(notice).toBeVisible();
    await expect(page.locator('[data-page="team"]')).toHaveAttribute('aria-current', 'page');
    expect(await page.evaluate(id => localStorage.getItem(`librepm_privacy_notice_ack_${id}`), first.id)).toBeNull();
    const downloadEvent = page.waitForEvent('download');
    await notice.getByTestId('privacy-template-download').click();
    const download = await downloadEvent;
    expect(download.suggestedFilename()).toBe('informativa-privacy-modello.odt');
    expect(createHash('sha256').update(fs.readFileSync(await download.path())).digest('hex')).toBe(templateHash);
    await notice.getByRole('checkbox').check();
    await notice.getByTestId('privacy-acknowledge').click();
    await expect(page.getByTestId('privacy-reopen')).toBeVisible();
    expect(await page.evaluate(id => localStorage.getItem(`librepm_privacy_notice_ack_${id}`), first.id)).toMatch(/^\d{4}-\d{2}-\d{2}T/);
    await page.locator('[data-page="connections"]').click();
    await expect(page.getByTestId('privacy-gate')).toHaveCount(0);
    await page.getByTestId('privacy-reopen').click();
    await expect(notice).toBeVisible();
    await notice.getByRole('checkbox').check();
    await notice.getByTestId('privacy-acknowledge').click();
    await enter(page, second);
    await page.locator('[data-page="stakeholders"]').click();
    await expect(page.getByTestId('privacy-gate')).toBeVisible();
    expect(await page.evaluate(id => localStorage.getItem(`librepm_privacy_notice_ack_${id}`), second.id)).toBeNull();
});

test('each remote database save needs a fresh privacy acknowledgement before the bridge is called', async ({ page }) => {
    await page.addInitScript(() => {
        localStorage.setItem('librepm_language', 'it');
        window.__privacyApplyCount = 0;
        window.librepm = { database: {
            read: async () => ({ ok: true, configuration: { managed: true, engine: 'mariadb', host: 'localhost', port: 3306, database: 'librepm', username: 'qa', tls: true, rememberPassword: false, canRememberPassword: false } }),
            apply: async () => { window.__privacyApplyCount++; return { ok: false, code: 'DB_ACCESS_DENIED' }; }
        } };
    });
    await page.goto('/?databaseSettings=1');
    await page.locator('#db-password').fill('qa-password');
    for (const count of [1, 2]) {
        await page.getByTestId('database-apply').click();
        const notice = page.getByRole('dialog', { name: 'Privacy e informativa' });
        await expect(notice).toContainText('server terzo');
        await expect(notice.getByTestId('privacy-acknowledge')).toBeDisabled();
        expect(await page.evaluate(() => window.__privacyApplyCount)).toBe(count - 1);
        await notice.getByRole('checkbox').check();
        await notice.getByTestId('privacy-acknowledge').click();
        await expect.poll(() => page.evaluate(() => window.__privacyApplyCount)).toBe(count);
        await expect(page.getByRole('alert')).toContainText('Accesso rifiutato');
    }
});
