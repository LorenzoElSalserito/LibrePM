import { test, expect } from '@playwright/test';

/**
 * Every Markdown text field lets the Tab key move on instead of writing a tab character, so the rest of the page can
 * be reached with the keyboard alone (WCAG 2.1.2): notes, wiki pages and the project charter. The task editor is
 * covered by keyboard.spec.js.
 */
const api = 'http://127.0.0.1:8080/api';

async function signIn(page, request, lastPage, theme = 'light') {
    const username = `tab${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Solo tastiera', password: 'Tastiera123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Progetto con testi' } })).json();
    await request.put(`${api}/settings`, { headers, data: { theme } });
    await page.addInitScript(({ id, lastPage: initial }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_lastPage', initial);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, lastPage });
    return { user, headers, project, base: `${api}/projects/${project.id}` };
}

const main = (page) => page.locator('#main-content');

/** Types in the field, then Tab: the focus leaves it and no tab character was written. */
async function tabMovesOn(page, field) {
    await field.click();
    await page.keyboard.press('End');
    await page.keyboard.type(' e poi Tab');
    await page.keyboard.press('Tab');
    await expect(field).not.toBeFocused();
    expect(await field.inputValue()).not.toContain('\t');
    // Shift+Tab comes back to the field: it is not skipped either.
    await page.keyboard.press('Shift+Tab');
    await expect(field).toBeFocused();
}

test('the Tab key moves on from the text of a note (dark theme)', async ({ page, request }) => {
    const s = await signIn(page, request, 'notes', 'dark');
    expect((await request.post(`${s.base}/notes`, { headers: s.headers, data: { title: 'Verbale da completare', content: 'Prima riga' } })).status()).toBe(201);
    await page.goto('/');
    await expect(page.locator('[data-page="notes"]')).toHaveAttribute('aria-current', 'page');
    await main(page).getByText('Verbale da completare').first().click();
    const field = main(page).locator('.w-md-editor-text-input');
    await expect(field).toBeVisible();
    await tabMovesOn(page, field);
});

test('the Tab key moves on from the text of a wiki page', async ({ page, request }) => {
    await signIn(page, request, 'notes');
    await page.goto('/');
    await expect(page.locator('[data-page="notes"]')).toHaveAttribute('aria-current', 'page');
    await main(page).getByRole('toolbar', { name: 'Viste della conoscenza' }).getByRole('button', { name: 'Wiki', exact: true }).click();
    await main(page).getByRole('button', { name: 'Nuova pagina' }).click();
    await main(page).getByLabel('Titolo della nuova pagina').fill('Procedure');
    await main(page).getByRole('button', { name: 'Crea', exact: true }).click();
    const field = main(page).getByLabel('Testo della pagina');
    await expect(field).toBeVisible();
    await tabMovesOn(page, field);
});

test('the Tab key moves on from a section of the project charter', async ({ page, request }) => {
    await signIn(page, request, 'charter');
    await page.goto('/');
    await expect(page.locator('[data-page="charter"]')).toHaveAttribute('aria-current', 'page');
    // The charter's own fields are plain; its Markdown sections each open their editor.
    const section = main(page).locator('.card').filter({ has: page.getByRole('heading', { name: 'Obiettivi / problem statement' }) });
    await section.getByRole('button', { name: 'Modifica', exact: true }).click();
    const field = section.locator('.w-md-editor-text-input');
    await expect(field).toBeVisible();
    await tabMovesOn(page, field);
});
