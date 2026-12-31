import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: { 'X-User-Id': userId }, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function setup(request) {
    const stamp = `${Date.now()}-${++sequence}`;
    const created = await request.post(`${api}/users`, { data: { username: `branch-owner-${stamp}`, displayName: 'Branch Owner', password: 'BranchOwner123!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const project = await call(request, 'post', `/users/${user.id}/projects`, user.id, { name: `Branch project ${stamp}` }, 201);
    const task = await call(request, 'post', `/users/${user.id}/projects/${project.id}/tasks`, user.id, {
        title: 'Original branch task', description: 'Original branch description', plannedStart: '2026-12-10T09:00:00', plannedFinish: '2026-12-11T09:00:00'
    }, 201);
    const base = `/projects/${project.id}/changes`;
    const branch = await call(request, 'post', `${base}/branches`, user.id, { name: `Scenario ${stamp}`, branchType: 'SCENARIO' });
    return { user, project, task, base, branch };
}

async function enter(page, user) {
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'change-control');
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
    await page.getByRole('button', { name: 'Branch', exact: true }).click();
}

async function openBranch(page, branch) {
    const card = page.getByTestId(`branch-card-${branch.id}`);
    await card.getByRole('button', { name: 'Anteprima e unione', exact: true }).click();
    const panel = page.getByTestId('branch-merge-panel');
    await expect(panel).toHaveAttribute('data-branch-id', branch.id);
    return panel;
}

function dialog(page, title) {
    return page.getByRole('dialog').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
}

async function createProposal(request, context, task, values, branch = context.branch) {
    return call(request, 'post', `${context.base}/branches/${branch.id}/modifications`, context.user.id, {
        entityType: 'TASK', entityId: task.id, modificationType: 'MODIFY', newValueJson: JSON.stringify(values)
    });
}

async function readTask(request, context, task = context.task) {
    return call(request, 'get', `/users/${context.user.id}/projects/${context.project.id}/tasks/${task.id}`, context.user.id);
}

test('branch merge applies the reviewed title and description only after confirmation and preserves a read-only audit', async ({ page, request }) => {
    const context = await setup(request);
    const manual = await call(request, 'post', `${context.base}/decisions`, context.user.id, {
        branchId: context.branch.id, title: 'Manual decision before merge', decision: 'Keep the original planning dates', rationale: 'Dates already agreed'
    });
    await enter(page, context.user);
    const panel = await openBranch(page, context.branch);
    const form = panel.getByRole('form', { name: 'Proponi modifiche alle attività' });
    const title = 'Merged <img src=x onerror=alert(1)> task';
    await form.getByLabel('Attività da modificare').selectOption(context.task.id);
    await form.getByLabel('Nuovo titolo attività').fill(title);
    await form.getByLabel('Nuova descrizione attività').fill('');
    await form.getByRole('button', { name: 'Salva proposta', exact: true }).click();
    await expect(panel.locator('[data-testid^="branch-change-"]')).toHaveCount(1);
    await expect(panel.getByRole('cell', { name: title, exact: true })).toBeVisible();
    await expect(panel.locator('img[src="x"]')).toHaveCount(0);
    const proposals = await call(request, 'get', `${context.base}/branches/${context.branch.id}/modifications`, context.user.id);
    expect(JSON.parse(proposals[0].oldValueJson)).toEqual({ title: context.task.title, description: context.task.description });
    expect(JSON.parse(proposals[0].newValueJson)).toEqual({ title, description: null });
    expect((await readTask(request, context)).title).toBe(context.task.title);

    await panel.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await dialog(page, 'Conferma unione modifiche').getByRole('button', { name: 'Annulla', exact: true }).click();
    expect((await readTask(request, context)).title).toBe(context.task.title);

    let release, arrived;
    const pending = new Promise(resolve => { release = resolve; });
    const received = new Promise(resolve => { arrived = resolve; });
    await page.route(url => url.pathname === `/api${context.base}/branches/${context.branch.id}/merge`, async route => {
        if (route.request().method() !== 'POST') return route.continue();
        arrived(); await pending; return route.continue();
    });
    try {
        await panel.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
        await dialog(page, 'Conferma unione modifiche').getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
        await received;
        await expect(panel.getByRole('button', { name: 'Unione in corso…', exact: true })).toBeDisabled();
        await expect(page.getByTestId(`branch-card-${context.branch.id}`).locator('select')).toHaveValue('ACTIVE');
        expect((await readTask(request, context)).title).toBe(context.task.title);
        release();
        await expect(page.getByTestId(`branch-card-${context.branch.id}`).getByText('Unione verificata', { exact: true })).toBeVisible();
        const applied = await readTask(request, context);
        expect(applied.title).toBe(title);
        expect(applied.description).toBeNull();
        expect(applied.plannedStart).toBe(context.task.plannedStart);
        expect(applied.plannedFinish).toBe(context.task.plannedFinish);
        await expect(panel.getByRole('form')).toHaveCount(0);
        await call(request, 'post', `${context.base}/branches/${context.branch.id}/merge`, context.user.id, undefined, 409);
        const decisions = await call(request, 'get', `${context.base}/decisions`, context.user.id);
        expect(decisions.filter(decision => decision.immutable)).toHaveLength(2);
        await page.getByRole('button', { name: 'Registro decisioni', exact: true }).click();
        const audit = page.getByTestId(`decision-${decisions.find(decision => decision.id !== manual.id).id}`);
        await expect(audit.getByText('Registrazione in sola lettura', { exact: true })).toBeVisible();
        await expect(audit.locator('input, textarea, button')).toHaveCount(0);
        const preserved = page.getByTestId(`decision-${manual.id}`);
        await expect(preserved.getByRole('heading', { name: manual.title, exact: true })).toBeVisible();
        await expect(preserved.getByText(manual.decision, { exact: true })).toBeVisible();
        await expect(preserved.getByText(manual.rationale, { exact: true })).toBeVisible();
        await expect(preserved.locator('input, textarea, button')).toHaveCount(0);
    } finally { release(); }
});

test('failed proposal keeps its draft, retries against the real backend and removes only the proposal after confirmation', async ({ page, request }) => {
    const context = await setup(request);
    await enter(page, context.user);
    const panel = await openBranch(page, context.branch);
    const form = panel.getByRole('form', { name: 'Proponi modifiche alle attività' });
    const title = 'Preserved proposal draft';
    await form.getByLabel('Attività da modificare').selectOption(context.task.id);
    await form.getByLabel('Nuovo titolo attività').fill(title);
    let release, arrived, attempts = 0;
    const pending = new Promise(resolve => { release = resolve; });
    const received = new Promise(resolve => { arrived = resolve; });
    await page.route(url => url.pathname === `/api${context.base}/branches/${context.branch.id}/modifications`, async route => {
        if (route.request().method() !== 'POST' || attempts++ > 0) return route.continue();
        arrived(); await pending;
        return route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Proposal service unavailable' }) });
    });
    try {
        await form.getByRole('button', { name: 'Salva proposta', exact: true }).click();
        await received;
        await expect(form.getByLabel('Nuovo titolo attività')).toBeDisabled();
        await expect(form.getByLabel('Nuovo titolo attività')).toHaveValue(title);
        expect((await readTask(request, context)).title).toBe(context.task.title);
        release();
        await expect(panel.getByRole('alert')).toContainText('Proposal service unavailable');
        await expect(form.getByLabel('Nuovo titolo attività')).toBeEnabled();
        await expect(form.getByLabel('Nuovo titolo attività')).toHaveValue(title);
        await form.getByRole('button', { name: 'Salva proposta', exact: true }).click();
        await expect(panel.locator('[data-testid^="branch-change-"]')).toHaveCount(1);
        expect((await readTask(request, context)).title).toBe(context.task.title);
        await panel.getByRole('button', { name: 'Rimuovi proposta', exact: true }).click();
        await dialog(page, 'Rimuovere proposta?').getByRole('button', { name: 'Annulla', exact: true }).click();
        await expect(panel.locator('[data-testid^="branch-change-"]')).toHaveCount(1);
        await panel.getByRole('button', { name: 'Rimuovi proposta', exact: true }).click();
        await dialog(page, 'Rimuovere proposta?').getByRole('button', { name: 'Rimuovi proposta', exact: true }).click();
        await expect(panel.locator('[data-testid^="branch-change-"]')).toHaveCount(0);
        expect((await readTask(request, context)).title).toBe(context.task.title);
        expect(await call(request, 'get', `${context.base}/branches/${context.branch.id}/modifications`, context.user.id)).toEqual([]);
    } finally { release(); }
});

test('concurrent task changes reject the whole merge and cross-project or viewer requests cannot bypass it', async ({ page, request }) => {
    const context = await setup(request);
    const second = await call(request, 'post', `/users/${context.user.id}/projects/${context.project.id}/tasks`, context.user.id, { title: 'Second original task', description: 'Second original description' }, 201);
    await createProposal(request, context, context.task, { title: 'First proposed title' });
    const conflicting = await createProposal(request, context, second, { description: 'Second proposed description' });
    await enter(page, context.user);
    const panel = await openBranch(page, context.branch);

    const other = await call(request, 'post', `/users/${context.user.id}/projects`, context.user.id, { name: 'Unrelated branch project' }, 201);
    await call(request, 'post', `/projects/${other.id}/changes/branches/${context.branch.id}/merge`, context.user.id, undefined, 404);
    await call(request, 'put', `${context.base}/branches/${context.branch.id}`, context.user.id, { status: 'MERGED' }, 409);
    const viewerResponse = await request.post(`${api}/users`, { data: { username: `branch-viewer-${Date.now()}`, displayName: 'Branch Viewer', password: 'BranchViewer123!' } });
    expect(viewerResponse.status()).toBe(201);
    const viewer = await viewerResponse.json();
    await call(request, 'post', `/users/${context.user.id}/projects/${context.project.id}/members`, context.user.id, { userId: viewer.id, role: 'VIEWER' });
    await call(request, 'post', `${context.base}/branches/${context.branch.id}/merge`, viewer.id, undefined, 403);

    await panel.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    const confirm = dialog(page, 'Conferma unione modifiche');
    await expect(confirm).toBeVisible();
    await call(request, 'put', `/users/${context.user.id}/projects/${context.project.id}/tasks/${second.id}`, context.user.id, { description: 'Description changed by another writer' });
    await confirm.getByRole('button', { name: 'Unisci modifiche', exact: true }).click();
    await expect(panel.getByRole('alert')).toContainText('Task changed since proposal');
    await expect(panel.getByTestId(`branch-change-${conflicting.id}`).getByText('Conflitto da risolvere', { exact: true })).toBeVisible();
    await expect(panel.getByRole('button', { name: 'Unisci modifiche', exact: true })).toBeDisabled();
    expect((await readTask(request, context)).title).toBe(context.task.title);
    expect((await readTask(request, context, second)).description).toBe('Description changed by another writer');
    expect((await call(request, 'get', `${context.base}/branches`, context.user.id)).find(branch => branch.id === context.branch.id).status).toBe('ACTIVE');
    expect(await call(request, 'get', `${context.base}/decisions`, context.user.id)).toEqual([]);
    expect(await call(request, 'get', `${context.base}/branches/${context.branch.id}/modifications`, context.user.id)).toHaveLength(2);
});

test('legacy merge status is visibly unverified and delayed branch loads cannot replace the selected preview', async ({ page, request }) => {
    const context = await setup(request);
    const slow = await call(request, 'post', `${context.base}/branches`, context.user.id, { name: 'Slow preview branch', branchType: 'SCENARIO' });
    const fast = await call(request, 'post', `${context.base}/branches`, context.user.id, { name: 'Selected preview branch', branchType: 'SCENARIO' });
    await createProposal(request, context, context.task, { title: 'Slow branch proposal' }, slow);
    await createProposal(request, context, context.task, { title: 'Selected branch proposal' }, fast);
    // Historical records require a pre-upgrade DB fixture; this response fixture checks
    // their rendering only. Live merge, permissions and conflicts use the real backend.
    test.info().annotations.push({ type: 'fixture', description: 'Legacy MERGED representation fixture; backend legacy-record semantics covered by Java E2E.' });
    await page.route(url => url.pathname === `/api${context.base}/branches`, async route => {
        if (route.request().method() !== 'GET') return route.continue();
        const response = await route.fetch();
        const branches = await response.json();
        await route.fulfill({ response, contentType: 'application/json', body: JSON.stringify(branches.map(branch => branch.id === context.branch.id ? { ...branch, status: 'MERGED', mergeVerified: false, canEdit: false, canMerge: false } : branch)) });
    });
    await enter(page, context.user);
    const legacy = page.getByTestId(`branch-card-${context.branch.id}`);
    await expect(legacy.getByText('Storico non verificato', { exact: true })).toBeVisible();
    await expect(legacy.getByRole('button', { name: 'Elimina', exact: true })).toBeDisabled();
    await expect(legacy.locator('select')).toHaveCount(0);
    let panel = await openBranch(page, context.branch);
    await expect(panel.getByRole('status').filter({ hasText: 'Stato storico privo di verifica' })).toBeVisible();
    await expect(panel.getByRole('form')).toHaveCount(0);
    await expect(panel.getByRole('button', { name: 'Unisci modifiche', exact: true })).toHaveCount(0);

    let release, arrived;
    const pending = new Promise(resolve => { release = resolve; });
    const received = new Promise(resolve => { arrived = resolve; });
    await page.route(url => url.pathname === `/api${context.base}/branches/${slow.id}/modifications`, async route => {
        if (route.request().method() !== 'GET') return route.continue();
        arrived(); await pending; return route.continue();
    });
    try {
        await openBranch(page, slow);
        await received;
        panel = await openBranch(page, fast);
        await expect(panel).toContainText('Selected branch proposal');
        const response = page.waitForResponse(item => item.request().method() === 'GET' && new URL(item.url()).pathname === `/api${context.base}/branches/${slow.id}/modifications`);
        release();
        await (await response).finished();
        await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))));
        await expect(panel).toHaveAttribute('data-branch-id', fast.id);
        await expect(panel).toContainText('Selected branch proposal');
        await expect(panel).not.toContainText('Slow branch proposal');
    } finally { release(); }
});
