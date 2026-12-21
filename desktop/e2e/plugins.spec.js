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

async function person(request, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `plugins-${Date.now()}-${++sequence}`, displayName: 'Titolare plugin', password: 'Plugin12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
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

const file = (name, text) => ({ name, mimeType: 'application/json', buffer: Buffer.from(text) });

/** Plugins are installed for the whole installation: each test starts and ends without this one. */
async function removePlugin(request) {
    const response = await request.delete(`${api}/plugins/${PLUGIN}`);
    expect([204, 404]).toContain(response.status());
}

test.describe.configure({ mode: 'serial' });

for (const theme of ['light', 'dark']) {
    test(`a plugin is installed after its review, turned on in a project and removed with its values (${theme})`, async ({ page, context, request }) => {
        await removePlugin(request);
        const owner = await person(request, theme);
        const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Fiera dei turni ${sequence}` }, 201);
        try {
            await open(page, owner, theme, 'settings');
            const card = page.getByTestId('plugins-settings');
            await expect(card).toBeVisible({ timeout: 30000 });
            await expect(card).toContainText('Nessun plugin installato.');
            await axe(page, '[data-testid="plugins-settings"]', `${theme} empty`);

            // A manifest with something it may not carry is refused with the place of each problem.
            const unsafe = JSON.parse(manifest);
            unsafe.script = 'alert(1)';
            await card.getByLabel('Manifest del plugin (JSON)').setInputFiles(file('unsafe.json', JSON.stringify(unsafe)));
            const problems = card.getByTestId('plugins-problems');
            await expect(problems).toContainText('Questo manifest non si può installare:');
            await expect(problems).toContainText('script: not part of the manifest');
            await axe(page, '[data-testid="plugins-settings"]', `${theme} problems`);
            await problems.getByRole('button', { name: 'Chiudi' }).click();

            // The review says what it adds; installing needs it confirmed.
            await card.getByLabel('Manifest del plugin (JSON)').setInputFiles(file('volunteer-shifts.json', manifest));
            const review = card.getByTestId('plugins-review');
            await expect(review.getByRole('heading', { name: 'Prima di installare «Volunteer shifts»' })).toBeVisible();
            await expect(review).toContainText('Versione 1.0.0');
            await expect(review).toContainText('Aggiungere campi propri ai task');
            await expect(review).toContainText('Aggiungere tipi di task basati su quelli esistenti');
            await expect(review).toContainText('Data del turno, Posti, Area, Coperto, Nota per i volontari');
            await expect(review).toContainText('Turno di volontariato');
            await expect(review).toContainText('Turni aperti');
            const install = review.getByRole('button', { name: 'Installa plugin' });
            await expect(install).toBeDisabled();
            await axe(page, '[data-testid="plugins-settings"]', `${theme} review`);
            await review.getByLabel('Ho letto cosa aggiunge il plugin').check();
            await install.click();
            await expect(card.getByRole('status')).toContainText('«Volunteer shifts» 1.0.0 installato');
            const installed = card.getByTestId('plugins-installed');
            await expect(installed).toContainText('Installato da Titolare plugin');
            await expect(installed).toContainText('attivo in 0 progetti');
            await axe(page, '[data-testid="plugins-settings"]', `${theme} installed`);

            // The project turns it on in its modules; the switch acts at once.
            const projects = await context.newPage();
            await open(projects, owner, theme, 'menu');
            const projectCard = projects.getByTestId('project-card').filter({ has: projects.getByRole('heading', { name: project.name, exact: true }) });
            await projectCard.getByRole('button', { name: 'Apri progetto', exact: true }).click();
            const dialog = projects.getByRole('dialog');
            await dialog.getByRole('button', { name: 'Moduli', exact: true }).click();
            const section = dialog.getByTestId('project-plugins');
            const toggle = section.getByRole('switch', { name: 'Volunteer shifts' });
            await expect(toggle).not.toBeChecked();
            await toggle.check();
            await expect(section.getByRole('status')).toContainText('«Volunteer shifts» è attivo in questo progetto.');
            await axe(projects, '[data-testid="project-plugins"]', `${theme} project`);
            const state = await call(request, 'get', `/projects/${project.id}/plugins`, owner.id);
            expect(state.plugins.find(p => p.plugin.id === PLUGIN).enabled).toBe(true);
            await projects.close();

            const task = await call(request, 'post', `/users/${owner.id}/projects/${project.id}/tasks`, owner.id, { title: 'Ingresso sabato', type: 'MEETING' }, 201);
            await call(request, 'put', `/projects/${project.id}/tasks/${task.id}/plugin-values/${PLUGIN}`, owner.id, { values: { '@type': 'shift', places: 3 } });

            // Removing it takes its values too, after saying how many.
            await page.reload();
            await expect(card.getByTestId('plugins-installed')).toContainText('attivo in 1 progetto');
            await card.getByRole('button', { name: 'Rimuovi Volunteer shifts' }).click();
            const confirm = page.getByRole('dialog');
            await expect(confirm).toContainText('i 2 valori che conserva vengono eliminati');
            await confirm.getByRole('button', { name: 'Rimuovi' }).click();
            await expect(card.getByRole('status')).toContainText('«Volunteer shifts» rimosso con tutto ciò che conservava.');
            await expect(card).toContainText('Nessun plugin installato.');
            const values = await call(request, 'get', `/projects/${project.id}/tasks/${task.id}/plugin-values`, owner.id);
            expect(values[PLUGIN]).toBeUndefined();
        } finally {
            await removePlugin(request);
        }
    });
}
