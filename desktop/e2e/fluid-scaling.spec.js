import { test, expect } from '@playwright/test';

// The interface grows with wide windows as one piece: text, controls, spacing and panels keep their proportions;
// narrow windows change the layout and never scroll sideways.
const api = 'http://127.0.0.1:8080/api';

async function signIn(page, request) {
    const user = await (await request.post(`${api}/users`, { data: { username: `fluid${Date.now()}`, displayName: 'Fluida', password: 'Fluida123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Proporzioni' } })).json();
    expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Misura la finestra' } })).status()).toBe(201);
    await page.addInitScript((id) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    return user;
}

/** Sizes in CSS px of the pieces that must grow together, read once the rail has finished changing width. */
async function measure(page) {
    let last = null;
    await expect.poll(async () => {
        const now = await read(page);
        const same = JSON.stringify(now) === JSON.stringify(last);
        last = now;
        return same;
    }, { intervals: [250] }).toBe(true);
    return last;
}

function read(page) {
    return page.evaluate(() => {
        const px = (node, prop) => parseFloat(getComputedStyle(node)[prop]);
        const header = document.querySelector('header.jl-header');
        const button = header.querySelector('.jl-cmd-btn');
        const link = document.querySelector('.jl-nav-link');
        const sidebar = document.querySelector('.jl-sidebar');
        return {
            root: px(document.documentElement, 'fontSize'),
            body: px(document.body, 'fontSize'),
            title: px(header.querySelector('h1'), 'fontSize'),
            button: button.getBoundingClientRect().height,
            link: px(link, 'fontSize'),
            gap: px(link, 'columnGap'),
            sidebar: sidebar.getBoundingClientRect().width,
            sideways: document.scrollingElement.scrollWidth - document.scrollingElement.clientWidth,
        };
    });
}

test('up to 1440 px the interface keeps its designed size, wider windows scale it as one piece up to 20 px', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request);
    await page.setViewportSize({ width: 1280, height: 800 });
    await page.goto('/');
    await expect(page.locator('header.jl-header h1')).toBeVisible();

    const designed = await measure(page);
    expect(designed).toMatchObject({ root: 16, body: 14, button: 40, sidebar: 248, sideways: 0 });
    await page.setViewportSize({ width: 1440, height: 800 });
    expect(await measure(page)).toEqual(designed);

    const expected = { 1920: 16.864, 2560: 18.016, 3840: 20 };
    let previous = designed;
    for (const width of [1920, 2560, 3840]) {
        await page.setViewportSize({ width, height: 1200 });
        const now = await measure(page);
        const scale = now.root / designed.root;
        expect(now.root, `${width} px`).toBeCloseTo(expected[width], 2);
        expect(now.root, `${width} px`).toBeGreaterThan(previous.root - 0.01);
        expect(now.root, `${width} px`).toBeLessThanOrEqual(20);
        for (const key of ['body', 'title', 'button', 'link', 'gap', 'sidebar']) {
            expect(now[key] / designed[key], `${key} at ${width} px`).toBeCloseTo(scale, 1);
        }
        expect(now.sideways, `${width} px`).toBe(0);
        previous = now;
    }
    expect(previous.root).toBe(20);
    expect(previous.body).toBe(17.5);
});

test('narrow windows keep readable text and never scroll sideways on the main pages', async ({ page, request }) => {
    test.setTimeout(180000);
    await signIn(page, request);
    await page.setViewportSize({ width: 1280, height: 800 });
    await page.goto('/');
    await expect(page.locator('header.jl-header h1')).toBeVisible();

    for (const width of [1024, 800, 600, 390]) {
        await page.setViewportSize({ width, height: 800 });
        for (const target of ['dashboard', 'kanban', 'calendar', 'settings']) {
            // The rail stays on screen at every width, as icons below 1024 px and a drawer toggle below 600 px.
            await page.locator(`nav#main-navigation [data-page="${target}"]`).click();
            await expect(page.locator('#main-content')).toBeVisible();
            const sizes = await page.evaluate(() => ({
                root: parseFloat(getComputedStyle(document.documentElement).fontSize),
                body: parseFloat(getComputedStyle(document.body).fontSize),
                sideways: document.scrollingElement.scrollWidth - document.scrollingElement.clientWidth,
            }));
            expect(sizes, `${target} at ${width} px`).toEqual({ root: 16, body: 14, sideways: 0 });
        }
    }
});

test('at 768 px and below the right panel starts closed and gives way to the page, and comes back as the person left it', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request);
    const panel = page.locator('#context-panel');
    const toggle = page.locator('header.jl-header').getByRole('button', { name: /pannello destro/ });
    // A new window size reaches the page a frame later: wait until the rail has taken its width for that size
    // (248 px from 1024 px up, 64 px below), which happens in the same update as the panel.
    const resize = async (width) => {
        await page.setViewportSize({ width, height: 800 });
        await expect.poll(() => page.locator('.jl-sidebar').evaluate(node => Math.round(node.getBoundingClientRect().width)))
            .toBe(width >= 1024 ? 248 : 64);
    };

    await page.setViewportSize({ width: 390, height: 800 });
    await page.goto('/');
    await expect(page.locator('header.jl-header h1')).toBeVisible();
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await expect(toggle).toHaveAccessibleName('Mostra pannello destro');

    await resize(1280);
    await expect(panel).toHaveAttribute('aria-hidden', 'false');
    await resize(700);
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await resize(1280);
    await expect(panel).toHaveAttribute('aria-hidden', 'false');

    // Closed by the person while the window is wide: a narrower and then wider window leaves it closed.
    await toggle.click();
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await resize(700);
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await resize(1280);
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await expect(toggle).toHaveAccessibleName('Mostra pannello destro');

    // Closed by the width, then opened and closed again by the person (the same path as Escape):
    // widening leaves it closed.
    await toggle.click();
    await expect(panel).toHaveAttribute('aria-hidden', 'false');
    await resize(700);
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await toggle.click();
    await expect(panel).toHaveAttribute('aria-hidden', 'false');
    await page.keyboard.press('Escape');
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await resize(1280);
    await expect(panel).toHaveAttribute('aria-hidden', 'true');
    await expect(toggle).toHaveAccessibleName('Mostra pannello destro');
});
