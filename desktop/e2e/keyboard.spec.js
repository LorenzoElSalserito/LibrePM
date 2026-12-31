import { test, expect } from '@playwright/test';

/**
 * The core screens without a mouse: the skip link goes to the content, every destination of the rail opens from the
 * keyboard and its first controls show where the focus is, a project and a task are created with keys only and Escape
 * closes the dialog giving the focus back. Both themes.
 */
const api = 'http://127.0.0.1:8080/api';

async function signIn(page, request, theme) {
    const username = `keys${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Solo tastiera', password: 'Tastiera123!' } })).json();
    await request.post(`${api}/users/${user.id}/projects`, { headers: { 'X-User-Id': user.id }, data: { name: 'Progetto da tastiera' } });
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_lastPage', 'dashboard');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id });
    await page.goto('/');
    await expect(page.locator('header.jl-header h1')).toBeVisible();
    return user;
}

/** What the focused element shows: an outline or a ring (box-shadow) that is not transparent, and that it is on screen. */
const focusShown = (page) => page.evaluate(() => {
    const el = document.activeElement;
    if (!el || el === document.body) return { ok: false, what: 'body' };
    const style = getComputedStyle(el);
    const outline = style.outlineStyle !== 'none' && parseFloat(style.outlineWidth) > 0 && !/rgba\(.*, 0\)$/.test(style.outlineColor);
    const ring = style.boxShadow && style.boxShadow !== 'none';
    const box = el.getBoundingClientRect();
    const onScreen = box.width > 0 && box.height > 0 && box.bottom > 0 && box.right > 0
        && box.top < window.innerHeight && box.left < window.innerWidth;
    const what = `${el.tagName.toLowerCase()}${el.id ? '#' + el.id : ''}.${[...el.classList].join('.')} "${(el.getAttribute('aria-label') || el.textContent || '').trim().slice(0, 40)}"`;
    return { ok: (outline || ring) && onScreen, what, outline, ring, onScreen };
});

const inRail = () => !!document.activeElement?.closest('#main-navigation-groups');
const onSkipLink = () => !!document.activeElement?.classList.contains('jl-skip-link');

/** Tab (Shift+Tab with `back`) until the focused element passes the check: keys only, never a programmatic focus. */
async function tabTo(page, check, { back = false, max = 80 } = {}) {
    for (let i = 0; i < max; i++) {
        if (await page.evaluate(check)) return;
        await page.keyboard.press(back ? 'Shift+Tab' : 'Tab');
    }
    throw new Error(`focus never reached the target: ${await page.evaluate(() => document.activeElement?.outerHTML?.slice(0, 120))}`);
}

/** From wherever the focus is, back into the rail and down to a destination, which Enter opens. */
async function openFromRail(page, rail, id) {
    await tabTo(page, inRail, { back: true });
    await page.keyboard.press('Home');
    const target = rail.locator(`[data-page="${id}"]`);
    for (let i = 0; i < 25 && !(await target.evaluate((a) => a === document.activeElement)); i++) await page.keyboard.press('ArrowDown');
    await expect(target).toBeFocused();
    const shown = await focusShown(page);
    await page.keyboard.press('Enter');
    await expect(target).toHaveAttribute('aria-current', 'page');
    // A page may take the focus when it opens (Inbox puts the cursor in its field): the walk goes on once it has loaded.
    await expect(page.locator('#main-content .spinner-border')).toHaveCount(0);
    return shown;
}

for (const theme of ['light', 'dark']) {
    test(`skip link and every destination by keyboard, with the focus visible (${theme})`, async ({ page, request }) => {
        test.setTimeout(240000);
        await signIn(page, request, theme);
        // The greeting leaves after three seconds, sliding off the screen with its close button still in the tab order.
        // The pointer on it holds it, so it is checked and closed below and the walk never meets it on its way out.
        const greeting = page.locator('.Toastify__toast', { hasText: 'Ti diamo il bentornato' });
        await greeting.hover();

        // The first Tab of the page reaches the skip link, shown on focus; Enter moves the focus to the content.
        await page.locator('body').focus();
        await page.keyboard.press('Tab');
        await expect(page.locator('.jl-skip-link')).toBeFocused();
        expect((await focusShown(page)).ok).toBe(true);
        await page.keyboard.press('Enter');
        await expect(page.locator('#main-content')).toBeFocused();

        await tabTo(page, () => !!document.activeElement?.closest('.Toastify__toast'));
        expect((await focusShown(page)).ok).toBe(true);
        await page.keyboard.press('Enter');
        await expect(greeting).toHaveCount(0);

        const rail = page.getByRole('navigation', { name: 'Navigazione principale' });
        const pages = await rail.locator('[data-page]').evaluateAll((links) => links.map((a) => a.dataset.page));
        expect(pages).toHaveLength(25);
        const problems = [];
        for (const id of pages) {
            const railFocus = await openFromRail(page, rail, id);
            if (!railFocus.ok) problems.push(`rail ${id}: ${railFocus.what} outline=${railFocus.outline} ring=${railFocus.ring}`);
            await expect(page.locator('header.jl-header h1')).toBeVisible();
            // Back to the skip link and into the page: the first controls of the content show the focus.
            await tabTo(page, onSkipLink, { back: true });
            await page.keyboard.press('Enter');
            await expect(page.locator('#main-content')).toBeFocused();
            for (let tab = 0; tab < 3; tab++) {
                await page.keyboard.press('Tab');
                const shown = await focusShown(page);
                if (shown.what === 'body') break;
                if (!shown.ok) problems.push(`${id} tab ${tab + 1}: ${shown.what} outline=${shown.outline} ring=${shown.ring} onScreen=${shown.onScreen}`);
            }
        }
        expect(problems).toEqual([]);
    });
}

test('a project is created with the keyboard only and Escape gives the focus back', async ({ page, request }) => {
    const user = await signIn(page, request, 'light');
    // The Projects page carries «Nuovo progetto» among its page actions: reach it from the rail with the keyboard.
    const rail = page.getByRole('navigation', { name: 'Navigazione principale' });
    await page.locator('body').focus();
    await openFromRail(page, rail, 'menu');
    const opener = page.locator('.jl-header-actions').getByRole('button', { name: 'Nuovo progetto', exact: true });
    await tabTo(page, () => !!document.activeElement?.closest('.jl-header-actions') && document.activeElement.textContent.trim() === 'Nuovo progetto');
    await expect(opener).toBeFocused();
    expect((await focusShown(page)).ok).toBe(true);
    await page.keyboard.press('Enter');
    const dialog = page.locator('.modal-content').last();
    await expect(dialog).toBeVisible();
    // The dialog takes the focus; Escape closes it and the focus is back on the button that opened it.
    expect(await dialog.evaluate((node) => node.contains(document.activeElement))).toBe(true);
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(opener).toBeFocused();

    await page.keyboard.press('Enter');
    await expect(page.locator('.modal-content').last()).toBeVisible();
    const name = page.locator('.modal-content').last().locator('input[type="text"]').first();
    await expect(name).toBeFocused();
    await page.keyboard.type('Creato senza mouse');
    const created = page.waitForResponse((r) => r.url().endsWith(`/users/${user.id}/projects`) && r.request().method() === 'POST');
    // Tab to the button that creates it, then Enter.
    await tabTo(page, () => document.activeElement?.textContent?.trim() === 'Crea', { max: 30 });
    expect((await focusShown(page)).ok).toBe(true);
    await page.keyboard.press('Enter');
    expect((await created).status()).toBe(201);
    await expect(page.locator('.modal-content')).toHaveCount(0);
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers: { 'X-User-Id': user.id } })).json();
    expect((Array.isArray(projects) ? projects : projects.content).map((p) => p.name)).toContain('Creato senza mouse');
});

test('a task is created with the keyboard only from the planner', async ({ page, request }) => {
    await signIn(page, request, 'dark');
    const rail = page.getByRole('navigation', { name: 'Navigazione principale' });
    await page.locator('body').focus();
    await openFromRail(page, rail, 'planner');
    const opener = page.locator('.jl-header-actions .btn-primary');
    await expect(opener).toBeEnabled();
    await tabTo(page, () => !!document.activeElement?.matches('.jl-header-actions .btn-primary'));
    expect((await focusShown(page)).ok).toBe(true);
    await page.keyboard.press('Enter');
    const dialog = page.locator('.modal-content').last();
    await expect(dialog).toBeVisible();
    const title = dialog.locator('input[type="text"]').first();
    await tabTo(page, () => !!document.activeElement?.matches('.modal-content input[type="text"]'), { max: 20 });
    await expect(title).toBeFocused();
    await page.keyboard.type('Task senza mouse');
    // On through every field, the Markdown description included (Tab must not stay inside it), to the button.
    const created = page.waitForResponse((r) => /\/projects\/[^/]+\/tasks$/.test(r.url()) && r.request().method() === 'POST');
    await tabTo(page, () => /^(Crea task|Crea attività)$/i.test(document.activeElement?.textContent?.trim() || ''), { max: 120 });
    expect((await focusShown(page)).ok).toBe(true);
    await page.keyboard.press('Enter');
    const response = await created;
    expect(response.status()).toBe(201);
    expect((await response.json()).title).toBe('Task senza mouse');
    await expect(dialog).toHaveCount(0);
    await expect(page.getByText('Task senza mouse', { exact: true }).first()).toBeVisible();
});
