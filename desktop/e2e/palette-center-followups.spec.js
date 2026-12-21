import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function newUser(request, name) {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    return (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Seguito12345!' } })).json();
}

function seed({ id, language, recent, start }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', start);
    localStorage.setItem('librepm_language', language);
    localStorage.setItem('librepm_theme', 'light');
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    if (recent) localStorage.setItem(`librepm_palette_recent_${id}`, JSON.stringify(recent));
}

async function open(page, user, { language = 'it', recent = null, start = 'dashboard' } = {}) {
    await page.addInitScript(seed, { id: user.id, language, recent, start });
    await page.goto('/');
    await expect(page.locator(`[data-page="${start}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const axe = async (page, selector = '#main-content') => {
    const result = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

test('a page opened from the palette in Italian is listed among the recent items in the language now in use', async ({ page, request }) => {
    const user = await newUser(request, 'Lingua');
    await open(page, user, { language: 'en', recent: [{ id: 'page:notifications', label: 'Vai a Notifiche', icon: 'bi-bell', target: { page: 'notifications' } }] });
    await page.keyboard.press('Control+k');
    const dialog = page.getByRole('dialog');
    const recent = dialog.getByRole('group', { name: 'Recent' });
    await expect(recent.getByRole('option', { name: 'Go to Notifications' })).toBeVisible();
    await expect(dialog.getByText('Vai a Notifiche')).toHaveCount(0);
    await axe(page, '.cmd-modal');
});

test('a stakeholder found with the palette opens on their own row of the register', async ({ page, request }) => {
    const owner = await newUser(request, 'Registro');
    const headers = { 'X-User-Id': owner.id };
    const project = await (await request.post(`${api}/users/${owner.id}/projects`, { headers, data: { name: 'Festival' } })).json();
    const word = `Prato${Date.now()}`;
    for (const name of ['Pro Loco', 'Fondazione Teatro', `Comune di ${word}`]) {
        expect((await request.post(`${api}/projects/${project.id}/stakeholders`, { headers, data: { name } })).ok()).toBe(true);
    }
    const stakeholders = await (await request.get(`${api}/projects/${project.id}/stakeholders`, { headers })).json();
    const wanted = stakeholders.find((s) => s.name.endsWith(word));

    await open(page, owner);
    await page.keyboard.press('Control+k');
    const dialog = page.getByRole('dialog', { name: 'Comandi e ricerca' });
    await dialog.getByRole('combobox').fill(word);
    await dialog.getByRole('group', { name: 'Stakeholder', exact: true }).getByRole('option', { name: new RegExp(word) }).click();
    await expect(page.locator('[data-page="stakeholders"]')).toHaveAttribute('aria-current', 'page');
    await expect(page.locator(`#stakeholder-name-${wanted.id}`)).toBeFocused();
    await axe(page);
});

test('the follow button keeps its place while its state loads', async ({ page, request }) => {
    const owner = await newUser(request, 'Attesa');
    const headers = { 'X-User-Id': owner.id };
    const project = await (await request.post(`${api}/users/${owner.id}/projects`, { headers, data: { name: 'Mostra' } })).json();
    await request.post(`${api}/projects/${project.id}/wiki`, { headers, data: { title: 'Allestimento', content: 'Testo' } });

    let release;
    const held = new Promise((resolve) => { release = resolve; });
    await page.route('**/api/projects/*/watchers/WIKI_PAGE/*', async (route) => {
        await held;
        await route.continue();
    });
    await open(page, owner, { start: 'notes' });
    await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Wiki', exact: true }).click();
    await main(page).getByRole('button', { name: 'Allestimento' }).click();

    const placeholder = main(page).getByTestId('watch-placeholder');
    await expect(placeholder).toHaveCount(1);
    await expect(placeholder).toBeHidden();
    // An element hidden with visibility still takes its place: measure it in the page.
    const before = await placeholder.evaluate((node) => node.getBoundingClientRect().toJSON());
    expect(before.width).toBeGreaterThan(20);
    release();
    const follow = main(page).getByRole('button', { name: /^Segui/ });
    await expect(follow).toBeVisible();
    await expect(placeholder).toHaveCount(0);
    const after = await follow.boundingBox();
    expect(Math.abs(after.width - before.width)).toBeLessThan(4);
    expect(Math.abs(after.x - before.x)).toBeLessThan(4);
});

test('showing more notifications after removing some skips none of them', async ({ page, request }) => {
    test.setTimeout(120000);
    const owner = await newUser(request, 'Assegna');
    const dev = await newUser(request, 'Riceve');
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Molti compiti' } })).json();
    expect((await request.post(`${projects}/${project.id}/members`, { headers, data: { userId: dev.id, role: 'EDITOR' } })).status()).toBe(200);
    for (let i = 1; i <= 32; i += 1) {
        await request.post(`${projects}/${project.id}/tasks`, { headers, data: { title: `Compito ${String(i).padStart(2, '0')}`, assignedToId: dev.id } });
    }

    await open(page, dev);
    await page.getByTitle('Notifiche').click();
    await page.getByRole('button', { name: 'Tutte le notifiche' }).click();
    const rows = main(page).getByTestId('notification-row');
    await expect(rows).toHaveCount(30);
    for (const title of ['Compito 32', 'Compito 31']) {
        const row = rows.filter({ hasText: title });
        await row.getByRole('button', { name: /^Elimina la notifica/ }).click();
        await row.getByRole('button', { name: 'Elimina', exact: true }).click();
        await expect(rows.filter({ hasText: title })).toHaveCount(0);
    }
    await expect(rows).toHaveCount(28);
    await main(page).getByRole('button', { name: 'Mostra altre' }).click();
    await expect(rows).toHaveCount(30);
    await expect(rows.filter({ hasText: 'Compito 01' })).toHaveCount(1);
    await expect(rows.filter({ hasText: 'Compito 02' })).toHaveCount(1);
    await expect(main(page).getByRole('button', { name: 'Mostra altre' })).toHaveCount(0);
});
