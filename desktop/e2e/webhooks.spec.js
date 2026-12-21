import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { createServer } from 'node:http';
import { createHmac } from 'node:crypto';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `webhooks-${Date.now()}-${++sequence}`, displayName: 'Titolare webhook', password: 'Webhook12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

async function enterIntegrations(page, user, theme) {
    await page.addInitScript(({ id, theme }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'integrations');
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem('librepm_theme', theme);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
    }, { id: user.id, theme });
    await page.goto('/');
    const card = page.getByTestId('webhooks-card');
    await expect(card).toBeVisible({ timeout: 30000 });
    return card;
}

async function axe(page, theme) {
    const results = await new AxeBuilder({ page }).include('[data-testid="webhooks-card"]').withTags(TAGS).analyze();
    expect(results.violations, `${theme}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

/** A program on this computer that receives the webhooks and answers with `status.code`. */
async function receiver() {
    const received = [];
    const status = { code: 200 };
    const server = createServer((req, res) => {
        let body = '';
        req.on('data', (chunk) => { body += chunk; });
        req.on('end', () => {
            received.push({ headers: req.headers, body });
            res.writeHead(status.code).end();
        });
    });
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
    return { received, status, url: `http://127.0.0.1:${server.address().port}/librepm`, close: () => new Promise((r) => server.close(r)) };
}

test.describe.configure({ mode: 'serial' });

for (const theme of ['light', 'dark']) {
    test(`a destination on this computer receives signed test deliveries, failures can be retried (${theme})`, async ({ page, request }) => {
        const owner = await person(request, theme);
        const hook = await receiver();
        try {
            const card = await enterIntegrations(page, owner, theme);
            await expect(card).toContainText('Webhook in uscita');
            await expect(card).toContainText('Nessuna destinazione.');
            await axe(page, theme);

            // An address on this computer needs the private network allowed.
            await card.getByLabel('Nome', { exact: true }).fill('Script locale');
            await card.getByLabel('Indirizzo', { exact: true }).fill(hook.url);
            await card.getByRole('checkbox', { name: /Task completato/ }).check();
            await card.getByRole('checkbox', { name: /Progetto creato/ }).check();
            await card.getByRole('button', { name: 'Aggiungi destinazione' }).click();
            await expect(card.getByRole('alert')).toContainText('Questo indirizzo è su questo computer o su una rete privata');
            await card.getByLabel('Consenti questo computer e la rete privata').check();
            await card.getByRole('button', { name: 'Aggiungi destinazione' }).click();
            await expect(card.getByTestId('webhooks-created')).toContainText('Copia ora il segreto di firma: non verrà più mostrato.');
            const secret = await card.getByTestId('webhooks-secret').inputValue();
            expect(secret).toMatch(/^whsec_[A-Za-z0-9_-]{43}$/);
            const endpoints = card.getByTestId('webhooks-endpoints');
            await expect(endpoints).toContainText('Script locale');
            await expect(endpoints).toContainText('Progetto creato · Task completato');
            await axe(page, theme);

            // The test arrives signed with the secret.
            await card.getByRole('button', { name: 'Invia una prova a Script locale' }).click();
            await expect(card.getByRole('status').last()).toContainText('La prova ha raggiunto «Script locale».');
            expect(hook.received).toHaveLength(1);
            const [first] = hook.received;
            expect(first.headers['x-librepm-event']).toBe('webhook.test');
            const expected = 'sha256=' + createHmac('sha256', secret).update(`${first.headers['x-librepm-timestamp']}.${first.body}`).digest('hex');
            expect(first.headers['x-librepm-signature']).toBe(expected);

            // A failure stays in the list with its reason and goes again on request.
            hook.status.code = 503;
            await card.getByRole('button', { name: 'Invia una prova a Script locale' }).click();
            await expect(card.getByRole('alert')).toContainText('La prova non ha raggiunto «Script locale»: HTTP 503');
            const deliveries = card.getByTestId('webhooks-deliveries');
            await expect(deliveries.locator('li').first()).toContainText('In attesa');
            await expect(deliveries.locator('li').first()).toContainText('HTTP 503 · 1 tentativo');
            await axe(page, theme);
            hook.status.code = 200;
            await deliveries.locator('li').first().getByRole('button', { name: 'Riprova ora' }).click();
            await expect(deliveries.locator('li').first()).toContainText('Consegnato');
            expect(hook.received).toHaveLength(3);

            // Shown once: after a reload the secret is gone.
            await page.reload();
            await expect(card.getByTestId('webhooks-endpoints')).toContainText('Script locale');
            await expect(card.getByTestId('webhooks-created')).toHaveCount(0);
            await expect(page.locator(`text=${secret}`)).toHaveCount(0);

            await card.getByRole('button', { name: 'Rimuovi Script locale' }).click();
            await page.getByRole('dialog').getByRole('button', { name: 'Rimuovi' }).click();
            await expect(card).toContainText('Nessuna destinazione.');
            expect((await call(request, 'get', '/outbound-webhooks', owner.id)).endpoints).toEqual([]);
        } finally {
            await hook.close();
        }
    });
}
