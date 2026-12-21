import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

/** An approved budget of 1000 € on one line, owned by the person responsible for the project. */
async function workspace(request, theme = 'light') {
    const username = `soglia${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const owner = await (await request.post(`${api}/users`, { data: { username, displayName: 'Responsabile', password: 'Threshold12345!' } })).json();
    const headers = { 'X-User-Id': owner.id };
    await request.put(`${api}/settings`, { headers, data: { theme } });
    const project = await (await request.post(`${api}/users/${owner.id}/projects`, { headers, data: { name: 'Mercatino solidale' } })).json();
    const finance = `${api}/projects/${project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers, data: { name: 'Bilancio mercatino' } })).json();
    const line = await (await request.post(`${finance}/budgets/${budget.id}/lines`, { headers, data: { name: 'Banchi', category: 'EVENTS', plannedAmount: 1000 } })).json();
    await request.post(`${finance}/budgets/${budget.id}/approve`, { headers });
    const task = await (await request.post(`${api}/users/${owner.id}/projects/${project.id}/tasks`, { headers, data: { title: `Prenotare la piazza ${username}` } })).json();
    return { owner, headers, project, finance, budget, line, task, word: username };
}

async function open(page, user, start, theme = 'light') {
    await page.addInitScript(({ id, theme, start }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', start);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme, start });
    await page.goto('/');
    await expect(page.locator(`[data-page="${start}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');

for (const theme of ['light', 'dark']) {
    test(`${theme}: the budget alert threshold is set on the budget and warns the responsible person once`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await open(page, s.owner, 'finance', theme);
        const field = main(page).getByLabel('Soglia di avviso (%)');
        await expect(field).toHaveValue('80');
        await expect(main(page).getByText('Il responsabile del progetto riceve un avviso una volta')).toBeVisible();

        await field.fill('150');
        await expect(field).toHaveAttribute('aria-invalid', 'true');
        await expect(main(page).getByText('Inserisci un numero intero da 1 a 100.')).toBeVisible();
        await expect(main(page).getByRole('button', { name: 'Salva la soglia' })).toBeDisabled();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} threshold`).toEqual([]);
        await field.fill('60');
        await main(page).getByRole('button', { name: 'Salva la soglia' }).click();
        await expect(page.locator('.Toastify').getByText('Soglia di avviso salvata')).toBeVisible();
        const budgets = await (await request.get(`${s.finance}/budgets`, { headers: s.headers })).json();
        expect(budgets[0].alertThreshold).toBe(60);

        for (const amount of [400, 250, 50]) {
            await request.post(`${s.finance}/costs`, { headers: s.headers,
                data: { budgetLineId: s.line.id, amount, costDate: new Date().toISOString().slice(0, 10), description: `Spesa ${amount}` } });
        }
        const listed = await (await request.get(`${api}/notifications?types=BUDGET_THRESHOLD`, { headers: s.headers })).json();
        expect(listed.total).toBe(1);

        // The notification center files it under its own reason and leads back to the budget.
        await page.getByTitle('Notifiche').click();
        await page.getByRole('button', { name: 'Tutte le notifiche' }).click();
        await main(page).getByLabel('Motivo').selectOption({ label: 'Sei responsabile' });
        const row = main(page).getByTestId('notification-row');
        await expect(row).toHaveCount(1);
        await expect(row).toContainText('La spesa di «Mercatino solidale» ha raggiunto la soglia di avviso del budget');
        await row.getByRole('button', { name: 'Apri', exact: true }).click();
        await expect(page.locator('[data-page="finance"]')).toHaveAttribute('aria-current', 'page');
        await expect(main(page).getByLabel('Soglia di avviso (%)')).toHaveValue('60');
    });
}

test('the command palette assigns a task it found to the person', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner, 'dashboard');
    await page.keyboard.press('Control+k');
    const dialog = page.getByRole('dialog', { name: 'Comandi e ricerca' });
    await dialog.getByRole('combobox').fill(s.word);
    const assign = dialog.getByRole('group', { name: 'Azioni' }).getByRole('option', { name: `Assegna a me: ${s.task.title}` });
    await expect(assign).toBeVisible();
    await assign.click();
    await expect(page.locator('.Toastify').getByText(`«${s.task.title}» ora è assegnato a te`)).toBeVisible();
    const tasks = await (await request.get(`${api}/users/${s.owner.id}/projects/${s.project.id}/tasks`, { headers: s.headers })).json();
    const saved = (tasks.content ?? tasks).find((t) => t.id === s.task.id);
    expect(saved.assignedToId ?? saved.assignedTo?.id).toBe(s.owner.id);
});
