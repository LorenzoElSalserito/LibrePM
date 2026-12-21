import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

// WCAG 2.2 AA is binding: every page of the navigation, in both themes, with no rule excluded.
const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function workspace(request) {
    const username = `a11y${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Accessibility check', password: 'Access123!' } })).json();
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers: { 'X-User-Id': user.id }, data: { name: 'Accessible project' } })).json();
    await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers: { 'X-User-Id': user.id },
        data: { title: 'Prepare the report', status: 'TODO', priority: 'HIGH' } });
    return user;
}

function describe(violations) {
    return violations.map(v => `${v.id} (${v.impact}): ${v.help}\n${v.nodes.slice(0, 5).map(n => `    ${n.target.join(' ')} — ${n.failureSummary.split('\n').slice(1).join(' ').trim()}`).join('\n')}`).join('\n');
}

for (const theme of ['light', 'dark']) {
    test(`every page meets WCAG 2.2 AA in the ${theme} theme`, async ({ page, request }) => {
        test.setTimeout(240000);
        const user = await workspace(request);
        await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
        await page.addInitScript(({ id, theme }) => {
            localStorage.setItem('librepm_autologin_enabled', 'true');
            localStorage.setItem('librepm_last_user_id', id);
            localStorage.setItem('librepm_language', 'it');
            localStorage.setItem('librepm_theme', theme);
            localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        }, { id: user.id, theme });
        await page.goto('/');
        await expect(page.locator('[data-page="settings"]')).toBeVisible();
        await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
        const pages = await page.locator('[data-page]').evaluateAll(items => items.map(item => item.dataset.page));
        const failures = [];
        for (const id of pages) {
            await page.locator(`[data-page="${id}"]`).click();
            await expect(page.locator(`[data-page="${id}"]`)).toHaveAttribute('aria-current', 'page');
            await page.waitForLoadState('networkidle');
            // A page still loading after 15 s is a defect of its own: report it, then check what is shown.
            const settled = await expect(page.locator('main .spinner-border')).toHaveCount(0, { timeout: 15000 }).then(() => true, () => false);
            if (!settled) failures.push(`[${theme}] ${id}: still loading after 15 s`);
            const { violations } = await new AxeBuilder({ page }).withTags(TAGS).analyze();
            if (violations.length) failures.push(`[${theme}] ${id}\n${describe(violations)}`);
        }
        expect(failures, failures.join('\n\n')).toEqual([]);
    });
}
