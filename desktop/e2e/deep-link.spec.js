import { test, expect, _electron as electron } from '@playwright/test';
import { mkdtemp, rm } from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';

const api = 'http://127.0.0.1:8080/api';

test('suite links open the project or task after sign-in and never do more than navigate', async ({ request }) => {
    const username = `deeplink${Date.now()}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: `Link ${username}`, password: 'Link1234!' } })).json();
    const headers = { 'X-User-Id': user.id };
    const projects = `${api}/users/${user.id}/projects`;
    const linked = await (await request.post(projects, { headers, data: { name: 'Progetto collegato' } })).json();
    const other = await (await request.post(projects, { headers, data: { name: 'Altro progetto' } })).json();
    const task = await (await request.post(`${projects}/${other.id}/tasks`, { headers, data: { title: 'Task collegato' } })).json();

    const profile = await mkdtemp(path.join(os.tmpdir(), 'librepm-deeplink-e2e-'));
    let application;
    try {
        application = await electron.launch({
            args: ['--no-sandbox', path.resolve('e2e/fixtures/electron-deeplink-main.cjs'), `librepm://open/project/${linked.id}`],
            env: { ...process.env, LIBREPM_E2E_PROFILE_DIR: profile },
        });
        const page = await application.firstWindow();
        await page.waitForURL('file:///**');
        await page.evaluate(() => {
            localStorage.setItem('librepm_autologin_enabled', 'false');
            localStorage.setItem('librepm_language', 'it');
        });
        await page.reload();

        // The sign-in comes first; the link waits.
        const card = page.locator('.profile-card', { hasText: `Link ${username}` });
        await card.click();
        await card.getByLabel('Password', { exact: true }).fill('Link1234!');
        await card.getByRole('button', { name: 'Accedi' }).click();
        await expect(page.getByTestId('dossier-header').getByRole('heading', { level: 2 })).toHaveText('Progetto collegato');
        // Without AssociaGo on the system the rail never mentions it.
        await expect(page.getByTestId('rail-context')).toBeVisible();
        await expect(page.getByTestId('suite-peer')).toHaveCount(0);

        // A link opened while LibrePM runs: the task opens in its own project.
        expect(await application.evaluate((_electron, raw) => global.deliverDeepLink(raw), `librepm://open/task/${task.id}`)).toBe(true);
        await expect(page.locator('#task-editor-title')).toBeVisible();
        await expect(page.locator('#task-editor-field-title')).toHaveValue('Task collegato');
        await page.keyboard.press('Escape');
        await expect(page.locator('.jl-header h1')).toHaveText('Planner');

        // Links outside the closed list are refused before they reach the window.
        for (const raw of ['librepm://open/member/42', 'librepm://open/task/../../x', 'associago://open/member/42']) {
            expect(await application.evaluate((_electron, value) => global.deliverDeepLink(value), raw)).toBe(false);
        }
        // A known type without a destination yet says so, and changes nothing.
        expect(await application.evaluate((_electron, raw) => global.deliverDeepLink(raw), 'librepm://open/decision/7')).toBe(true);
        await expect(page.getByText('LibrePM non apre ancora questo tipo di collegamento.')).toBeVisible();
        await expect(page.locator('.jl-header h1')).toHaveText('Planner');
    } finally {
        if (application) await application.close();
        await rm(profile, { recursive: true, force: true });
    }
});

for (const peer of ['opens', 'fails']) {
    test(`with AssociaGo installed the rail offers to open it (${peer})`, async ({ request }) => {
        const username = `peer${peer}${Date.now()}`;
        const user = await (await request.post(`${api}/users`, { data: { username, displayName: `Peer ${username}`, password: 'Peer1234!' } })).json();
        await request.post(`${api}/users/${user.id}/projects`, { headers: { 'X-User-Id': user.id }, data: { name: 'Progetto suite' } });
        const profile = await mkdtemp(path.join(os.tmpdir(), 'librepm-peer-e2e-'));
        let application;
        try {
            application = await electron.launch({
                args: ['--no-sandbox', path.resolve('e2e/fixtures/electron-deeplink-main.cjs')],
                env: { ...process.env, LIBREPM_E2E_PROFILE_DIR: profile, LIBREPM_E2E_PEER: peer },
            });
            const page = await application.firstWindow();
            await page.waitForURL('file:///**');
            await page.evaluate((id) => {
                localStorage.setItem('librepm_autologin_enabled', 'true');
                localStorage.setItem('librepm_last_user_id', id);
                localStorage.setItem('librepm_language', 'it');
                localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
            }, user.id);
            await page.reload();
            const open = page.getByTestId('suite-peer');
            await expect(open).toHaveText('Apri AssociaGo');
            await expect(open.locator('img')).toHaveAttribute('alt', '');
            const box = await open.boundingBox();
            expect(Math.round(box.height)).toBeGreaterThanOrEqual(24);
            await open.click();
            await expect.poll(() => application.evaluate(() => global.openedPeer)).toEqual(['associago://open']);
            const fallback = page.getByText('Apri AssociaGo dal menu delle applicazioni.');
            if (peer === 'fails') await expect(fallback).toBeVisible();
            else await expect(fallback).toHaveCount(0);
        } finally {
            if (application) await application.close();
            await rm(profile, { recursive: true, force: true });
        }
    });
}
