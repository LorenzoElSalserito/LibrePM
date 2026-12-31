import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const api = 'http://127.0.0.1:8080/api';
const local = `${api}/local/v1`;
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}`).toBe(expected);
    return expected === 204 ? null : response.json();
}

async function person(request, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `local-api-${Date.now()}-${++sequence}`, displayName: 'Titolare API', password: 'Locale12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    return user;
}

async function enterSettings(page, user, theme) {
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
    const card = page.getByTestId('local-api-settings');
    await expect(card).toBeVisible({ timeout: 30000 });
    return card;
}

async function axe(page, theme) {
    const results = await new AxeBuilder({ page }).include('[data-testid="local-api-settings"]').withTags(TAGS).analyze();
    expect(results.violations, `${theme}: ${results.violations.map(v => v.id).join(', ')}`).toEqual([]);
}

/** The API answers a token only while it is on: tests leave it off, as a new installation has it. */
async function turnOff(request, userId) {
    await call(request, 'put', '/local-api', userId, { enabled: false });
}

async function createToken(card, name, scopes) {
    await card.getByLabel('Nome', { exact: true }).fill(name);
    for (const [label, on] of scopes) await card.getByRole('checkbox', { name: label }).setChecked(on);
    await card.getByRole('button', { name: 'Crea token' }).click();
    await expect(card.getByTestId('local-api-created')).toContainText('Copia il token adesso: non verrà più mostrato.');
    const secret = await card.getByTestId('local-api-secret').inputValue();
    expect(secret).toMatch(/^lpm_[A-Za-z0-9_-]{43}$/);
    return secret;
}

/** Runs the MCP server as an assistant would, sends the messages and returns the answers to the requests. */
async function mcp(token, messages) {
    const child = spawn(process.execPath, [fileURLToPath(new URL('../electron/mcp-server.cjs', import.meta.url))], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: local, LIBREPM_TOKEN: token },
        stdio: ['pipe', 'pipe', 'inherit'],
    });
    let out = '';
    child.stdout.on('data', (chunk) => { out += chunk; });
    child.stdin.end(messages.map((m) => JSON.stringify({ jsonrpc: '2.0', ...m })).join('\n') + '\n');
    expect(await new Promise((resolve) => child.on('exit', resolve))).toBe(0);
    return out.trim().split('\n').map((line) => JSON.parse(line));
}

test.describe.configure({ mode: 'serial' });

test('the local API turns on only after the warning, and a read token reads but never writes', async ({ page, request }) => {
    const owner = await person(request, 'light');
    await turnOff(request, owner.id);
    const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Fiera locale ${sequence}` }, 201);
    try {
        const card = await enterSettings(page, owner, 'light');
        await expect(card).toContainText('Nessun programma può usare l\'API locale.');
        await expect(card).toContainText('I token funzionano solo mentre l\'API locale è attiva.');
        await axe(page, 'light');

        await card.getByRole('button', { name: 'Attiva l\'API locale…' }).click();
        await expect(card.getByRole('heading', { name: 'Prima di attivare l\'API locale' })).toBeVisible();
        const turnOn = card.getByRole('button', { name: 'Attiva', exact: true });
        await expect(turnOn).toBeDisabled();
        await axe(page, 'light');
        await card.getByLabel('Ho capito').check();
        await turnOn.click();
        await expect(card).toContainText('Attivata da Titolare API');
        await expect(card.getByTestId('local-api-address')).toHaveText(/^http:\/\/127\.0\.0\.1:\d+\/api\/local\/v1$/);
        await expect(card.getByTestId('local-api-port-hint')).toHaveText(/La porta cambia a ogni avvio di LibrePM: i programmi leggono quella attuale in config\/backend\.port/);

        const secret = await createToken(card, 'Script del calendario', [['Leggere i progetti', true], ['Leggere le attività', true]]);
        await axe(page, 'light');
        const headers = { Authorization: `Bearer ${secret}` };
        const projects = await (await request.get(`${local}/projects`, { headers })).json();
        expect(projects.map(p => p.id)).toEqual([project.id]);
        await expect(card).toContainText('Descrizione delle rotte (OpenAPI)');
        // AI assistants: the configuration carries the address and the new token; the server offers only what it allows.
        const setup = card.getByTestId('local-api-mcp');
        await expect(setup.getByRole('heading', { name: 'Assistenti IA (MCP)' })).toBeVisible();
        const config = JSON.parse(await setup.getByTestId('local-api-mcp-config').inputValue());
        expect(config.mcpServers.librepm.env).toMatchObject({ LIBREPM_API_URL: local, LIBREPM_TOKEN: secret, ELECTRON_RUN_AS_NODE: '1' });
        await axe(page, 'light');
        const [init, list, read, refused] = await mcp(secret, [
            { id: 1, method: 'initialize', params: { protocolVersion: '2025-06-18', capabilities: {}, clientInfo: { name: 'e2e' } } },
            { method: 'notifications/initialized' },
            { id: 2, method: 'tools/list' },
            { id: 3, method: 'tools/call', params: { name: 'list_projects', arguments: {} } },
            { id: 4, method: 'tools/call', params: { name: 'create_work_item', arguments: { projectId: project.id, title: 'Da un assistente' } } },
        ]);
        expect(init.result.serverInfo.name).toBe('librepm');
        expect(list.result.tools.map((tool) => tool.name)).toEqual(['whoami', 'list_projects', 'get_project', 'list_work_items', 'get_work_item', 'get_work_item_options']);
        expect(read.result.structuredContent.items.map((p) => p.id)).toEqual([project.id]);
        expect(refused.error.message).toContain('needs the scope workitems:write');
        const openApi = await (await request.get(`${local}/openapi.json`, { headers })).json();
        expect(openApi.paths['/projects/{projectId}/workitems'].post['x-librepm-scopes']).toEqual(['workitems:write']);
        const write = await request.post(`${local}/projects/${project.id}/workitems`, { headers, data: { title: 'Scritto da fuori' } });
        expect(write.status()).toBe(403);
        expect(await (await request.get(`${local}/projects/${project.id}/workitems`, { headers })).json()).toEqual([]);

        // Shown once: after a reload only the hint stays.
        await page.reload();
        const tokens = card.getByTestId('local-api-tokens');
        await expect(tokens).toContainText('Script del calendario');
        await expect(tokens).toContainText(`…${secret.slice(-4)}`);
        await expect(card.getByTestId('local-api-created')).toHaveCount(0);
        await expect(card.locator(`text=${secret}`)).toHaveCount(0);

        // Asked first: with «Annulla» the token still works.
        await card.getByRole('button', { name: 'Revoca Script del calendario' }).click();
        const question = page.getByRole('dialog', { name: 'Revocare questo token?' });
        await expect(question).toContainText('Script del calendario');
        await question.getByRole('button', { name: 'Annulla' }).click();
        expect((await request.get(`${local}/projects`, { headers })).status()).toBe(200);
        await card.getByRole('button', { name: 'Revoca Script del calendario' }).click();
        await question.getByRole('button', { name: 'Revoca', exact: true }).click();
        await expect(card.getByRole('status')).toContainText('Token «Script del calendario» revocato');
        await expect(card).toContainText('Ancora nessun token.');
        await expect(card.getByRole('heading', { name: 'I tuoi token personali' })).toBeFocused();
        expect((await request.get(`${local}/projects`, { headers })).status()).toBe(401);
    } finally {
        await turnOff(request, owner.id);
    }
});

test('a write token changes tasks for its profile, and turning the API off refuses every token', async ({ page, request }) => {
    const owner = await person(request, 'dark');
    await call(request, 'put', '/local-api', owner.id, { enabled: true, acknowledged: true });
    const project = await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Mercato d'autunno ${sequence}` }, 201);
    try {
        const card = await enterSettings(page, owner, 'dark');
        await expect(card).toContainText('Attivata da Titolare API');
        await axe(page, 'dark');
        await card.getByLabel('Scade dopo').selectOption('7');
        const secret = await createToken(card, 'Assistente', [['Leggere i progetti', false], ['Creare e modificare le attività', true]]);
        await axe(page, 'dark');
        await expect(card.getByTestId('local-api-tokens')).toContainText('mai usato');

        const headers = { Authorization: `Bearer ${secret}` };
        expect((await request.get(`${local}/projects`, { headers })).status()).toBe(403);
        const created = await request.post(`${local}/projects/${project.id}/workitems`, { headers, data: { title: 'Prenotare i banchi' } });
        expect(created.status()).toBe(201);
        const item = await created.json();
        const tasks = await call(request, 'get', `/users/${owner.id}/projects/${project.id}/tasks`, owner.id);
        expect(tasks.map(t => t.title)).toEqual(['Prenotare i banchi']);
        const changed = await request.patch(`${local}/workitems/${item.id}`, { headers, data: { title: 'Prenotare dodici banchi' } });
        expect((await changed.json()).title).toBe('Prenotare dodici banchi');

        await page.reload();
        await expect(card.getByTestId('local-api-tokens')).toContainText('usato l\'ultima volta il');
        await card.getByRole('button', { name: 'Disattiva l\'API locale' }).click();
        await expect(card).toContainText('Nessun programma può usare l\'API locale.');
        const refused = await request.get(`${local}/workitems/${item.id}`, { headers });
        expect(refused.status()).toBe(404);
        expect((await refused.json()).error).toBe('LOCAL_API_OFF');
    } finally {
        await turnOff(request, owner.id);
    }
});
