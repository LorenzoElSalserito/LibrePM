import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { execFileSync } from 'node:child_process';
import { createHmac } from 'node:crypto';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import path from 'node:path';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function owner(request, theme) {
    const username = `codice${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Sviluppatrice', password: 'Codice12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    const headers = { 'X-User-Id': user.id };
    const projects = `${api}/users/${user.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Sito del festival' } })).json();
    const tasks = `${projects}/${project.id}/tasks`;
    const task = async (title) => (await request.post(tasks, { headers, data: { title } })).json();
    return { user, headers, project, first: await task('Preparare la sala'), second: await task("Scrivere l'invito") };
}

/** A Git repository outside any other: a commit naming the first task, a branch named after the second. */
function repository(first, second) {
    const folder = mkdtempSync(path.join(tmpdir(), 'librepm-code-e2e-'));
    const env = Object.fromEntries(Object.entries(process.env).filter(([key]) => !key.startsWith('GIT_')));
    const git = (...args) => execFileSync('git', ['-c', 'user.name=Test', '-c', 'user.email=test@example.org', '-c', 'commit.gpgsign=false',
        '-C', folder, ...args], { env, stdio: 'pipe' });
    git('init', '-q', '-b', 'main');
    writeFileSync(path.join(folder, 'README.md'), '# Sito del festival\n');
    git('add', '-A');
    git('commit', '-q', '-m', `Prima pagina, chiude #${first.referenceNumber}`);
    git('branch', `lp-${second.referenceNumber}-scrivere-l-invito`);
    return folder;
}

function seed({ id, theme, start }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', start);
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

const axe = async (page, selector) => {
    const result = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

for (const theme of ['light', 'dark']) {
    test(`${theme}: a local repository is linked, scanned and browsed, a signed webhook reports a merge and the task offers to close`, async ({ page, request }) => {
        test.setTimeout(120000);
        const s = await owner(request, theme);
        const folder = repository(s.first, s.second);
        try {
            await page.addInitScript(seed, { id: s.user.id, theme, start: 'integrations' });
            await page.goto('/');
            await expect(page.locator('[data-page="integrations"]')).toHaveAttribute('aria-current', 'page');
            const card = page.getByTestId('code-repositories');
            await expect(card.getByText('Nessun repository collegato a questo progetto.')).toBeVisible();

            // A local folder: linked by its path, scanned, browsed read-only.
            await card.getByRole('button', { name: 'Aggiungi repository' }).click();
            const form = card.getByRole('form', { name: 'Nuovo repository' });
            await expect(form.getByLabel('Cartella locale')).toBeChecked();
            await form.getByLabel('Cartella del repository').fill(folder);
            await form.getByLabel('Nome').fill('Sito');
            await axe(page, '[data-testid="code-repositories"]');
            await form.getByRole('button', { name: 'Aggiungi repository' }).click();
            await expect(page.getByText('Repository «Sito» aggiunto')).toBeVisible();
            const local = card.getByTestId('code-repo').filter({ hasText: 'Sito' });
            await expect(local).toContainText('0 collegamenti');
            await local.getByRole('button', { name: 'Analizza' }).click();
            await expect(page.getByText('Letti 1 commit: 2 nuovi collegamenti')).toBeVisible();
            await expect(local).toContainText('2 collegamenti');

            await local.getByRole('button', { name: 'Sfoglia' }).click();
            const browser = local.getByTestId('code-browser');
            await expect(browser.getByRole('list', { name: 'Commit' })).toContainText(`Prima pagina, chiude #${s.first.referenceNumber}`);
            await browser.getByRole('button', { name: 'File', exact: true }).click();
            await expect(browser.getByRole('button', { name: 'File', exact: true })).toHaveAttribute('aria-pressed', 'true');
            await browser.getByRole('button', { name: /README\.md/ }).click();
            await expect(browser.locator('pre')).toHaveText('# Sito del festival');
            await axe(page, '[data-testid="code-repositories"]');

            // A GitHub repository with webhooks: the address and the secret are shown once.
            await card.getByRole('button', { name: 'Aggiungi repository' }).click();
            await form.getByText('GitHub', { exact: true }).click();
            await form.getByLabel('Repository GitHub').fill('festival/sito');
            await form.getByLabel('Ricevi i webhook').check();
            await form.getByRole('button', { name: 'Aggiungi repository' }).click();
            const notice = card.getByTestId('code-secret');
            await expect(notice).toBeVisible();
            const address = await notice.getByLabel('Indirizzo', { exact: true }).inputValue();
            const secret = await notice.getByLabel('Segreto', { exact: true }).inputValue();
            expect(address).toMatch(/\/api\/webhooks\/github\/[0-9a-f-]+$/);
            expect(secret).toMatch(/^[0-9a-f]{64}$/);
            await axe(page, '[data-testid="code-repositories"]');
            await notice.getByRole('button', { name: 'Ho copiato il segreto' }).click();
            await expect(notice).toHaveCount(0);

            const event = JSON.stringify({ action: 'closed', pull_request: { number: 4, title: 'Pagina della sala', body: `Chiude #${s.first.referenceNumber}`,
                state: 'closed', merged: true, merged_at: '2026-12-16T09:00:00Z', html_url: 'https://github.com/festival/sito/pull/4',
                head: { ref: 'sala' }, user: { login: 'dev' }, updated_at: '2026-12-16T09:00:00Z' } });
            const hook = `${api}/webhooks/github/${address.split('/').pop()}`;
            expect((await request.post(hook, { headers: { 'Content-Type': 'application/json', 'X-GitHub-Event': 'pull_request' }, data: event })).status()).toBe(401);
            const signature = `sha256=${createHmac('sha256', secret).update(event).digest('hex')}`;
            expect((await request.post(hook, { headers: { 'Content-Type': 'application/json', 'X-GitHub-Event': 'pull_request',
                'X-Hub-Signature-256': signature }, data: event })).status()).toBe(200);

            // The task shows its branch name, its linked code and the merge, and offers to close.
            await page.locator('[data-page="planner"]').click();
            await page.getByText(s.first.title, { exact: true }).click();
            const dialog = page.getByRole('dialog', { name: 'Modifica task' });
            await dialog.getByRole('button', { name: 'Sviluppo', exact: true }).click();
            const section = dialog.getByTestId('task-code');
            await expect(section.getByLabel('Nome del ramo')).toHaveValue(`lp-${s.first.referenceNumber}-preparare-la-sala`);
            await expect(section.getByTestId('task-code-link')).toHaveCount(2);
            await expect(section.getByTestId('task-code-link').first()).toContainText('PR n. 4');
            await expect(section.getByTestId('task-code-link').first()).toContainText('Unita');
            await expect(section.getByText("PR n. 4 è stata unita. L'attività è conclusa?")).toBeVisible();
            await axe(page, '[data-testid="task-code"]');
            await section.getByRole('button', { name: 'Segna come completata' }).click();
            await expect(page.getByText('Attività completata')).toBeVisible();
            await expect(section.getByRole('button', { name: 'Segna come completata' })).toHaveCount(0);
            const stored = await (await request.get(`${api}/users/${s.user.id}/projects/${s.project.id}/tasks/${s.first.id}`, { headers: s.headers })).json();
            const statuses = await (await request.get(`${api}/task-statuses`, { headers: s.headers })).json();
            expect(statuses.find((status) => status.id === stored.statusId)?.category).toBe('DONE');
        } finally {
            rmSync(folder, { recursive: true, force: true });
        }
    });
}
