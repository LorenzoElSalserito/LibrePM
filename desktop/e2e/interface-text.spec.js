import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const dictionary = (code) => JSON.parse(readFileSync(new URL(`../src/locales/${code}/translation.json`, import.meta.url), 'utf8'));
const NBSP = ' ';

/** A person whose projects have `late` tasks past their deadline and `open` tasks without one. */
async function signIn(page, request, language, projects) {
    const user = await (await request.post(`${api}/users`, { data: { username: `testi${Date.now()}`, displayName: 'Testi', password: 'Testi123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    for (const { name, late, open } of projects) {
        const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name } })).json();
        const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
        for (let i = 0; i < late; i++) expect((await request.post(tasks, { headers, data: { title: `Scaduta ${i}`, deadline: '2020-01-15' } })).status()).toBe(201);
        for (let i = 0; i < open; i++) expect((await request.post(tasks, { headers, data: { title: `Aperta ${i}` } })).status()).toBe(201);
    }
    await page.addInitScript(({ id, code }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem('librepm_language', code);
    }, { id: user.id, code: language });
    return user;
}

const card = (page, name) => page.locator('.project-card', { has: page.locator('.card-title', { hasText: name }) });

test('in French a label and its value are separated as French writes them, and counts agree with their number', async ({ page, request }) => {
    test.setTimeout(120000);
    const fr = dictionary('fr');
    await signIn(page, request, 'fr', [{ name: 'Une tâche', late: 0, open: 1 }, { name: 'Cinq tâches', late: 2, open: 3 }]);
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('lang', 'fr');

    await page.locator('[data-page="menu"]').click();
    await expect(card(page, 'Une tâche')).toContainText('0/1 tâche');
    await expect(card(page, 'Une tâche')).not.toContainText('0/1 tâches');
    await expect(card(page, 'Cinq tâches')).toContainText('0/5 tâches');
    await expect(card(page, 'Cinq tâches')).toContainText('2 en retard');

    // A label followed by its value: the non-breaking space before the colon, never a plain one.
    await page.locator('[data-page="calendar"]').click();
    const statistics = page.locator('.small.text-muted', { hasText: fr['Tasks with deadline'] });
    await expect(statistics).toContainText(new RegExp(`${fr['Tasks with deadline']}${NBSP}: \\d`));
    expect(await statistics.innerText()).not.toMatch(/ :/);

    // The review scope of an external collaborator is a scope, not a task status.
    await page.locator('[data-page="team"]').click();
    // The notice about personal data comes first, once.
    await page.getByTestId('privacy-open').click();
    await page.locator('.privacy-notice-check input').check();
    await page.getByTestId('privacy-acknowledge').click();
    await page.getByRole('button', { name: fr['Add External'] }).click();
    await expect(page.getByLabel(fr.Scope, { exact: true }).locator('option[value="REVIEW"]')).toHaveText(fr['scope.review']);
    await expect(page.getByLabel(fr.Scope, { exact: true }).locator('option[value="REVIEW"]')).not.toHaveText(fr.Review);
});

test('in Polish counts take the form their number needs', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request, 'pl', [{ name: 'Dwa zadania', late: 0, open: 2 }, { name: 'Pięć zadań', late: 3, open: 2 }]);
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('lang', 'pl');
    await page.locator('[data-page="menu"]').click();
    await expect(card(page, 'Dwa zadania')).toContainText('0/2 zadania');
    await expect(card(page, 'Pięć zadań')).toContainText('0/5 zadań');
    await expect(card(page, 'Pięć zadań')).toContainText('3 opóźnione');
});

test('any interface language can be saved, and the close button of the notice is named in it and shows the keyboard focus', async ({ page, request }) => {
    test.setTimeout(120000);
    const fr = dictionary('fr');
    const user = await signIn(page, request, 'fr', [{ name: 'Avis', late: 0, open: 0 }]);
    await page.goto('/');
    // Settings applies the language saved for the person: choosing French there also gives a change to save.
    await page.locator('[data-page="settings"]').click();
    const language = page.locator('#appearance-language');
    await expect(language).toBeEnabled();
    await language.selectOption('fr');
    await expect(page.locator('html')).toHaveAttribute('lang', 'fr');
    await page.getByRole('button', { name: fr['Save Changes'] }).click();

    const saved = page.locator('.Toastify__toast', { hasText: fr.Saved });
    const close = saved.getByRole('button', { name: fr.Close, exact: true });
    await expect(close).toBeVisible();
    const stored = await (await request.get(`${api}/settings`, { headers: { 'X-User-Id': user.id } })).json();
    expect(stored.language).toBe('fr');
    await page.keyboard.press('Tab');
    await close.focus();
    expect(await close.evaluate((button) => button.matches(':focus-visible'))).toBe(true);
    expect(await close.evaluate((button) => getComputedStyle(button).outlineStyle)).toBe('solid');
    await close.press('Enter');
    await expect(saved).toHaveCount(0);
});
