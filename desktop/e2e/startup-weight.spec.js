import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const dictionary = (code) => JSON.parse(readFileSync(new URL(`../src/locales/${code}/translation.json`, import.meta.url), 'utf8'));

async function signIn(page, request, language) {
    const username = `avvio${Date.now()}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Avvio', password: 'Avvio123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    expect((await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Progetto avvio' } })).status()).toBe(201);
    await page.addInitScript(({ id, language: code }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        if (!sessionStorage.getItem('startup-e2e')) { localStorage.setItem('librepm_language', code); sessionStorage.setItem('startup-e2e', '1'); }
    }, { id: user.id, language });
}

/** Scripts the page asked for, by file name, and what they contain. */
function scripts(page) {
    const loaded = { names: [], bodies: [] };
    page.on('response', (response) => {
        const name = new URL(response.url()).pathname.split('/').pop();
        if (!name.endsWith('.js')) return;
        loaded.names.push(name);
        loaded.bodies.push(response.text().catch(() => ''));
    });
    return loaded;
}

const dictionaries = (loaded) => loaded.names.filter((name) => name.startsWith('translation-'));
// Class names each library writes in its own code: they tell which scripts carry it, whatever the chunk is called.
const CALENDAR = 'rbc-calendar';
const EDITOR = 'w-md-editor';
const carries = async (loaded, marker) => (await Promise.all(loaded.bodies)).some((body) => body.includes(marker));

test('the start page loads the language in use and English, not all eight, and switching loads the new one', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request, 'de');
    const loaded = scripts(page);
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('lang', 'de');
    await expect(page.locator('[data-page="settings"]')).toContainText(dictionary('de').Settings);
    expect(dictionaries(loaded)).toHaveLength(2);

    // Settings applies the language saved for the person, which may be another one: count from there.
    await page.locator('[data-page="settings"]').click();
    await expect(page.locator('#appearance-language')).toBeVisible();
    await page.waitForLoadState('networkidle');
    const before = dictionaries(loaded).length;
    await page.locator('#appearance-language').selectOption('pl');
    await expect(page.locator('html')).toHaveAttribute('lang', 'pl');
    await expect(page.locator('[data-page="settings"]')).toContainText(dictionary('pl').Settings);
    expect(dictionaries(loaded)).toHaveLength(before + 1);

    // Back to a language already loaded: nothing is fetched again.
    await page.locator('#appearance-language').selectOption('de');
    await expect(page.locator('[data-page="settings"]')).toContainText(dictionary('de').Settings);
    expect(dictionaries(loaded)).toHaveLength(before + 1);
});

test('the first paint needs neither the markdown editor nor the calendar, which arrive in the background after it', async ({ page, request }) => {
    test.setTimeout(120000);
    // What the document loads before the app can paint: its scripts, their preloads and what those import statically.
    const html = await (await request.get('/')).text();
    const first = [...html.matchAll(/(?:src|href)="\.\/(assets\/[^"]+\.js)"/g)].map((match) => match[1]);
    expect(first.length).toBeGreaterThan(0);
    const seen = new Set();
    for (let queue = [...first]; queue.length;) {
        const file = queue.shift();
        if (seen.has(file)) continue;
        seen.add(file);
        const code = await (await request.get(`/${file}`)).text();
        expect(code.includes(CALENDAR), `${file} carries the calendar`).toBe(false);
        expect(code.includes(EDITOR), `${file} carries the markdown editor`).toBe(false);
        for (const match of code.matchAll(/(?:^|[;}\s])import[^"'()]*?from\s*"\.\/([^"]+\.js)"/g)) queue.push(`assets/${match[1]}`);
    }

    // Once the app is up, both are fetched without opening their pages, and the pages open at once.
    await signIn(page, request, 'it');
    const loaded = scripts(page);
    await page.goto('/');
    await expect(page.locator('[data-page="settings"]')).toContainText(dictionary('it').Settings);
    await expect.poll(() => carries(loaded, EDITOR)).toBe(true);
    await expect.poll(() => carries(loaded, CALENDAR)).toBe(true);
    await page.locator('[data-page="calendar"]').click();
    await expect(page.locator('.rbc-calendar')).toBeVisible();
});
