import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
const PLUGIN = 'org.example.volunteer-shifts';
const manifest = readFileSync(new URL('../../src/test/resources/plugins/volunteer-shifts.json', import.meta.url), 'utf8');
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function open(page, user, theme, start) {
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
}

async function axe(page, selector, label) {
    const results = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(results.violations, `${label}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

async function removePlugin(request) {
    const response = await request.delete(`${api}/plugins/${PLUGIN}`);
    expect([204, 404]).toContain(response.status());
}

test.describe.configure({ mode: 'serial' });

for (const theme of ['light', 'dark']) {
    test(`the task editor draws the plugin's type and fields, checks them and the project lists the task (${theme})`, async ({ page, context, request }) => {
        await removePlugin(request);
        const user = await call(request, 'post', '/users', undefined,
            { username: `plugin-forms-${Date.now()}-${++sequence}`, displayName: 'Coordinatrice turni', password: 'Plugin12345!' }, 201);
        await call(request, 'put', '/settings', user.id, { theme });
        const project = await call(request, 'post', `/users/${user.id}/projects`, user.id, { name: `Festa di quartiere ${sequence}` }, 201);
        try {
            await call(request, 'post', '/plugins', user.id, { manifest, acknowledged: true }, 201);
            await call(request, 'put', `/projects/${project.id}/plugins/${PLUGIN}`, user.id, { enabled: true });
            const tasks = `/users/${user.id}/projects/${project.id}/tasks`;
            const shift = await call(request, 'post', tasks, user.id, { title: 'Turno ingresso', type: 'MEETING' }, 201);
            await call(request, 'post', tasks, user.id, { title: 'Preparare i badge', type: 'TASK' }, 201);

            await open(page, user, theme, 'planner');
            await page.getByText('Turno ingresso', { exact: true }).first().click({ timeout: 30000 });
            const dialog = page.getByRole('dialog', { name: 'Modifica task' });
            await dialog.getByRole('button', { name: 'Plugin', exact: true }).click();
            const panel = dialog.getByTestId('task-plugins');
            const plugin = panel.getByRole('region', { name: 'Volunteer shifts' });
            // Before a type is chosen only the field of every task shows; the type brings its own.
            await expect(plugin.getByLabel('Nota per i volontari')).toBeVisible();
            await expect(plugin.getByLabel('Posti')).toHaveCount(0);
            await plugin.getByLabel('Tipo del plugin').selectOption({ label: 'Turno di volontariato' });
            await expect(plugin.getByLabel('Posti')).toHaveAccessibleDescription('Quanti volontari servono al turno');

            // A value outside the plugin's limits is shown at the field and nothing is sent.
            await plugin.getByLabel('Posti').fill('0');
            await plugin.getByRole('button', { name: 'Salva i valori del plugin' }).click();
            await expect(plugin.getByLabel('Posti')).toHaveAttribute('aria-invalid', 'true');
            await expect(plugin.getByText('Almeno 1.')).toBeVisible();
            expect(await call(request, 'get', `/projects/${project.id}/tasks/${shift.id}/plugin-values`, user.id)).toEqual({ [PLUGIN]: {} });
            await axe(page, '[data-testid="task-plugins"]', `${theme} invalid`);

            await plugin.getByLabel('Posti').fill('3');
            await plugin.getByLabel('Data del turno').fill('2026-12-20');
            await plugin.getByLabel('Area').selectOption({ label: 'Ingresso' });
            await plugin.getByLabel('Nota per i volontari').fill('  Portare il gilet  ');
            await plugin.getByRole('button', { name: 'Salva i valori del plugin' }).click();
            await expect(plugin.getByRole('status')).toHaveText('Salvato');
            await expect(plugin.getByRole('button', { name: 'Salva i valori del plugin' })).toBeDisabled();
            expect((await call(request, 'get', `/projects/${project.id}/tasks/${shift.id}/plugin-values`, user.id))[PLUGIN])
                .toEqual({ '@type': 'shift', places: 3, shift_date: '2026-12-20', area: 'entrance', note: 'Portare il gilet' });
            await axe(page, '[data-testid="task-plugins"]', `${theme} saved`);
            await dialog.getByRole('button', { name: 'Chiudi', exact: true }).click();

            // A plain task takes no plugin type: only the field of every task.
            await page.getByText('Preparare i badge', { exact: true }).first().click();
            await dialog.getByRole('button', { name: 'Plugin', exact: true }).click();
            const plain = dialog.getByTestId('task-plugins').getByRole('region', { name: 'Volunteer shifts' });
            await expect(plain.getByLabel('Nota per i volontari')).toBeVisible();
            await expect(plain.getByLabel('Tipo del plugin')).toHaveCount(0);
            await dialog.getByRole('button', { name: 'Chiudi', exact: true }).click();

            // The project shows the plugin's saved list with the task that matches it.
            const projects = await context.newPage();
            await open(projects, user, theme, 'menu');
            const card = projects.getByTestId('project-card').filter({ has: projects.getByRole('heading', { name: project.name, exact: true }) });
            await card.getByRole('button', { name: 'Apri progetto', exact: true }).click({ timeout: 30000 });
            const detail = projects.getByRole('dialog');
            await detail.getByRole('button', { name: 'Elenchi', exact: true }).click();
            const table = detail.getByTestId('plugin-lists').getByRole('table');
            await expect(table.locator('caption')).toHaveText('Turni aperti · Volunteer shifts · 1 attività');
            await expect(table.getByRole('columnheader')).toHaveText(['Titolo', 'Data del turno', 'Posti', 'Area']);
            await expect(table.getByRole('row').nth(1).getByRole('cell')).toHaveText(['Turno ingresso', '20/12/2026', '3', 'Ingresso']);
            await axe(projects, '[data-testid="plugin-lists"]', `${theme} list`);
            await projects.close();
        } finally {
            await removePlugin(request);
        }
    });
}
