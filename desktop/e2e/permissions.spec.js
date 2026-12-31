import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Permessi123!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** An owner's project with one task, shared with a viewer. */
async function sharedProject(request, theme = 'light') {
    const owner = await newUser(request, 'Titolare', theme);
    const viewer = await newUser(request, 'Lettore', theme);
    const headers = { 'X-User-Id': owner.id };
    const project = await (await request.post(`${api}/users/${owner.id}/projects`, { headers, data: { name: 'Progetto condiviso' } })).json();
    const task = await (await request.post(`${api}/users/${owner.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Relazione finale' } })).json();
    const added = await request.post(`${api}/users/${owner.id}/projects/${project.id}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } });
    expect(added.status()).toBe(200);
    return { owner, viewer, project, task };
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="planner"]')).toBeVisible();
}

test('a viewer reads the tasks but is offered nothing that changes them, and the server refuses the change', async ({ page, request }) => {
    const { viewer, project, task } = await sharedProject(request);
    await open(page, viewer);

    await page.locator('[data-page="planner"]').click();
    await expect(page.getByText('Relazione finale')).toBeVisible();
    await expect(page.getByRole('note')).toHaveText(/Puoi vedere le attività di questo progetto ma non modificarle/);
    await expect(page.getByRole('button', { name: 'Attività', exact: true })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Azioni', exact: true })).toHaveCount(0);
    await expect(page.getByRole('group', { name: /Ordine/ })).toHaveCount(0);
    await expect(page.getByRole('checkbox', { name: 'Fatto: Relazione finale' })).toBeDisabled();

    // The table's detail shows status and priority as text, without the controls that would save them.
    await page.getByRole('button', { name: 'Tabella' }).click();
    await page.locator('.jl-wi-open').first().click();
    const detail = page.locator('.jl-wi-detail');
    await expect(detail).toContainText('Relazione finale');
    await expect(detail.locator('select')).toHaveCount(0);
    await expect(detail.getByRole('button', { name: "Apri l'editor" })).toHaveCount(0);

    await page.locator('[data-page="kanban"]').click();
    await expect(page.locator('.kanban-card').first()).toContainText('Relazione finale');
    await expect(page.locator('.kanban-card').first()).toHaveAttribute('draggable', 'false');
    await expect(page.locator('.kanban-card').getByRole('button', { name: 'Azioni', exact: true })).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Attività', exact: true })).toHaveCount(0);

    // Project files: a viewer downloads them but is offered no upload or delete.
    await page.locator('[data-page="dashboard"]').click();
    const files = page.getByTestId('project-files-card');
    await expect(files).toContainText('Ancora nessun file.');
    await expect(files.getByRole('button', { name: 'Carica file' })).toHaveCount(0);

    // The page only reflects the rule: the server is what refuses.
    const headers = { 'X-User-Id': viewer.id };
    const put = await request.put(`${api}/users/${viewer.id}/projects/${project.id}/tasks/${task.id}`, { headers, data: { title: 'Cambiata' } });
    expect(put.status()).toBe(403);
});

test('finance switched off leaves the menu, the command palette and the server, and comes back on', async ({ page, request }) => {
    const user = await newUser(request, 'Moduli');
    const headers = { 'X-User-Id': user.id };
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Progetto finanziato' } })).json();
    await open(page, user);
    await expect(page.locator('[data-page="finance"]')).toBeVisible();

    await page.locator('[data-page="settings"]').click();
    const finance = page.getByRole('switch', { name: 'Finanza' });
    await expect(finance).toBeChecked();
    await finance.uncheck();
    await expect(page.locator('[data-page="finance"]')).toHaveCount(0);
    await expect(page.locator('[data-page="grants"]')).toBeVisible();

    await page.keyboard.press('Control+k');
    await expect(page.locator('.cmd-modal')).toBeVisible();
    await page.keyboard.type('Finanza');
    await expect(page.locator('.cmd-body .list-group-item-action', { hasText: /^\s*(Vai a )?Finanza\s*$/ })).toHaveCount(0);
    await page.keyboard.press('Escape');

    const budgets = `${api}/projects/${project.id}/finance/budgets`;
    expect((await request.get(budgets, { headers })).status()).toBe(403);

    // Kept on the server: after a restart the page is still hidden.
    await page.reload();
    await expect(page.locator('[data-page="planner"]')).toBeVisible();
    await expect(page.locator('[data-page="finance"]')).toHaveCount(0);

    await page.locator('[data-page="settings"]').click();
    await page.getByRole('switch', { name: 'Finanza' }).check();
    await expect(page.locator('[data-page="finance"]')).toBeVisible();
    expect((await request.get(budgets, { headers })).status()).toBe(200);
});

test('the permission report shows what a role can do, exports every role to CSV and prints only itself', async ({ page, request }) => {
    const { owner, viewer } = await sharedProject(request);
    await open(page, owner);
    await page.locator('[data-page="team"]').click();

    const report = page.getByRole('region', { name: 'Ruoli e permessi' });
    await expect(report).toBeVisible();
    const who = report.getByLabel('Mostra i permessi di');
    await expect(who).toHaveValue('project:VIEWER');
    const table = report.getByRole('table', { name: 'Cosa può fare Visualizzatore' });
    const tasks = table.getByRole('row', { name: /^Attività/ });
    await expect(tasks.getByRole('cell').nth(0)).toHaveText(/Sì/);
    await expect(tasks.getByRole('cell').nth(1)).toHaveText('No');

    await who.selectOption('project:EDITOR');
    await expect(report.getByRole('table', { name: 'Cosa può fare Editore' }).getByRole('row', { name: /^Attività/ }).getByRole('cell').nth(1)).toHaveText(/Sì/);

    // A member's own permissions, as the server computes them.
    await who.selectOption(`member:${viewer.id}`);
    await expect(report.getByRole('table', { name: 'Cosa può fare Lettore' }).getByRole('row', { name: /^Attività/ }).getByRole('cell').nth(1)).toHaveText('No');

    const [download] = await Promise.all([
        page.waitForEvent('download'),
        report.getByRole('button', { name: 'Esporta CSV' }).click(),
    ]);
    expect(download.suggestedFilename()).toBe('librepm-permissions.csv');
    const csv = readFileSync(await download.path(), 'utf8');
    expect(csv.charCodeAt(0)).toBe(0xfeff);
    const [heading, ...lines] = csv.slice(1).trim().split('\r\n');
    expect(heading).toMatch(/^Modulo,Area,Azione,Proprietario,Amministratore,Editore,Visualizzatore,/);
    expect(heading).toContain('Responsabile finanziario');
    const taskWrite = lines.find((line) => line.startsWith('Funzioni di base,Attività,Modifica,'));
    expect(taskWrite.split(',').slice(3, 7)).toEqual(['Sì', 'Sì', 'Sì', 'No']);

    await page.evaluate(() => { window.__printed = 0; window.print = () => { window.__printed += 1; window.__printClass = document.body.classList.contains('jl-printing-permissions'); }; });
    await report.getByRole('button', { name: 'Stampa' }).click();
    expect(await page.evaluate(() => [window.__printed, window.__printClass])).toEqual([1, true]);
    // On paper only the report's table remains: navigation and the report's own controls are hidden.
    await page.emulateMedia({ media: 'print' });
    await expect(report.getByRole('table')).toBeVisible();
    await expect(page.locator('[data-page="planner"]')).toBeHidden();
    await expect(who).toBeHidden();
    await page.emulateMedia({ media: 'screen' });
});

for (const theme of ['light', 'dark']) {
    test(`permission report, module switches and read-only notice pass axe (${theme})`, async ({ page, request }) => {
        const { owner, viewer } = await sharedProject(request, theme);
        const scan = async (selector) => {
            const result = await new AxeBuilder({ page }).withTags(TAGS).include(selector).analyze();
            expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`), selector).toEqual([]);
        };
        await open(page, owner, theme);
        await page.locator('[data-page="team"]').click();
        await expect(page.getByRole('region', { name: 'Ruoli e permessi' }).getByRole('table')).toBeVisible();
        await scan('.jl-perm');
        await page.locator('[data-page="settings"]').click();
        await expect(page.getByRole('switch', { name: 'Finanza' })).toBeVisible();
        await scan('.jl-modules');
        await expect(page.locator('.jl-profile-option').first()).toBeVisible();
        await scan('.jl-profile-option');

        const other = await page.context().newPage();
        await open(other, viewer, theme);
        await other.locator('[data-page="planner"]').click();
        await expect(other.getByRole('note')).toBeVisible();
        const result = await new AxeBuilder({ page: other }).withTags(TAGS).include('.jl-readonly-note').analyze();
        expect(result.violations).toEqual([]);
    });
}
