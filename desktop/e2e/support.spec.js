import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';
const baseDonationUrl = 'https://www.paypal.com/paypalme/lorenzodemarco92';
test.use({ timezoneId: 'Europe/Rome' });

async function createUser(request, withProject = true) {
    const username = `support${Date.now()}${Math.random().toString(16).slice(2, 7)}`;
    const response = await request.post(`${api}/users`, { data: { username, displayName: `Support ${username}`, password: 'Support123!' } });
    expect(response.status()).toBe(201);
    const user = await response.json();
    if (withProject) {
        const project = await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Support workspace' } });
        expect(project.status()).toBe(201);
    }
    return user;
}

async function enter(page, user, language = 'it') {
    await page.addInitScript(({ id, language }) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', language);
    }, { id: user.id, language });
    await page.goto('/');
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
}

const prompt = page => page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });

test('support waits for login and opens after a real password login', async ({ page, request }) => {
    const user = await createUser(request);
    await page.addInitScript(() => {
        localStorage.setItem('librepm_autologin_enabled', 'false');
        localStorage.setItem('librepm_language', 'it');
    });
    await page.goto('/');
    const card = page.locator('.profile-card', { hasText: user.displayName });
    await expect(card).toBeVisible();
    await expect(page.locator('.support-popup')).toHaveCount(0);
    expect(await page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}`), user.id)).toBeNull();
    await card.click();
    await card.locator('.profile-login-form input').first().fill('Support123!');
    await card.getByRole('button', { name: 'Accedi', exact: true }).click();
    await expect(prompt(page)).toBeVisible();
});

test('monthly prompt persists across reload, returns in January and ignores a clock rollback', async ({ page, request }) => {
    const user = await createUser(request);
    await page.clock.install({ time: new Date('2026-12-31T23:59:00+01:00') });
    await enter(page, user);
    await expect(prompt(page)).toBeVisible();
    await expect.poll(() => page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}`), user.id)).toBe('2026-12');
    await expect(prompt(page).getByRole('checkbox')).toHaveCount(0);
    await page.keyboard.press('Escape');
    await expect(prompt(page)).toHaveCount(0);
    await page.reload();
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    await expect(prompt(page)).toHaveCount(0);
    await page.clock.setSystemTime(new Date('2027-01-01T00:01:00+01:00'));
    await page.reload();
    await expect(prompt(page)).toBeVisible();
    await expect.poll(() => page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}`), user.id)).toBe('2027-01');
    await prompt(page).getByRole('button', { name: 'Continua a lavorare' }).click();
    await page.clock.setSystemTime(new Date('2026-12-31T23:59:00+01:00'));
    await page.reload();
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    await expect(prompt(page)).toHaveCount(0);
});

test('each profile gets its own monthly prompt on the device', async ({ page, request }) => {
    const first = await createUser(request);
    const second = await createUser(request);
    await enter(page, first);
    await expect(prompt(page)).toBeVisible();
    await prompt(page).getByRole('button', { name: 'Continua a lavorare' }).click();
    await page.addInitScript(id => localStorage.setItem('librepm_last_user_id', id), second.id);
    await page.reload();
    await expect(prompt(page)).toBeVisible();
    await expect.poll(() => page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}`), second.id)).not.toBeNull();
});

test('opening support manually after a clock rollback never regresses the saved month', async ({ page, request }) => {
    const user = await createUser(request);
    await page.clock.install({ time: new Date('2026-12-31T23:59:00+01:00') });
    await page.addInitScript(id => {
        const key = `librepm_support_last_month:${id}`;
        if (localStorage.getItem(key) === null) localStorage.setItem(key, '2027-01');
    }, user.id);
    await enter(page, user);
    await expect(prompt(page)).toHaveCount(0);
    await page.getByRole('button', { name: 'Sostieni LibrePM', exact: true }).click();
    await expect(prompt(page)).toBeVisible();
    await page.waitForTimeout(100);
    await prompt(page).getByRole('button', { name: 'Continua a lavorare' }).click();
    expect(await page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}`), user.id)).toBe('2027-01');
    await page.clock.setSystemTime(new Date('2027-01-01T00:01:00+01:00'));
    await page.reload();
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    await expect(prompt(page)).toHaveCount(0);
});

test('tiers have the requested copy and open only the chosen PayPal link', async ({ page, context, request }) => {
    const user = await createUser(request);
    const paypalRequests = [];
    await context.route('https://www.paypal.com/**', route => {
        paypalRequests.push(route.request().url());
        return route.abort();
    });
    await enter(page, user);
    const dialog = prompt(page);
    await expect(dialog).toBeVisible();
    for (const [amount, effect] of [[5, 'una sera di correzioni'], [10, 'una nuova funzione più vicina'], [25, 'un mese di manutenzione su tre sistemi'], [50, 'una settimana intera di sviluppo']]) {
        const link = dialog.getByRole('link', { name: new RegExp(`^${amount} €`) });
        await expect(link).toHaveAttribute('href', `${baseDonationUrl}/${amount}EUR`);
        await expect(link).toContainText(effect);
    }
    await expect(dialog.getByRole('link', { name: /^10 €/ })).toContainText('Suggerito');
    await expect(dialog.getByRole('link', { name: 'Altro importo' })).toHaveAttribute('href', baseDonationUrl);
    expect(paypalRequests).toEqual([]);
    const opened = context.waitForEvent('page');
    await dialog.getByRole('link', { name: /^25 €/ }).click();
    const external = await opened;
    await expect.poll(() => paypalRequests).toEqual([`${baseDonationUrl}/25EUR`]);
    await external.close();
});

test('existing dialogs take precedence and the support entry works after dismissal', async ({ page, request }) => {
    const user = await createUser(request, false);
    await enter(page, user);
    const existing = page.locator('[role="dialog"][aria-modal="true"]');
    await expect(existing).toBeVisible();
    await expect(prompt(page)).toBeHidden();
    await existing.locator('.modal-footer .btn-secondary').click();
    await expect(prompt(page)).toBeVisible();
    await page.locator('[data-page="planner"]').click();
    await expect(prompt(page)).toHaveCount(0);
    const support = page.getByRole('button', { name: 'Sostieni LibrePM', exact: true });
    await support.click();
    await expect(prompt(page)).toBeVisible();
    await expect(prompt(page)).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(support).toBeFocused();
});

test('support stays local while offline and remains readable in English, dark theme and compact view', async ({ page, context, request }) => {
    const user = await createUser(request);
    await page.setViewportSize({ width: 390, height: 844 });
    await page.addInitScript(() => localStorage.setItem('librepm_theme', 'dark'));
    await enter(page, user, 'en');
    const dialog = page.getByRole('dialog', { name: 'Give your workspace a future.' });
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('link', { name: /^10 €/ })).toContainText('Suggested');
    await expect(dialog.getByRole('link', { name: 'Other amount' })).toHaveAttribute('href', baseDonationUrl);
    await context.setOffline(true);
    await expect(dialog).toBeVisible();
    const bounds = await dialog.boundingBox();
    expect(bounds.x).toBeGreaterThanOrEqual(0);
    expect(bounds.x + bounds.width).toBeLessThanOrEqual(390);
    await expect(dialog.getByRole('button', { name: 'Continue working' })).toBeVisible();
    await page.screenshot({ path: 'test-results/support-compact-dark.png' });
    await dialog.getByRole('button', { name: 'Continue working' }).click();
    await expect(dialog).toHaveCount(0);
});


test('suite navigation and support stay usable in both themes with context scrolling and keyboard access', async ({ page, request }) => {
    test.setTimeout(90000);
    const user = await createUser(request);
    await page.setViewportSize({ width: 1280, height: 800 });
    await enter(page, user);
    await expect(prompt(page)).toBeVisible();
    await page.keyboard.press('Escape');
    const navigation = page.getByRole('navigation', { name: 'Navigazione principale' });
    const destinations = navigation.locator('[data-page]');
    await expect(destinations).toHaveCount(25);
    expect(new Set(await destinations.evaluateAll(items => items.map(item => item.dataset.page))).size).toBe(25);
    await expect(navigation.getByRole('group')).toHaveCount(7);
    await expect(navigation.getByRole('group', { name: 'Progetti', exact: true }).locator('[data-page]')).toHaveCount(3);
    await page.locator('.jl-skip-link').focus();
    await page.keyboard.press('Enter');
    await expect(page.locator('#main-content')).toBeFocused();
    const trigger = page.getByTestId('support-panel-trigger');
    const originalTrigger = await trigger.elementHandle();
    for (const theme of ['light', 'dark']) {
        await page.locator('[data-page="settings"]').click();
        await expect(page.getByTestId('database-settings')).toBeVisible();
        await page.getByLabel('Tema', { exact: true }).selectOption(theme);
        await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
        expect(await page.evaluate(async () => { await document.fonts.ready; return [...document.fonts].some(font => font.family === 'Outfit' && font.status === 'loaded'); })).toBe(true);
        const contrasts = await page.locator('.settings-page .card :is(.btn-outline-secondary, .btn-outline-danger, .btn-outline-warning, .btn-outline-info):enabled').evaluateAll(elements => {
            function luminance(color) {
                const values = color.match(/[\d.]+/g).slice(0, 3).map(Number).map(value => value / 255).map(value => value <= .04045 ? value / 12.92 : ((value + .055) / 1.055) ** 2.4);
                return values[0] * .2126 + values[1] * .7152 + values[2] * .0722;
            }
            return elements.map(element => {
                let surface = element;
                while (getComputedStyle(surface).backgroundColor === 'rgba(0, 0, 0, 0)') surface = surface.parentElement;
                const foreground = luminance(getComputedStyle(element).color), background = luminance(getComputedStyle(surface).backgroundColor);
                return { text: element.textContent.trim(), foreground: getComputedStyle(element).color, background: getComputedStyle(surface).backgroundColor, ratio: (Math.max(foreground, background) + .05) / (Math.min(foreground, background) + .05) };
            });
        });
        expect(contrasts.length).toBeGreaterThan(0);
        for (const contrast of contrasts) expect(contrast.ratio, `${theme}: ${JSON.stringify(contrast)}`).toBeGreaterThanOrEqual(4.5);
        await page.locator('[data-page="team"]').click();
        if (await page.getByTestId('privacy-open').isVisible()) {
            await page.getByTestId('privacy-open').click();
            const notice = page.getByRole('dialog', { name: 'Privacy e informativa' });
            await notice.getByRole('checkbox').check();
            await notice.getByTestId('privacy-acknowledge').click();
        }
        const body = page.getByTestId('right-panel-content');
        await expect(body).toContainText('Gestione membri');
        await expect(trigger).toBeVisible();
        const bounds = await trigger.boundingBox();
        const bodyBounds = await body.boundingBox();
        expect(bodyBounds.y).toBeGreaterThanOrEqual(bounds.y + bounds.height);
        await page.screenshot({ path: `test-results/suite-${theme}.png` });
        await page.setViewportSize({ width: 1024, height: 400 });
        await expect.poll(() => body.evaluate(element => element.scrollHeight - element.clientHeight)).toBeGreaterThan(0);
        const before = await trigger.boundingBox();
        await body.evaluate(element => { element.scrollTop = element.scrollHeight; });
        expect((await trigger.boundingBox()).y).toBe(before.y);
        expect(await body.evaluate(element => element.scrollTop)).toBeGreaterThan(0);
        await trigger.focus();
        await page.keyboard.press('Enter');
        await expect(prompt(page)).toBeVisible();
        await page.keyboard.press('Escape');
        await expect(trigger).toBeFocused();
        await expect(page.locator('#context-panel')).toHaveAttribute('aria-hidden', 'false');
        await page.setViewportSize({ width: 1280, height: 800 });
        await page.locator('[data-page="connections"]').click();
        await expect(body).toContainText('Le tue connessioni');
        expect(await originalTrigger.evaluate(element => element.isConnected)).toBe(true);
    }
    await page.getByRole('button', { name: 'Nascondi pannello destro', exact: true }).click();
    await expect(page.locator('#context-panel')).toHaveAttribute('aria-hidden', 'true');
    await expect(page.getByTestId('support-sidebar-trigger')).toBeVisible();
    const collapse = navigation.locator('button[aria-controls="main-navigation-groups"]');
    await collapse.focus();
    await page.keyboard.press('Enter');
    await expect(collapse).toHaveAttribute('aria-expanded', 'false');
    await expect(destinations).toHaveCount(25);
    const settings = navigation.locator('[data-page="settings"]');
    await settings.focus();
    await page.keyboard.press('Enter');
    await expect(settings).toHaveAttribute('aria-current', 'page');
    await expect(page.getByTestId('database-settings')).toBeVisible();
    await page.getByTestId('support-sidebar-trigger').click();
    await expect(prompt(page)).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(page.getByTestId('support-sidebar-trigger')).toBeFocused();
});


test('a version update opens support once and records its version only after display', async ({ page, request }) => {
    const user = await createUser(request);
    await page.addInitScript(id => {
        const now = new Date(), month = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
        localStorage.setItem(`librepm_support_last_month:${id}`, month);
        if (localStorage.getItem('version-test-initialized') === null) {
            localStorage.setItem(`librepm_support_last_month:${id}:version`, '0.2.1');
            localStorage.setItem('version-test-initialized', 'true');
        }
    }, user.id);
    await enter(page, user);
    await expect(prompt(page)).toBeVisible();
    await expect.poll(() => page.evaluate(id => localStorage.getItem(`librepm_support_last_month:${id}:version`), user.id)).not.toBe('0.2.1');
    await page.keyboard.press('Escape');
    await page.reload();
    await expect(page.locator('[data-page="settings"]')).toBeVisible();
    await expect(prompt(page)).toHaveCount(0);
});


test('creating the first project before Dashboard does not show an empty-project notice', async ({ page, request }) => {
    const user = await createUser(request, false);
    await page.addInitScript(() => localStorage.setItem('librepm_lastPage', 'settings'));
    await enter(page, user);
    await expect(page.getByTestId('database-settings')).toBeVisible();
    await page.locator('[data-page="menu"]').click();
    await page.locator('.jl-header-actions').getByRole('button', { name: 'Nuovo progetto', exact: true }).click();
    const dialog = page.locator('.modal-content').last();
    await dialog.locator('input[type="text"]').fill('Created before first Dashboard');
    const created = page.waitForResponse(response => response.url().endsWith(`/users/${user.id}/projects`) && response.request().method() === 'POST');
    await dialog.getByRole('button', { name: 'Crea', exact: true }).click();
    expect((await created).status()).toBe(201);
    await expect(dialog).toHaveCount(0);
    await page.locator('[data-page="dashboard"]').click();
    await expect(page.locator('[data-page="dashboard"]')).toHaveAttribute('aria-current', 'page');
    await expect(page.getByRole('dialog', { name: 'Nessun progetto', exact: true })).toHaveCount(0);
    await expect(page.locator('.dashboard-page').getByText('Created before first Dashboard', { exact: true }).filter({ visible: true }).first()).toBeVisible();
});
