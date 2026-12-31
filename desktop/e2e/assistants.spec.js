import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const api = 'http://127.0.0.1:8080/api';
const local = `${api}/local/v1`;
const CURRENT = '2026-07-28';
const META = {
    'io.modelcontextprotocol/protocolVersion': CURRENT,
    'io.modelcontextprotocol/clientInfo': { name: 'e2e', version: '1' },
    'io.modelcontextprotocol/clientCapabilities': {},
};
const AREAS = {
    'Leggere le riunioni': 'meetings:read', 'Aggiungere azioni alle riunioni': 'meetings:write', 'Leggere la wiki': 'wiki:read',
    'Scrivere nuove versioni delle pagine wiki': 'wiki:write', 'Leggere il registro dei documenti': 'documents:read',
    'Leggere iterazioni e versioni': 'iterations:read', 'Leggere il tempo registrato': 'time:read', 'Leggere le scadenze dei bandi': 'grants:read',
};
let sequence = 0;

async function call(request, method, path, userId, data, expected = 200) {
    const response = await request[method](`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, ...(data === undefined ? {} : { data }) });
    expect(response.status(), `${method.toUpperCase()} ${path}: ${await response.text()}`).toBe(expected);
    return response.json();
}

async function person(request, theme) {
    const user = await call(request, 'post', '/users', undefined,
        { username: `assistants-${Date.now()}-${++sequence}`, displayName: 'Titolare assistenti', password: 'Locale12345!' }, 201);
    await call(request, 'put', '/settings', user.id, { theme });
    await call(request, 'put', '/local-api', user.id, { enabled: true, acknowledged: true });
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

/** Starts the MCP server as an assistant does, in one form of the protocol, and calls its tools. */
async function assistant(token, form) {
    const child = spawn(process.execPath, [fileURLToPath(new URL('../electron/mcp-server.cjs', import.meta.url))], {
        env: { PATH: process.env.PATH, LIBREPM_API_URL: local, LIBREPM_TOKEN: token }, stdio: ['pipe', 'pipe', 'inherit'],
    });
    const waiting = new Map();
    let text = '';
    child.stdout.on('data', (chunk) => {
        text += chunk;
        for (let end = text.indexOf('\n'); end >= 0; end = text.indexOf('\n')) {
            const answer = JSON.parse(text.slice(0, end));
            text = text.slice(end + 1);
            waiting.get(answer.id)(answer);
        }
    });
    let id = 0;
    const ask = (method, params = {}) => new Promise((resolve) => {
        waiting.set(++id, resolve);
        child.stdin.write(JSON.stringify({ jsonrpc: '2.0', id, method, params: form === CURRENT ? { ...params, _meta: META } : params }) + '\n');
    });
    if (form !== CURRENT) expect((await ask('initialize', { protocolVersion: form, capabilities: {}, clientInfo: { name: 'e2e', version: '1' } })).result.protocolVersion).toBe(form);
    return {
        names: async () => (await ask('tools/list')).result.tools.map((tool) => tool.name),
        use: async (name, args) => {
            const { result, error } = await ask('tools/call', { name, arguments: args });
            return error ?? (result.isError ? result.content[0].text : result.structuredContent);
        },
        close: () => new Promise((resolve) => { child.on('exit', resolve); child.stdin.end(); }),
    };
}

test.describe.configure({ mode: 'serial' });

test.afterEach(async ({ request }) => {
    // The API answers a token only while it is on: tests leave it off, as a new installation has it.
    const user = await call(request, 'post', '/users', undefined, { username: `assistants-off-${Date.now()}`, displayName: 'Chiusura', password: 'Locale12345!' }, 201);
    await call(request, 'put', '/local-api', user.id, { enabled: false });
});

for (const theme of ['light', 'dark']) {
    test(`each assistant gets its own ready configuration (${theme})`, async ({ browser, request }) => {
        const owner = await person(request, theme);
        const context = await browser.newContext({ baseURL: test.info().project.use.baseURL, permissions: ['clipboard-read', 'clipboard-write'] });
        const page = await context.newPage();
        try {
            const card = await enterSettings(page, owner, theme);
            const setup = card.getByTestId('local-api-mcp');
            const config = setup.getByTestId('local-api-mcp-config');
            await expect(setup).toContainText('Ciò che un assistente legge viene inviato all\'azienda che lo gestisce.');

            // The permissions of the areas are off until chosen, and the token carries the chosen ones.
            await card.getByLabel('Nome', { exact: true }).fill('Assistente completo');
            for (const label of Object.keys(AREAS)) {
                const box = card.getByRole('checkbox', { name: label });
                await expect(box).not.toBeChecked();
                await box.check();
            }
            await card.getByRole('button', { name: 'Crea token' }).click();
            const secret = await card.getByTestId('local-api-secret').inputValue();
            const [token] = (await call(request, 'get', '/local-api', owner.id)).tokens;
            expect([...token.scopes].sort()).toEqual(['projects:read', 'workitems:read', ...Object.values(AREAS)].sort());

            const choose = async (name, where) => {
                const button = setup.getByRole('group', { name: 'Assistente' }).getByRole('button', { name, exact: true });
                await button.click();
                await expect(button).toHaveAttribute('aria-pressed', 'true');
                await expect(setup).toContainText(where);
                return config.inputValue();
            };
            const server = { command: 'LibrePM', args: ['mcp/mcp-server.cjs'], env: { ELECTRON_RUN_AS_NODE: '1', LIBREPM_API_URL: local, LIBREPM_TOKEN: secret } };
            for (const [name, where] of [['Claude Desktop', 'Settings → Developer → Edit Config'], ['Gemini CLI', '~/.gemini/settings.json'], ['Altri assistenti', 'file di configurazione MCP']]) {
                expect(JSON.parse(await choose(name, where))).toEqual({ mcpServers: { librepm: server } });
                await expect(setup).toContainText('aggiungi lì solo librepm');
            }
            expect(await choose('Codex', '~/.codex/config.toml')).toBe(['[mcp_servers.librepm]', 'command = "LibrePM"', 'args = ["mcp/mcp-server.cjs"]',
                `env = { ELECTRON_RUN_AS_NODE = "1", LIBREPM_API_URL = "${local}", LIBREPM_TOKEN = "${secret}" }`].join('\n'));
            await expect(setup).toContainText('alla fine del file');
            await expect(setup).not.toContainText('solo librepm');
            const command = await choose('Claude Code', 'una volta in un terminale');
            expect(command).toBe(`claude mcp add --scope user librepm -e ELECTRON_RUN_AS_NODE=1 -e LIBREPM_API_URL=${local} -e LIBREPM_TOKEN=${secret} -- LibrePM mcp/mcp-server.cjs`);

            await setup.getByRole('button', { name: 'Copia', exact: true }).click();
            await expect(setup.getByRole('button', { name: 'Copiato' })).toBeVisible();
            expect(await page.evaluate(() => navigator.clipboard.readText())).toBe(command);
            // Another assistant has not been copied yet.
            await choose('Codex', '~/.codex/config.toml');
            await expect(setup.getByRole('button', { name: 'Copia', exact: true })).toBeVisible();

            for (const width of [1280, 480]) {
                await page.setViewportSize({ width, height: 900 });
                expect(await card.evaluate((element) => element.scrollWidth <= element.clientWidth), `overflow at ${width}`).toBe(true);
                const { violations } = await new AxeBuilder({ page }).include('[data-testid="local-api-settings"]').withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).analyze();
                expect(violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(' ')}`)).toEqual([]);
            }
        } finally {
            await context.close();
        }
    });
}

for (const form of [CURRENT, '2025-11-25']) {
    test(`an assistant works on the areas of a project within its permissions (${form})`, async ({ request }) => {
        const owner = await person(request, 'light');
        const token = async (...scopes) => (await call(request, 'post', '/local-api/tokens', owner.id, { name: scopes.join(' ').slice(0, 80), scopes, expiresInDays: 7 }, 201)).secret;
        const project = (await call(request, 'post', `/users/${owner.id}/projects`, owner.id, { name: `Corso ${sequence}` }, 201)).id;
        const inApp = `/projects/${project}`;
        const meeting = (await call(request, 'post', `${inApp}/meetings`, owner.id, { title: 'Avvio', startsAt: '2027-03-01T10:00', endsAt: '2027-03-01T11:00' })).id;
        const page = (await call(request, 'post', `${inApp}/wiki`, owner.id, { title: 'Regole', content: '# Regole\n\nPrima' })).id;
        await call(request, 'post', `${inApp}/documents`, owner.id, { title: 'Piano sicurezza', docType: 'PLAN' });
        await call(request, 'post', `/users/${owner.id}/projects/${project}/sprints`, owner.id, { name: 'Marzo' }, 201);
        await call(request, 'post', `/users/${owner.id}/projects/${project}/versions`, owner.id, { name: '1.0' }, 201);
        await call(request, 'post', `${inApp}/grants/obligations`, owner.id, { title: 'Rendiconto', deadline: '2027-09-30' });
        const projectId = project;

        const helper = await assistant(await token('projects:read', 'workitems:read', ...Object.values(AREAS)), form);
        expect((await helper.names()).slice(-11)).toEqual(['list_meetings', 'get_meeting', 'add_meeting_action', 'list_wiki_pages', 'get_wiki_page', 'update_wiki_page',
            'list_documents', 'list_iterations', 'list_versions', 'get_logged_time', 'list_grant_deadlines']);
        expect((await helper.use('list_meetings', { projectId, from: '2027-03-01', to: '2027-03-31' })).items.map((m) => m.title)).toEqual(['Avvio']);
        const action = await helper.use('add_meeting_action', { projectId, meetingId: meeting, title: 'Preparare il calendario', deadline: '2027-03-15' });
        expect((await helper.use('get_meeting', { projectId, meetingId: meeting })).actions).toEqual([action]);
        expect((await helper.use('get_work_item', { taskId: action.taskId })).title).toBe('Preparare il calendario');
        await call(request, 'post', '/time-entries', owner.id, { taskId: action.taskId, entryDate: '2027-03-02', durationMinutes: 45 }, 201);
        expect(await helper.use('get_logged_time', { projectId })).toMatchObject({ totalMinutes: 45, myMinutes: 45, tasks: [{ title: 'Preparare il calendario', minutes: 45 }] });
        expect((await helper.use('list_documents', { projectId })).items[0].title).toBe('Piano sicurezza');
        expect((await helper.use('list_iterations', { projectId })).items[0].name).toBe('Marzo');
        expect((await helper.use('list_versions', { projectId })).items[0].name).toBe('1.0');
        expect((await helper.use('list_grant_deadlines', { projectId })).items).toMatchObject([{ kind: 'OBLIGATION', title: 'Rendiconto', date: '2027-09-30' }]);

        // A new version of a page; one that starts from an older version is refused and changes nothing.
        const [listed] = (await helper.use('list_wiki_pages', { projectId })).items;
        const read = await helper.use('get_wiki_page', { projectId, pageId: listed.id });
        expect(read.content).toBe('# Regole\n\nPrima');
        const written = await helper.use('update_wiki_page', { projectId, pageId: page, baseRevision: read.revision, content: '# Regole\n\nSeconda' });
        expect(written.revision).toBe(read.revision + 1);
        expect(await helper.use('update_wiki_page', { projectId, pageId: page, baseRevision: read.revision, content: 'Terza' })).toContain('409');
        expect(await helper.use('update_wiki_page', { projectId, pageId: page, content: 'Terza' })).toBe('baseRevision is required');
        expect((await helper.use('get_wiki_page', { projectId, pageId: page })).content).toBe('# Regole\n\nSeconda');
        expect(await call(request, 'get', `${inApp}/wiki/${page}/revisions`, owner.id)).toHaveLength(2);

        // A second token that only reads the wiki: nothing else is listed, and nothing else can be called.
        const reader = await assistant(await token('wiki:read'), form);
        expect(await reader.names()).toEqual(['whoami', 'list_wiki_pages', 'get_wiki_page']);
        for (const [name, scope] of [['update_wiki_page', 'wiki:write'], ['list_meetings', 'meetings:read'], ['add_meeting_action', 'meetings:write']]) {
            expect(await reader.use(name, { projectId })).toMatchObject({ code: -32602, message: `${name} needs the scope ${scope}, which this token does not have` });
        }

        // Turned off while the assistant is running: it is told so.
        await call(request, 'put', '/local-api', owner.id, { enabled: false });
        expect(await helper.use('list_documents', { projectId })).toContain('404');
        expect(await helper.close()).toBe(0);
        expect(await reader.close()).toBe(0);
    });
}
