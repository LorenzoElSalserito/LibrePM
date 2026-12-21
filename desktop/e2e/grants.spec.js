import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return isoDay(d); };

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Grants12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project of its owner, with a viewer. */
async function workspace(request, theme = 'light') {
    const owner = await newUser(request, 'Coordinatrice', theme);
    const viewer = await newUser(request, 'Revisore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Rete delle biblioteche' } })).json();
    expect((await request.post(`${projects}/${project.id}/members`, { headers, data: { userId: viewer.id, role: 'VIEWER' } })).status()).toBe(200);
    const grants = `${api}/projects/${project.id}/grants`;
    const stakeholders = `${api}/projects/${project.id}/stakeholders`;
    return { owner, viewer, project, projects, headers, grants, stakeholders };
}

async function open(page, user, pageId, theme = 'light') {
    await page.addInitScript(({ id, pageId, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', pageId);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, pageId, theme });
    await page.goto('/');
    await expect(page.locator(`[data-page="${pageId}"]`)).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const tab = (page, name) => main(page).getByRole('button', { name, exact: true }).click();
const get = async (request, url, headers) => (await request.get(url, { headers })).json();
const confirm = (page, name) => page.getByRole('dialog').getByRole('button', { name, exact: true }).click();

test('a call is checked, sent, withdrawn, awarded and starts its own project once', async ({ page, request }) => {
    const s = await workspace(request);
    await open(page, s.owner, 'grants');

    await main(page).getByLabel('Nuovo bando').fill('Bando cultura 2027');
    await main(page).locator('form.grant-new').getByRole('button', { name: 'Aggiungi' }).click();
    await expect(main(page).getByRole('heading', { level: 2, name: 'Bando cultura 2027' })).toBeVisible();
    const call = (await get(request, `${s.grants}/calls`, s.headers))[0];
    const callUrl = `${s.grants}/calls/${call.id}`;
    const saved = async () => (await get(request, `${s.grants}/calls`, s.headers)).find((c) => c.id === call.id);

    // The details are saved together; an emptied amount is saved as none; a refused change stays on screen to fix.
    await main(page).getByLabel('Ente finanziatore').fill('Fondazione Lettura');
    await main(page).getByLabel('Importo aggiudicato').fill('48000.10');
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect.poll(async () => (await saved()).awardedAmount).toBe(48000.1);
    expect((await saved()).issuer).toBe('Fondazione Lettura');
    // Saved values take the stored form, and nothing is left to save.
    await expect(main(page).getByLabel('Importo aggiudicato')).toHaveValue('48000.1');
    await expect(main(page).getByRole('button', { name: 'Salva modifiche' })).toBeDisabled();
    await main(page).getByLabel('Importo aggiudicato').fill('');
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect.poll(async () => (await saved()).awardedAmount).toBeNull();
    await main(page).getByLabel('Data inizio').fill('2027-12-31');
    await main(page).getByLabel('Data fine').fill('2027-01-01');
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(page.locator('.Toastify')).toContainText('Errore');
    expect((await saved()).startDate).toBeNull();
    await main(page).getByRole('button', { name: 'Annulla modifiche' }).click();
    await expect(main(page).getByLabel('Data inizio')).toHaveValue('');

    // A mandatory requirement not met keeps the draft from being sent.
    await main(page).getByLabel('Nuovo requisito').fill('Statuto registrato');
    await main(page).locator('form').filter({ has: page.locator('#requirement-new') }).getByRole('button', { name: 'Aggiungi' }).click();
    await expect(main(page).getByTestId('eligibility-verdict')).toHaveText('Requisiti obbligatori mancanti: 1');
    await main(page).getByLabel('Note per una nuova bozza').fill('Prima stesura');
    await main(page).getByRole('button', { name: 'Nuova bozza' }).click();
    const submission = main(page).getByTestId('submission-row');
    await expect(submission).toContainText('Bozza');
    await expect(submission.getByRole('button', { name: 'Invia' })).toBeDisabled();

    await main(page).getByLabel('Soddisfatto: Statuto registrato').check();
    await expect(main(page).getByTestId('eligibility-verdict')).toHaveText('Ammissibile');
    // A note being written in the call details survives the send, which changes the call's status.
    await main(page).getByLabel('Note', { exact: true }).fill('Da rivedere con la giunta');
    await submission.getByRole('button', { name: 'Invia' }).click();
    await expect(submission).toContainText('Inviata il');
    await expect.poll(async () => (await saved()).status).toBe('SUBMITTED');
    await expect(main(page).locator('.grant-call.is-selected')).toContainText('Inviato');
    await expect(main(page).getByLabel('Stato', { exact: true })).toHaveValue('SUBMITTED');
    await expect(main(page).getByLabel('Note', { exact: true })).toHaveValue('Da rivedere con la giunta');
    await main(page).getByRole('button', { name: 'Annulla modifiche' }).click();

    // A sent submission is only withdrawn, after confirmation, and stays on record.
    await submission.getByRole('button', { name: 'Ritira' }).click();
    await confirm(page, 'Annulla');
    await expect(submission).toContainText('Inviata');
    await submission.getByRole('button', { name: 'Ritira' }).click();
    await confirm(page, 'Ritira');
    await expect(submission).toContainText('Ritirata');
    await expect(submission.getByRole('button')).toHaveCount(0);

    // Awarded: the call starts a project from a template, with its requirement and its funding.
    await main(page).getByLabel('Stato').selectOption({ label: 'Aggiudicato' });
    await main(page).getByLabel('Importo aggiudicato').fill('30000');
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(main(page).locator('.grant-call.is-selected .jl-status-chip')).toHaveText('Aggiudicato');
    await main(page).getByLabel('Nome del progetto').fill('Biblioteche 2027');
    await main(page).getByLabel('Modello').selectOption({ label: 'Public Call Application' });
    await main(page).getByRole('button', { name: 'Avvia progetto' }).click();
    await expect(main(page).getByRole('button', { name: 'Apri progetto' })).toBeVisible();

    const started = (await get(request, s.projects, s.headers)).find((p) => p.name === 'Biblioteche 2027');
    expect(started).toBeTruthy();
    const calls = await get(request, `${api}/projects/${started.id}/grants/calls`, s.headers);
    expect(calls.map((c) => [c.title, c.status])).toEqual([['Bando cultura 2027', 'AWARDED']]);
    expect((await get(request, `${api}/projects/${started.id}/grants/calls/${calls[0].id}/requirements`, s.headers)).map((r) => r.description))
        .toEqual(['Statuto registrato']);
    const funding = await get(request, `${api}/projects/${started.id}/finance/funding`, s.headers);
    expect(funding.map((f) => [f.type, f.totalAmount])).toEqual([['GRANT', 30000]]);
    expect((await request.post(`${callUrl}/start-project`, { headers: s.headers, data: {} })).status()).toBe(200);
    expect((await get(request, s.projects, s.headers)).filter((p) => p.name === 'Biblioteche 2027')).toHaveLength(1);
    // Saving the call again keeps its project.
    await main(page).getByLabel('Note', { exact: true }).fill('Progetto avviato');
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(main(page).getByRole('button', { name: 'Salva modifiche' })).toBeDisabled();
    await expect(main(page).getByRole('button', { name: 'Apri progetto' })).toBeVisible();

    await main(page).getByRole('button', { name: 'Apri progetto' }).click();
    await expect(page.locator('[data-page="dashboard"]')).toHaveAttribute('aria-current', 'page');

    // In the project now open, its call goes away with its requirements, only once confirmed.
    await page.locator('[data-page="grants"]').click();
    await main(page).getByRole('button', { name: /Bando cultura 2027/ }).click();
    await main(page).getByRole('button', { name: 'Elimina', exact: true }).click();
    await confirm(page, 'Annulla');
    await expect(main(page).getByRole('heading', { level: 2, name: 'Bando cultura 2027' })).toBeVisible();
    await main(page).getByRole('button', { name: 'Elimina', exact: true }).click();
    await confirm(page, 'Elimina');
    await expect(main(page).getByText('Seleziona un bando per vedere i dettagli')).toBeVisible();
    expect(await get(request, `${api}/projects/${started.id}/grants/calls`, s.headers)).toEqual([]);
    expect((await saved()).status).toBe('AWARDED');
});

test('obligations remind their responsible, show when overdue and refuse a wrong value', async ({ page, request }) => {
    const s = await workspace(request);
    const create = async (data) => (await (await request.post(`${s.grants}/obligations`, { headers: s.headers, data })).json());
    const report = await create({ title: 'Relazione intermedia', deadline: inDays(2), remindDaysBefore: 3 });
    await create({ title: 'Rendiconto finale', deadline: inDays(-1), remindDaysBefore: 1 });
    await open(page, s.owner, 'grants');

    await expect(page.locator('.Toastify')).toContainText('Obbligo in scadenza il', { timeout: 15_000 });
    await expect(page.locator('.Toastify')).toContainText('Relazione intermedia');

    // The bell opens the obligations of the project.
    await page.getByTitle('Notifiche').click();
    await page.getByRole('button', { name: 'Apri', exact: true }).first().click();
    const rows = main(page).getByTestId('obligation-row');
    await expect(rows).toHaveCount(2);
    // The second reminder, opened from another tab of the page, opens the obligations again.
    await tab(page, 'Bandi');
    await expect(rows).toHaveCount(0);
    await page.getByTitle('Notifiche').click();
    await page.getByRole('button', { name: 'Apri', exact: true }).first().click();
    await expect(rows).toHaveCount(2);
    await expect(rows.filter({ has: page.locator('input[value="Rendiconto finale"]') })).toContainText('In ritardo');
    await expect(rows.filter({ has: page.locator('input[value="Relazione intermedia"]') })).not.toContainText('In ritardo');
    await expect(main(page).getByRole('option', { name: 'Scaduto' })).toHaveCount(0);

    const first = rows.filter({ has: page.locator('input[value="Relazione intermedia"]') });
    await first.getByLabel('Giorni di preavviso').fill('999');
    await first.getByLabel('Giorni di preavviso').blur();
    await expect(page.locator('.Toastify')).toContainText('Errore');
    await expect(first.getByLabel('Giorni di preavviso')).toHaveValue('3');
    await first.getByLabel('Responsabile').selectOption({ label: 'Revisore' });
    const obligation = async () => (await get(request, `${s.grants}/obligations`, s.headers)).find((o) => o.id === report.id);
    await expect.poll(async () => (await obligation()).responsibleUserId).toBe(s.viewer.id);
    await first.getByLabel('Scadenza').fill('');
    await first.getByLabel('Scadenza').blur();
    await expect.poll(async () => (await obligation()).deadline).toBeNull();

    await main(page).getByLabel('Nuovo obbligo').fill('Pubblicità del contributo');
    await main(page).locator('#obligation-deadline').fill(inDays(30));
    await main(page).locator('form.grant-add').getByRole('button', { name: 'Aggiungi' }).click();
    await expect(rows).toHaveCount(3);
    await main(page).getByRole('button', { name: 'Elimina Pubblicità del contributo' }).click();
    await confirm(page, 'Annulla');
    await expect(rows).toHaveCount(3);
    await main(page).getByRole('button', { name: 'Elimina Pubblicità del contributo' }).click();
    await confirm(page, 'Elimina');
    await expect(rows).toHaveCount(2);

    // Reporting periods: the due date is optional and can be cleared.
    await tab(page, 'Rendicontazione');
    await main(page).getByLabel('Nuovo periodo').fill('Primo semestre');
    await main(page).locator('#period-start').fill('2027-01-01');
    await main(page).locator('#period-end').fill('2027-06-30');
    await main(page).locator('#period-due').fill('2027-07-31');
    await main(page).locator('form.grant-add').getByRole('button', { name: 'Aggiungi' }).click();
    const period = main(page).getByTestId('period-row');
    await expect(period).toHaveCount(1);
    await period.getByLabel('Consegna del rendiconto').fill('');
    await period.getByLabel('Consegna del rendiconto').blur();
    await expect.poll(async () => (await get(request, `${s.grants}/reporting-periods`, s.headers))[0].dueDate).toBeNull();
});

test('the stakeholder matrix is read by keyboard and a supporter of another project stays as it is', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(s.stakeholders, { headers: s.headers, data: { name: 'Assessorato cultura', influenceLevel: 'CRITICAL', interestLevel: 'HIGH' } });
    const donor = await (await request.post(`${s.stakeholders}/donors`, { headers: s.headers, data: { name: 'Fondazione Ponte' } })).json();
    expect((await request.post(`${s.stakeholders}/donations`, { headers: s.headers, data: { donorId: donor.id, amount: 500 } })).status()).toBe(200);
    // Data from earlier versions can link a gift here to a donor another project registered: the server says so.
    await page.route('**/stakeholders/donors', async (route) => {
        if (route.request().method() !== 'GET') return route.continue();
        const response = await route.fetch();
        const list = (await response.json()).map((d) => (d.id === donor.id ? { ...d, registeredHere: false } : d));
        return route.fulfill({ response, json: list });
    });
    await open(page, s.owner, 'stakeholders');

    const matrix = main(page).locator('table.stk-matrix');
    const cell = matrix.getByRole('row', { name: /Critico/ }).getByRole('cell').nth(2);
    await expect(cell.getByRole('button', { name: 'Assessorato cultura' })).toBeVisible();
    await cell.getByRole('button', { name: 'Assessorato cultura' }).focus();
    await page.keyboard.press('Enter');
    await expect(main(page).getByTestId('stakeholder-row').getByLabel('Nome')).toBeFocused();
    await expect(main(page).getByTestId('stakeholder-row')).toContainText('Gestire da vicino');

    // Moving a stakeholder moves it in the matrix; the details hold the engagement strategy.
    await main(page).getByTestId('stakeholder-row').getByLabel('Interesse').selectOption({ label: 'Basso' });
    await expect(cell.getByRole('button')).toHaveCount(0);
    await main(page).getByRole('button', { name: 'Dettagli di Assessorato cultura' }).click();
    await main(page).getByLabel('Strategia di coinvolgimento').fill('Incontro trimestrale');
    await main(page).getByLabel('Strategia di coinvolgimento').blur();
    await expect.poll(async () => (await get(request, s.stakeholders, s.headers))[0].engagementStrategy).toBe('Incontro trimestrale');

    // Sponsors: a commitment whose amount is emptied is saved as none; a sponsor goes away once confirmed.
    await tab(page, 'Sponsor');
    await main(page).getByLabel('Nuovo sponsor').fill('Banca del territorio');
    await main(page).locator('form.grant-add').getByRole('button', { name: 'Aggiungi' }).click();
    await main(page).getByRole('button', { name: 'Aggiungi impegno' }).click();
    const commitment = main(page).getByTestId('commitment-row');
    await commitment.getByLabel('Importo').fill('');
    await commitment.getByLabel('Importo').blur();
    await expect.poll(async () => (await get(request, `${s.stakeholders}/commitments`, s.headers))[0].committedAmount).toBeNull();
    await commitment.getByLabel('Valuta').fill('x1');
    await commitment.getByLabel('Valuta').blur();
    await expect(page.locator('.Toastify')).toContainText('Errore');
    await expect(commitment.getByLabel('Valuta')).toHaveValue('EUR');
    await main(page).getByRole('button', { name: 'Elimina Banca del territorio' }).click();
    await confirm(page, 'Elimina');
    await expect(main(page).getByTestId('sponsor-card')).toHaveCount(0);
    expect(await get(request, `${s.stakeholders}/commitments`, s.headers)).toEqual([]);

    // A donor registered by another project: its card only reads, its donation here still changes.
    await tab(page, 'Donatori');
    const card = main(page).getByTestId('donor-card');
    await expect(card).toContainText('Registrato da un altro progetto');
    await expect(card.getByLabel('Nome')).toBeDisabled();
    await expect(card.getByRole('button', { name: 'Elimina Fondazione Ponte' })).toHaveCount(0);
    await card.getByTestId('donation-row').getByLabel('Importo').fill('750');
    await card.getByTestId('donation-row').getByLabel('Importo').blur();
    await expect.poll(async () => (await get(request, `${s.stakeholders}/donations`, s.headers))[0].amount).toBe(750);
});

test('a viewer reads grants and stakeholders without changing them', async ({ page, request }) => {
    const s = await workspace(request);
    await request.post(`${s.grants}/calls`, { headers: s.headers, data: { title: 'Bando giovani' } });
    const awarded = await (await request.post(`${s.grants}/calls`, { headers: s.headers, data: { title: 'Bando premiato', status: 'AWARDED' } })).json();
    expect((await request.post(`${s.grants}/calls/${awarded.id}/start-project`, { headers: { 'X-User-Id': s.viewer.id }, data: {} })).status()).toBe(403);
    // The person responsible for an obligation later leaves the project: the obligation still names someone.
    const former = await newUser(request, 'Uscente');
    await request.post(`${s.projects}/${s.project.id}/members`, { headers: s.headers, data: { userId: former.id, role: 'EDITOR' } });
    const obligation = await (await request.post(`${s.grants}/obligations`, { headers: s.headers, data: { title: 'Relazione finale' } })).json();
    await request.put(`${s.grants}/obligations/${obligation.id}`, { headers: s.headers, data: { responsibleUserId: former.id } });
    expect((await request.delete(`${s.projects}/${s.project.id}/members/${former.id}`, { headers: s.headers })).status()).toBe(204);
    await request.post(s.stakeholders, { headers: s.headers, data: { name: 'Consulta giovani' } });
    await open(page, s.viewer, 'grants');

    await expect(main(page).getByLabel('Nuovo bando')).toHaveCount(0);
    await main(page).getByRole('button', { name: /Bando giovani/ }).click();
    await expect(main(page).getByLabel('Titolo')).toBeDisabled();
    await expect(main(page).getByRole('button', { name: 'Salva modifiche' })).toHaveCount(0);
    await expect(main(page).getByLabel('Nuovo requisito')).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Nuova bozza' })).toHaveCount(0);
    await main(page).getByRole('button', { name: /Bando premiato/ }).click();
    await expect(main(page).getByLabel('Titolo')).toHaveValue('Bando premiato');
    await expect(main(page).getByRole('button', { name: 'Avvia progetto' })).toHaveCount(0);
    await expect(main(page).getByRole('heading', { name: 'Progetto del bando' })).toHaveCount(0);
    await tab(page, 'Obblighi');
    await expect(main(page).getByTestId('obligation-row').getByLabel('Titolo')).toBeDisabled();
    await expect(main(page).getByTestId('obligation-row').getByLabel('Responsabile').locator('option:checked')).toHaveText("Un'altra persona");
    await expect(main(page).getByRole('button', { name: 'Elimina Relazione finale' })).toHaveCount(0);

    await page.locator('[data-page="stakeholders"]').click();
    await expect(main(page).getByLabel('Nuovo stakeholder')).toHaveCount(0);
    await expect(main(page).getByTestId('stakeholder-row').getByLabel('Nome')).toBeDisabled();
    // Read only, a name in the matrix still leads to the person's row.
    await main(page).locator('.stk-matrix').getByRole('button', { name: 'Consulta giovani' }).click();
    await expect(main(page).getByTestId('stakeholder-row')).toBeFocused();
    await main(page).getByRole('button', { name: 'Dettagli di Consulta giovani' }).click();
    await expect(main(page).getByLabel('Note')).toBeDisabled();
});

test('the dashboard shows how much of the budget the funding covers', async ({ page, request }) => {
    const s = await workspace(request);
    const finance = `${api}/projects/${s.project.id}/finance`;
    const budget = await (await request.post(`${finance}/budgets`, { headers: s.headers, data: { name: 'Bilancio rete' } })).json();
    await request.post(`${finance}/budgets/${budget.id}/lines`, { headers: s.headers, data: { name: 'Libri', category: 'MISC', plannedAmount: 1000 } });
    await request.post(`${finance}/funding`, { headers: s.headers, data: { name: 'Contributo comunale', type: 'GRANT', totalAmount: 600, currency: 'EUR', status: 'ACTIVE' } });
    await request.post(`${finance}/funding`, { headers: s.headers, data: { name: 'Gift', type: 'DONATION', totalAmount: 100, currency: 'USD', status: 'ACTIVE' } });
    await open(page, s.owner, 'dashboard');

    const widget = main(page).getByTestId('funding-coverage');
    await expect(widget.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '60');
    await expect(widget).toContainText('Fonti in altre valute, non conteggiate: 1');
    await widget.getByRole('button', { name: 'Apri finanziamenti' }).click();
    await expect(page.locator('[data-page="finance"]')).toHaveAttribute('aria-current', 'page');
    await expect(main(page).getByRole('button', { name: 'Finanziamenti', exact: true })).toHaveAttribute('aria-current', 'page');
});

for (const theme of ['light', 'dark']) {
    test(`grants and stakeholders pass axe in the ${theme} theme`, async ({ page, request }) => {
        const s = await workspace(request, theme);
        const call = await (await request.post(`${s.grants}/calls`, { headers: s.headers, data: { title: 'Bando accessibile', status: 'AWARDED' } })).json();
        await request.post(`${s.grants}/calls/${call.id}/requirements`, { headers: s.headers, data: { description: 'Statuto' } });
        await request.post(`${s.grants}/calls/${call.id}/submissions`, { headers: s.headers, data: { notes: 'Bozza' } });
        await request.post(`${s.grants}/obligations`, { headers: s.headers, data: { title: 'Scaduto ieri', deadline: inDays(-1) } });
        await request.post(`${s.grants}/reporting-periods`, { headers: s.headers, data: { name: 'Anno', periodStart: '2027-01-01', periodEnd: '2027-12-31' } });
        await request.post(s.stakeholders, { headers: s.headers, data: { name: 'Comune', influenceLevel: 'HIGH', interestLevel: 'HIGH' } });
        const sponsor = await (await request.post(`${s.stakeholders}/sponsors`, { headers: s.headers, data: { name: 'Banca' } })).json();
        await request.post(`${s.stakeholders}/commitments`, { headers: s.headers, data: { sponsorId: sponsor.id, committedAmount: 100 } });
        const donor = await (await request.post(`${s.stakeholders}/donors`, { headers: s.headers, data: { name: 'Lettrice' } })).json();
        await request.post(`${s.stakeholders}/donations`, { headers: s.headers, data: { donorId: donor.id, amount: 50, isRestricted: true } });
        await request.post(`${s.stakeholders}/partners`, { headers: s.headers, data: { name: 'Biblioteca civica' } });
        await open(page, s.owner, 'grants', theme);

        const scan = async (label) => {
            const results = await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze();
            expect(results.violations.map((v) => `${label}: ${v.id} ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
        };
        await main(page).getByRole('button', { name: /Bando accessibile/ }).click();
        await expect(main(page).getByTestId('eligibility-verdict')).toBeVisible();
        await expect(main(page).getByRole('button', { name: 'Avvia progetto' })).toBeVisible();
        await scan('calls');
        await tab(page, 'Obblighi');
        await expect(main(page).getByText('In ritardo')).toBeVisible();
        await scan('obligations');
        await tab(page, 'Rendicontazione');
        await expect(main(page).getByTestId('period-row')).toHaveCount(1);
        await scan('reporting');
        await page.locator('[data-page="stakeholders"]').click();
        await main(page).getByRole('button', { name: 'Dettagli di Comune' }).click();
        await scan('map');
        for (const name of ['Sponsor', 'Donatori', 'Partner']) {
            await tab(page, name);
            await expect(main(page).locator('table, .stk-card').first()).toBeVisible();
            await scan(name);
        }
    });
}
