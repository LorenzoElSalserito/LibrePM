import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

/** A user with one project: two milestones (one late), a late task and a task without a deadline. */
async function workspace(request, theme = 'light') {
    const username = `viste${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Viste', password: 'Viste123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Bando regionale' } })).json();
    const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    for (const data of [
        { title: 'Consegna relazione', type: 'MILESTONE', deadline: '2020-01-10' },
        { title: 'Chiusura bando', type: 'MILESTONE', deadline: '2099-06-30' },
        { title: 'Preventivi', type: 'TASK', deadline: '2020-02-01', estimatedEffort: 90 },
        { title: 'Verbale direttivo', type: 'TASK' },
    ]) expect((await request.post(tasks, { headers, data })).status()).toBe(201);
    await request.put(`${api}/settings`, { headers, data: { theme } });
    await expect.poll(async () => (await request.get(`${api}/users/${user.id}/projects`, { headers })).status()).toBe(200);
    return user;
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    }, { id: user.id, theme });
    await page.goto('/');
    await page.locator('[data-page="planner"]').click();
    await expect(page.getByRole('button', { name: 'Tabella' })).toBeVisible();
}

const rows = (page) => page.locator('.jl-wi-table tbody tr:not(.jl-wi-group)');

test('late milestones, saved as a private view, come back after a restart', async ({ page, request }) => {
    const user = await workspace(request);
    await open(page, user);
    await page.getByRole('button', { name: 'Tabella' }).click();
    await expect(page.getByRole('button', { name: 'Tabella' })).toHaveAttribute('aria-pressed', 'true');
    await expect(rows(page)).toHaveCount(4);

    await page.getByLabel('Tipo', { exact: true }).selectOption('MILESTONE');
    await page.getByRole('switch', { name: 'Solo in ritardo' }).check();
    await expect(rows(page)).toHaveCount(1);
    await expect(rows(page).first()).toContainText('Consegna relazione');
    await expect(page.locator('.jl-wi-summary .jl-wi-count')).toHaveText('1 di 4 attività');
    await expect(page.getByRole('list', { name: 'Filtri attivi' }).getByRole('button')).toHaveCount(2);

    await page.getByRole('button', { name: 'Salva come vista' }).click();
    await expect(page.getByLabel('Nome della vista')).toBeFocused();
    await page.getByLabel('Nome della vista').fill('Milestone in ritardo');
    await page.getByRole('button', { name: 'Salva vista' }).click();
    await expect(page.getByLabel('Vista salvata')).toHaveValue(/.+/);

    // Private: the server keeps it for this user only.
    const saved = await (await request.get(`${api}/users/${user.id}/views`, { headers: { 'X-User-Id': user.id } })).json();
    expect(saved.map((view) => [view.name, view.viewType, view.shared ?? view.isShared])).toEqual([['Milestone in ritardo', 'TABLE', false]]);

    // After a restart the table mode is kept, the filters start clean and the saved view restores them.
    await page.reload();
    await page.locator('[data-page="planner"]').click();
    await expect(page.getByRole('button', { name: 'Tabella' })).toHaveAttribute('aria-pressed', 'true');
    await expect(rows(page)).toHaveCount(4);
    await page.getByLabel('Vista salvata').selectOption({ label: 'Milestone in ritardo' });
    await expect(rows(page)).toHaveCount(1);
    await expect(page.getByRole('switch', { name: 'Solo in ritardo' })).toBeChecked();

    // Deleting asks first, then the view is gone.
    await page.getByRole('button', { name: 'Elimina vista' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Elimina vista' }).click();
    await expect(page.getByLabel('Vista salvata').locator('option')).toHaveCount(1);
    expect(await (await request.get(`${api}/users/${user.id}/views`, { headers: { 'X-User-Id': user.id } })).json()).toEqual([]);
});

test('sorting, grouping and columns follow the headings and the controls', async ({ page, request }) => {
    const user = await workspace(request);
    await open(page, user);
    await page.getByRole('button', { name: 'Tabella' }).click();

    const deadline = page.getByRole('columnheader', { name: 'Scadenza' });
    await deadline.getByRole('button').click();
    await expect(deadline).toHaveAttribute('aria-sort', 'ascending');
    await expect(rows(page).first()).toContainText('Consegna relazione');
    await expect(rows(page).last()).toContainText('Verbale direttivo');
    await deadline.getByRole('button').click();
    await expect(deadline).toHaveAttribute('aria-sort', 'descending');
    await expect(rows(page).first()).toContainText('Chiusura bando');
    await expect(rows(page).last()).toContainText('Verbale direttivo');

    await page.getByLabel('Raggruppa per').selectOption('type');
    // Groups follow the sorted order: the latest deadline is a milestone.
    await expect(page.locator('.jl-wi-group')).toHaveText([/^Milestone\s*2 attività$/, /^Task\s*2 attività$/]);

    await page.getByRole('button', { name: 'Colonne' }).click();
    await page.getByRole('checkbox', { name: 'Stima' }).check();
    await expect(page.getByRole('columnheader', { name: 'Stima' })).toBeVisible();
    // The main estimate is kept in minutes: 90 minutes show as 1,5 hours.
    await expect(rows(page).filter({ hasText: 'Preventivi' })).toContainText('1,5 h');
    await expect(page.getByRole('checkbox', { name: 'Titolo' })).toBeDisabled();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('checkbox', { name: 'Stima' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Colonne' })).toBeFocused();
});

test('the detail opens beside the table, changes the status, and the split width survives a restart', async ({ page, request }) => {
    const user = await workspace(request);
    await open(page, user);
    await page.getByRole('button', { name: 'Tabella' }).click();
    await page.getByRole('button', { name: 'Preventivi' }).click();
    const detail = page.getByRole('region', { name: 'Preventivi' });
    await expect(detail).toBeVisible();
    await expect(detail.getByRole('heading', { name: 'Preventivi' })).toBeFocused();
    await expect(page.getByRole('button', { name: 'Preventivi' })).toHaveAttribute('aria-current', 'true');
    await expect(detail).toContainText('1,5 h');

    await detail.getByLabel('Stato').selectOption({ label: 'In corso' });
    await expect(rows(page).filter({ hasText: 'Preventivi' })).toContainText('In corso');
    await expect(detail.getByLabel('Stato')).toHaveValue(/.+/);

    const handle = page.getByRole('separator', { name: 'Ridimensiona tabella e dettaglio' });
    await expect(handle).toHaveAttribute('aria-valuenow', '60');
    await handle.focus();
    await page.keyboard.press('ArrowRight');
    await page.keyboard.press('ArrowRight');
    await expect(handle).toHaveAttribute('aria-valuenow', '70');
    await page.keyboard.press('End');
    await expect(handle).toHaveAttribute('aria-valuenow', '75');
    await page.keyboard.press('ArrowLeft');
    await expect(handle).toHaveAttribute('aria-valuenow', '70');

    await page.reload();
    await page.locator('[data-page="planner"]').click();
    await page.getByRole('button', { name: 'Preventivi' }).click();
    await expect(page.getByRole('separator', { name: 'Ridimensiona tabella e dettaglio' })).toHaveAttribute('aria-valuenow', '70');
    const table = await page.locator('.jl-split-primary').boundingBox();
    const whole = await page.locator('.jl-split').boundingBox();
    expect(Math.abs(table.width / whole.width - 0.70)).toBeLessThan(0.03);

    // Closing from the keyboard gives the focus back to the task's row, not to the start of the page.
    await page.getByRole('region', { name: 'Preventivi' }).getByRole('button', { name: 'Chiudi il dettaglio' }).focus();
    await page.keyboard.press('Enter');
    await expect(page.getByRole('separator')).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Preventivi' })).toBeFocused();
    await expect(page.getByRole('button', { name: 'Preventivi' })).not.toHaveAttribute('aria-current', /.*/);
});

for (const theme of ['light', 'dark']) {
    test(`the table view with filters, groups and the detail passes axe in the ${theme} theme`, async ({ page, request }) => {
        const user = await workspace(request, theme);
        await page.setViewportSize({ width: 1280, height: 720 });
        await open(page, user, theme);
        await page.getByRole('button', { name: 'Tabella' }).click();
        await page.getByLabel('Raggruppa per').selectOption('status');
        await page.getByRole('switch', { name: 'Solo in ritardo' }).check();
        await page.getByRole('button', { name: 'Consegna relazione' }).click();
        await expect(page.getByRole('region', { name: 'Consegna relazione' })).toBeVisible();
        const axe = await new AxeBuilder({ page }).include('.jl-page-toolbar').include('.planner-page').withTags(TAGS).analyze();
        expect(axe.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(' ')}`)).toEqual([]);
        const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
        expect(overflow).toBeLessThanOrEqual(0);
    });
}
