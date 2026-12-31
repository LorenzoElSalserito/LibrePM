import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

// Shell shared with AssociaGo: rail, command bar, theme switch, drawer, interface zoom, manual.
const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

async function signIn(page, request, theme = 'light') {
    const username = `shell${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Shell check', password: 'Shell123!' } })).json();
    for (const name of ['Bando cultura', 'Rete civica']) {
        await request.post(`${api}/users/${user.id}/projects`, { headers: { 'X-User-Id': user.id }, data: { name } });
    }
    await request.put(`${api}/settings`, { headers: { 'X-User-Id': user.id }, data: { theme } });
    await page.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    }, { id: user.id });
    await page.goto('/');
    // Below 600 px the rail is a closed drawer: the page is ready once the command bar has its h1.
    await expect(page.locator('[data-page="dashboard"]')).toBeAttached();
    await expect(page.locator('header.jl-header h1')).toBeVisible();
    return user;
}

const noHorizontalScroll = (page) => page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth);

test('command bar shows breadcrumb, one h1 and switches the theme from the header', async ({ page, request }) => {
    const user = await signIn(page, request, 'light');
    const header = page.locator('header.jl-header');
    await expect(header.getByRole('navigation', { name: 'Percorso' }).getByRole('listitem')).toHaveCount(2);
    await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1);
    await expect(page.getByTestId('rail-context')).toContainText('Shell check');
    await expect(page.getByTestId('page-reference')).toHaveText(/^Codice di registro del progetto: LPM-\d{4}-\d{3,}$/);

    await header.getByRole('button', { name: 'Tema scuro' }).click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await expect(header.getByRole('button', { name: 'Tema chiaro' })).toBeVisible();
    await expect.poll(async () => (await (await request.get(`${api}/settings`, { headers: { 'X-User-Id': user.id } })).json()).theme).toBe('dark');
});

test('rail moves with arrows, Home and End, and marks the current page', async ({ page, request }) => {
    await signIn(page, request);
    const rail = page.getByRole('navigation', { name: 'Navigazione principale' });
    await rail.locator('[data-page="dashboard"]').focus();
    await page.keyboard.press('ArrowDown');
    await expect(rail.locator('[data-page]').nth(1)).toBeFocused();
    await page.keyboard.press('End');
    await expect(rail.locator('[data-page]').last()).toBeFocused();
    await page.keyboard.press('Home');
    await expect(rail.locator('[data-page]').first()).toBeFocused();
    await page.keyboard.press('ArrowDown');
    await page.keyboard.press('Enter');
    await expect(rail.locator('[data-page]').nth(1)).toHaveAttribute('aria-current', 'page');
    await expect(rail.locator('[tabindex="0"][data-page]')).toHaveCount(1);
});

test('at 800 px the rail shows icons and page actions stay on one row; at zoom 200% the rest is under More actions', async ({ page, request }) => {
    await page.setViewportSize({ width: 800, height: 700 });
    await signIn(page, request);
    await page.locator('[data-page="kanban"]').click();
    const rail = page.locator('nav#main-navigation');
    await expect.poll(() => rail.evaluate(node => Math.round(node.getBoundingClientRect().width))).toBe(64);
    const actions = page.getByRole('group', { name: 'Azioni della pagina' });
    await expect(actions).toBeVisible();
    expect(await noHorizontalScroll(page)).toBe(true);
    // One row: every action overlaps the vertical band of the first one.
    const oneRow = await actions.locator(':scope > *').evaluateAll(items => {
        const boxes = items.filter(i => i.offsetParent).map(i => i.getBoundingClientRect());
        return boxes.every(box => box.top < boxes[0].bottom && box.bottom > boxes[0].top);
    });
    expect(oneRow).toBe(true);

    await page.evaluate(() => { document.documentElement.style.zoom = '2'; });
    const more = actions.getByRole('button', { name: 'Altre azioni' });
    await expect(more).toBeVisible();
    await more.click();
    await expect(more).toHaveAttribute('aria-expanded', 'true');
    const popover = page.locator('#page-actions-more');
    await expect(popover).toBeVisible();
    const results = await new AxeBuilder({ page }).withTags(TAGS).include('#page-actions-more').analyze();
    expect(results.violations.map(v => v.id)).toEqual([]);
    await page.keyboard.press('Escape');
    await expect(popover).toBeHidden();
    await expect(more).toBeFocused();
});

test('below 600 px the rail stays as icons and opens in full as a drawer that traps focus and closes with Escape', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 800 });
    await signIn(page, request);
    const toggle = page.getByRole('button', { name: 'Espandi menu' });
    const rail = page.locator('nav#main-navigation');
    await expect(rail.locator('[data-page="settings"]')).toBeVisible();
    expect(await rail.evaluate(node => Math.round(node.getBoundingClientRect().width))).toBe(64);
    await toggle.click();
    await expect(page.getByRole('button', { name: 'Comprimi menu' })).toHaveAttribute('aria-expanded', 'true');
    const drawer = page.locator('nav#main-navigation');
    await expect(drawer).toBeVisible();
    for (let i = 0; i < 40; i++) await page.keyboard.press('Tab');
    expect(await drawer.evaluate(node => node.contains(document.activeElement))).toBe(true);
    await page.keyboard.press('Escape');
    await expect(drawer).not.toHaveClass(/open/);
    await expect(toggle).toBeFocused();
    await toggle.click();
    await drawer.locator('[data-page="planner"]').click();
    await expect(drawer).not.toHaveClass(/open/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Planner');
});

test('interface zoom offers 25–200% and a tiny window scrolls instead of clipping', async ({ page, request }) => {
    await signIn(page, request);
    await page.locator('[data-page="settings"]').click();
    const zoom = page.getByLabel('Zoom dell’interfaccia');
    await expect(zoom.locator('option')).toHaveText(['25%', '50%', '75%', '100%', '125%', '150%', '200%']);
    await zoom.selectOption('200');
    expect(await page.evaluate(() => localStorage.getItem('librepm_zoom'))).toBe('200');
    await page.setViewportSize({ width: 480, height: 360 });
    const frame = await page.locator('.jl-root').evaluate(node => ({ w: node.offsetWidth, h: node.offsetHeight }));
    expect(frame.w).toBeGreaterThanOrEqual(320);
    expect(frame.h).toBeGreaterThanOrEqual(360);
    const scrolls = await page.evaluate(() => document.documentElement.scrollHeight > document.documentElement.clientHeight
        || document.body.scrollHeight > document.body.clientHeight || document.getElementById('root').scrollHeight > document.getElementById('root').clientHeight);
    expect(scrolls).toBe(true);
    await page.reload();
    await expect(page.getByRole('button', { name: 'Espandi menu' })).toBeAttached();
    expect(await page.evaluate(() => document.documentElement.style.zoom)).toBe('2');
    await page.evaluate(() => { localStorage.setItem('librepm_zoom', '175'); });
    await page.reload();
    expect(await page.evaluate(() => document.documentElement.style.zoom)).toBe('');
});

test('manual reads as a document: chapter index, progress and previous/next chapter', async ({ page, request }) => {
    await signIn(page, request);
    await page.locator('[data-page="guides"]').click();
    const content = page.getByTestId('guide-content');
    await expect(content.getByRole('heading', { level: 2 })).toHaveText(/^Capitolo 1:/);
    await expect(page.getByText('Capitolo 1 di 21')).toBeVisible();
    const pager = page.getByRole('navigation', { name: 'Capitoli' });
    await expect(pager.getByRole('button', { name: /Capitolo precedente/ })).toHaveCount(0);
    await pager.getByRole('button', { name: /Capitolo successivo/ }).click();
    await expect(content.getByRole('heading', { level: 2 })).toHaveText(/^Capitolo 2:/);
    await expect(page.getByLabel('Capitolo della guida')).toHaveValue('02-progetti');
    await pager.getByRole('button', { name: /Capitolo precedente/ }).click();
    await expect(content.getByRole('heading', { level: 2 })).toHaveText(/^Capitolo 1:/);
    const results = await new AxeBuilder({ page }).withTags(TAGS).analyze();
    expect(results.violations.map(v => v.id)).toEqual([]);
});

test('zoom shortcuts reset and step the zoom; the rail button says what it does; the logo sits on its tile', async ({ page, request }) => {
    await signIn(page, request);
    await page.keyboard.press('Control+-');
    expect(await page.evaluate(() => localStorage.getItem('librepm_zoom'))).toBe('75');
    await page.keyboard.press('Control+0');
    expect(await page.evaluate(() => localStorage.getItem('librepm_zoom'))).toBe('100');
    expect(await page.evaluate(() => document.documentElement.style.zoom)).toBe('');
    await page.keyboard.press('Control+=');
    expect(await page.evaluate(() => localStorage.getItem('librepm_zoom'))).toBe('125');
    await page.keyboard.press('Control+0');

    const collapse = page.getByRole('button', { name: 'Comprimi menu' });
    await collapse.click();
    await expect(page.getByRole('button', { name: 'Espandi menu' })).toHaveAttribute('aria-expanded', 'false');
    await page.getByRole('button', { name: 'Espandi menu' }).click();

    // The colour logo sits on a white tile in the rail.
    const tile = await page.locator('.jl-logo-tile').evaluate(node => getComputedStyle(node).backgroundColor);
    expect(tile).toBe('rgb(255, 255, 255)');
    await expect(page.locator('.jl-logo-tile img')).toHaveAttribute('alt', '');
});

test('at 390 px the page actions stay in the page body, on one row, under the command bar', async ({ page, request }) => {
    await page.setViewportSize({ width: 390, height: 800 });
    await signIn(page, request);
    await page.locator('nav#main-navigation [data-page="kanban"]').click();
    const more = page.locator('#main-content').getByRole('button', { name: 'Altre azioni' });
    await expect(more).toBeVisible();
    const header = await page.locator('header.jl-header').boundingBox();
    expect((await more.boundingBox()).y).toBeGreaterThanOrEqual(header.y + header.height);
    expect(await noHorizontalScroll(page)).toBe(true);
});

test('the first-project invitation appears only without projects; sign-in shows the logo mark on its tile', async ({ page, browser, request }) => {
    await signIn(page, request);
    await expect(page.getByText('Rete civica').first()).toBeAttached();
    await page.waitForTimeout(1500);
    await expect(page.locator('.Toastify').getByText(/Crea il tuo primo progetto/)).toHaveCount(0);

    const fresh = await (await request.post(`${api}/users`, { data: { username: `empty${Date.now()}`, displayName: 'Nuovo profilo', password: 'Shell123!' } })).json();
    const context = await browser.newContext({ baseURL: test.info().project.use.baseURL });
    const other = await context.newPage();
    await other.addInitScript(({ id }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    }, { id: fresh.id });
    await other.goto('/');
    await expect(other.locator('.Toastify').getByText(/Crea il tuo primo progetto/)).toBeVisible();
    await context.close();

    const signInPage = await browser.newContext({ baseURL: test.info().project.use.baseURL }).then(c => c.newPage());
    await signInPage.addInitScript(() => { localStorage.setItem('librepm_autologin_enabled', 'false'); localStorage.setItem('librepm_language', 'it'); });
    await signInPage.goto('/');
    const logo = signInPage.locator('.onboarding-logo img');
    await expect(logo).toHaveAttribute('src', /brand-mark/);
    expect(await logo.evaluate(node => getComputedStyle(node).backgroundColor)).toBe('rgb(255, 255, 255)');
    await expect(signInPage.getByText('Gestione dei progetti')).toBeVisible();
    await signInPage.context().close();
});

test('suite shell: 58 px command bar with filled buttons, «Cerca funzione» opens the palette, version and state where agreed', async ({ page, request }) => {
    await page.setViewportSize({ width: 1440, height: 720 });
    await signIn(page, request);
    const header = page.locator('header.jl-header');
    expect(Math.round((await header.boundingBox()).height)).toBeLessThanOrEqual(58);
    for (const name of ['Cerca funzione', 'Tema scuro', 'Notifiche', 'Nascondi pannello destro']) {
        const box = await header.getByRole('button', { name, exact: true }).boundingBox();
        expect(Math.round(box.height), name).toBe(40);
    }
    const search = header.getByRole('button', { name: 'Cerca funzione', exact: true });
    await expect(search).toHaveAttribute('aria-keyshortcuts', 'Control+K Meta+K');
    await expect(search.locator('kbd')).toBeVisible();
    await search.click();
    await expect(page.locator('.cmd-modal input')).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(page.locator('.cmd-modal')).toHaveCount(0);
    await expect(search).toBeFocused();

    // KPI values are paragraphs, not headings.
    await expect(page.locator('.jl-kpi-value')).toHaveCount(4);
    expect(await page.locator('.jl-kpi-value').first().evaluate(node => [node.tagName, getComputedStyle(node).fontSize, getComputedStyle(node).fontWeight])).toEqual(['P', '24px', '700']);

    const footer = page.locator('.jl-sidebar-footer');
    await expect(footer.locator('.jl-app-version')).toHaveText(/^LibrePM v\d+\.\d+\.\d+/);
    const collapse = await footer.getByRole('button', { name: 'Comprimi menu' }).boundingBox();
    expect([Math.round(collapse.width), Math.round(collapse.height)]).toEqual([32, 32]);
    await expect(page.locator('#context-panel').getByTestId('workspace-status')).toContainText('Backend disponibile');

    // At 1280×720 (the default window) the label stays; page actions sit in the page body: primary first,
    // at most two secondary actions, the rest under «Altre azioni».
    await page.setViewportSize({ width: 1280, height: 720 });
    await expect(search.locator('kbd')).toBeVisible();
    await page.locator('[data-page="kanban"]').click();
    const actions = page.locator('#main-content').getByRole('group', { name: 'Azioni della pagina' });
    await expect(actions.locator('.btn-primary')).toBeVisible();
    await expect(actions.locator('[data-action-index]').first().locator('.btn-primary')).toHaveCount(1);
    expect(await actions.locator('[data-action-index]').count()).toBeLessThanOrEqual(3);
    await expect(actions.getByRole('button', { name: 'Altre azioni' })).toBeVisible();
    expect((await actions.boundingBox()).y).toBeGreaterThanOrEqual((await header.boundingBox()).y + (await header.boundingBox()).height);
    await expect(header.getByRole('group', { name: 'Azioni della pagina' })).toHaveCount(0);

    // Below 1024 px the search button keeps its name but shows only the icon.
    await page.setViewportSize({ width: 900, height: 720 });
    await expect(search.locator('kbd')).toBeHidden();
    await expect(search).toHaveAccessibleName('Cerca funzione');
    expect(Math.round((await search.boundingBox()).width)).toBeLessThanOrEqual(52);
});

test('a task shows its register code (project code · task number) in the editor', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        for (const title of ['Prima voce', 'Seconda voce']) {
            expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title } })).status()).toBe(201);
        }
    }
    await page.locator('[data-page="kanban"]').click();
    const card = page.locator('.kanban-card', { hasText: 'Seconda voce' });
    await card.getByRole('button', { name: 'Azioni' }).click();
    await card.locator('.dropdown-item').first().click();
    const chip = page.getByTestId('task-reference');
    await expect(chip).toHaveText(/^LPM-\d{4}-\d{3,} · task 2$/);
    await expect(page.getByTestId('page-reference')).toContainText((await chip.textContent()).split(' · ')[0]);
});

test('status is shown as a chip with tone, icon and text, readable in both themes', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        expect((await request.post(`${api}/projects/${project.id}/grants/calls`, { headers, data: { title: 'Bando europeo', status: 'AWARDED' } })).ok()).toBe(true);
    }
    await page.locator('[data-page="grants"]').click();
    const chip = page.locator('.jl-status-chip', { hasText: 'Aggiudicato' }).first();
    await expect(chip).toBeVisible();
    await expect(chip).toHaveClass(/jl-status-success/);
    await expect(chip.locator('i.bi-check-circle')).toHaveAttribute('aria-hidden', 'true');
    for (const theme of ['light', 'dark']) {
        await page.evaluate((value) => { document.documentElement.dataset.theme = value; }, theme);
        const results = await new AxeBuilder({ page }).include('.jl-status-chip').withTags(TAGS).analyze();
        expect(results.violations, theme).toEqual([]);
    }
});

test('a Kanban card moves to another column from its menu, without dragging', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Da spostare' } })).status()).toBe(201);
    }
    await page.locator('[data-page="kanban"]').click();
    const card = page.locator('.kanban-card', { hasText: 'Da spostare' });
    const actions = card.getByRole('button', { name: 'Azioni' });
    await actions.focus();
    await page.keyboard.press('Enter');
    const target = card.getByTestId('kanban-move').filter({ hasText: 'Fatto' });
    await expect(target).toBeVisible();
    await target.focus();
    await page.keyboard.press('Enter');
    await expect(page.locator('.Toastify').getByText(/Task spostato in "Fatto"/)).toBeVisible();
    const doneColumn = page.locator('.kanban-column', { has: page.getByText('Fatto', { exact: true }) });
    await expect(doneColumn.locator('.kanban-card', { hasText: 'Da spostare' })).toBeVisible();
});

test('planner tasks reorder with Move up/down buttons, without dragging, and the order persists', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        for (const title of ['Alfa', 'Beta']) {
            expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title } })).status()).toBe(201);
        }
    }
    await page.locator('[data-page="planner"]').click();
    const rows = page.locator('.planner-page .list-group-item');
    await expect(rows).toHaveCount(2);
    const first = (await rows.first().locator('.fw-bold').textContent()).trim();
    const second = first === 'Alfa' ? 'Beta' : 'Alfa';
    await expect(page.getByRole('button', { name: `Sposta su: ${first}` })).toBeDisabled();
    const down = page.getByRole('button', { name: `Sposta giù: ${first}` });
    expect(Math.round((await down.boundingBox()).height)).toBeGreaterThanOrEqual(24);
    await down.focus();
    await page.keyboard.press('Enter');
    await expect(page.locator('.Toastify').getByText('Ordine aggiornato')).toBeVisible();
    await expect(rows.first().locator('.fw-bold')).toHaveText(second);
    await page.reload();
    await page.locator('[data-page="planner"]').click();
    await expect(rows.first().locator('.fw-bold')).toHaveText(second);
});

test('icon-only row actions keep a 24 px target', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Bersaglio' } })).status()).toBe(201);
    }
    await page.locator('[data-page="kanban"]').click();
    const kebab = page.locator('.kanban-card', { hasText: 'Bersaglio' }).getByRole('button', { name: 'Azioni' });
    const box = await kebab.boundingBox();
    expect(Math.round(box.width)).toBeGreaterThanOrEqual(24);
    expect(Math.round(box.height)).toBeGreaterThanOrEqual(24);
});

test('the dashboard opens with the project dossier: register code, name and the band of phases', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        const made = [];
        for (const [index, name] of ['Avvio', 'Realizzazione', 'Chiusura'].entries()) {
            const response = await request.post(`${api}/projects/${project.id}/phases`, { headers, data: { name, sortOrder: index } });
            expect(response.ok()).toBe(true);
            made.push(await response.json());
        }
        for (const [phase, status] of [[made[0], 'COMPLETED'], [made[1], 'IN_PROGRESS']]) {
            expect((await request.put(`${api}/projects/${project.id}/phases/${phase.id}`, { headers, data: { name: phase.name, status } })).ok()).toBe(true);
        }
    }
    await page.reload();
    const dossier = page.getByTestId('dossier-header');
    await expect(dossier.getByRole('heading', { level: 2 })).toBeVisible();
    await expect(dossier.locator('.jl-ref-chip')).toHaveText(/^LPM-\d{4}-\d{3,}$/);
    const band = dossier.getByRole('list', { name: 'Fasi del progetto' });
    await expect(band.getByRole('listitem')).toHaveCount(3);
    await expect(band.getByRole('listitem').nth(0)).toContainText('Fase 1AvvioCompletata');
    await expect(band.locator('[aria-current="step"]')).toContainText('Realizzazione');
    await expect(band.getByRole('listitem').nth(2)).toContainText('Da iniziare');
    for (const theme of ['light', 'dark']) {
        await page.evaluate((value) => { document.documentElement.dataset.theme = value; }, theme);
        const results = await new AxeBuilder({ page }).include('[data-testid="dossier-header"]').withTags(TAGS).analyze();
        expect(results.violations, theme).toEqual([]);
    }
});

test('the page language follows the interface language', async ({ page, request }) => {
    await signIn(page, request);
    await expect(page.locator('html')).toHaveAttribute('lang', 'it');
    await page.locator('[data-page="settings"]').click();
    await page.locator('select').filter({ has: page.locator('option[value="en"]') }).first().selectOption('en');
    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
});

test('main dialogs pass axe in both themes: new project, task editor, support, command palette', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Dialogo' } });
    }
    const check = async (label, scope) => {
        for (const theme of ['light', 'dark']) {
            await page.evaluate((value) => { document.documentElement.dataset.theme = value; }, theme);
            const results = await new AxeBuilder({ page }).include(scope).withTags(TAGS).analyze();
            expect(results.violations.map(v => `${v.id}: ${v.nodes.map(n => n.target.join(' ')).join(', ')}`), `${label} ${theme}`).toEqual([]);
        }
        await page.evaluate(() => { document.documentElement.dataset.theme = 'light'; });
    };

    await page.locator('[data-page="menu"]').click();
    await page.locator('.jl-page-toolbar .btn-primary').click();
    await expect(page.locator('.modal-content').last()).toBeVisible();
    await check('new project', '.modal-content');
    await page.getByRole('button', { name: 'Annulla' }).click();

    await page.locator('[data-page="kanban"]').click();
    const card = page.locator('.kanban-card', { hasText: 'Dialogo' });
    await card.getByRole('button', { name: 'Azioni' }).click();
    await card.locator('.dropdown-item').first().click();
    await expect(page.locator('#task-editor-title')).toBeVisible();
    await check('task editor', '.modal-content');
    await page.keyboard.press('Escape');

    await page.locator('.support-panel-trigger, .jl-support-trigger').first().click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await check('support', '[role="dialog"]');
    await page.keyboard.press('Escape');

    await page.keyboard.press('Control+k');
    await expect(page.locator('.cmd-modal')).toBeVisible();
    await check('command palette', '.cmd-modal');
    await page.keyboard.press('Escape');
});

test('settings switches have a 24 px target and stay aligned with their label', async ({ page, request }) => {
    await signIn(page, request);
    await page.locator('[data-page="settings"]').click();
    const switches = page.locator('.form-switch .form-check-input:visible');
    await expect(switches.first()).toBeVisible();
    for (const input of await switches.all()) {
        const box = await input.boundingBox();
        expect(Math.round(box.height)).toBeGreaterThanOrEqual(24);
        expect(Math.round(box.width)).toBeGreaterThanOrEqual(40);
        const sibling = input.locator('xpath=following-sibling::label[1]');
        const label = await sibling.count() ? await sibling.boundingBox() : null;
        if (label) {
            expect(label.x).toBeGreaterThanOrEqual(box.x + box.width);
            expect(Math.abs((label.y + Math.min(label.height, 24) / 2) - (box.y + box.height / 2))).toBeLessThanOrEqual(3);
        }
    }
});

test('sign-in accepts a pasted password and tells password managers what each field is', async ({ browser, request }) => {
    const context = await browser.newContext({ baseURL: test.info().project.use.baseURL, permissions: ['clipboard-read', 'clipboard-write'] });
    const page = await context.newPage();
    const username = `paste${Date.now()}`;
    expect((await request.post(`${api}/users`, { data: { username, displayName: `Incolla ${username}`, password: 'Paste123!' } })).status()).toBe(201);
    await page.addInitScript(() => {
        localStorage.setItem('librepm_autologin_enabled', 'false');
        localStorage.removeItem('librepm_last_user_id');
        localStorage.setItem('librepm_language', 'it');
    });
    await page.goto('/');
    const card = page.locator('.profile-card', { hasText: `Incolla ${username}` });
    await card.click();
    const password = card.getByLabel('Password', { exact: true });
    await expect(password).toHaveAttribute('autocomplete', 'current-password');
    await page.evaluate(() => navigator.clipboard.writeText('Paste123!'));
    await password.focus();
    await page.keyboard.press('Control+V');
    await expect(password).toHaveValue('Paste123!');
    await card.getByRole('button', { name: 'Accedi' }).click();
    await expect(page.locator('[data-page="dashboard"]')).toBeVisible();
    await context.close();
});

test('density: compact by default, comfortable on request, for tables and the Gantt chart', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers,
            data: { title: 'Barra densità', plannedStart: '2026-10-16T09:00:00', plannedFinish: '2026-10-20T18:00:00' } });
    }
    await expect(page.locator('html')).toHaveAttribute('data-density', 'compact');
    await page.locator('[data-page="gantt"]').click();
    const bar = page.locator('.gantt .bar').first();
    await expect(bar).toBeVisible();
    expect(Math.round((await bar.boundingBox()).height)).toBeGreaterThanOrEqual(24);
    const compactBar = Math.round((await bar.boundingBox()).height);

    await page.locator('[data-page="settings"]').click();
    const select = page.getByLabel('Densità');
    await expect(select).toHaveValue('compact');
    await select.selectOption('comfortable');
    await expect(page.locator('html')).toHaveAttribute('data-density', 'comfortable');
    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-density', 'comfortable');
    await page.locator('[data-page="gantt"]').click();
    await expect(bar).toBeVisible();
    expect(Math.round((await bar.boundingBox()).height)).toBeGreaterThan(compactBar);
});

test('Gantt date headings are in Italian inside the Italian interface, so none is marked as another language (WCAG 3.1.2)', async ({ page, request }) => {
    const user = await signIn(page, request);
    const headers = { 'X-User-Id': user.id };
    const projects = await (await request.get(`${api}/users/${user.id}/projects`, { headers })).json();
    for (const project of (projects.content ?? projects)) {
        await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers,
            data: { title: 'Barra lingua', plannedStart: '2026-10-16T09:00:00', plannedFinish: '2026-10-20T18:00:00' } });
    }
    await page.locator('[data-page="gantt"]').click();
    await expect(page.locator('.gantt .bar').first()).toBeVisible();
    const headings = page.locator('.gantt .upper-text, .gantt .lower-text');
    expect(await headings.count()).toBeGreaterThan(0);
    await expect(headings.filter({ hasText: 'ottobre' }).first()).toBeVisible();
    expect(await headings.evaluateAll(nodes => nodes.some(node => node.hasAttribute('lang')))).toBe(false);
    await expect(page.locator('.gantt .bar-label').first()).not.toHaveAttribute('lang', /./);
});
