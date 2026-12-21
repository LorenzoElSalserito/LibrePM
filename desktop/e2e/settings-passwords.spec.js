import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

test('password fields retain their drafts through visibility and settings changes without persisting them', async ({ page, request }) => {
    const created = await request.post(`${api}/users`, { data: { username: `password-fields-${Date.now()}`, displayName: 'Password fields', password: 'Fields123!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    expect((await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Password fields' } })).status()).toBe(201);
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'settings');
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
    const drafts = {
        'sec-old-pw': 'Current123!',
        'sec-new-pw': 'New456!',
        'sec-confirm-pw': 'New456!',
        encryptPassphrase: '  correct horse  '
    };
    for (const [id, value] of Object.entries(drafts)) await page.locator(`#${id}`).fill(value);
    for (const id of Object.keys(drafts)) {
        const field = page.locator(`#${id}`);
        const toggle = field.locator('..').getByRole('button');
        await expect(field).toHaveAttribute('type', 'password');
        await toggle.click();
        await expect(field).toHaveAttribute('type', 'text');
        for (const [otherId, value] of Object.entries(drafts)) await expect(page.locator(`#${otherId}`)).toHaveValue(value);
        await toggle.click();
        await expect(field).toHaveAttribute('type', 'password');
    }
    const backup = page.locator('#autoBackupEnabled');
    await backup.setChecked(!await backup.isChecked());
    for (const [id, value] of Object.entries(drafts)) await expect(page.locator(`#${id}`)).toHaveValue(value);
    await page.reload();
    for (const id of Object.keys(drafts)) await expect(page.locator(`#${id}`)).toBeEmpty();
});
