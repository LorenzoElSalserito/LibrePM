import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const today = isoDay(new Date());
const firstOfYear = `${new Date().getFullYear()}-01-01`;

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Budget12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project with a task, a viewer and a draft budget with two lines. */
async function workspace(request, theme = 'light') {
    const owner = await newUser(request, 'Tesoriera', theme);
    const viewer = await newUser(request, 'Revisore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Festival di quartiere' } })).json();
    const base = `${projects}/${project.id}`;
    const task = await (await request.post(`${base}/tasks`, { headers, data: { title: 'Allestimento' } })).json();
    expect((await request.post(`${base}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    const finance = `${api}/projects/${project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers, data: { name: 'Bilancio festival' } })).json();
    const line = async (name, category, plannedAmount) =>
        (await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers, data: { name, category, plannedAmount } })).json());
    const travel = await line('Trasporti', 'TRAVEL', 1000);
    const staff = await line('Personale', 'PERSONNEL', 600);
    return { owner, viewer, project, base, headers, task, finance, budget, travel, staff };
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'finance');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="finance"]')).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const tab = (page, name) => main(page).getByRole('button', { name, exact: true }).click();
const lines = async (request, s, budgetId) => Object.fromEntries((await (await request.get(`${s.finance}/budgets/${budgetId}/lines`, { headers: s.headers })).json())
    .map((l) => [l.name, l]));

test('an approved budget is locked, a revision takes over its costs and the history tells what changed', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner);

    // A draft changes freely: quantity times unit cost makes the planned amount.
    await main(page).getByLabel('Quantità di Personale').fill('10');
    await main(page).getByLabel('Costo unitario di Personale').fill('45.5');
    await main(page).getByLabel('Costo unitario di Personale').blur();
    await expect.poll(async () => (await lines(request, s, s.budget.id)).Personale.plannedAmount).toBe(455);
    await expect(main(page).getByLabel('Pianificato per Personale')).toHaveCount(0);

    await main(page).getByRole('button', { name: 'Approva' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Approva' }).click();
    await expect(main(page).getByRole('note')).toContainText('In vigore dal');
    // Approved: the plan is read only, committed and forecast still change, costs are still recorded.
    await expect(main(page).getByLabel('Pianificato per Trasporti')).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Aggiungi voce' })).toHaveCount(0);
    await main(page).getByLabel('Impegnato per Trasporti').fill('200');
    await main(page).getByLabel('Impegnato per Trasporti').blur();
    await expect.poll(async () => (await lines(request, s, s.budget.id)).Trasporti.committedAmount).toBe(200);
    expect((await request.post(`${s.finance}/costs`, { headers: s.headers,
        data: { budgetLineId: s.travel.id, amount: 300, costDate: today, description: 'Pullman' } })).status()).toBe(200);
    await page.reload();
    await expect(main(page).getByLabel('Riepilogo del budget')).toContainText('300,00');

    // The revision is a draft whose plan can change; approving it supersedes version 1 and moves the cost.
    await main(page).getByRole('button', { name: 'Nuova revisione' }).click();
    await expect(page.getByText('Revisione creata')).toBeVisible();
    await expect(main(page).getByRole('note')).toContainText('Revisione della versione 1');
    await expect(main(page).getByRole('button', { name: 'Nuova revisione' })).toHaveCount(0);
    await main(page).getByLabel('Pianificato per Trasporti').fill('1500');
    await main(page).getByLabel('Pianificato per Trasporti').blur();
    await main(page).getByRole('button', { name: 'Approva' }).click();
    await expect(page.getByRole('dialog')).toContainText('La versione 1 viene sostituita');
    await page.getByRole('dialog').getByRole('button', { name: 'Approva' }).click();
    await expect(page.getByText('Budget approvato')).toBeVisible();

    const budgets = await (await request.get(`${s.finance}/budgets`, { headers: s.headers })).json();
    const revised = budgets.find((b) => b.version === 2);
    expect(revised.status).toBe('APPROVED');
    expect(budgets.find((b) => b.version === 1).status).toBe('SUPERSEDED');
    expect((await lines(request, s, revised.id)).Trasporti).toMatchObject({ plannedAmount: 1500, actualAmount: 300 });

    await main(page).getByRole('button', { name: 'Cronologia' }).click();
    const history = main(page).getByRole('region', { name: 'Cronologia' });
    await expect(history).toContainText('Approvato');
    await expect(history).toContainText(/Trasporti: Pianificato da 1\.?000,00 a 1\.?500,00/);
    await expect(history).toContainText('Sostituito dalla versione 2');
    await expect(history).toContainText('Tesoriera');

    // The superseded version stays readable and changes nothing.
    await main(page).getByLabel('Budget', { exact: true }).selectOption({ label: 'Bilancio festival · v1 · Sostituito' });
    await expect(main(page).getByRole('note')).toContainText('sola lettura');
    await expect(main(page).locator('.fin-table input')).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Approva' })).toHaveCount(0);
});

test('rates price the recorded time and the analytics show it month by month', async ({ page, request }) => {
    const s = await workspace(request);
    expect((await request.post(`${api}/time-entries`, { headers: s.headers,
        data: { taskId: s.task.id, entryDate: today, durationMinutes: 90 } })).status()).toBe(201);
    expect((await request.post(`${s.finance}/costs`, { headers: s.headers,
        data: { budgetLineId: s.travel.id, amount: 80, costDate: today, description: 'Furgone' } })).status()).toBe(200);
    await open(page, s.owner);

    await tab(page, 'Tariffe');
    await expect(page.getByText('Ancora nessuna tariffa.')).toBeVisible();
    const form = page.getByRole('form', { name: 'Aggiungi una tariffa' });
    await expect(form.getByLabel('Si applica a')).toHaveValue('');
    await form.getByLabel('Tariffa oraria').fill('40');
    await form.getByLabel('Valida dal').fill(firstOfYear);
    await form.getByRole('button', { name: 'Aggiungi' }).click();
    await expect(page.getByText('Tariffa aggiunta')).toBeVisible();
    await expect(page.getByTestId('rate-row').filter({ hasText: 'Tutto il progetto' })).toContainText('Ancora in uso');
    // A second rate over the same days is refused.
    await form.getByLabel('Tariffa oraria').fill('50');
    await form.getByLabel('Valida dal').fill(today);
    await form.getByRole('button', { name: 'Aggiungi' }).click();
    await expect(page.getByRole('alert').filter({ hasText: 'Another rate already covers part of this period' })).toBeVisible();
    await expect(page.getByTestId('rate-row')).toHaveCount(1);

    await tab(page, 'Analisi');
    const labor = main(page).getByRole('region', { name: 'Costo del tempo registrato' });
    await expect(labor).toContainText('1,5 h');
    await expect(labor).toContainText('60,00');
    const report = main(page).getByRole('region', { name: 'Costi per periodo' });
    const month = report.getByRole('row').filter({ hasText: new Date().toLocaleDateString('it-IT', { month: 'long' }) });
    await expect(month).toContainText('80,00');
    await expect(month).toContainText('60,00');
    await expect(month).toContainText('140,00');
    await report.getByLabel('Dal').fill(`${new Date().getFullYear() - 10}-01-01`);
    await report.getByRole('button', { name: 'Mostra' }).click();
    await expect(page.getByRole('alert').filter({ hasText: 'The period is too long' })).toBeVisible();
});

test('a viewer reads budgets, rates and funding and changes nothing', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${s.finance}/rates`, { headers: s.headers, data: { hourlyRate: 30, effectiveFrom: firstOfYear } });
    await request.post(`${s.finance}/funding`, { headers: s.headers, data: { name: 'Comune', totalAmount: 900 } });
    await open(page, s.viewer);

    await expect(main(page).getByRole('heading', { name: 'Bilancio festival' })).toBeVisible();
    await expect(main(page).locator('.fin-table input, .fin-table select')).toHaveCount(0);
    for (const name of ['Approva', 'Nuovo budget', 'Aggiungi voce', 'Elimina budget']) {
        await expect(main(page).getByRole('button', { name, exact: true })).toHaveCount(0);
    }
    await tab(page, 'Tariffe');
    await expect(page.getByTestId('rate-row')).toHaveCount(1);
    await expect(page.getByRole('form', { name: 'Aggiungi una tariffa' })).toHaveCount(0);
    await expect(page.getByTestId('rate-row').getByRole('button')).toHaveCount(0);
    await tab(page, 'Finanziamenti');
    await expect(main(page).getByLabel('Nome', { exact: true })).toBeDisabled();
    await expect(main(page).getByRole('button', { name: 'Aggiungi fonte di finanziamento' })).toHaveCount(0);
});

test('a funding cell the server refuses goes back to the saved value', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${s.finance}/funding`, { headers: s.headers, data: { name: 'Fondazione', totalAmount: 500 } });
    await open(page, s.owner);
    await tab(page, 'Finanziamenti');
    const currency = main(page).getByLabel('Valuta', { exact: true });
    await expect(currency).toHaveValue('EUR');
    await currency.fill('x1');
    await currency.blur();
    await expect(page.getByRole('alert').filter({ hasText: 'Invalid currency' })).toBeVisible();
    await expect(currency).toHaveValue('EUR');
    await currency.fill('chf');
    await currency.blur();
    await expect.poll(async () => (await (await request.get(`${s.finance}/funding`, { headers: s.headers })).json())[0].currency).toBe('CHF');
});

for (const theme of ['light', 'dark']) {
    test(`budget, history, rates and analytics pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await request.post(`${s.finance}/budgets/${s.budget.id}/approve`, { headers: s.headers });
        await request.post(`${s.finance}/costs`, { headers: s.headers, data: { budgetLineId: s.travel.id, amount: 1200, costDate: today, description: 'Palco' } });
        await request.post(`${s.finance}/rates`, { headers: s.headers, data: { hourlyRate: 30, effectiveFrom: firstOfYear } });
        await request.post(`${api}/time-entries`, { headers: s.headers, data: { taskId: s.task.id, entryDate: today, durationMinutes: 30 } });
        await open(page, s.owner, theme);

        await main(page).getByRole('button', { name: 'Cronologia' }).click();
        await expect(main(page).getByRole('region', { name: 'Cronologia' }).getByRole('listitem').first()).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} budget`).toEqual([]);
        await tab(page, 'Tariffe');
        await expect(page.getByTestId('rate-row')).toHaveCount(1);
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} rates`).toEqual([]);
        await tab(page, 'Analisi');
        await expect(main(page).getByRole('region', { name: 'Costi per periodo' }).getByRole('table')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} analytics`).toEqual([]);
        await tab(page, 'Finanziamenti');
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} funding`).toEqual([]);
    });
}
