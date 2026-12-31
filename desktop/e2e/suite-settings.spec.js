import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import http from 'node:http';

const api = 'http://127.0.0.1:8080/api';
const suite = `${api}/suite/v1`;
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
const ASSOCIAGO_TOKEN = 'associago-token-for-librepm-e2e-0123456789abcdef';
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, theme = 'light') {
    const user = await call(request, 'post', '/users', undefined,
        { username: `suite-${Date.now()}-${++sequence}`, displayName: 'Titolare suite', password: 'Suite12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

async function enterSettings(page, user, theme = 'light') {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'settings');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    const card = page.getByTestId('suite-settings');
    await expect(card).toBeVisible({ timeout: 30000 });
    return card;
}

/** A stand-in for AssociaGo on this computer: it accepts one code and records the events LibrePM sends. */
async function standIn() {
    const events = [];
    const server = http.createServer((req, res) => {
        let body = '';
        req.on('data', chunk => { body += chunk; });
        req.on('end', () => {
            const json = body ? JSON.parse(body) : {};
            res.setHeader('Content-Type', 'application/json');
            if (req.method === 'POST' && req.url === '/api/suite/v1/pair') {
                if (json.code !== 'ABCDEFGH') { res.statusCode = 400; res.end(JSON.stringify({ code: 'SUITE_PAIRING_CODE', message: 'Wrong code' })); return; }
                res.end(JSON.stringify({ schema: 1, app: 'associago', label: 'AssociaGo', token: ASSOCIAGO_TOKEN }));
                return;
            }
            if (req.method === 'POST' && req.url === '/api/suite/v1/events') {
                events.push({ authorization: req.headers.authorization, event: json });
                res.end(JSON.stringify({ outcome: 'APPLIED' }));
                return;
            }
            res.statusCode = 204;
            res.end();
        });
    });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    const address = `http://127.0.0.1:${server.address().port}/api/suite/v1`;
    return { address, events, close: () => new Promise(resolve => server.close(resolve)) };
}

async function axe(page, theme) {
    const results = await new AxeBuilder({ page }).include('[data-testid="suite-settings"]').withTags(TAGS).analyze();
    expect(results.violations, `${theme}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

test.describe.configure({ mode: 'serial' });

test('AssociaGo pairs with the code LibrePM shows and reads only what that profile reads', async ({ page, request }) => {
    const owner = await person(request);
    const stranger = await person(request);
    const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Sede nuova ${sequence}` }, 201);
    const hidden = await call(request, 'post', `/users/${stranger.id}/projects`, stranger.id, { name: `Riservato ${sequence}` }, 201);

    const card = await enterSettings(page, owner);
    await expect(card.getByRole('heading', { name: 'Abbina da AssociaGo' })).toBeVisible();
    await axe(page, 'light');
    await card.getByRole('button', { name: 'Mostra un codice di abbinamento' }).click();
    const code = (await card.getByTestId('suite-code').textContent()).trim();
    expect(code).toMatch(/^[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{8}$/);
    await expect(card).toContainText('valido fino alle');

    const token = 'librepm-e2e-token-held-by-associago-0123456789abcdef';
    const paired = await request.post(`${suite}/pair`, { data: { schema: 1, code, app: 'associago', label: 'AssociaGo', suiteBaseUrl: 'http://127.0.0.1:9/api/suite/v1', token: ASSOCIAGO_TOKEN } });
    expect(paired.status()).toBe(200);
    const inbound = (await paired.json()).token;
    const headers = { Authorization: `Suite ${inbound}` };
    expect((await (await request.get(`${suite}/refs/project/${project.id}`, { headers })).json()).label).toBe(project.name);
    expect((await request.get(`${suite}/refs/project/${hidden.id}`, { headers })).status()).toBe(404);
    expect((await request.get(`${suite}/refs/project/${project.id}`, { headers: { Authorization: `Suite ${token}` } })).status()).toBe(401);

    await page.reload();
    await expect(card).toContainText('Abbinato a AssociaGo');
    await axe(page, 'light');
    const question = page.getByRole('dialog', { name: "Annullare l'abbinamento con AssociaGo?" });
    await card.getByRole('button', { name: "Annulla l'abbinamento" }).click();
    await question.getByRole('button', { name: 'Annulla', exact: true }).click();
    await expect(card).toContainText('Abbinato a AssociaGo');
    expect((await request.get(`${suite}/refs/project/${project.id}`, { headers })).status()).toBe(200);
    await card.getByRole('button', { name: "Annulla l'abbinamento" }).click();
    await expect(question).toContainText('Ciascuna tiene i propri dati');
    await question.getByRole('button', { name: "Annulla l'abbinamento" }).click();
    await expect(card.getByRole('status')).toContainText("L'abbinamento è terminato");
    await expect(card.getByRole('heading', { name: 'Suite con AssociaGo' })).toBeFocused();
    expect((await request.get(`${suite}/refs/project/${project.id}`, { headers })).status()).toBe(401);
});

test('LibrePM pairs with the code AssociaGo shows and delivers its events on request', async ({ page, request }) => {
    const peer = await standIn();
    try {
        const owner = await person(request, 'dark');
        const card = await enterSettings(page, owner, 'dark');
        await axe(page, 'dark');

        const address = card.getByLabel('Indirizzo di AssociaGo su questo computer');
        const code = card.getByLabel('Codice di abbinamento');
        await address.fill('https://example.org/api/suite/v1');
        await code.fill('ABCDEFGH');
        await card.getByRole('button', { name: 'Abbina', exact: true }).click();
        await expect(card.getByRole('alert')).toContainText("L'indirizzo deve essere quello di AssociaGo su questo computer");

        await address.fill(peer.address);
        await card.getByRole('button', { name: 'Abbina', exact: true }).click();
        await expect(card.getByRole('status')).toContainText('LibrePM e AssociaGo sono abbinati.');
        await expect(card).toContainText('Abbinato a AssociaGo');
        await expect(card).toContainText(peer.address);

        const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Festa di quartiere ${sequence}` }, 201);
        await page.reload();
        const row = card.locator('.suite-outbox li').filter({ hasText: 'Progetto creato' }).first();
        await expect(row).toContainText('In attesa');
        await axe(page, 'dark');
        await row.getByRole('button', { name: 'Riprova ora' }).click();
        await expect(card.locator('.suite-outbox li').filter({ hasText: 'Progetto creato' }).first()).toContainText('Consegnato');
        const delivered = peer.events.find(e => e.event.payload?.refs?.some(ref => ref.id === project.id));
        expect(delivered?.authorization).toBe(`Suite ${ASSOCIAGO_TOKEN}`);
        expect(delivered.event.type).toBe('project.created');

        await card.getByRole('button', { name: "Annulla l'abbinamento" }).click();
        await page.getByRole('dialog').getByRole('button', { name: "Annulla l'abbinamento" }).click();
        await expect(card.getByRole('heading', { name: 'Abbina da AssociaGo' })).toBeVisible();
    } finally {
        await peer.close();
    }
});
