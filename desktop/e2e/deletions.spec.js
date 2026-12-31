import { test, expect } from '@playwright/test';

// What is deleted asks first, by name, and Cancel changes nothing. What cannot be saved or deleted says so.
const api = 'http://127.0.0.1:8080/api';

async function signIn(page, request) {
    const post = async (url, data, headers) => {
        const response = await request.post(`${api}${url}`, { headers, data });
        expect(response.ok(), `${url}: ${response.status()}`).toBe(true);
        return response.json();
    };
    const user = await post('/users', { username: `elimina${Date.now()}`, displayName: 'Ada', password: 'Elimina123!' });
    const headers = { 'X-User-Id': user.id };
    const project = await post(`/users/${user.id}/projects`, { name: 'Biblioteche' }, headers);
    await page.addInitScript((id) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, user.id);
    return { user, project, post: (url, data) => post(url, data, headers), read: async (url) => (await request.get(`${api}${url}`, { headers })).json() };
}

const main = (page) => page.locator('#main-content');
const open = (page, id) => page.locator(`[data-page="${id}"]`).click();

/** Presses `button`, checks that Cancel keeps the thing, then deletes it. */
async function deleteAfterTheQuestion(page, button, name, gone) {
    const question = page.getByRole('dialog', { name: `Eliminare ${name}?` });
    await button.click();
    await question.getByRole('button', { name: 'Annulla' }).click();
    await expect(question).toHaveCount(0);
    await expect(button).toBeVisible();
    await button.click();
    await question.getByRole('button', { name: 'Elimina', exact: true }).click();
    await expect(gone).toHaveCount(0);
}

test('a programme shows the health of its projects, and is deleted only after a question', async ({ page, request }) => {
    const { project, post, read } = await signIn(page, request);
    const name = `Cultura ${Date.now()}`;
    const programme = await post('/programmes', { name });
    await post(`/programmes/${programme.id}/projects`, { projectId: project.id });
    await post(`/programmes/${programme.id}/milestones`, { name: 'Inaugurazione' });
    await page.goto('/');
    await open(page, 'portfolio');
    await main(page).getByRole('button', { name: new RegExp(name) }).click();
    await expect(main(page).getByText('In regola')).toBeVisible();
    await expect(main(page)).not.toContainText('portfolio.');

    // A change the server refuses is told, and the value on the server comes back.
    await page.route(/\/milestones\//, (route) => route.request().method() === 'PUT' ? route.fulfill({ status: 500, json: { message: 'Disco pieno' } }) : route.continue());
    const status = main(page).getByRole('row', { name: /Inaugurazione|Milestone/ }).getByRole('combobox', { name: 'Stato' });
    await status.selectOption('COMPLETED');
    await expect(page.getByRole('alert').filter({ hasText: 'Errore' })).toBeVisible();
    await expect(status).toHaveValue('PENDING');
    await page.unroute(/\/milestones\//);
    await status.selectOption('COMPLETED');
    await expect(main(page).locator('.card', { hasText: 'Milestone completate' }).last()).toContainText('1');

    const leave = main(page).getByRole('button', { name: 'Rimuovi Biblioteche dal programma' });
    const question = page.getByRole('dialog', { name: 'Rimuovere Biblioteche dal programma?' });
    await leave.click();
    await question.getByRole('button', { name: 'Annulla' }).click();
    await expect(leave).toBeVisible();
    await leave.click();
    await expect(question).toContainText('Il progetto resta');
    await question.getByRole('button', { name: 'Rimuovi', exact: true }).click();
    await expect(main(page).getByRole('heading', { name: 'Progetti', exact: true })).toBeFocused();
    await expect(main(page).getByText('Nessun progetto in questo programma')).toBeVisible();
    await deleteAfterTheQuestion(page, main(page).getByRole('button', { name: 'Elimina Inaugurazione' }), 'Inaugurazione', main(page).getByRole('button', { name: 'Elimina Inaugurazione' }));
    await deleteAfterTheQuestion(page, main(page).getByRole('button', { name: 'Elimina', exact: true }), name, main(page).getByText(name));
    expect((await read('/programmes')).some(({ id }) => id === programme.id)).toBe(false);
});

test('change requests, decisions and key results are deleted only after a question', async ({ page, request }) => {
    const { user, project, post } = await signIn(page, request);
    await post(`/projects/${project.id}/changes/requests`, { title: 'Nuovo ingresso' });
    await post(`/projects/${project.id}/changes/decisions`, { title: 'Aprire la domenica' });
    const okrs = `/users/${user.id}/projects/${project.id}/okrs`;
    const okr = await post(okrs, { objective: 'Più lettori' });
    await post(`${okrs}/${okr.id}/key-results`, { name: 'Nuove tessere', targetValue: 100, currentValue: 0, unit: '' });
    await page.goto('/');

    await open(page, 'change-control');
    await main(page).getByRole('button', { name: /Nuovo ingresso/ }).click();
    await deleteAfterTheQuestion(page, main(page).getByRole('button', { name: 'Elimina', exact: true }), 'Nuovo ingresso', main(page).getByText('Nuovo ingresso'));
    await main(page).getByRole('button', { name: 'Registro decisioni', exact: true }).click();
    const decision = main(page).getByRole('button', { name: 'Elimina Aprire la domenica' });
    await deleteAfterTheQuestion(page, decision, 'Aprire la domenica', decision);

    await open(page, 'charter');
    await main(page).getByText('Più lettori').first().click();
    const result = main(page).getByRole('button', { name: 'Elimina Nuove tessere' });
    await deleteAfterTheQuestion(page, result, 'Nuove tessere', result);
});
