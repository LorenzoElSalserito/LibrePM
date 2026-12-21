import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { readFileSync } from 'node:fs';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

const pad = (n) => String(n).padStart(2, '0');
const isoDay = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return isoDay(d); };

async function newUser(request, name, theme = 'light') {
    const username = `${name.toLowerCase()}${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: name, password: 'Meetings12345!' } })).json();
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    return user;
}

/** A project of its owner, with a colleague who edits and a viewer who only reads. */
async function workspace(request, theme = 'light') {
    const owner = await newUser(request, 'Coordinatrice', theme);
    const colleague = await newUser(request, 'Collega', theme);
    const viewer = await newUser(request, 'Revisore', theme);
    const headers = { 'X-User-Id': owner.id };
    const projects = `${api}/users/${owner.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Rete delle biblioteche' } })).json();
    for (const [user, role] of [[colleague, 'EDITOR'], [viewer, 'VIEWER']]) {
        expect((await request.post(`${projects}/${project.id}/members`, { headers, data: { userId: user.id, role } })).status()).toBe(200);
    }
    return { owner, colleague, viewer, project, headers, meetings: `${api}/projects/${project.id}/meetings` };
}

async function open(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'calendar');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    await expect(page.locator('[data-page="calendar"]')).toHaveAttribute('aria-current', 'page');
}

const main = (page) => page.locator('#main-content');
const meetingsMode = (page) => main(page).getByRole('button', { name: 'Riunioni', exact: true }).click();
const get = async (request, url, headers) => (await request.get(url, { headers })).json();
const panel = (page, name) => main(page).locator('section.time-panel').filter({ has: page.getByRole('heading', { level: 3, name, exact: true }) });

test('a weekly meeting gets its agenda, participants, notes, decisions and actions, and prints its notes', async ({ page, request }) => {
    test.setTimeout(120000);
    const s = await workspace(request);
    await open(page, s.owner);
    await meetingsMode(page);
    await expect(main(page).getByText('Nessuna riunione')).toBeVisible();

    // A series of three weekly meetings.
    await main(page).getByRole('button', { name: 'Nuova riunione' }).click();
    await main(page).getByLabel('Titolo').fill('Punto settimanale');
    await main(page).getByLabel('Data').fill(inDays(1));
    await main(page).getByLabel('Inizio').fill('10:00');
    await main(page).getByLabel('Fine').fill('11:00');
    await main(page).getByLabel('Luogo o link').fill('Sala riunioni');
    await main(page).getByLabel('Ripeti').selectOption({ label: 'Ogni settimana' });
    await main(page).getByLabel('Numero di riunioni').fill('3');
    await main(page).getByRole('button', { name: 'Crea riunione' }).click();
    await expect(main(page).getByRole('heading', { level: 2, name: 'Punto settimanale' })).toBeVisible();
    await expect(main(page).getByText('Ogni settimana')).toBeVisible();
    const list = await get(request, s.meetings, s.headers);
    expect(list.map((m) => m.startsAt)).toEqual([0, 7, 14].map((d) => `${inDays(1 + d)}T10:00`));
    await expect(main(page).locator('.grant-calls button')).toHaveCount(3);
    const url = `${s.meetings}/${list[0].id}`;

    // Agenda: a section with two items, details and what was said, a new order; the planned minutes against the hour.
    const agenda = panel(page, 'Agenda');
    await agenda.getByLabel('Nuova sezione').fill('Avanzamento');
    await agenda.getByRole('button', { name: 'Aggiungi sezione' }).click();
    await agenda.getByLabel('Nuovo punto in Avanzamento').fill('Stato dei lavori');
    await agenda.getByRole('button', { name: 'Aggiungi punto' }).click();
    await expect(agenda.locator('.mtg-item-title', { hasText: 'Stato dei lavori' })).toBeVisible();
    await agenda.getByLabel('Nuovo punto in Avanzamento').fill('Rischi');
    await agenda.getByRole('button', { name: 'Aggiungi punto' }).click();
    await agenda.getByRole('button', { name: 'Modifica: Stato dei lavori' }).click();
    await agenda.getByLabel('Minuti previsti').fill('70');
    await agenda.getByLabel('Presenta', { exact: true }).fill('Collega');
    await agenda.getByLabel('Cosa si è detto').fill('Lavori in linea con il piano');
    await agenda.getByRole('button', { name: 'Salva', exact: true }).click();
    await expect(agenda.getByText('Lavori in linea con il piano')).toBeVisible();
    await expect(agenda.getByText('70 di 60 min previsti')).toBeVisible();
    await agenda.getByRole('button', { name: 'Sposta su Rischi' }).click();
    await expect.poll(async () => (await get(request, url, s.headers)).sections[0].items.map((i) => i.title)).toEqual(['Rischi', 'Stato dei lavori']);
    await expect(agenda.locator('.mtg-item-title').first()).toHaveText('Rischi');
    const item = (await get(request, url, s.headers)).sections[0].items[1];
    expect(item).toMatchObject({ durationMinutes: 70, presenter: 'Collega', minutes: 'Lavori in linea con il piano' });

    // Participants: a person of the project once, and a guest.
    const people = panel(page, 'Partecipanti');
    await people.getByLabel('Persona del progetto').selectOption({ label: 'Collega' });
    await people.getByRole('button', { name: 'Aggiungi', exact: true }).click();
    await people.getByLabel('Presenza di Collega').selectOption({ label: 'Presente' });
    await people.getByLabel("Nome dell'ospite").fill('Ospite esterno');
    await people.getByRole('button', { name: 'Aggiungi ospite' }).click();
    await expect(people.getByText('Ospite esterno')).toBeVisible();
    await expect(people.getByLabel('Persona del progetto').locator('option', { hasText: 'Collega' })).toHaveCount(0);
    await expect.poll(async () => (await get(request, url, s.headers)).participants.map((p) => `${p.name}:${p.attendance}`))
        .toEqual(['Collega:PRESENT', 'Ospite esterno:INVITED']);

    // General notes.
    const notes = panel(page, 'Note generali');
    await notes.getByLabel('Note generali').fill('Prossima volta: bilancio');
    await notes.getByRole('button', { name: 'Salva note' }).click();
    await expect.poll(async () => (await get(request, url, s.headers)).minutes).toBe('Prossima volta: bilancio');

    // A decision on an agenda item, in the decision log, leading to a change request.
    const decisions = panel(page, 'Decisioni');
    await decisions.getByLabel('Decisione').fill('Calendario corsi');
    await decisions.getByLabel("Punto dell'agenda").selectOption({ label: 'Stato dei lavori' });
    await decisions.getByLabel('Cosa si è deciso').fill('I corsi si tengono il martedì');
    await decisions.getByLabel('Motivazione').fill('Più iscritti');
    await decisions.getByRole('button', { name: 'Registra decisione' }).click();
    await expect(decisions.getByText('Punto: Stato dei lavori')).toBeVisible();
    await decisions.getByRole('button', { name: 'Apri una richiesta di modifica: Calendario corsi' }).click();
    await expect(decisions.getByText('Richiesta di modifica aperta')).toBeVisible();
    const log = await get(request, `${api}/projects/${s.project.id}/changes/decisions`, s.headers);
    expect(log.map((d) => [d.title, d.meetingId])).toEqual([['Calendario corsi', list[0].id]]);
    const requests = await get(request, `${api}/projects/${s.project.id}/changes/requests`, s.headers);
    expect(requests.map((r) => [r.title, r.description, r.status])).toEqual([['Calendario corsi', 'I corsi si tengono il martedì', 'DRAFT']]);

    // An action is a task of the project, for someone and by a day.
    const actions = panel(page, 'Azioni');
    await actions.getByLabel('Nuova azione').fill('Preparare il calendario dei corsi');
    await actions.getByLabel('Assegnatario').selectOption({ label: 'Collega' });
    await actions.getByLabel('Scadenza').fill(inDays(8));
    await actions.getByRole('button', { name: 'Crea attività' }).click();
    await expect(actions.getByRole('cell', { name: 'Preparare il calendario dei corsi', exact: true })).toBeVisible();
    await expect(actions.getByRole('cell', { name: 'Collega', exact: true })).toBeVisible();
    const tasks = await get(request, `${api}/users/${s.owner.id}/projects/${s.project.id}/tasks`, s.headers);
    const task = tasks.find((x) => x.title === 'Preparare il calendario dei corsi');
    expect(task).toMatchObject({ assignedToId: s.colleague.id, deadline: inDays(8) });

    // The notes as a PDF.
    const [download] = await Promise.all([page.waitForEvent('download'),
        main(page).getByRole('button', { name: 'Appunti della riunione (PDF)' }).click()]);
    expect(download.suggestedFilename()).toBe(`punto-settimanale-meeting-${inDays(1)}.pdf`);
    expect(readFileSync(await download.path()).subarray(0, 4).toString()).toBe('%PDF');

    // A new place for this and the following meetings; status stays with this one.
    await main(page).getByLabel('Luogo o link').fill('Sala B');
    await main(page).getByLabel('Stato', { exact: true }).selectOption({ label: 'Tenuta' });
    await main(page).getByLabel('Questa e le successive della serie').check();
    await main(page).getByRole('button', { name: 'Salva modifiche' }).click();
    await expect(main(page).getByRole('button', { name: 'Salva modifiche' })).toBeDisabled();
    await expect.poll(async () => (await get(request, s.meetings, s.headers)).map((m) => `${m.location}:${m.status}`))
        .toEqual(['Sala B:HELD', 'Sala B:PLANNED', 'Sala B:PLANNED']);

    // Deleting the last one leaves the others; its decisions and tasks would stay.
    await main(page).locator('.grant-calls button').nth(2).click();
    await expect(main(page).getByRole('heading', { level: 2, name: 'Punto settimanale' })).toBeVisible();
    await main(page).getByLabel('Solo questa riunione').check();
    await main(page).getByRole('button', { name: 'Elimina' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(main(page).locator('.grant-calls button')).toHaveCount(2);
    expect((await get(request, s.meetings, s.headers)).length).toBe(2);
});

test('the calendar shows meetings at their hour and opens them; a viewer reads without changing', async ({ page, request }) => {
    const s = await workspace(request);
    const today = isoDay(new Date());
    const meeting = await (await request.post(s.meetings, { headers: s.headers,
        data: { title: 'Revisione mensile', startsAt: `${today}T08:00`, endsAt: `${today}T09:00`, location: 'Biblioteca centrale' } })).json();
    await request.post(`${s.meetings}/${meeting.id}/sections`, { headers: s.headers, data: { title: 'Apertura' } });

    await open(page, s.viewer);
    const event = main(page).locator('.rbc-event.calendar-meeting', { hasText: 'Revisione mensile' });
    await expect(event).toBeVisible();
    await event.click();
    const side = page.locator('#context-panel');
    await expect(side.getByText('Biblioteca centrale')).toBeVisible();
    await side.getByRole('button', { name: 'Apri riunione' }).click();
    await expect(main(page).getByRole('heading', { level: 2, name: 'Revisione mensile' })).toBeVisible();
    await expect(main(page).getByRole('button', { name: 'Riunioni', exact: true })).toHaveAttribute('aria-pressed', 'true');

    // Reading only: no new meeting, no agenda or people forms, fields locked; the PDF stays available.
    await expect(main(page).getByRole('button', { name: 'Nuova riunione' })).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Elimina' })).toHaveCount(0);
    await expect(main(page).getByLabel('Titolo')).toBeDisabled();
    await expect(main(page).getByLabel('Nuova sezione')).toHaveCount(0);
    await expect(main(page).getByRole('heading', { level: 4, name: 'Apertura' })).toBeVisible();
    await expect(main(page).getByLabel("Nome dell'ospite")).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Registra decisione' })).toHaveCount(0);
    await expect(main(page).getByRole('button', { name: 'Appunti della riunione (PDF)' })).toBeEnabled();
});

test('removing agenda items, sections, decisions and participants asks first', async ({ page, request }) => {
    const s = await workspace(request);
    const today = isoDay(new Date());
    const meeting = await (await request.post(s.meetings, { headers: s.headers,
        data: { title: 'Riunione da riordinare', startsAt: `${today}T15:00`, endsAt: `${today}T16:00` } })).json();
    const url = `${s.meetings}/${meeting.id}`;
    const section = (await (await request.post(`${url}/sections`, { headers: s.headers, data: { title: 'Apertura' } })).json()).sections[0].id;
    await request.post(`${url}/items`, { headers: s.headers, data: { sectionId: section, title: 'Benvenuto', minutes: 'Saluti' } });
    await request.post(`${url}/items`, { headers: s.headers, data: { sectionId: section, title: 'Presentazioni' } });
    await request.post(`${url}/participants`, { headers: s.headers, data: { name: 'Ospite' } });
    await request.post(`${url}/decisions`, { headers: s.headers, data: { title: 'Avanti', decision: 'Si procede' } });

    await open(page, s.owner);
    await meetingsMode(page);
    await main(page).locator('.grant-calls button').first().click();
    const agenda = panel(page, 'Agenda');
    const dialog = page.getByRole('dialog');

    // Cancelling keeps the item; confirming deletes it and what was said on it.
    await agenda.getByRole('button', { name: 'Rimuovi Benvenuto' }).click();
    await expect(dialog.getByText('Eliminare questo punto dell\'agenda?')).toBeVisible();
    await dialog.getByRole('button', { name: 'Annulla', exact: true }).click();
    await expect(agenda.locator('.mtg-item-title', { hasText: 'Benvenuto' })).toBeVisible();
    expect((await get(request, url, s.headers)).sections[0].items).toHaveLength(2);
    await agenda.getByRole('button', { name: 'Rimuovi Benvenuto' }).click();
    await dialog.getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(agenda.locator('.mtg-item-title', { hasText: 'Benvenuto' })).toHaveCount(0);
    expect((await get(request, url, s.headers)).sections[0].items.map((i) => i.title)).toEqual(['Presentazioni']);

    await agenda.getByRole('button', { name: 'Rimuovi Apertura' }).click();
    await expect(dialog.getByText('Eliminare questa sezione?')).toBeVisible();
    await dialog.getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect.poll(async () => (await get(request, url, s.headers)).sections).toEqual([]);

    await panel(page, 'Decisioni').getByRole('button', { name: 'Rimuovi Avanti' }).click();
    await expect(dialog.getByText('Eliminare questa decisione?')).toBeVisible();
    await dialog.getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect.poll(async () => (await get(request, `${api}/projects/${s.project.id}/changes/decisions`, s.headers)).length).toBe(0);

    await panel(page, 'Partecipanti').getByRole('button', { name: 'Rimuovi Ospite' }).click();
    await expect(dialog.getByText('Togliere questo partecipante?')).toBeVisible();
    await dialog.getByRole('button', { name: 'Rimuovi', exact: true }).click();
    await expect.poll(async () => (await get(request, url, s.headers)).participants).toEqual([]);
});

test('a catalog role without meetings is told so instead of an error', async ({ page, request }) => {
    const s = await workspace(request);
    const sponsor = await newUser(request, 'Sponsor');
    const members = `${api}/users/${s.owner.id}/projects/${s.project.id}/members`;
    expect((await request.post(members, { headers: s.headers, data: { userId: sponsor.id, role: 'VIEWER' } })).status()).toBe(200);
    expect((await request.patch(`${members}/${sponsor.id}/role`, { headers: s.headers, data: { systemRoleId: 'role-sponsor-viewer' } })).status()).toBe(200);
    expect((await request.get(s.meetings, { headers: { 'X-User-Id': sponsor.id } })).status()).toBe(403);

    await open(page, sponsor);
    await meetingsMode(page);
    await expect(main(page).getByText('Il tuo ruolo in questo progetto non comprende le riunioni.')).toBeVisible();
    await expect(main(page).getByRole('button', { name: 'Nuova riunione' })).toHaveCount(0);
    await expect(page.getByText(/Insufficient permissions: MEETING_READ/)).toHaveCount(0);
});

for (const theme of ['light', 'dark']) {
    test(`meetings meet WCAG 2.2 AA in the ${theme} theme`, async ({ page, request }) => {
        test.setTimeout(90000);
        const s = await workspace(request, theme);
        const today = isoDay(new Date());
        const body = { title: 'Riunione accessibile', startsAt: `${today}T15:00`, endsAt: `${today}T16:00`, recurrence: { frequency: 'WEEKLY', count: 2 } };
        const meeting = await (await request.post(s.meetings, { headers: s.headers, data: body })).json();
        const url = `${s.meetings}/${meeting.id}`;
        const section = (await (await request.post(`${url}/sections`, { headers: s.headers, data: { title: 'Apertura' } })).json()).sections[0].id;
        const item = (await (await request.post(`${url}/items`, { headers: s.headers,
            data: { sectionId: section, title: 'Benvenuto', durationMinutes: 90, minutes: 'Saluti' } })).json()).sections[0].items[0].id;
        await request.post(`${url}/participants`, { headers: s.headers, data: { userId: s.colleague.id, attendance: 'PRESENT' } });
        await request.post(`${url}/participants`, { headers: s.headers, data: { name: 'Ospite' } });
        await request.post(`${url}/decisions`, { headers: s.headers, data: { title: 'Avanti', decision: 'Si procede', agendaItemId: item } });
        await request.post(`${url}/actions`, { headers: s.headers, data: { title: 'Scrivere il resoconto', assigneeId: s.colleague.id, deadline: inDays(3) } });
        await request.put(`${s.meetings}/${(await get(request, s.meetings, s.headers))[1].id}`, { headers: s.headers, data: { status: 'CANCELLED' } });

        await open(page, s.owner, theme);
        const scan = async (label) => {
            const results = await new AxeBuilder({ page }).include('#main-content').withTags(TAGS).analyze();
            expect(results.violations.map((v) => `${label}: ${v.id} ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
        };
        await expect(main(page).locator('.rbc-event.calendar-meeting').first()).toBeVisible();
        await scan('calendar');
        await meetingsMode(page);
        await main(page).locator('.grant-calls button').first().click();
        await expect(panel(page, 'Azioni').getByRole('cell', { name: 'Scrivere il resoconto', exact: true })).toBeVisible();
        await expect(main(page).getByText('90 di 60 min previsti')).toBeVisible();
        await panel(page, 'Agenda').getByRole('button', { name: 'Modifica: Benvenuto' }).click();
        await scan('meeting');
        await main(page).getByRole('button', { name: 'Nuova riunione' }).click();
        await main(page).getByLabel('Ripeti').selectOption({ label: 'Ogni mese' });
        await scan('new meeting');
        await page.screenshot({ path: `test-results/meetings-${theme}.png`, fullPage: true });
    });
}
