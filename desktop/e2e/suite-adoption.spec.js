import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import http from 'node:http';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
const ASSOCIAGO_TOKEN = 'associago-token-for-librepm-adoption-0123456789';
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, displayName, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `adoption-${Date.now()}-${++sequence}`, displayName, password: 'Suite12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

async function open(page, user, theme, start) {
    await page.addInitScript(({ id, theme, start }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', start);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme, start });
    await page.goto('/');
}

async function axe(page, selector, label) {
    const results = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(results.violations, `${label}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

/**
 * A stand-in AssociaGo: it pairs with ABCDEFGH and exports a member, two events and an assembly. The references of
 * each run have their own ids, as the cache of references belongs to the installation.
 */
async function standIn(suffix) {
    const server = http.createServer((req, res) => {
        req.resume();
        req.on('end', () => {
            res.setHeader('Content-Type', 'application/json');
            if (req.method === 'POST' && req.url === '/api/suite/v1/pair') {
                res.end(JSON.stringify({ schema: 1, app: 'associago', label: 'AssociaGo', token: ASSOCIAGO_TOKEN }));
            } else if (req.url.startsWith('/api/suite/v1/export/refs') && req.headers.authorization === `Suite ${ASSOCIAGO_TOKEN}`) {
                res.end(JSON.stringify({ items: [
                    { type: 'member', id: `7-${suffix}`, code: '2026-0007', label: 'Rossi Anna', state: 'ACTIVE', updated_at: '2026-12-01T10:00:00Z' },
                    { type: 'event', id: `42-${suffix}`, code: null, label: 'Cena sociale', state: 'PLANNED', updated_at: '2026-12-02T18:30:00Z' },
                    { type: 'event', id: `43-${suffix}`, code: 'EV-43', label: 'Festa d’Estate', state: 'PLANNED', updated_at: '2026-12-03T09:00:00Z' },
                    { type: 'assembly', id: `3-${suffix}`, label: 'Assemblea 2026', state: 'HELD', updated_at: '2026-12-04T09:00:00Z' },
                ], next_cursor: null }));
            } else {
                res.statusCode = 204;
                res.end();
            }
        });
    });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    return { address: `http://127.0.0.1:${server.address().port}/api/suite/v1`, close: () => new Promise(resolve => server.close(resolve)) };
}

test.describe.configure({ mode: 'serial' });

for (const theme of ['light', 'dark']) {
    test(`the adoption reads AssociaGo's references, proposes links by name and links only what the user confirms (${theme})`, async ({ page, context, request }) => {
        const associago = await standIn(theme);
        const owner = await person(request, 'Coordinatrice', theme);
        const teammate = await person(request, 'Anna Rossi', theme);
        const festa = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Festa d'estate` }, 201);
        await call(request, 'post', `/users/${owner.id}/projects/${festa.id}/members`, owner.id, { userId: teammate.id, role: 'EDITOR' });
        const peer = await call(request, 'post', '/suite/pair', owner.id, { code: 'ABCDEFGH', suiteBaseUrl: associago.address });
        try {
            await open(page, owner, theme, 'settings');
            const adoption = page.getByTestId('suite-adoption');
            await expect(adoption).toBeVisible({ timeout: 30000 });
            await adoption.getByRole('button', { name: 'Leggi i riferimenti di AssociaGo' }).click();
            const table = adoption.getByRole('table', { name: 'Riferimenti di AssociaGo per tipo' });
            await expect(table.getByRole('row')).toHaveCount(4);
            // The cache of references belongs to the installation: the counts are those LibrePM keeps.
            const counted = async () => (await call(request, 'get', '/suite/adoption', owner.id)).types.find(row => row.type === 'event');
            const events = table.getByRole('row', { name: /Eventi/ }).getByRole('cell');
            const before = await counted();
            expect(before.count - before.linked - before.proposed).toBe(2);
            await expect(events.first()).toHaveText(String(before.count));
            await expect(table.getByRole('combobox', { name: 'Cosa diventano: Eventi' })).toHaveValue('PROJECT');
            await expect(table.getByRole('combobox', { name: 'Cosa diventano: Membri' })).toHaveValue('PERSON');
            await expect(table.getByRole('combobox', { name: 'Cosa diventano: Assemblee' })).toHaveValue('REFERENCE');
            await axe(page, '[data-testid="suite-adoption"]', `${theme} types`);
            await adoption.getByRole('button', { name: 'Crea le proposte' }).click();
            await expect(adoption.getByRole('status')).toHaveText('3 proposte aspettano in «Completa i dati». 2 con una corrispondenza per nome.');
            await expect(events.nth(2)).toHaveText(String(before.proposed + 2));
            await expect(adoption.getByRole('button', { name: 'Crea le proposte' })).toBeDisabled();

            // Each proposal waits for a choice; the match by name is preselected, never applied.
            const review = await context.newPage();
            await open(review, owner, theme, 'data-review');
            const queue = review.getByTestId('data-review');
            await expect(queue.getByRole('heading', { name: '3 casi richiedono la tua conferma' })).toBeVisible({ timeout: 30000 });
            await expect(queue).toContainText('L\'adozione con AssociaGo propone collegamenti');
            await queue.getByRole('button', { name: 'Inizia', exact: true }).click();
            for (let i = 0; i < 3; i++) {
                await expect(queue.getByText(`Caso 1 di ${3 - i}`)).toBeVisible();
                await expect(queue.getByRole('heading', { name: 'Collegamento proposto dall\'adozione con AssociaGo' })).toBeFocused();
                const name = await queue.getByTestId('data-review-name').innerText();
                if (i === 0) await axe(review, '[data-testid="data-review"]', `${theme} proposal`);
                if (name === 'Cena sociale') {
                    await expect(queue.getByLabel('Progetto', { exact: true })).toHaveValue('');
                    await expect(queue.getByRole('button', { name: 'Collega', exact: true })).toBeDisabled();
                    await queue.getByRole('button', { name: 'Tieni come riferimento', exact: true }).click();
                } else if (name === 'Festa d’Estate') {
                    await expect(queue.getByLabel('Progetto', { exact: true })).toHaveValue(festa.id);
                    await expect(queue).toContainText('Proposto per nome: Festa d\'estate');
                    await expect(queue).toContainText('EV-43');
                    await queue.getByRole('button', { name: 'Collega', exact: true }).click();
                } else {
                    expect(name).toBe('Rossi Anna');
                    await expect(queue.getByLabel('Persona', { exact: true })).toHaveValue(teammate.id);
                    await queue.getByRole('button', { name: 'Collega', exact: true }).click();
                }
            }
            await expect(queue.getByText('Niente da completare: tutti i tuoi dati sono al loro posto.')).toBeVisible();
            const history = queue.getByRole('region', { name: 'Casi risolti' });
            await expect(history).toContainText('Riferimento di AssociaGo · Festa d’Estate · Collegato · Festa d\'estate');
            await expect(history).toContainText('Riferimento di AssociaGo · Cena sociale · Tenuto come riferimento');
            await axe(review, '[data-testid="data-review"]', `${theme} done`);
            await review.close();

            // The project shows the record of AssociaGo it is now linked to.
            const projects = await context.newPage();
            await open(projects, owner, theme, 'menu');
            const card = projects.getByTestId('project-card').filter({ has: projects.getByRole('heading', { name: festa.name, exact: true }) });
            await card.getByRole('button', { name: 'Apri progetto', exact: true }).click({ timeout: 30000 });
            const linked = projects.getByRole('dialog').getByTestId('project-suite-links');
            await expect(linked.getByRole('heading', { name: 'Collegato in AssociaGo' })).toBeVisible();
            await expect(linked.getByRole('listitem')).toHaveText(['Festa d’EstateEV-43PLANNED']);
            await axe(projects, '[data-testid="project-suite-links"]', `${theme} project`);
            await projects.close();
        } finally {
            await call(request, 'delete', `/suite/peers/${peer.id}`, owner.id, undefined, 204);
            await associago.close();
        }
    });
}
