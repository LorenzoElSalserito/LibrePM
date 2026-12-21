import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return isoDay(d); };

/** A project with two overdue tasks (one a milestone), a high risk and a budget, and a second project of nobody else's. */
async function workspace(request, theme = 'light') {
    const username = `cruscotto${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const owner = await (await request.post(`${api}/users`, { data: { username, displayName: 'Direttrice', password: 'Dashboard12345!' } })).json();
    const headers = { 'X-User-Id': owner.id };
    await request.put(`${api}/settings`, { headers, data: { theme } });
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Festival di primavera' } })).json();
    const tasks = `${projects}/${project.id}/tasks`;
    expect((await request.post(tasks, { headers, data: { title: 'Stampare le locandine', deadline: inDays(-2) } })).status()).toBe(201);
    expect((await request.post(tasks, { headers, data: { title: 'Apertura delle iscrizioni', type: 'MILESTONE', deadline: inDays(-6) } })).status()).toBe(201);
    expect((await request.post(tasks, { headers, data: { title: 'Montare il palco', deadline: inDays(9) } })).status()).toBe(201);
    expect((await request.post(`${projects}/${project.id}/risks`, { headers, data: { description: 'Pioggia', probability: 'MEDIUM', impact: 'HIGH' } })).status()).toBe(201);
    const finance = `${api}/projects/${project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers, data: { name: 'Piano', currency: 'EUR' } })).json();
    const line = await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers, data: { name: 'Service', category: 'TRAVEL', plannedAmount: 1000 } })).json();
    await request.post(`${finance}/budgets/${budget.id}/approve`, { headers });
    await request.post(`${finance}/costs`, { headers, data: { budgetLineId: line.id, amount: 850, costDate: inDays(0), description: 'Acconto' } });
    return { owner, headers, project, layout: `${api}/users/${owner.id}/dashboard-layout` };
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'dashboard');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="dashboard"]')).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const order = async (page) => {
    await expect(main(page).getByTestId('dashboard-grid')).toBeVisible();
    return main(page).locator('[data-widget]').evaluateAll((cells) => cells.map((cell) => cell.dataset.widget));
};
const saved = async (request, s) => (await (await request.get(s.layout, { headers: s.headers })).json()).widgets;

test('the dashboard shows the registry metrics, health without a ranking and the late lists', async ({ page, request }) => {
    const s = await workspace(request);
    const failures = [];
    page.on('response', (response) => { if (response.url().includes('/api/') && response.status() >= 400) failures.push(`${response.status()} ${response.url()}`); });
    await open(page, s.owner);
    await main(page).getByLabel('Progetto in evidenza').selectOption(s.project.id);

    const tile = (id) => main(page).locator(`.dash-kpi[data-metric="${id}"]`);
    await expect(tile('overdue_tasks').locator('.jl-kpi-value')).toHaveText('2');
    await expect(tile('late_milestones').locator('.jl-kpi-value')).toHaveText('1');
    await expect(tile('late_milestones')).toContainText('Da seguire');
    await expect(tile('high_risks').locator('.jl-kpi-value')).toHaveText('1');
    await expect(tile('completion').locator('.jl-kpi-value')).toHaveText('0%');

    const health = main(page).getByTestId('project-health-row');
    await expect(health).toHaveCount(1);
    await expect(health).toContainText('Festival di primavera');
    await expect(health).toContainText('2 task in ritardo · 1 milestone in ritardo · 1 rischio alto');
    await expect(health).toContainText('Da seguire');
    await expect(main(page).locator('.bi-trophy')).toHaveCount(0);
    await expect(main(page).getByText('#1', { exact: true })).toHaveCount(0);

    const overdue = main(page).getByTestId('dash-overdue_list');
    await expect(overdue.locator('.dash-row-title')).toHaveText(['Apertura delle iscrizioni', 'Stampare le locandine']);
    await expect(main(page).getByTestId('dash-late_milestones').locator('.dash-row-title')).toHaveText(['Apertura delle iscrizioni']);

    const budget = main(page).getByTestId('dash-budget');
    await expect(budget.getByRole('progressbar', { name: 'Budget utilizzato' })).toHaveAttribute('aria-valuenow', '85');
    await expect(budget).toContainText('Da seguire');
    await budget.getByRole('button', { name: 'Apri il budget' }).click();
    await expect(page.locator('[data-page="finance"]')).toHaveAttribute('aria-current', 'page');
    expect(failures).toEqual([]);

    // With the finance module off, the budget figures are not shown and their panel says why.
    await request.put(`${api}/users/${s.owner.id}/modules`, { headers: s.headers, data: { finance: false } });
    await page.locator('[data-page="dashboard"]').click();
    await expect(main(page).getByTestId('dash-budget')).toContainText('il modulo finanza è spento');
    await expect(main(page).getByTestId('funding-coverage')).toHaveCount(0);
});

test('widgets are added, removed and reordered from the keyboard, kept per person and reset to the default', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner);
    const initial = await order(page);
    expect(initial.slice(0, 5)).toEqual(['kpi:completion', 'kpi:overdue_tasks', 'kpi:late_milestones', 'kpi:high_risks', 'project_health']);

    const customize = page.getByRole('button', { name: 'Personalizza la dashboard' });
    await customize.click();
    await expect(customize).toHaveAttribute('aria-pressed', 'true');
    const editor = main(page).getByTestId('dashboard-editor');
    await expect(editor).toBeVisible();

    // Moving earlier from the keyboard keeps the focus on the widget's button; at the top it moves to "later".
    const earlier = main(page).getByRole('button', { name: 'Sposta Salute dei progetti prima' });
    await earlier.focus();
    await page.keyboard.press('Enter');
    await expect(main(page).getByRole('status').filter({ hasText: 'Salute dei progetti spostato in posizione 4 di' })).toHaveCount(1);
    expect((await order(page)).indexOf('project_health')).toBe(3);
    await expect(earlier).toBeFocused();
    for (let i = 0; i < 3; i++) await page.keyboard.press('Enter');
    await expect.poll(() => order(page).then((o) => o[0])).toBe('project_health');
    await expect(earlier).toBeDisabled();
    await expect(main(page).getByRole('button', { name: 'Sposta Salute dei progetti dopo' })).toBeFocused();
    await expect.poll(() => saved(request, s).then((w) => w?.[0])).toBe('project_health');

    // Removing gives the focus to the picker, which offers the widget again.
    await main(page).getByRole('button', { name: 'Togli Stime' }).click();
    const picker = editor.getByLabel('Aggiungi un widget');
    await expect(picker).toBeFocused();
    await expect(main(page).locator('[data-widget="estimates"]')).toHaveCount(0);
    await picker.selectOption('estimates');
    await editor.getByRole('button', { name: 'Aggiungi', exact: true }).click();
    await expect.poll(() => order(page).then((o) => o.at(-1))).toBe('estimates');
    await picker.selectOption('kpi:obligations_overdue');
    await editor.getByRole('button', { name: 'Aggiungi', exact: true }).click();
    await expect(main(page).locator('.dash-kpi[data-metric="obligations_overdue"]')).toBeVisible();
    const chosen = await order(page);
    await expect.poll(() => saved(request, s)).toEqual(chosen);

    // The layout survives a reload; another person keeps the default.
    await editor.getByRole('button', { name: 'Fatto' }).click();
    await expect(editor).toHaveCount(0);
    await page.reload();
    await expect(main(page).locator('[data-widget]').first()).toBeVisible();
    expect(await order(page)).toEqual(chosen);

    await page.getByRole('button', { name: 'Personalizza la dashboard' }).click();
    await main(page).getByRole('button', { name: 'Ripristina la disposizione predefinita' }).click();
    await expect(main(page).getByRole('status').filter({ hasText: 'Disposizione predefinita ripristinata' })).toHaveCount(1);
    await expect.poll(() => saved(request, s)).toBeNull();
    expect(await order(page)).toEqual(initial);
    await expect(main(page).getByRole('button', { name: 'Ripristina la disposizione predefinita' })).toBeDisabled();
});

for (const theme of ['light', 'dark']) {
    test(`the dashboard and its editor pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await open(page, s.owner, theme);
        await main(page).getByLabel('Progetto in evidenza').selectOption(s.project.id);
        await expect(main(page).getByTestId('dash-budget').getByRole('progressbar')).toBeVisible();
        const check = async (label) => {
            const results = await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze();
            expect(results.violations.map((v) => `${label}: ${v.id} ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
        };
        await check('dashboard');
        await page.getByRole('button', { name: 'Personalizza la dashboard' }).click();
        await expect(main(page).getByTestId('dashboard-editor')).toBeVisible();
        await check('editor');
        await page.setViewportSize({ width: 420, height: 900 });
        await check('narrow');
        const overflow = await page.evaluate(() => document.querySelector('#main-content').scrollWidth - document.querySelector('#main-content').clientWidth);
        expect(overflow).toBeLessThanOrEqual(0);
    });
}
