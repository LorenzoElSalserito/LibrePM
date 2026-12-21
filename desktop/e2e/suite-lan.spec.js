import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import fs from 'node:fs';
import https from 'node:https';
import net from 'node:net';
import path from 'node:path';
import tls from 'node:tls';
import { fileURLToPath } from 'node:url';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
const ASSOCIAGO_TOKEN = 'associago-token-for-librepm-network-0123456789';
const PEM = fs.readFileSync(path.join(path.dirname(fileURLToPath(import.meta.url)), 'fixtures', 'associago-lan.pem'));
const GROUPED = /^([0-9A-F]{4} ){15}[0-9A-F]{4}$/;
let sequence = 0;

async function call(request, method, route, userId, data, expected = 200) {
    const response = await request[method](`${api}${route}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${route}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, displayName, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `network-${Date.now()}-${++sequence}`, displayName, password: 'Suite12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

async function open(page, user, theme) {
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
}

async function axe(page, selector, label) {
    const results = await new AxeBuilder({ page }).include(selector).withTags(TAGS).analyze();
    expect(results.violations, `${label}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

const grouped = (colons) => colons.replaceAll(':', '').replace(/(.{4})(?!$)/g, '$1 ');

async function freePort() {
    const server = net.createServer();
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    const { port } = server.address();
    await new Promise(resolve => server.close(resolve));
    return port;
}

/** The fingerprint the connector presents with these protocol bounds, grouped by four. */
function presented(port, versions) {
    return new Promise((resolve, reject) => {
        const socket = tls.connect({ host: '127.0.0.1', port, rejectUnauthorized: false, ...versions }, () => {
            const fingerprint = socket.getPeerCertificate().fingerprint256;
            socket.end();
            resolve(grouped(fingerprint));
        });
        socket.on('error', reject);
    });
}

/** A stand-in AssociaGo on the local network: HTTPS with TLS 1.3, it pairs with ABCDEFGH and records the request. */
async function standIn() {
    const fingerprint = grouped(new (await import('node:crypto')).X509Certificate(PEM).fingerprint256);
    const pairings = [];
    const server = https.createServer({ key: PEM, cert: PEM, minVersion: 'TLSv1.3' }, (req, res) => {
        let body = '';
        req.on('data', chunk => { body += chunk; });
        req.on('end', () => {
            res.setHeader('Content-Type', 'application/json');
            if (req.method === 'POST' && req.url === '/api/suite/v1/pair') {
                pairings.push(JSON.parse(body));
                res.end(JSON.stringify({ schema: 1, app: 'associago', label: 'AssociaGo in segreteria', token: ASSOCIAGO_TOKEN,
                    certFingerprint: fingerprint.replaceAll(' ', '') }));
            } else {
                res.statusCode = 204;
                res.end();
            }
        });
    });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    return { address: `https://127.0.0.1:${server.address().port}/api/suite/v1`, fingerprint, pairings,
        close: () => new Promise(resolve => server.close(resolve)) };
}

test.describe.configure({ mode: 'serial' });

for (const theme of ['light', 'dark']) {
    test(`the local network turns on with a certificate, pairs after comparing fingerprints and regenerates (${theme})`, async ({ page, request }) => {
        const associago = await standIn();
        const owner = await person(request, 'Segreteria', theme);
        const port = await freePort();
        try {
            await open(page, owner, theme);
            const card = page.getByTestId('suite-settings');
            const network = card.getByTestId('suite-lan');
            await expect(network.getByRole('heading', { name: 'Rete locale' })).toBeVisible();

            // Off by default: turning it on needs the warning ticked, an address of this computer and a valid port.
            const turnOn = network.getByRole('button', { name: 'Accendi la rete locale' });
            await expect(turnOn).toBeDisabled();
            await network.getByLabel('Indirizzo di questo computer').selectOption('127.0.0.1');
            await network.getByLabel('Porta').fill('80');
            await network.getByLabel(/^Ho capito: altri computer di questa rete/).check();
            await expect(turnOn).toBeDisabled();
            await network.getByLabel('Porta').fill(String(port));
            await axe(page, '[data-testid="suite-lan"]', `local network off (${theme})`);
            await turnOn.click();
            await expect(network.getByRole('status')).toHaveText('LibrePM risponde ad AssociaGo nella rete locale.');
            await expect(network).toContainText(`In ascolto su https://127.0.0.1:${port}/api/suite/v1`);
            const fingerprint = (await network.getByTestId('suite-lan-fingerprint').textContent()).trim();
            expect(fingerprint).toMatch(GROUPED);
            await expect(network).toContainText('Certificato valido fino al');
            await axe(page, '[data-testid="suite-lan"]', `local network on (${theme})`);

            // The connector shows that certificate with TLS 1.3 and refuses TLS 1.2.
            expect(await presented(port, { minVersion: 'TLSv1.3' })).toBe(fingerprint);
            await expect(presented(port, { maxVersion: 'TLSv1.2' })).rejects.toThrow();

            // The code shown here comes with the address and the fingerprint for AssociaGo to compare.
            await card.getByRole('button', { name: 'Mostra un codice di abbinamento' }).click();
            await expect(card.getByTestId('suite-code')).toHaveText(/^[A-Z2-9]{8}$/);
            await expect(card).toContainText('Indirizzo nella rete locale');
            await expect(card.locator('.suite-lan-certificate').first()).toContainText(fingerprint);

            // LibrePM types AssociaGo's code: the fingerprint is read, compared and confirmed before pairing.
            await card.getByLabel('Indirizzo di AssociaGo', { exact: true }).fill(associago.address);
            await card.getByLabel('Codice di abbinamento').fill('ABCDEFGH');
            const pair = card.getByRole('button', { name: 'Abbina', exact: true });
            await expect(pair).toBeDisabled();
            await card.getByRole('button', { name: "Leggi l'impronta" }).click();
            await expect(card.getByTestId('suite-seen-fingerprint')).toHaveText(associago.fingerprint);
            await axe(page, '[data-testid="suite-settings"]', `fingerprint to compare (${theme})`);
            await card.getByLabel('È la stessa impronta che mostra AssociaGo').check();
            await pair.click();
            await expect(card.getByRole('status').first()).toContainText('LibrePM e AssociaGo sono abbinati.');
            expect(associago.pairings).toHaveLength(1);
            expect(associago.pairings[0].certFingerprint).toBe(fingerprint.replaceAll(' ', ''));
            expect(associago.pairings[0].suiteBaseUrl).toBe(`https://127.0.0.1:${port}/api/suite/v1`);
            const peer = card.locator('.suite-peer');
            await expect(peer).toContainText('Abbinato a AssociaGo in segreteria');
            await expect(peer).toContainText('Rete locale');
            await expect(peer).toContainText(`Impronta fissata ${associago.fingerprint}`);
            await axe(page, '[data-testid="suite-settings"]', `paired on the network (${theme})`);

            // Regenerate: a new certificate, and the pairing on the network ends.
            await network.getByRole('button', { name: 'Rigenera…' }).click();
            await expect(network).toContainText('Un nuovo certificato annulla gli abbinamenti nella rete locale');
            await axe(page, '[data-testid="suite-lan"]', `regenerate confirmation (${theme})`);
            await network.getByRole('button', { name: 'Rigenera il certificato' }).click();
            await expect(network.getByRole('status')).toHaveText('Nuovo certificato creato. Abbina di nuovo AssociaGo nella rete locale.');
            const renewed = (await network.getByTestId('suite-lan-fingerprint').textContent()).trim();
            expect(renewed).toMatch(GROUPED);
            expect(renewed).not.toBe(fingerprint);
            expect(await presented(port, { minVersion: 'TLSv1.3' })).toBe(renewed);
            await expect(card.getByRole('heading', { name: 'Abbina da AssociaGo' })).toBeVisible();
            expect((await call(request, 'get', '/suite', owner.id)).peer).toBeNull();

            await network.getByRole('button', { name: 'Spegni la rete locale' }).click();
            await expect(network.getByRole('status')).toHaveText('La rete locale è spenta.');
            await expect(presented(port, { minVersion: 'TLSv1.3' })).rejects.toThrow();
        } finally {
            const status = await call(request, 'get', '/suite', owner.id);
            if (status.peer) await call(request, 'delete', `/suite/peers/${status.peer.id}`, owner.id, undefined, 204);
            await call(request, 'put', '/suite/lan', owner.id, { enabled: false });
            await associago.close();
        }
    });
}
