import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFile } from 'node:fs/promises';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return isoDay(d); };

/** A project with a budget, a funding source and a late grant obligation, owned by one person. */
async function workspace(request, theme = 'light') {
    const username = `report${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const owner = await (await request.post(`${api}/users`, { data: { username, displayName: 'Tesoriera', password: 'Reports12345!' } })).json();
    const headers = { 'X-User-Id': owner.id };
    await request.put(`${api}/settings`, { headers, data: { theme } });
    const project = await (await request.post(`${api}/users/${owner.id}/projects`, { headers, data: { name: 'Biblioteca diffusa' } })).json();
    const finance = `${api}/projects/${project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers, data: { name: 'Piano', currency: 'EUR' } })).json();
    await request.post(`${finance}/budgets/${budget.id}/lines`, { headers, data: { name: 'Scaffali', category: 'EQUIPMENT', plannedAmount: 2000 } });
    await request.post(`${finance}/budgets/${budget.id}/approve`, { headers });
    await request.post(`${finance}/funding`, { headers, data: { name: 'Fondazione', type: 'GRANT', totalAmount: 1500 } });
    expect((await request.post(`${api}/projects/${project.id}/grants/obligations`, { headers,
        data: { title: 'Relazione finale', deadline: inDays(-3) } })).status()).toBe(200);
    return { owner, headers, project };
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'analytics');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="analytics"]')).toHaveAttribute('aria-current', 'page');
    await page.locator('#main-content').getByRole('button', { name: 'Report', exact: true }).click();
    await expect(page.locator('#main-content').getByRole('heading', { name: 'Prepara un report' })).toBeVisible();
}

const main = (page) => page.locator('#main-content');

async function download(page, trigger) {
    const [file] = await Promise.all([page.waitForEvent('download'), trigger()]);
    return { name: file.suggestedFilename(), bytes: await readFile(await file.path()) };
}

test('the reports page downloads each report in the chosen format and checks the period', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner);
    await main(page).getByLabel('Progetto', { exact: true }).selectOption(s.project.id);

    const ods = await download(page, () => main(page).getByRole('button', { name: 'Scarica', exact: true }).click());
    expect(ods.name).toMatch(/^LibrePM-budget-\d{4}-\d{2}-\d{2}\.ods$/);
    expect(ods.bytes.subarray(0, 2).toString()).toBe('PK');
    await expect(main(page).getByRole('status').filter({ hasText: 'Report scaricato' })).toHaveCount(1);

    await main(page).getByRole('radio', { name: 'Salute dei bandi', exact: true }).check();
    await main(page).getByRole('radio', { name: 'Markdown' }).check();
    const md = await download(page, () => main(page).getByRole('button', { name: 'Scarica', exact: true }).click());
    expect(md.name).toMatch(/\.md$/);
    const text = md.bytes.toString('utf8');
    expect(text).toContain('# Report salute dei bandi — Biblioteca diffusa');
    expect(text).toContain('Relazione finale');

    await main(page).getByRole('radio', { name: 'Tempi e costi', exact: true }).check();
    await main(page).getByLabel('Dal', { exact: true }).fill(inDays(0));
    await main(page).getByLabel('Al', { exact: true }).fill(inDays(-10));
    await expect(main(page).getByText("Scegli entrambi i giorni, la fine non prima dell'inizio.")).toBeVisible();
    await expect(main(page).getByLabel('Al', { exact: true })).toHaveAttribute('aria-invalid', 'true');
    await expect(main(page).getByRole('button', { name: 'Scarica', exact: true })).toBeDisabled();
    await main(page).getByLabel('Al', { exact: true }).fill(inDays(0));
    await main(page).getByRole('radio', { name: 'CSV' }).check();
    const csv = await download(page, () => main(page).getByRole('button', { name: 'Scarica', exact: true }).click());
    expect(csv.name).toMatch(/^LibrePM-time-cost-.*\.csv$/);

    await main(page).getByRole('radio', { name: 'Portfolio', exact: true }).check();
    await expect(main(page).getByLabel('Progetto', { exact: true })).toHaveCount(0);
    await main(page).getByRole('radio', { name: 'XLSX' }).check();
    const xlsx = await download(page, () => main(page).getByRole('button', { name: 'Scarica', exact: true }).click());
    expect(xlsx.name).toMatch(/^LibrePM-portfolio-.*\.xlsx$/);
    expect(xlsx.bytes.subarray(0, 2).toString()).toBe('PK');

    // Without the finance module the budget and time reports are not offered; the server refuses them anyway.
    await request.put(`${api}/users/${s.owner.id}/modules`, { headers: s.headers, data: { finance: false } });
    await page.reload();
    await main(page).getByRole('button', { name: 'Report', exact: true }).click();
    await expect(main(page).getByRole('radio', { name: 'Budget', exact: true })).toHaveCount(0);
    await expect(main(page).getByRole('radio', { name: 'Salute dei bandi', exact: true })).toBeVisible();
    expect((await request.get(`${api}/projects/${s.project.id}/reports/budget`, { headers: s.headers })).status()).toBe(403);

    // Without the portfolio module the portfolio report is not offered either.
    await request.put(`${api}/users/${s.owner.id}/modules`, { headers: s.headers, data: { portfolio: false } });
    await page.reload();
    await main(page).getByRole('button', { name: 'Report', exact: true }).click();
    await expect(main(page).getByRole('radio', { name: 'Salute dei bandi', exact: true })).toBeVisible();
    await expect(main(page).getByRole('radio', { name: 'Portfolio', exact: true })).toHaveCount(0);
    // With grants off too (as in the personal profile) the tab says so instead of breaking.
    await request.put(`${api}/users/${s.owner.id}/modules`, { headers: s.headers, data: { grants: false } });
    await page.reload();
    await main(page).getByRole('button', { name: 'Report', exact: true }).click();
    await expect(main(page).getByText('Nessun report disponibile: i moduli «Finanza», «Bandi» e «Portfolio» sono spenti.', { exact: false })).toBeVisible();
    await expect(main(page).getByRole('radio')).toHaveCount(0);
});

test('saved reports keep their choices, favourites come first, and they can be removed', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner);
    await main(page).getByLabel('Progetto', { exact: true }).selectOption(s.project.id);
    const list = main(page).getByTestId('saved-reports');
    await expect(list).toContainText('Ancora nessun report salvato');

    await main(page).getByRole('radio', { name: 'Tempi e costi', exact: true }).check();
    await main(page).getByLabel('Dal', { exact: true }).fill('2026-01-01');
    await main(page).getByLabel('Al', { exact: true }).fill('2026-06-30');
    await main(page).getByRole('radio', { name: 'PDF' }).check();
    await main(page).getByLabel('Salva queste scelte come').fill('Semestre per il direttivo');
    await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(list.getByTestId('saved-report')).toHaveCount(1);
    await expect(list).toContainText('Tempi e costi · Biblioteca diffusa · 2026-01-01 – 2026-06-30 · PDF');

    await main(page).getByRole('radio', { name: 'Portfolio', exact: true }).check();
    await main(page).getByLabel('Salva queste scelte come').fill('Andamento generale');
    await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(list.locator('.dash-row-title')).toHaveText(['Andamento generale', 'Semestre per il direttivo']);

    // A favourite comes first and is remembered by the server.
    const star = list.getByRole('button', { name: 'Preferito: Semestre per il direttivo' });
    await star.click();
    await expect(list.locator('.dash-row-title')).toHaveText(['Semestre per il direttivo', 'Andamento generale']);
    await expect(list.getByRole('button', { name: 'Preferito: Semestre per il direttivo' })).toHaveAttribute('aria-pressed', 'true');
    const views = await (await request.get(`${api}/users/${s.owner.id}/views`, { headers: s.headers })).json();
    const favourite = views.find((v) => v.name === 'Semestre per il direttivo');
    expect(JSON.parse(favourite.filtersJson)).toEqual({ kind: 'time-cost', format: 'pdf', from: '2026-01-01', to: '2026-06-30', favorite: true });

    // Using a saved report restores its choices in the form; its own download uses them as saved.
    await list.getByRole('button', { name: 'Usa le scelte di Semestre per il direttivo' }).click();
    await expect(main(page).getByRole('radio', { name: 'Tempi e costi', exact: true })).toBeChecked();
    await expect(main(page).getByLabel('Dal', { exact: true })).toHaveValue('2026-01-01');
    await expect(main(page).getByRole('radio', { name: 'PDF' })).toBeChecked();
    const pdf = await download(page, () => list.getByRole('button', { name: 'Scarica Semestre per il direttivo' }).click());
    expect(pdf.bytes.subarray(0, 4).toString()).toBe('%PDF');

    await list.getByRole('button', { name: 'Elimina Andamento generale' }).click();
    await page.getByRole('dialog', { name: 'Eliminare questo report salvato?' }).getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(list.locator('.dash-row-title')).toHaveText(['Semestre per il direttivo']);
    await expect(list.getByRole('heading')).toBeFocused();

    // The server checks a saved report as well: unknown fields or a reversed period are refused.
    const bad = await request.post(`${api}/users/${s.owner.id}/views`, { headers: s.headers,
        data: { name: 'x', viewType: 'REPORT', projectId: s.project.id, filtersJson: JSON.stringify({ kind: 'time-cost', from: '2026-02-01', to: '2026-01-01' }) } });
    expect(bad.status()).toBe(400);
    const odd = await request.post(`${api}/users/${s.owner.id}/views`, { headers: s.headers,
        data: { name: 'x', viewType: 'REPORT', filtersJson: JSON.stringify({ kind: 'portfolio', script: 'x' }) } });
    expect(odd.status()).toBe(400);
});

for (const theme of ['light', 'dark']) {
    test(`the reports page passes axe in the ${theme} theme and fits a narrow window`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await open(page, s.owner, theme);
        await main(page).getByLabel('Progetto', { exact: true }).selectOption(s.project.id);
        await main(page).getByRole('radio', { name: 'Tempi e costi', exact: true }).check();
        await main(page).getByLabel('Salva queste scelte come').fill('Mensile');
        await main(page).getByRole('button', { name: 'Salva', exact: true }).click();
        await expect(main(page).getByTestId('saved-report')).toHaveCount(1);
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} reports`).toEqual([]);

        await page.setViewportSize({ width: 420, height: 900 });
        const overflow = await main(page).evaluate((el) => el.scrollWidth - el.clientWidth);
        expect(overflow).toBeLessThanOrEqual(1);
        await main(page).getByRole('radio', { name: 'Salute dei bandi', exact: true }).focus();
        await page.keyboard.press('ArrowDown');
        await expect(main(page).getByRole('radio', { name: 'Portfolio', exact: true })).toBeChecked();
    });
}

test('overload colours on the resources page are shown only to who manages the team', async ({ browser, request }) => {
    const s = await workspace(request);
    const viewer = await (await request.post(`${api}/users`, { data: { username: `lettore${Date.now()}`, displayName: 'Lettore', password: 'Reports12345!' } })).json();
    expect((await request.post(`${api}/users/${s.owner.id}/projects/${s.project.id}/members`, { headers: s.headers,
        data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    // Ten hours due today: an overloaded day for the person who has to do it.
    expect((await request.post(`${api}/users/${s.owner.id}/projects/${s.project.id}/tasks`, { headers: s.headers,
        data: { title: 'Catalogare i libri', deadline: isoDay(new Date()), estimatedEffort: 600, assignedToId: viewer.id } })).status()).toBe(201);

    for (const [user, manages] of [[s.owner, true], [viewer, false]]) {
        const page = await browser.newPage();
        await page.addInitScript(({ id }) => {
            localStorage.setItem('librepm_autologin_enabled', 'true');
            localStorage.setItem('librepm_last_user_id', id);
            localStorage.setItem('librepm_lastPage', 'resources');
            localStorage.setItem('librepm_language', 'it');
            localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
            localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
        }, { id: user.id });
        await page.goto('/');
        await expect(page.locator('[data-page="resources"]')).toHaveAttribute('aria-current', 'page');
        await expect(main(page).getByRole('combobox', { name: 'Progetto' }).first()).toHaveValue(s.project.id);
        await expect(main(page).getByText('Lettore').first()).toBeVisible();
        // The legend appears with the project's members; for a reader it must never appear.
        const overloaded = main(page).locator('td.bg-danger-subtle');
        if (manages) {
            await expect(main(page).getByText('Sovraccarico (> 8h)')).toBeVisible();
            await expect(overloaded).toHaveCount(1);
        } else {
            await expect(main(page).getByText('Sovraccarico (> 8h)')).toHaveCount(0);
            await expect(main(page).locator('td.bg-success-subtle, td.bg-warning-subtle, td.bg-danger-subtle')).toHaveCount(0);
            await expect(main(page).locator('td.bg-light').filter({ hasText: '10 h' })).toHaveCount(1);
        }
        await page.close();
    }
});
