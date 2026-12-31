import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const dictionary = (code) => JSON.parse(readFileSync(new URL(`../src/locales/${code}/translation.json`, import.meta.url), 'utf8'));
const CHAPTER_WORD = { it: 'Capitolo', en: 'Chapter', de: 'Kapitel', es: 'Capítulo', fr: 'Chapitre', nl: 'Hoofdstuk', pl: 'Rozdział', pt: 'Capítulo' };
const LOCALE = { it: 'it-IT', en: 'en-GB', de: 'de-DE', es: 'es-ES', fr: 'fr-FR', nl: 'nl-NL', pl: 'pl-PL', pt: 'pt-PT' };
const SUITE_ORDER = ['it', 'en', 'de', 'es', 'fr', 'nl', 'pl', 'pt'];
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function signIn(page, request, name) {
    const username = `${name}${Date.now()}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Lingue123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Progetto lingue' } })).json();
    expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Scadenza', deadline: '2026-03-05' } })).status()).toBe(201);
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    }, { id: user.id });
    return user;
}

test('every offered language changes the page language, the labels, the dates and the manual', async ({ page, request }) => {
    test.setTimeout(240000);
    await signIn(page, request, 'lingua');
    await page.addInitScript(() => {
        if (!sessionStorage.getItem('languages-e2e')) { localStorage.setItem('librepm_language', 'it'); sessionStorage.setItem('languages-e2e', '1'); }
    });
    await page.goto('/');
    await page.locator('[data-page="settings"]').click();

    // Native names, each marked with its language, in the suite order.
    const select = page.locator('#appearance-language');
    const options = await select.locator('option').evaluateAll((nodes) => nodes.map((node) => ({ code: node.value, lang: node.lang, name: node.textContent })));
    expect(options.map((option) => option.code)).toEqual(SUITE_ORDER);
    for (const option of options) expect(option.lang).toBe(option.code);

    for (const { code } of [...options.slice(1), options[0]]) {
        await page.locator('[data-page="settings"]').click();
        await page.locator('#appearance-language').selectOption(code);
        await expect(page.locator('html')).toHaveAttribute('lang', code);
        const words = dictionary(code);
        await expect(page.locator('[data-page="settings"]')).toContainText(words.Settings);

        await page.locator('[data-page="planner"]').click();
        const expected = await page.evaluate((tag) => new Date(2026, 2, 5).toLocaleDateString(tag), LOCALE[code]);
        await expect(page.locator('main, .jl-page').first()).toContainText(expected);

        await page.locator('[data-page="guides"]').click();
        await expect(page.locator('#manual-language')).toHaveValue(code);
        await expect(page.locator('.lp-manual-article h2').first()).toContainText(new RegExp(`${CHAPTER_WORD[code]} 1\\u00a0?:`));
    }
});

test('longer translations keep the main pages accessible and inside the window', async ({ page, request }) => {
    test.setTimeout(240000);
    await signIn(page, request, 'Lunghe');
    await page.setViewportSize({ width: 1280, height: 720 });
    await page.goto('/');
    await page.locator('[data-page="settings"]').click();
    const codes = await page.locator('#appearance-language option').evaluateAll((nodes) => nodes.map((node) => node.value));
    for (const code of codes.filter((item) => !['it', 'en'].includes(item))) {
        await page.locator('[data-page="settings"]').click();
        await page.locator('#appearance-language').selectOption(code);
        await expect(page.locator('html')).toHaveAttribute('lang', code);
        for (const view of ['settings', 'dashboard', 'planner']) {
            await page.locator(`[data-page="${view}"]`).click();
            await expect(page.locator('html'), `${code} ${view}`).toHaveAttribute('lang', code);
            await expect(page.locator('[data-page="settings"]')).toContainText(dictionary(code).Settings);
            const results = await new AxeBuilder({ page }).withTags(TAGS).analyze();
            expect(results.violations.map((v) => `${v.id}: ${v.nodes[0]?.target}`), `${code} ${view}`).toEqual([]);
            const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
            expect(overflow, `${code} ${view}: horizontal overflow`).toBeLessThanOrEqual(0);
        }
    }
});

test('before sign-in one button opens the languages under their own names, by mouse and keyboard', async ({ page }) => {
    await page.addInitScript(() => {
        if (!sessionStorage.getItem('signin-menu-e2e')) {
            localStorage.setItem('librepm_language', 'it');
            localStorage.removeItem('librepm_autologin_enabled');
            sessionStorage.setItem('signin-menu-e2e', '1');
        }
    });
    await page.goto('/');
    const button = page.locator('.jl-lang-button');
    await expect(button).toHaveAttribute('aria-haspopup', 'menu');
    await expect(button).toHaveAttribute('aria-expanded', 'false');
    await expect(button).toHaveAccessibleName('Lingua IT: Italiano');
    await expect(button).toContainText('IT');
    expect((await button.boundingBox()).height).toBeGreaterThanOrEqual(40);

    await button.focus();
    await page.keyboard.press('Enter');
    const menu = page.getByRole('menu');
    await expect(button).toHaveAttribute('aria-expanded', 'true');
    const items = menu.getByRole('menuitemradio');
    const names = await items.evaluateAll((nodes) => nodes.map((node) => ({ name: node.textContent.trim(), lang: node.lang, checked: node.getAttribute('aria-checked') })));
    expect(names.map((item) => item.lang)).toEqual(SUITE_ORDER);
    expect(names.filter((item) => item.checked === 'true').map((item) => item.lang)).toEqual(['it']);
    await expect(items.filter({ hasText: 'Italiano' })).toBeFocused();

    // Colours are measured once the menu has finished fading in.
    await expect(menu).toHaveCSS('opacity', '1');
    const axe = await new AxeBuilder({ page }).include('.jl-lang-menu').withTags(TAGS).analyze();
    expect(axe.violations.map((v) => `${v.id}: ${v.nodes.map((n) => `${n.target} ${n.html} ${n.failureSummary}`).join(' ')}`)).toEqual([]);

    await page.keyboard.press('End');
    await expect(items.last()).toBeFocused();
    await page.keyboard.press('Home');
    await expect(items.first()).toBeFocused();
    await page.keyboard.press('ArrowUp');
    await expect(items.last()).toBeFocused();
    await page.keyboard.press('Home');
    await page.keyboard.press('p');
    await expect(items.filter({ hasText: 'Polski' })).toBeFocused();
    await page.keyboard.press('p');
    await expect(items.filter({ hasText: 'Português' })).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(menu).toHaveCount(0);
    await expect(button).toBeFocused();

    // Space opens too; Tab closes and lets the focus move on.
    await page.keyboard.press('Space');
    await expect(menu).toBeVisible();
    await page.keyboard.press('Tab');
    await expect(menu).toHaveCount(0);
    await expect(button).not.toBeFocused();

    await button.click();
    await page.getByRole('menuitemradio', { name: 'Deutsch' }).click();
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
    await expect(button).toHaveAccessibleName('Sprache DE: Deutsch');
    await expect(button).toBeFocused();
    await button.click();
    await page.mouse.click(5, 5);
    await expect(page.getByRole('menu')).toHaveCount(0);
});
