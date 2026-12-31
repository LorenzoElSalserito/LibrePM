import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';
const inDays = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return d.toLocaleDateString('sv-SE'); };

/** A project of a new user, opened on the given page in Italian. */
async function workspace(page, request, start) {
    const created = await request.post(`${api}/users`, { data: { username: `conferme${Date.now()}${Math.floor(Math.random() * 1000)}`, displayName: 'Coordinatrice', password: 'Conferme123!' } });
    expect(created.status()).toBe(201);
    const user = await created.json();
    const headers = { 'X-User-Id': user.id };
    const projects = `${api}/users/${user.id}/projects`;
    const project = await (await request.post(projects, { headers, data: { name: 'Biblioteca diffusa' } })).json();
    await page.addInitScript(({ id, start }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', start);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, start });
    const post = async (url, data) => {
        const response = await request.post(url, { headers, data });
        expect(response.ok(), `${url} ${response.status()}`).toBe(true);
        return response.json();
    };
    const read = async (url) => (await request.get(url, { headers })).json();
    return { user, project, post, read, base: `${projects}/${project.id}` };
}

/** Pressing the button asks first: Esc and Cancel keep the thing, confirming removes it and leaves the focus on the heading of its list. */
async function asksFirst(page, button, title, kept, heading) {
    const question = page.getByRole('dialog', { name: title });
    await button.click();
    await expect(question).toContainText(kept);
    await question.getByRole('button', { name: 'Annulla', exact: true }).click();
    await expect(question).toHaveCount(0);
    await button.click();
    await expect(question).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(question).toHaveCount(0);
    await expect(button).toBeFocused();
    await button.click();
    await question.getByRole('button', { name: 'Rimuovi', exact: true }).click();
    await expect(button).toHaveCount(0);
    await expect(heading).toBeFocused();
}

test('removing a predecessor or a relation asks first, and the task being edited stays open', async ({ page, request }) => {
    const w = await workspace(page, request, 'planner');
    const first = await w.post(`${w.base}/tasks`, { title: 'Scavo' });
    const second = await w.post(`${w.base}/tasks`, { title: 'Fondazioni' });
    await w.post(`${w.base}/dependencies`, { predecessorId: first.id, successorId: second.id, type: 'FINISH_TO_START', lag: 0 });
    await w.post(`${w.base}/tasks/${second.id}/relations`, { targetTaskId: first.id, type: 'RELATES' });

    await page.goto('/');
    await page.locator('[data-page="planner"]').click();
    await page.getByText('Fondazioni', { exact: true }).click();
    const editor = page.getByRole('dialog', { name: 'Modifica task' });
    await asksFirst(page, editor.getByRole('button', { name: 'Rimuovi il predecessore Scavo' }), 'Rimuovere questo predecessore?', 'Le due attività restano',
        editor.getByRole('heading', { name: 'Predecessori' }));
    await asksFirst(page, editor.getByRole('button', { name: 'Rimuovi la relazione con Scavo' }), 'Rimuovere questa relazione?', 'Le due attività restano',
        editor.getByRole('heading', { name: 'Relazioni' }));
    await expect(editor).toBeVisible();

    expect(await w.read(`${w.base}/dependencies`)).toEqual([]);
    expect(await w.read(`${w.base}/tasks/${second.id}/relations`)).toEqual([]);
    expect(await w.read(`${w.base}/tasks`)).toHaveLength(2);
});

test('taking an action off a meeting asks first and leaves its task in the project', async ({ page, request }) => {
    const w = await workspace(page, request, 'calendar');
    const meetings = `${api}/projects/${w.project.id}/meetings`;
    const meeting = await w.post(meetings, { title: 'Riunione di avvio', startsAt: `${inDays(1)}T10:00:00`, endsAt: `${inDays(1)}T11:00:00` });
    const url = `${meetings}/${(Array.isArray(meeting) ? meeting[0] : meeting).id}`;
    await w.post(`${url}/actions`, { title: 'Scrivere il resoconto' });

    await page.goto('/');
    const main = page.locator('#main-content');
    await main.getByRole('button', { name: 'Riunioni', exact: true }).click();
    await main.getByText('Riunione di avvio').first().click();
    await asksFirst(page, main.getByRole('button', { name: "Togli Scrivere il resoconto dalla riunione (l'attività resta)" }),
        'Togliere questa azione dalla riunione?', "L'attività resta nel progetto",
        main.getByRole('heading', { name: 'Azioni', exact: true }));
    expect((await w.read(url)).actions).toEqual([]);
    expect((await w.read(`${w.base}/tasks`)).map((task) => task.title)).toEqual(['Scrivere il resoconto']);
});

test('a task without recorded hours says so instead of looking faster than planned', async ({ page, request }) => {
    const w = await workspace(page, request, 'analytics');
    const catalogue = await w.post(`${w.base}/tasks`, { title: 'Catalogo', estimatedEffort: 60 });
    await w.post(`${api}/time-entries`, { taskId: catalogue.id, entryDate: inDays(0), durationMinutes: 90 });
    await w.post(`${w.base}/tasks`, { title: 'Scaffali', estimatedEffort: 600 });

    await page.goto('/');
    await page.locator('[data-page="analytics"]').click();
    const main = page.locator('#main-content');
    await expect(main.getByText('Deviazione media globale').locator('..')).toContainText(/\+50([.,]0)?%/);
    await expect(main.getByRole('img', { name: 'Biblioteca diffusa: 50,0%' })).toBeVisible();
    await main.getByRole('combobox').first().selectOption({ label: 'Biblioteca diffusa' });
    // The task that took longer is in the chart: before, it was always empty for a single project.
    await expect(main.getByRole('img', { name: 'Catalogo: Stimato (min) 60, Reale (min) 90' })).toBeVisible();
    await expect(main.getByText('Nessuna ora', { exact: true })).toHaveCount(1);
    await expect(main.getByText('+50%', { exact: true })).toBeVisible();
    await expect(main.getByText('-100%')).toHaveCount(0);
});

test('with no task over its estimate the panel says so instead of drawing an empty chart', async ({ page, request }) => {
    const w = await workspace(page, request, 'analytics');
    const quick = await w.post(`${w.base}/tasks`, { title: 'Etichette', estimatedEffort: 60 });
    await w.post(`${api}/time-entries`, { taskId: quick.id, entryDate: inDays(0), durationMinutes: 30 });

    await page.goto('/');
    await page.locator('[data-page="analytics"]').click();
    const main = page.locator('#main-content');
    await main.getByRole('combobox').first().selectOption({ label: 'Biblioteca diffusa' });
    await expect(main.getByText('Nessun task ha richiesto più del previsto.')).toBeVisible();
    await expect(main.getByText('Deviazione media globale').locator('..')).toContainText('-50,0%');
});

test('a project the server keeps in its programme stays on the page, with the error', async ({ page, request }) => {
    const w = await workspace(page, request, 'portfolio');
    const programme = await w.post(`${api}/programmes`, { name: `Cultura ${Date.now()}` });
    await w.post(`${api}/programmes/${programme.id}/projects`, { projectId: w.project.id });
    await page.route(/\/programmes\/[^/]+\/projects\//, (route) => route.request().method() === 'DELETE' ? route.fulfill({ status: 500, json: { message: 'Disco pieno' } }) : route.continue());

    await page.goto('/');
    await page.locator('[data-page="portfolio"]').click();
    const main = page.locator('#main-content');
    await main.getByRole('button', { name: new RegExp(programme.name) }).click();
    const leave = main.getByRole('button', { name: 'Rimuovi Biblioteca diffusa dal programma' });
    await leave.click();
    await page.getByRole('dialog', { name: 'Rimuovere Biblioteca diffusa dal programma?' }).getByRole('button', { name: 'Rimuovi', exact: true }).click();
    await expect(page.getByRole('alert').filter({ hasText: 'Errore' })).toBeVisible();
    await expect(leave).toBeVisible();
});
