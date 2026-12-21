import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const dictionary = (code) => JSON.parse(readFileSync(new URL(`../src/locales/${code}/translation.json`, import.meta.url), 'utf8'));
const NBSP = ' ';

async function person(request, label) {
    const user = await (await request.post(`${api}/users`, { data: { username: `start${Date.now()}`, displayName: label, password: 'Start123!' } })).json();
    expect(user.id).toBeTruthy();
    return user;
}

test('the start screen, its error and the greeting speak the language in use', async ({ page, request }) => {
    test.setTimeout(120000);
    const fr = dictionary('fr');
    const user = await person(request, 'Anna');
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem('librepm_language', 'fr');
    }, { id: user.id });

    // The backend does not answer: the error screen says so in French, with a way to try again.
    await page.route('**/api/health', (route) => route.abort());
    await page.goto('/');
    const failure = page.locator('.jl-error');
    await expect(failure.getByRole('heading', { name: fr['startup.connectionError'] })).toBeVisible();
    await expect(failure).toContainText(`${fr['startup.backendUnreachable']}${NBSP}: ${fr['api.unreachable']}`);
    await expect(failure).toContainText(fr['startup.tryAgainHint']);
    await expect(failure).not.toContainText(/Errore|Riprova|Connessione/);

    // While the backend is slow, the start screen waits in French too.
    let release;
    const slow = new Promise((resolve) => { release = resolve; });
    await page.unroute('**/api/health');
    await page.route('**/api/health', async (route) => { await slow; await route.continue(); });
    await failure.getByRole('button', { name: fr['Try again'] }).click();
    const waiting = page.locator('.jl-loading');
    await expect(waiting.getByRole('heading', { name: fr['startup.preparing'] })).toBeVisible();
    await expect(waiting).toContainText(fr['startup.connecting']);
    await expect(waiting.getByRole('status')).toHaveText(fr['Loading...']);
    release();

    // Signed in again: the greeting follows French typography, the name inside the sentence.
    await expect(page.locator('.Toastify__toast', { hasText: `Bon retour, Anna${NBSP}!` })).toBeVisible();
    await expect(page.locator('[data-page="dashboard"]')).toBeVisible();
});

test('a new profile is greeted in the language in use, after examples written for that language', async ({ page }) => {
    test.setTimeout(120000);
    for (const [code, expected] of [['de', { username: 'max.mustermann', email: 'max@example.org' }], ['pl', { username: 'anna.kowalska', email: 'anna@example.org' }]]) {
        const words = dictionary(code);
        await page.addInitScript((language) => {
            localStorage.setItem('librepm_autologin_enabled', 'false');
            localStorage.removeItem('librepm_last_user_id');
            localStorage.setItem('librepm_language', language);
        }, code);
        await page.goto('/');
        await expect(page.locator('.onboarding-page.jl-root')).toBeVisible();
        const create = page.getByRole('button', { name: words['Create new profile'] });
        if (await create.isVisible()) await create.click();
        await expect(page.locator('#username')).toHaveAttribute('placeholder', words['onboarding.example.username']);
        await expect(page.locator('#username')).toHaveAttribute('placeholder', new RegExp(expected.username.replace('.', '\\.')));
        await expect(page.locator('#displayName')).toHaveAttribute('placeholder', words['onboarding.example.displayName']);
        await expect(page.locator('#email')).toHaveAttribute('placeholder', new RegExp(expected.email.replace('.', '\\.')));
    }

    const fr = dictionary('fr');
    await page.addInitScript(() => localStorage.setItem('librepm_language', 'fr'));
    await page.goto('/');
    const create = page.getByRole('button', { name: fr['Create new profile'] });
    await expect(page.locator('.onboarding-page.jl-root')).toBeVisible();
    if (await create.isVisible()) await create.click();
    await expect(page.locator('#email')).toHaveAttribute('placeholder', `p.${NBSP}ex. marie@example.org`);
    const stamp = Date.now();
    await page.locator('#username').fill(`accueil${stamp}`);
    await page.locator('#displayName').fill('Zoé');
    await page.locator('#password').fill('Accueil123!');
    await page.locator('.onboarding-create button[type="submit"]').click();
    const workspace = page.locator('.onboarding-workspace .profile-card').first();
    const app = page.locator('[data-page="dashboard"]');
    await expect(workspace.or(app)).toBeVisible();
    if (await workspace.isVisible()) await workspace.click();
    await expect(page.locator('.Toastify__toast', { hasText: `Bienvenue, Zoé${NBSP}!` })).toBeVisible();
});
