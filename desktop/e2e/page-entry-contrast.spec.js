import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

// Text is readable from the first frame: the entry animation is held near its start, so the result never depends on timing.
const api = 'http://127.0.0.1:8080/api';
const PAGES = ['resources', 'analytics', 'team', 'connections'];

for (const theme of ['light', 'dark']) {
    test(`page content keeps its contrast while it enters, ${theme} theme`, async ({ page, request }) => {
        const username = `entry${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
        const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Entry check', password: 'Access123!' } })).json();
        const headers = { 'X-User-Id': user.id };
        await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Entry project' } });
        await request.put(`${api}/settings`, { headers, data: { theme } });
        await page.addInitScript(({ id, theme }) => {
            localStorage.setItem('librepm_autologin_enabled', 'true');
            localStorage.setItem('librepm_last_user_id', id);
            localStorage.setItem('librepm_theme', theme);
            localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
            localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        }, { id: user.id, theme });
        await page.goto('/');
        await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
        await page.addStyleTag({ content: '.fade-in { animation-delay: -20ms !important; animation-play-state: paused !important; }' });
        for (const id of PAGES) {
            await page.locator(`[data-page="${id}"]`).click();
            const content = page.locator('main .fade-in').first();
            await expect(content).toBeVisible();
            await expect(page.locator('main .spinner-border')).toHaveCount(0);
            expect(await content.evaluate(element => element.getAnimations().map(a => a.playState)), id).toEqual(['paused']);
            const { violations } = await new AxeBuilder({ page }).include('main').withRules(['color-contrast']).analyze();
            expect(violations.flatMap(v => v.nodes.map(n => `${n.target.join(' ')} ${n.failureSummary}`)), id).toEqual([]);
        }
    });
}
