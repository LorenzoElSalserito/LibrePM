import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

function seed({ id, theme }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', 'integrations');
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

const axe = async (page) => {
    const result = await new AxeBuilder({ page }).include('[data-testid="external-import"]').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

for (const theme of ['light', 'dark']) {
    test(`${theme}: a Jira export is tried without writing, then imported with its parents; cancelling writes nothing`, async ({ page, request }) => {
        test.setTimeout(120000);
        const username = `jira${Date.now()}${Math.floor(Math.random() * 1000)}`;
        const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Responsabile', password: 'Responsabile12345!' } })).json();
        const headers = { 'X-User-Id': user.id };
        await request.put(`${api}/settings`, { headers, data: { theme } });
        const projects = `${api}/users/${user.id}/projects`;
        const project = await (await request.post(projects, { headers, data: { name: 'Nuovo sito' } })).json();
        const count = async () => (await (await request.get(`${projects}/${project.id}/tasks`, { headers })).json()).length;
        const file = {
            name: 'jira.csv', mimeType: 'text/csv',
            buffer: Buffer.from([
                'Summary,Issue key,Issue id,Issue Type,Status,Priority,Assignee,Parent,Due date,Original Estimate',
                `Nuovo sito,SITO-1,10001,Epic,In Progress,High,${username},,,`,
                'Pagina contatti,SITO-2,10002,Story,To Do,Highest,Ospite,10001,16/Dec/26 9:00 AM,28800',
                ',SITO-3,10003,Bug,Done,Low,,,,',
            ].join('\n')),
        };

        await page.addInitScript(seed, { id: user.id, theme });
        await page.goto('/');
        await expect(page.locator('[data-page="integrations"]')).toHaveAttribute('aria-current', 'page');
        const card = page.getByTestId('external-import');
        await expect(card.getByRole('heading', { name: 'Da OpenProject o Jira' })).toBeVisible();

        // The dry run: what each row becomes and why, nothing written.
        await card.getByLabel('File esportato (CSV o XLSX)').setInputFiles(file);
        const preview = card.getByTestId('external-import-preview');
        await expect(preview).toContainText('Jira: jira.csv');
        await expect(preview).toContainText('2 attività da creare');
        await expect(preview).toContainText('1 riga saltata');
        const contacts = card.getByTestId('external-import-row').filter({ hasText: 'Pagina contatti' });
        await expect(contacts).toContainText('Sotto SITO-1');
        await expect(contacts).toContainText('8 ore');
        await expect(contacts).toContainText('«Ospite» non è membro del progetto: l’attività resta senza assegnatario.');
        await expect(card.getByTestId('external-import-row').filter({ hasText: 'Riga 4' })).toContainText('Senza titolo: la riga viene saltata.');
        expect(await count()).toBe(0);
        await axe(page);

        // Cancelled: nothing written. Loaded again and imported: two tasks, the story under the epic.
        await card.getByRole('button', { name: 'Annulla' }).click();
        await expect(preview).toHaveCount(0);
        expect(await count()).toBe(0);
        await card.getByLabel('File esportato (CSV o XLSX)').setInputFiles(file);
        await card.getByRole('button', { name: 'Importa 2 attività' }).click();
        await expect(card.getByTestId('external-import-result')).toContainText('Importate 2 attività');
        await axe(page);
        const tasks = await (await request.get(`${projects}/${project.id}/tasks`, { headers })).json();
        expect(tasks.map((t) => t.title).sort()).toEqual(['Nuovo sito', 'Pagina contatti']);
        const epic = tasks.find((t) => t.title === 'Nuovo sito');
        expect(tasks.find((t) => t.title === 'Pagina contatti').parentTaskId).toBe(epic.id);
    });
}
