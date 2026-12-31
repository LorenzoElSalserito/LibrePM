import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: { 'X-User-Id': userId }, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, label, theme = 'light') {
    const user = await call(request, 'post', '/users', undefined,
        { username: `changes-${label}-${Date.now()}-${++sequence}`, displayName: label, password: 'Changes12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

/** An owner's project with one planned task of ten hours and an approved budget with a travel line. */
async function workspace(request, theme = 'light') {
    const owner = await person(request, 'Titolare', theme);
    const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Rinnovo sede ${sequence}` }, 201);
    const task = await call(request, 'post', `/users/${owner.id}/projects/${project.id}/tasks`, owner.id, {
        title: 'Collaudo impianti', plannedStart: '2027-03-01T09:00:00', plannedFinish: '2027-03-05T17:00:00', deadline: '2027-03-10', estimatedEffort: 600
    }, 201);
    const finance = `/projects/${project.id}/finance`;
    const budget = await call(request, 'post', `${finance}/budgets`, owner.id, { name: 'Piano', currency: 'EUR' });
    const line = await call(request, 'post', `${finance}/budgets/${budget.id}/lines`, owner.id, { name: 'Trasferte', category: 'TRAVEL', plannedAmount: 1000 });
    await call(request, 'post', `${finance}/budgets/${budget.id}/approve`, owner.id);
    return { owner, project, task, budget, line, base: `/projects/${project.id}/changes`, finance };
}

async function enter(page, user, destination = 'change-control', theme = 'light') {
    await page.addInitScript(({ id, destination, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', destination);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, destination, theme });
    await page.goto('/');
    await expect(page.locator(`[data-page="${destination}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = page => page.locator('#main-content');
const tab = (page, name) => main(page).getByRole('button', { name, exact: true }).click();

async function openBranch(page, branch) {
    await tab(page, 'Branch');
    await page.getByTestId(`branch-card-${branch.id}`).getByRole('button', { name: 'Anteprima e unione', exact: true }).click();
    const panel = page.getByTestId('branch-merge-panel');
    await expect(panel).toHaveAttribute('data-branch-id', branch.id);
    await expect(panel.getByRole('status').filter({ hasText: 'Caricamento delle proposte' })).toHaveCount(0);
    return panel;
}

async function options(select) {
    return select.locator('option').evaluateAll(items => items.map(item => item.textContent));
}

test('a change request moves only along its flow and is read only once decided', async ({ page, request }) => {
    const s = await workspace(request);
    const editor = await person(request, 'Redattrice');
    await call(request, 'post', `/users/${s.owner.id}/projects/${s.project.id}/members`, s.owner.id, { userId: editor.id, role: 'EDITOR' });
    await enter(page, editor);

    await main(page).getByRole('button', { name: 'Nuovo', exact: true }).click();
    const status = main(page).getByLabel('Stato', { exact: true });
    await expect(status).toHaveValue('DRAFT');
    expect(await options(status)).toEqual(['Bozza', 'Inviata']);
    await status.selectOption('SUBMITTED');
    await expect(status).toHaveValue('SUBMITTED');
    expect(await options(status)).toEqual(['Inviata', 'Bozza']);

    const [request0] = await call(request, 'get', `${s.base}/requests`, s.owner.id);
    expect(request0.status).toBe('SUBMITTED');
    await call(request, 'put', `${s.base}/requests/${request0.id}`, editor.id, { status: 'APPROVED' }, 403);
    await call(request, 'put', `${s.base}/requests/${request0.id}`, s.owner.id, { status: 'APPROVED' });

    await page.reload();
    await main(page).getByRole('button', { name: /Nuova richiesta di modifica/ }).click();
    await expect(main(page).getByRole('status').filter({ hasText: 'Stato «Approvata»: il contenuto è in sola lettura.' })).toBeVisible();
    await expect(main(page).getByLabel('Stato', { exact: true })).toBeDisabled();
    await expect(main(page).getByLabel('Titolo', { exact: true })).toHaveAttribute('readonly', '');
    await expect(main(page).getByRole('button', { name: 'Elimina', exact: true })).toBeDisabled();
    await expect(main(page).getByText('Nessun branch collegato.', { exact: true })).toBeVisible();
});

test('a branch proposes new dates and estimate, shows the impact, and merges only after its request is approved', async ({ page, request }) => {
    const s = await workspace(request);
    await call(request, 'post', `/users/${s.owner.id}/projects/${s.project.id}/baselines`, s.owner.id, { name: 'Piano firmato' }, 201);
    const branch = await call(request, 'post', `${s.base}/branches`, s.owner.id, { name: 'Settimana in più', branchType: 'REFORECAST' });
    await enter(page, s.owner);
    let panel = await openBranch(page, branch);

    const form = panel.getByRole('form', { name: 'Proponi modifiche alle attività' });
    await form.getByLabel('Attività da modificare').selectOption(s.task.id);
    await form.getByLabel('Nuova fine pianificata').fill('2027-03-12T17:00');
    await form.getByLabel('Nuova scadenza').fill('2027-03-15');
    await form.getByLabel('Nuova stima (ore)').fill('20');
    await form.getByRole('button', { name: 'Salva proposta', exact: true }).click();
    const change = panel.locator('[data-testid^="branch-change-"]');
    await expect(change).toHaveCount(1);
    await expect(change.getByRole('row', { name: /Stima/ })).toContainText('20 h');
    const [saved] = await call(request, 'get', `${s.base}/branches/${branch.id}/modifications`, s.owner.id);
    expect(JSON.parse(saved.newValueJson)).toEqual({ plannedFinish: '2027-03-12T17:00', deadline: '2027-03-15', estimatedEffort: 1200 });

    const impact = panel.getByRole('region', { name: 'Impatto' });
    await expect(impact).toContainText('(+5 giorni)');
    await expect(impact).toContainText('Ore stimate: 10 → 20');
    await impact.getByLabel('Confronta con una baseline').selectOption({ label: 'Piano firmato' });
    await expect(impact.getByRole('row', { name: /Collaudo impianti/ })).toContainText('+7 giorni');

    await panel.getByRole('button', { name: 'Proponi l’unione', exact: true }).click();
    await expect(panel).toContainText('Richiesta collegata: «Settimana in più», stato «Inviata».');
    await expect(panel.getByRole('form')).toHaveCount(0);
    await expect(panel.getByRole('button', { name: 'Rimuovi proposta', exact: true })).toHaveCount(0);
    await expect(panel.getByRole('button', { name: 'Unisci modifiche', exact: true })).toBeDisabled();
    await expect(panel).toContainText('La richiesta collegata va approvata prima dell’unione.');
    const [linked] = await call(request, 'get', `${s.base}/requests`, s.owner.id);
    expect(linked.expectedImpact).toContain('Ore stimate: 10 → 20');
    expect(linked.scope).toBe('SCHEDULE');

    await tab(page, 'Richieste di modifica');
    await main(page).getByRole('button', { name: /Settimana in più/ }).click();
    await main(page).getByLabel('Stato', { exact: true }).selectOption('APPROVED');
    await expect(main(page).getByLabel('Stato', { exact: true })).toHaveValue('APPROVED');
    await main(page).getByRole('button', { name: 'Settimana in più', exact: true }).click();
    panel = page.getByTestId('branch-merge-panel');
    await expect(panel).toHaveAttribute('data-branch-id', branch.id);
    await panel.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await expect(page.getByTestId(`branch-card-${branch.id}`).getByText('Unione verificata', { exact: true })).toBeVisible();

    const task = await call(request, 'get', `/users/${s.owner.id}/projects/${s.project.id}/tasks/${s.task.id}`, s.owner.id);
    expect([task.plannedFinish, task.deadline, task.estimatedEffort]).toEqual(['2027-03-12T17:00:00', '2027-03-15', 1200]);
    expect((await call(request, 'get', `${s.base}/requests`, s.owner.id))[0].status).toBe('IMPLEMENTED');
    await tab(page, 'Registro decisioni');
    const decision = main(page).locator('[data-testid^="decision-"]');
    await expect(decision).toContainText('Richiesta: «Settimana in più»');
    await expect(decision).toContainText('Branch: «Settimana in più»');
});

test('a budget figure proposed on a budget in force is merged into a draft revision', async ({ page, request }) => {
    const s = await workspace(request);
    const branch = await call(request, 'post', `${s.base}/branches`, s.owner.id, { name: 'Più trasferte' });
    await enter(page, s.owner);
    const panel = await openBranch(page, branch);
    const form = panel.getByRole('form', { name: 'Proponi modifiche al budget' });
    await form.getByLabel('Voce di budget').selectOption(s.line.id);
    await form.getByLabel('Nuovo importo pianificato').fill('1500');
    await form.getByRole('button', { name: 'Salva proposta', exact: true }).click();
    const change = panel.locator('[data-testid^="branch-change-"]');
    await expect(change.getByRole('heading', { name: 'Trasferte', exact: true })).toBeVisible();
    await expect(change).toContainText('Voce del budget «Piano» v1');
    await expect(panel.getByRole('region', { name: 'Impatto' })).toContainText('Budget «Piano» v1');

    await panel.getByRole('button', { name: 'Proponi l’unione', exact: true }).click();
    await expect(panel.getByRole('button', { name: 'Unisci modifiche', exact: true })).toBeDisabled();
    const proposed = (await call(request, 'get', `${s.base}/requests`, s.owner.id)).find(item => item.branches.some(linked => linked.id === branch.id));
    expect(proposed.status).toBe('SUBMITTED');
    expect(proposed.scope).toBe('BUDGET');
    expect(proposed.expectedImpact ?? '').not.toContain('Budget');
    await call(request, 'put', `${s.base}/requests/${proposed.id}`, s.owner.id, { status: 'APPROVED' });
    await panel.getByRole('button', { name: 'Aggiorna anteprima', exact: true }).click();
    await panel.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await expect(page.getByTestId(`branch-card-${branch.id}`).getByText('Unione verificata', { exact: true })).toBeVisible();
    const budgets = await call(request, 'get', `${s.finance}/budgets`, s.owner.id);
    const revision = budgets.find(budget => budget.id !== s.budget.id);
    expect(revision.status).toBe('DRAFT');
    const lines = budget => call(request, 'get', `${s.finance}/budgets/${budget}/lines`, s.owner.id);
    expect((await lines(revision.id)).find(line => line.name === 'Trasferte').plannedAmount).toBe(1500);
    expect((await lines(s.budget.id)).find(line => line.name === 'Trasferte').plannedAmount).toBe(1000);
});

test('a recorded conflict sends the chosen resolution and offers writing back only for tasks', async ({ page, request }) => {
    const s = await workspace(request);
    // No feature records conflicts today; this response fixture checks how stored records are shown and what the
    // page sends. Writing a version back, permissions and refusals are covered by the Java end-to-end test.
    test.info().annotations.push({ type: 'fixture', description: 'Stored conflict list fixture; resolution semantics covered by ChangeControlE2ETest.' });
    const records = [
        { id: 'conflict-task', entityType: 'Task', entityId: s.task.id, detectedAt: '2027-01-10T10:00:00', resolved: false, writable: true,
            localState: JSON.stringify({ title: 'Collaudo anticipato', plannedFinish: '2027-03-04T17:00:00' }),
            remoteState: JSON.stringify({ title: 'Collaudo impianti', plannedFinish: '2027-03-05T17:00:00' }) },
        { id: 'conflict-project', entityType: 'Project', entityId: s.project.id, detectedAt: '2027-01-11T10:00:00', resolved: false, writable: false,
            localState: JSON.stringify({ name: 'Sede vecchia' }), remoteState: JSON.stringify({ name: 'Rinnovo sede' }) }
    ];
    const sent = [];
    await page.route(url => url.pathname === '/api/sync/conflicts', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(records) }));
    await page.route(url => url.pathname.startsWith('/api/sync/conflicts/') && url.pathname.endsWith('/resolve'), async route => {
        const body = route.request().postDataJSON();
        sent.push(body);
        const index = records.findIndex(record => route.request().url().includes(record.id));
        const [resolved] = records.splice(index, 1);
        await route.fulfill({ contentType: 'application/json', body: JSON.stringify({ ...resolved, resolved: true, resolution: body.resolution }) });
    });
    await enter(page, s.owner, 'sync-conflicts');

    await main(page).getByRole('button', { name: /Attività/ }).click();
    const task = page.getByTestId('conflict-conflict-task');
    await expect(task.getByRole('row', { name: /Titolo/ })).toContainText('Collaudo anticipato');
    await expect(task).toContainText('La versione locale riscrive i campi che un branch può proporre');
    await task.getByRole('button', { name: 'Mantieni locale', exact: true }).click();
    await expect(main(page).getByRole('button', { name: /Attività/ })).toHaveCount(0);
    expect(sent).toEqual([{ resolution: 'LOCAL' }]);

    await main(page).getByRole('button', { name: /Progetto/ }).click();
    const project = page.getByTestId('conflict-conflict-project');
    await expect(project.getByRole('button', { name: 'Mantieni locale', exact: true })).toHaveCount(0);
    await expect(project).toContainText('Per questo tipo di elemento si può solo mantenere la versione attuale.');
    await project.getByRole('button', { name: 'Accetta remoto', exact: true }).click();
    await expect(main(page).getByText('Nessun conflitto in sospeso', { exact: true })).toBeVisible();
    expect(sent).toEqual([{ resolution: 'LOCAL' }, { resolution: 'REMOTE' }]);
});

for (const theme of ['light', 'dark']) {
    test(`change control passes axe in the ${theme} theme and fits a narrow window`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        await call(request, 'post', `/users/${s.owner.id}/projects/${s.project.id}/baselines`, s.owner.id, { name: 'Piano firmato' }, 201);
        const branch = await call(request, 'post', `${s.base}/branches`, s.owner.id, { name: 'Scenario' });
        await call(request, 'post', `${s.base}/branches/${branch.id}/modifications`, s.owner.id, { entityType: 'TASK', entityId: s.task.id,
            modificationType: 'MODIFY', newValueJson: JSON.stringify({ plannedFinish: '2027-03-08T17:00:00' }) });
        await call(request, 'post', `${s.base}/branches/${branch.id}/modifications`, s.owner.id, { entityType: 'BUDGET_LINE', entityId: s.line.id,
            modificationType: 'MODIFY', newValueJson: JSON.stringify({ plannedAmount: 1200 }) });
        await call(request, 'post', `${s.base}/branches/${branch.id}/propose`, s.owner.id, {});
        await enter(page, s.owner, 'change-control', theme);
        await expect(main(page).getByRole('button', { name: /Scenario/ })).toBeVisible();
        await main(page).getByRole('button', { name: /Scenario/ }).click();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} requests`).toEqual([]);

        const panel = await openBranch(page, branch);
        await panel.getByLabel('Confronta con una baseline').selectOption({ label: 'Piano firmato' });
        await expect(panel.getByRole('region', { name: 'Impatto' }).getByRole('table')).toBeVisible();
        expect((await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze()).violations, `${theme} branch`).toEqual([]);

        await page.setViewportSize({ width: 420, height: 900 });
        expect(await main(page).evaluate(element => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(1);
    });
}
