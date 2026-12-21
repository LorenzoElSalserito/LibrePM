import { test, expect } from '@playwright/test';

// Sprint 02: subprojects, project status, lifecycle stage, archive/restore and delete, exercised
// through the real renderer and backend.
const api = 'http://127.0.0.1:8080/api';

async function userWithProject(request, prefix, projectName) {
    const created = await request.post(`${api}/users`, { data: { username: `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 6)}`, displayName: 'Sprint 02', password: 'Sprint02Pass!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const result = await request.post(`${api}/users/${user.id}/projects`, { data: { name: projectName } });
    expect(result.status()).toBe(201);
    return { user, project: await result.json() };
}

async function enterProjects(page, user) {
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'menu');
        localStorage.setItem('librepm_language', 'it');
    }, { id: user.id });
    await page.goto('/');
    await expect(page.locator('[data-page="menu"]')).toHaveAttribute('aria-current', 'page');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);
}

const card = (page, name) => page.getByTestId('project-card').filter({ has: page.getByRole('heading', { name, exact: true }) });

async function cardAction(page, name, action) {
    await card(page, name).getByRole('button', { name: `Azioni per ${name}`, exact: true }).click();
    await card(page, name).getByRole('button', { name: action, exact: true }).click();
}

test('a subproject is created from its parent card and listed under it', async ({ page, request }) => {
    const parentName = `Programma ${Date.now()}`;
    const { user, project } = await userWithProject(request, 'hier-create', parentName);
    await enterProjects(page, user);

    await cardAction(page, parentName, 'Nuovo sottoprogetto');
    const dialog = page.getByRole('dialog', { name: 'Nuovo sottoprogetto', exact: true });
    await expect(dialog).toBeVisible();
    await expect(dialog.getByLabel('Progetto padre')).toHaveValue(project.id);
    await dialog.getByRole('textbox', { name: 'Titolo', exact: true }).fill('Pacchetto di lavoro');
    const created = page.waitForResponse(r => r.url().endsWith(`/users/${user.id}/projects`) && r.request().method() === 'POST');
    await dialog.getByRole('button', { name: 'Crea', exact: true }).click();
    const body = await (await created).json();
    expect(body.parentProjectId).toBe(project.id);
    await expect(dialog).toHaveCount(0);

    const child = card(page, 'Pacchetto di lavoro');
    await expect(child).toContainText(`Sottoprogetto di ${parentName}`);
    await expect(card(page, parentName)).toContainText('1 sottoprogetto');
    // Depth-first order: the subproject follows its parent.
    const names = await page.getByTestId('project-card').locator('.card-title').allInnerTexts();
    expect(names.map(n => n.trim()).indexOf('Pacchetto di lavoro')).toBe(names.map(n => n.trim()).indexOf(parentName) + 1);
});

test('status and lifecycle stage are set in the project detail and shown as chips; cycles are not offered', async ({ page, request }) => {
    const parentName = `Portafoglio ${Date.now()}`;
    const { user, project } = await userWithProject(request, 'hier-status', parentName);
    const child = await (await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Fase pilota', parentProjectId: project.id } })).json();
    await enterProjects(page, user);

    await card(page, 'Fase pilota').getByRole('button', { name: 'Apri progetto', exact: true }).click();
    const detail = page.getByRole('dialog', { name: 'Dettaglio progetto: Fase pilota', exact: true });
    await expect(detail).toBeVisible();
    await expect(detail.getByLabel('Progetto padre')).toHaveValue(project.id);
    await detail.getByLabel('Stato', { exact: true }).selectOption({ label: 'A rischio' });
    await detail.getByLabel('Fase del ciclo di vita').selectOption({ label: 'Esecuzione' });
    const saved = page.waitForResponse(r => r.url().endsWith(`/projects/${child.id}`) && r.request().method() === 'PUT');
    await detail.getByRole('button', { name: 'Salva modifiche', exact: true }).first().click();
    const body = await (await saved).json();
    expect([body.status, body.lifecycleStage, body.parentProjectId]).toEqual(['AT_RISK', 'EXECUTION', project.id]);
    await detail.getByRole('button', { name: 'Chiudi', exact: true }).click();
    await expect(detail).toHaveCount(0);

    const chips = card(page, 'Fase pilota').locator('.lp-state-chip');
    await expect(chips).toHaveText(['A rischio', 'Esecuzione']);
    await expect(chips.first().locator('i.bi')).toHaveAttribute('aria-hidden', 'true');

    // The parent cannot be moved under its own subproject.
    await card(page, parentName).getByRole('button', { name: 'Apri progetto', exact: true }).click();
    const parentDetail = page.getByRole('dialog', { name: `Dettaglio progetto: ${parentName}`, exact: true });
    const options = await parentDetail.getByLabel('Progetto padre').locator('option').allInnerTexts();
    expect(options).not.toContain('Fase pilota');
    expect(options).not.toContain(parentName);
});

test('archive and restore keep the hierarchy; delete asks with a verb and moves subprojects to the top level', async ({ page, request }) => {
    const parentName = `Archivio ${Date.now()}`;
    const { user, project } = await userWithProject(request, 'hier-archive', parentName);
    const child = await (await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Sottoprogetto vivo', parentProjectId: project.id } })).json();
    await enterProjects(page, user);

    await cardAction(page, parentName, 'Archivia');
    await expect(card(page, parentName)).toHaveCount(0);
    await expect(card(page, 'Sottoprogetto vivo')).toContainText(`Sottoprogetto di ${parentName}`);

    // The header actions are re-rendered on toggle: click, then assert the new state.
    await page.getByLabel('Mostra archiviati').click();
    await expect(page.getByLabel('Mostra archiviati')).toBeChecked();
    await expect(card(page, parentName)).toBeVisible();
    await cardAction(page, parentName, 'Riapri');
    await expect(card(page, parentName)).toHaveCount(0);
    await page.getByLabel('Mostra archiviati').click();
    await expect(page.getByLabel('Mostra archiviati')).not.toBeChecked();
    await expect(card(page, parentName)).toBeVisible();
    expect((await (await request.get(`${api}/users/${user.id}/projects/${project.id}`)).json()).archived).toBe(false);

    await cardAction(page, parentName, 'Elimina');
    const confirm = page.getByRole('dialog', { name: 'Eliminare il progetto?', exact: true });
    await expect(confirm).toContainText('I sottoprogetti restano e passano al primo livello.');
    const deleted = page.waitForResponse(r => r.url().endsWith(`/projects/${project.id}`) && r.request().method() === 'DELETE');
    await confirm.getByRole('button', { name: 'Elimina progetto', exact: true }).click();
    expect((await deleted).status()).toBe(204);
    await expect(card(page, parentName)).toHaveCount(0);
    await expect(card(page, 'Sottoprogetto vivo')).not.toContainText('Sottoprogetto di');
    expect((await request.get(`${api}/users/${user.id}/projects/${project.id}`)).status()).toBe(404);
    expect((await (await request.get(`${api}/users/${user.id}/projects/${child.id}`)).json()).parentProjectId).toBeNull();
});

test('a partner who edits only the subproject saves it without rights on the parent', async ({ page, request }) => {
    const { user: owner, project: parent } = await userWithProject(request, 'hier-lead', `Consorzio ${Date.now()}`);
    const child = await (await request.post(`${api}/users/${owner.id}/projects`, { data: { name: 'Pacchetto condiviso', parentProjectId: parent.id } })).json();
    const partnerCreated = await request.post(`${api}/users`, { data: { username: `hier-partner-${Date.now()}`, displayName: 'Partner', password: 'Sprint02Pass!' } });
    const partner = await partnerCreated.json();
    expect((await request.post(`${api}/users/${owner.id}/projects/${child.id}/members`, { data: { userId: partner.id, role: 'EDITOR' } })).status()).toBe(200);
    await enterProjects(page, partner);

    await card(page, 'Pacchetto condiviso').getByRole('button', { name: 'Apri progetto', exact: true }).click();
    const detail = page.getByRole('dialog', { name: 'Dettaglio progetto: Pacchetto condiviso', exact: true });
    await expect(detail.getByLabel('Progetto padre')).toHaveValue(parent.id);
    await expect(detail.getByLabel('Progetto padre').locator('option:checked')).toHaveText('Padre attuale (non condiviso con te)');
    await detail.getByLabel('Stato', { exact: true }).selectOption({ label: 'In pausa' });
    const saved = page.waitForResponse(r => r.url().endsWith(`/projects/${child.id}`) && r.request().method() === 'PUT');
    await detail.getByRole('button', { name: 'Salva modifiche', exact: true }).first().click();
    const response = await saved;
    expect(response.status()).toBe(200);
    expect(JSON.parse(response.request().postData()).parentProjectId).toBeNull();
    expect((await response.json()).parentProjectId).toBe(parent.id);
});

test('delete from Project Detail asks above the dialog; Escape closes only the confirmation', async ({ page, request }) => {
    const name = `Dettaglio ${Date.now()}`;
    const { user, project } = await userWithProject(request, 'hier-detail-delete', name);
    await enterProjects(page, user);

    await card(page, name).getByRole('button', { name: 'Apri progetto', exact: true }).click();
    const detail = page.getByRole('dialog', { name: `Dettaglio progetto: ${name}`, exact: true });
    await detail.getByRole('button', { name: 'Elimina', exact: true }).click();
    const confirm = page.getByRole('dialog', { name: 'Eliminare il progetto?', exact: true });
    await expect(confirm).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(confirm).toHaveCount(0);
    await expect(detail).toBeVisible();

    await detail.getByRole('button', { name: 'Elimina', exact: true }).click();
    const deleted = page.waitForResponse(r => r.url().endsWith(`/projects/${project.id}`) && r.request().method() === 'DELETE');
    // A plain click (no force): it fails if the confirmation is hidden behind the detail dialog.
    await confirm.getByRole('button', { name: 'Elimina progetto', exact: true }).click();
    expect((await deleted).status()).toBe(204);
    await expect(detail).toHaveCount(0);
    await expect(card(page, name)).toHaveCount(0);
});

