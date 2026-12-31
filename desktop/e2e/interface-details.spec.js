import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

// What a person sees on every page: words in their language, one title, columns that fit, controls easy to press.
const api = 'http://127.0.0.1:8080/api';
const LOCALES = { it: 'it-IT', en: 'en-GB', de: 'de-DE', es: 'es-ES', fr: 'fr-FR', nl: 'nl-NL', pl: 'pl-PL', pt: 'pt-PT' };

async function signIn(page, request, theme = 'light') {
    const username = `dettagli${Date.now()}${Math.floor(Math.random() * 1000)}`;
    const user = await (await request.post(`${api}/users`, { data: { username, displayName: 'Ada', password: 'Dettagli123!' } })).json();
    const headers = { 'X-User-Id': user.id };
    await request.put(`${api}/settings`, { headers, data: { theme } });
    const project = await (await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Biblioteche' } })).json();
    const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    expect((await request.post(tasks, { headers, data: { title: 'Inventario', plannedStart: '2032-03-01T09:00:00', plannedFinish: '2032-03-12T17:00:00', deadline: '2020-01-02', notes: 'Una nota lunga da leggere' } })).status()).toBe(201);
    await page.addInitScript((id) => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
        localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
        if (!localStorage.getItem('librepm_language')) localStorage.setItem('librepm_language', 'it');
    }, user.id);
    return { user, headers, project };
}

const main = (page) => page.locator('#main-content');
const open = async (page, id) => {
    await page.locator(`[data-page="${id}"]`).click();
    await expect(main(page).locator('.spinner-border')).toHaveCount(0);
};
const inside = (locator) => locator.evaluateAll((nodes) => nodes.every((node) => {
    const box = node.getBoundingClientRect();
    const page = document.querySelector('#main-content').getBoundingClientRect();
    return box.left >= page.left - 1 && box.right <= page.right + 1;
}));

test('the Gantt chart is drawn in every language, with its months in that language', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request);
    await page.goto('/');
    for (const [code, locale] of Object.entries(LOCALES)) {
        await page.evaluate((value) => localStorage.setItem('librepm_language', value), code);
        await page.reload();
        await open(page, 'gantt');
        await expect(page.locator('.gantt .bar').first(), code).toBeVisible();
        const march = new Date(2032, 2, 1).toLocaleDateString(locale, { month: 'long' });
        await expect(page.locator('.gantt .upper-text', { hasText: march }).first(), code).toBeVisible();
    }
});

test('a page says its title once and fills one button only', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request);
    await page.goto('/');
    for (const id of ['inbox', 'messages', 'analytics', 'templates', 'integrations', 'sync-conflicts', 'charter', 'gantt', 'notes', 'resources']) {
        await open(page, id);
        const title = (await page.locator('header.jl-header h1').innerText()).trim();
        await expect(main(page).getByRole('heading', { name: title, exact: true }), `${id}: title repeated`).toHaveCount(0);
        expect(await main(page).locator('.btn-primary:visible').count(), `${id}: filled buttons`).toBeLessThanOrEqual(1);
        await expect(main(page).getByRole('button', { name: 'Aggiorna', exact: true }), `${id}: refresh`).not.toHaveCount(2);
    }
});

test('with the side panel open, columns follow the room left to the page', async ({ page, request }) => {
    test.setTimeout(120000);
    await signIn(page, request);
    await page.setViewportSize({ width: 1024, height: 700 });
    await page.goto('/');
    for (const id of ['charter', 'connections', 'resources', 'portfolio', 'change-control', 'stakeholders', 'finance', 'notes', 'planner']) {
        await open(page, id);
        const room = await page.evaluate(() => {
            const wide = document.scrollingElement;
            const inner = document.querySelector('#main-content');
            return { window: wide.scrollWidth - wide.clientWidth, page: inner.scrollWidth - inner.clientWidth };
        });
        expect(room, id).toEqual({ window: 0, page: 0 });
        expect(await inside(main(page).locator(':is(button, input, select):visible:not(.table-responsive *, .form-check-input)')), id).toBe(true);
    }
    await open(page, 'connections');
    const search = main(page).getByLabel('Username o email...');
    expect((await search.boundingBox()).width).toBeGreaterThan(150);
});

test('statuses, priorities and templates are written in the language of the interface', async ({ page, request }) => {
    await signIn(page, request);
    await page.goto('/');
    await open(page, 'planner');
    await main(page).getByText('Inventario').first().click();
    const dialog = page.getByRole('dialog');
    await expect(dialog.getByLabel('Stato', { exact: true }).locator('option:checked')).toHaveText('Da fare');
    expect(await dialog.getByLabel('Priorità', { exact: true }).locator('option').allInnerTexts()).toContain('Alta');
    // The Markdown toolbar too, with its shortcuts.
    await expect(dialog.getByRole('button', { name: 'Grassetto (Ctrl+B)' })).toBeVisible();
    await expect(dialog.getByRole('button', { name: /^(Add|Insert|Open|Toggle)/ })).toHaveCount(0);
    await page.keyboard.press('Escape');

    await open(page, 'templates');
    const categories = await main(page).getByLabel('Categoria').locator('option').allInnerTexts();
    expect(categories).toContain('Ricerca e sviluppo');
    expect(categories.filter((name) => /^[A-Z_ ]+$/.test(name))).toEqual([]);
    await main(page).locator('.template-card', { hasText: 'Nonprofit Grant Project' }).getByRole('button').click();
    await expect(page.getByRole('dialog').getByRole('listitem').filter({ hasText: 'attività' })).toHaveText(/^\d+ attività$/);
});

test('the Markdown editor follows the dark theme in the task editor and in the charter', async ({ page, request }) => {
    await signIn(page, request, 'dark');
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    const brightness = (locator) => locator.evaluate((node) => {
        const [r, g, b] = getComputedStyle(node).backgroundColor.match(/[\d.]+/g).map(Number);
        return (r + g + b) / 3;
    });
    await open(page, 'charter');
    await main(page).getByRole('button', { name: 'Modifica', exact: true }).nth(1).click();
    expect(await brightness(main(page).locator('.w-md-editor'))).toBeLessThan(90);
    await open(page, 'planner');
    await main(page).getByText('Inventario').first().click();
    expect(await brightness(page.getByRole('dialog').locator('.w-md-editor'))).toBeLessThan(90);
});

test('the sign-in screen stands on the blue of the start-up screen', async ({ page, request }) => {
    await signIn(page, request);
    await page.addInitScript(() => localStorage.setItem('librepm_autologin_enabled', 'false'));
    await page.goto('/');
    await expect(page.locator('.onboarding-page')).toHaveCSS('background-color', 'rgb(16, 45, 72)');
});

test('a confirmation follows the dark theme and keeps the keyboard inside', async ({ page, request }) => {
    await signIn(page, request, 'dark');
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await open(page, 'menu');
    await main(page).getByRole('button', { name: 'Azioni per Biblioteche' }).click();
    await page.locator('.dropdown-item:visible', { hasText: 'Elimina' }).click();
    const dialog = page.locator('.modal-container');
    await expect(dialog).toHaveCSS('background-color', 'rgb(25, 44, 62)');
    // Colours are measured once the layer has finished fading in.
    await expect(page.locator('.lp-confirm-layer')).toHaveCSS('opacity', '1');
    expect((await new AxeBuilder({ page }).include('.modal-container').analyze()).violations.map((item) => item.id)).toEqual([]);
    for (let press = 0; press < 4; press += 1) {
        await page.keyboard.press(press < 2 ? 'Tab' : 'Shift+Tab');
        expect(await dialog.evaluate((node) => node.contains(document.activeElement))).toBe(true);
    }
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);

    await open(page, 'settings');
    await main(page).getByRole('button', { name: 'Richiedi cancellazione dati' }).click();
    await expect(dialog.locator('.btn-danger')).toHaveText('Richiedi cancellazione dati');
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    expect(await main(page).locator('.card-header :is(h1, h2, h3, h4, h5, h6)').evaluateAll((titles) => [...new Set(titles.map((node) => getComputedStyle(node).fontSize))])).toEqual(['16px']);
});

test('while a timer runs the page keeps its whole title', async ({ page, request }) => {
    const { headers, user, project } = await signIn(page, request);
    const [task] = await (await request.get(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers })).json();
    expect((await request.post(`${api}/users/${user.id}/focus-sessions/tasks/${task.id}/start`, { headers })).ok()).toBe(true);
    for (const width of [1280, 1100, 1024]) {
        await page.setViewportSize({ width, height: 800 });
        await page.goto('/');
        await expect(page.getByTestId('running-timer')).toBeVisible();
        for (const id of ['calendar', 'time-tracking']) {
            await open(page, id);
            expect(await page.locator('.jl-header h1').evaluate((node) => node.scrollWidth <= node.clientWidth), `${id} at ${width}`).toBe(true);
        }
    }
});

test('the days of the calendar are written in the order of the language', async ({ page, request }) => {
    await signIn(page, request);
    await page.goto('/');
    await open(page, 'calendar');
    const label = main(page).locator('.rbc-toolbar-label');
    await main(page).getByRole('button', { name: 'Giorno', exact: true }).click();
    await expect(label).toHaveText(new Date().toLocaleDateString('it-IT', { weekday: 'long', day: 'numeric', month: 'long' }));
    await main(page).getByRole('button', { name: 'Settimana', exact: true }).click();
    await expect(label).toHaveText(/^\d{1,2} [a-z]+ \d{4} – \d{1,2} [a-z]+ \d{4}$/);
});

test('the calendar of a date field speaks the language of the interface and follows the theme', async ({ page, request }) => {
    await signIn(page, request, 'dark');
    await page.goto('/');
    await open(page, 'planner');
    await main(page).getByText('Inventario').first().click();
    const editor = page.getByRole('dialog').first();
    await editor.locator('#task-deadline').click();
    const popup = page.getByRole('dialog', { name: 'Scegli una data' });
    await expect(popup).toContainText('gennaio 2020');
    await expect(popup.locator('.react-datepicker__day-name').first()).toHaveText(/^lu/i);
    await popup.getByRole('button', { name: 'Mese successivo' }).click();
    await expect(popup).toContainText('febbraio 2020');
    expect(await popup.evaluate((node) => getComputedStyle(node).backgroundColor)).toBe('rgb(25, 44, 62)');
    expect((await new AxeBuilder({ page }).include('.react-datepicker').analyze()).violations.map((item) => item.id)).toEqual([]);
    await popup.getByRole('option', { name: /14 febbraio 2020/ }).click();
    await expect(editor.locator('#task-deadline')).toHaveValue('14/02/2020');
    await editor.getByRole('button', { name: 'Cancella data' }).first().click();
    await expect(editor.locator('#task-deadline')).toHaveValue('');
});

test('a checkbox answers over 24 px, and the new note dialog keeps and gives back the focus', async ({ page, request }) => {
    await signIn(page, request);
    await page.goto('/');
    await open(page, 'planner');
    const box = main(page).locator('.form-check-input').first();
    const area = await box.evaluate((node) => {
        node.scrollIntoView({ block: 'center' });
        const { left, top, width, height } = node.getBoundingClientRect();
        const x = left + width / 2, y = top + height / 2;
        return [[-11, 0], [11, 0], [0, -11], [0, 11]].every(([dx, dy]) => document.elementFromPoint(x + dx, y + dy) === node);
    });
    expect(area).toBe(true);

    await open(page, 'notes');
    const opener = page.getByRole('button', { name: 'Nuova nota' });
    await opener.click();
    const dialog = page.getByRole('dialog', { name: 'Nuova nota' });
    await expect(dialog.getByLabel('Titolo', { exact: true })).toBeFocused();
    for (let step = 0; step < 8; step += 1) await page.keyboard.press('Tab');
    expect(await dialog.evaluate((node) => node.contains(document.activeElement))).toBe(true);
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
    await expect(opener).toBeFocused();
});

test('the Gantt chart opens on today and its button goes back there in every view', async ({ page, request }) => {
    const { user, headers, project } = await signIn(page, request);
    const day = (offset) => new Date(Date.now() + offset * 86400000).toISOString().slice(0, 10);
    const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    await request.post(tasks, { headers, data: { title: 'In corso', plannedStart: `${day(-120)}T09:00:00`, plannedFinish: `${day(120)}T17:00:00` } });
    await page.goto('/');
    await open(page, 'gantt');
    const scroller = page.locator('.gantt-outer .gantt-container .gantt-container');
    const shown = () => scroller.evaluate((node) => {
        const [area, today] = [node, node.querySelector('.today-highlight')].map((item) => item.getBoundingClientRect());
        return today.left >= area.left && today.right <= area.right;
    });
    for (const view of ['Settimana', 'Mese', 'Giorno']) {
        await page.getByRole('button', { name: view, exact: true }).click();
        await expect.poll(shown, view).toBe(true);
        await scroller.evaluate((node) => node.scrollTo({ left: 0, behavior: 'instant' }));
        await expect.poll(shown, `${view}: moved away`).toBe(false);
        await page.getByRole('button', { name: 'Oggi', exact: true }).click();
        await expect.poll(shown, `${view}: Oggi`).toBe(true);
    }
});

test('the Gantt chart opens on today with reduced motion too, on dates that start before the edge of the window', async ({ page, request }) => {
    const { user, headers, project } = await signIn(page, request);
    const day = (offset) => new Date(Date.now() + offset * 86400000).toISOString().slice(0, 10);
    const tasks = `${api}/users/${user.id}/projects/${project.id}/tasks`;
    for (const [title, start, finish] of [['Sito provvisorio', -15, -10], ['Accordo', -7, -2], ['Inaugurazione', 40, 45]])
        await request.post(tasks, { headers, data: { title, plannedStart: `${day(start)}T09:00:00Z`, plannedFinish: `${day(finish)}T17:00:00Z` } });
    const scroller = page.locator('.gantt-outer .gantt-container .gantt-container');
    const daysOff = page.locator('.gantt .non-working-day');
    const middle = () => scroller.evaluate((node) => {
        const [area, today] = [node, node.querySelector('.today-highlight')].map((item) => item.getBoundingClientRect());
        return Math.round(Math.abs(today.left + today.width / 2 - area.left - area.width / 2));
    });
    for (const reducedMotion of ['no-preference', 'reduce']) {
        await page.emulateMedia({ reducedMotion });
        await page.goto('/');
        for (const visit of ['first visit', 'second visit']) {
            await open(page, 'dashboard');
            await open(page, 'gantt');
            await expect(scroller).toBeVisible();
            await page.waitForTimeout(600);
            expect(await middle(), `${reducedMotion}, ${visit}`).toBeLessThan(60);
            // The chart goes on until 2032: the days off are there to its end.
            await expect(daysOff.first()).toBeAttached();
            expect(await daysOff.last().getAttribute('data-date'), `${reducedMotion}, ${visit}`).toMatch(/^2032-/);
        }
    }
});

test('the templates that come with LibrePM describe themselves in the language of the interface, inside their card', async ({ page, request }) => {
    await signIn(page, request);
    await page.goto('/');
    await page.evaluate(() => localStorage.setItem('librepm_language', 'de'));
    await page.reload();
    await open(page, 'templates');
    const card = main(page).locator('.template-card', { hasText: 'Event Marketing Timeline' });
    await expect(card).toContainText('Planung von Marketingveranstaltungen');
    const spills = await main(page).locator('.template-card').evaluateAll((cards) => cards.filter((node) => {
        const box = node.getBoundingClientRect();
        return [...node.querySelectorAll('*')].some((item) => item.getBoundingClientRect().right > box.right + 1);
    }).length);
    expect(spills).toBe(0);
    await card.click();
    await expect(page.getByRole('dialog')).toContainText('Marketingleitung, Veranstaltungsplanung und Kreativteams');
    await expect(page.getByLabel('Beschreibung')).toHaveValue(/Planung von Marketingveranstaltungen/);
});

test('the commands of a card or a row open above everything else, whole, and answer to the keyboard', async ({ page, request }) => {
    const { user, headers, project } = await signIn(page, request);
    const added = await request.post(`${api}/users/${user.id}/projects`, { headers, data: { name: 'Sale studio' } });
    expect(added.status()).toBe(201);
    // Cards in both projects: either may be the one open at the start.
    for (const { id } of [project, await added.json()]) for (const title of ['Prima', 'Seconda', 'Terza', 'Quarta']) {
        expect((await request.post(`${api}/users/${user.id}/projects/${id}/tasks`, { headers, data: { title } })).status()).toBe(201);
    }
    await page.setViewportSize({ width: 1024, height: 640 });
    await page.goto('/');
    for (const [id, row, name] of [['kanban', '.kanban-card', 'Azioni'], ['planner', '.planner-page .list-group-item', 'Azioni'], ['menu', '[data-testid="project-card"]', /^Azioni per/]]) {
        await open(page, id);
        const first = page.locator(row).first();
        const button = first.getByRole('button', { name });
        const list = first.locator('.jl-action-menu');
        await button.click();
        await expect(button).toHaveAttribute('aria-expanded', 'true');
        const covered = () => list.locator('.dropdown-item').evaluateAll((items) => items.filter((item) => {
            const { left, right, top, bottom } = item.getBoundingClientRect();
            return !item.contains(document.elementFromPoint((left + right) / 2, (top + bottom) / 2));
        }).map((item) => item.textContent.trim()));
        await expect.poll(covered, id).toEqual([]);
        await page.mouse.click(5, 635);
        await expect(list).toBeHidden();

        await button.focus();
        await page.keyboard.press('Enter');
        const items = list.locator('.dropdown-item');
        await expect(items.first()).toBeFocused();
        await page.keyboard.press('ArrowUp');
        await expect(items.last()).toBeFocused();
        await page.keyboard.press('ArrowDown');
        await expect(items.first()).toBeFocused();
        await page.keyboard.press('Escape');
        await expect(list).toBeHidden();
        await expect(button).toBeFocused();
    }

    // Inside a dialog Esc closes the list alone.
    await open(page, 'kanban');
    await page.locator('.kanban-card').first().getByRole('button', { name: 'Azioni' }).click();
    await page.locator('.jl-action-menu:popover-open .dropdown-item').first().click();
    const dialog = page.getByRole('dialog');
    await dialog.getByRole('button', { name: 'Richiedi revisione' }).click();
    await expect(dialog.locator('.jl-action-menu')).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog.locator('.jl-action-menu')).toBeHidden();
    await expect(dialog).toBeVisible();
});

test('a note keeps its title readable, and its panels open whole in a narrow window too', async ({ page, request }) => {
    const { headers, project } = await signIn(page, request);
    const title = 'Trattativa con la biblioteca';
    expect((await request.post(`${api}/projects/${project.id}/notes`, { headers, data: { title, content: 'Prima stesura' } })).status()).toBe(201);
    await page.goto('/');
    await open(page, 'notes');
    await main(page).getByText(title).first().click();
    const field = main(page).getByRole('textbox', { name: 'Titolo' });
    for (const width of [1280, 1024, 720]) {
        await page.setViewportSize({ width, height: 720 });
        await expect.poll(() => field.evaluate((node) => node.scrollWidth <= node.clientWidth), `title at ${width}`).toBe(true);
        for (const [name, panel] of [['Tutti nel progetto', '.note-audience-panel'], ['Menziona', '.mention-popover']]) {
            const button = main(page).getByRole('button', { name, exact: true });
            await button.click();
            await expect.poll(() => inside(main(page).locator(panel)), `${name} at ${width}`).toBe(true);
            await button.click();
            await expect(main(page).locator(panel)).toHaveCount(0);
        }
    }
});

test('the profile menu follows the keyboard and gives the focus back', async ({ page, request }) => {
    await signIn(page, request);
    await page.goto('/');
    const button = page.locator('.profile-avatar');
    await expect(button).toHaveAccessibleName('Ada, AD');
    await button.focus();
    await page.keyboard.press('ArrowUp');
    const items = page.getByRole('menu', { name: 'Ada' }).getByRole('menuitem');
    await expect(items.last()).toBeFocused();
    await page.keyboard.press('ArrowDown');
    await expect(items.first()).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(items).toHaveCount(0);
    await expect(button).toBeFocused();
    await page.keyboard.press('Enter');
    await expect(items.first()).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(items).toHaveCount(0);
    await button.click();
    await items.filter({ hasText: 'Impostazioni' }).click();
    await expect(page.locator('[data-page="settings"]')).toHaveAttribute('aria-current', 'page');
});

test('the language chosen on this computer stays when Settings opens, and after a restart', async ({ page, request }) => {
    const { headers } = await signIn(page, request);
    const html = page.locator('html');
    await page.goto('/');
    await page.evaluate(() => localStorage.setItem('librepm_language', 'de')); // as the sign-in screen does
    await page.reload();
    await open(page, 'settings');
    const field = page.locator('#appearance-language');
    await expect(field).toHaveValue('de');
    await expect(html).toHaveAttribute('lang', 'de');
    await field.selectOption('fr');
    const saved = page.waitForResponse((response) => response.url().endsWith('/settings') && response.request().method() === 'PUT');
    await main(page).getByRole('button', { name: 'Enregistrer les modifications' }).click();
    await saved;
    await page.reload();
    await expect(html).toHaveAttribute('lang', 'fr');
    await expect(page.locator('[data-page="settings"]')).toContainText('Paramètres');

    // Another computer, where nobody has chosen yet: the language saved for the person.
    expect((await request.put(`${api}/settings`, { headers, data: { language: 'es' } })).ok()).toBe(true);
    await page.addInitScript(() => localStorage.removeItem('librepm_language'));
    await page.reload();
    await expect(html).toHaveAttribute('lang', 'es');
});

test('no control of a page is cut or left without words, whatever the room', async ({ page, request }) => {
    const { user, headers, project } = await signIn(page, request, 'dark');
    const today = new Date().toISOString().slice(0, 10);
    expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Oggi in sede', plannedStart: `${today}T09:00:00`, plannedFinish: `${today}T17:00:00` } })).status()).toBe(201);
    await page.setViewportSize({ width: 1024, height: 700 });
    await page.goto('/');
    await open(page, 'team');
    const privacy = page.getByTestId('privacy-reopen');
    expect(await privacy.evaluate((node) => node.scrollWidth <= node.clientWidth && node.clientHeight < 48)).toBe(true);

    await open(page, 'calendar');
    await page.getByRole('button', { name: 'Altre azioni' }).click();
    const refresh = page.locator('.jl-action-popover').getByRole('button', { name: 'Aggiorna' });
    expect(await refresh.evaluate((node) => getComputedStyle(node, '::after').content)).toBe('"Aggiorna"');
    await page.keyboard.press('Escape');

    // The lines and the text of the calendar come from the theme, not from the library.
    const [line, border, size] = await page.locator('.rbc-month-view').evaluate((node) => {
        const probe = document.createElement('i');
        probe.style.color = 'var(--jl-border-color)';
        node.append(probe);
        const values = [getComputedStyle(node.querySelectorAll('.rbc-day-bg')[1]).borderLeftColor, getComputedStyle(probe).color, getComputedStyle(node.querySelector('.rbc-header')).fontSize];
        probe.remove();
        return values;
    });
    expect(line).toBe(border);
    expect(size).toBe('13px');
    const event = page.locator('.rbc-event', { hasText: 'Oggi in sede' });
    await page.keyboard.press('Tab');
    await event.focus();
    expect(await event.evaluate((node) => getComputedStyle(node).outlineStyle)).toBe('solid');
});

test('the events of the calendar open with the keyboard in every view', async ({ page, request }) => {
    const { user, headers, project } = await signIn(page, request, 'light');
    const today = new Date().toISOString().slice(0, 10);
    const plan = async (title) => expect((await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title, plannedStart: `${today}T09:00:00`, plannedFinish: `${today}T17:00:00` } })).status()).toBe(201);
    await plan('Oggi in sede');
    await page.goto('/');
    await open(page, 'calendar');
    for (const [view, key] of [['Mese', 'Enter'], ['Settimana', ' '], ['Giorno', 'Enter'], ['Agenda', 'Enter']]) {
        await page.locator('.rbc-toolbar').getByRole('button', { name: view, exact: true }).click();
        const details = page.locator('.jl-rightpanel').getByText('Oggi in sede');
        await expect(details).toHaveCount(0);
        await page.locator('.rbc-calendar').getByRole('button', { name: /Oggi in sede/ }).first().press(key);
        await expect(details.first()).toBeVisible();
        const { violations } = await new AxeBuilder({ page }).include('.rbc-calendar').withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).analyze();
        expect(violations.map((v) => `${v.id}: ${v.nodes[0].target}`), view).toEqual([]);
        if (view === 'Settimana') {
            const covered = await page.locator('.rbc-calendar .rbc-header button').evaluateAll((days) => days.filter((day) => {
                const box = day.getBoundingClientRect();
                return [box.top + 2, box.bottom - 2].some((y) => !day.contains(document.elementFromPoint(box.left + box.width / 2, y)));
            }).map((day) => day.textContent));
            expect(covered, 'names of the days under something else').toEqual([]);
            await expect(page.locator('.rbc-time-content')).toHaveJSProperty('tabIndex', 0);
            expect(await page.locator('.rbc-time-content').evaluate((node) => node.scrollTop)).toBeGreaterThan(0);
        }
        await page.locator('[data-page="planner"]').click();
        await open(page, 'calendar');
    }
    // In a narrow window the panel with the details is closed: choosing an event opens it.
    await page.setViewportSize({ width: 1000, height: 700 });
    await expect(page.locator('.jl-rightpanel')).toHaveClass(/closed/);
    await page.locator('.rbc-calendar').getByRole('button', { name: /Oggi in sede/ }).first().click();
    await expect(page.locator('.jl-rightpanel').getByText('Oggi in sede').first()).toBeInViewport();
    // A day with more events than fit: the others are behind a button, which has its place in the table too.
    for (let i = 1; i <= 6; i++) await plan(`Altro impegno ${i}`);
    await page.setViewportSize({ width: 1280, height: 720 });
    await page.reload();
    await open(page, 'calendar');
    const more = page.locator('.rbc-show-more').first();
    await expect(more).toBeVisible();
    const crowded = await new AxeBuilder({ page }).include('.rbc-calendar').withTags(['wcag2a', 'wcag2aa']).analyze();
    expect(crowded.violations.map((v) => `${v.id}: ${v.nodes[0].target}`)).toEqual([]);
    await more.click();
    await page.locator('.rbc-overlay').getByRole('button', { name: /Altro impegno 6/ }).press('Enter');
    await expect(page.locator('.jl-rightpanel').getByText('Altro impegno 6').first()).toBeVisible();
});

for (const theme of ['light', 'dark']) {
    test(`the notes of a task are readable and their commands easy to press, in the ${theme} theme`, async ({ page, request }) => {
        const { user, headers, project } = await signIn(page, request, theme);
        const task = await (await request.post(`${api}/users/${user.id}/projects/${project.id}/tasks`, { headers, data: { title: 'Da discutere', notes: '' } })).json();
        expect((await request.post(`${api}/tasks/${task.id}/notes`, { headers, data: { content: 'Ho chiamato il fornitore.' } })).ok()).toBe(true);
        await page.goto('/');
        await open(page, 'planner');
        await main(page).getByText('Da discutere', { exact: true }).first().click();
        const dialog = page.locator('.modal-content').last();
        await dialog.getByRole('button', { name: /Note & discussione/ }).click();
        await expect(dialog.getByText('Ho chiamato il fornitore.')).toBeVisible();
        const edit = await dialog.getByRole('button', { name: 'Modifica', exact: true }).boundingBox();
        expect(Math.min(edit.width, edit.height)).toBeGreaterThanOrEqual(32);
        const results = await new AxeBuilder({ page }).include('.modal-content').withRules(['color-contrast']).analyze();
        expect(results.violations.flatMap((violation) => violation.nodes.map((node) => node.html))).toEqual([]);
    });
}
