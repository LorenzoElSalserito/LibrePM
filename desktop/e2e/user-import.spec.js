import { test, expect } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';

const api = 'http://127.0.0.1:8080/api';
const TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

function seed({ id, theme }) {
    localStorage.setItem('librepm_autologin_enabled', 'true');
    localStorage.setItem('librepm_last_user_id', id);
    localStorage.setItem('librepm_lastPage', 'integrations');
    localStorage.setItem('librepm_language', 'it');
    localStorage.setItem('librepm_theme', theme);
    localStorage.setItem(`librepm_support_last_month:${id}`, new Date().toISOString().slice(0, 7));
    localStorage.setItem(`librepm_privacy_notice_ack_${id}`, new Date().toISOString());
}

const axe = async (page) => {
    const result = await new AxeBuilder({ page }).include('[data-testid="user-import"]').withTags(TAGS).analyze();
    expect(result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)).toEqual([]);
};

const csv = (lines) => ({
    name: 'soci.csv', mimeType: 'text/csv',
    buffer: Buffer.from(['username;displayName;email;active;accountType', 'Username;Nome visualizzato;Email;Attivo (SI/NO);Tipo account', ...lines].join('\n')),
});

const allUsers = async (request) => (await (await request.get(`${api}/users?onlyActive=false`)).json()).length;

for (const theme of ['light', 'dark']) {
    test(`${theme}: a members sheet is previewed, corrected and imported once; a cancelled import writes nothing`, async ({ page, request }) => {
        test.setTimeout(120000);
        const p = `soci${Date.now()}${Math.floor(Math.random() * 1000)}`;
        const admin = await (await request.post(`${api}/users`, { data: { username: `${p}.admin`, displayName: 'Segreteria', password: 'Segreteria12345!' } })).json();
        await request.put(`${api}/settings`, { headers: { 'X-User-Id': admin.id }, data: { theme } });
        await page.addInitScript(seed, { id: admin.id, theme });
        await page.goto('/');
        await expect(page.locator('[data-page="integrations"]')).toHaveAttribute('aria-current', 'page');
        const card = page.getByTestId('user-import');
        await expect(card.getByRole('heading', { name: 'Utenti da foglio di calcolo' })).toBeVisible();
        await axe(page);

        // The template: ODS first, a spreadsheet that LibreOffice opens.
        const [download] = await Promise.all([page.waitForEvent('download'), card.getByRole('button', { name: 'Modello ODS' }).click()]);
        expect(download.suggestedFilename()).toBe('LibrePM-utenti.ods');

        const before = await allUsers(request);
        await card.getByLabel('Carica il file compilato').setInputFiles(csv([
            `${p}.anna;Anna Verdi;${p}.anna@example.org;SI;PLACEHOLDER`,
            `${p}.bruno;Bruno Neri;;SI;UTENTE_DA_ATTIVARE`,
            'ab;Nome corto;;SI;PLACEHOLDER',
            `${p}.carla;Carla;${p}.stessa@example.org;SI;PLACEHOLDER`,
            `${p}.dario;Dario;${p}.stessa@example.org;NO;PLACEHOLDER`,
        ]));
        const preview = card.getByTestId('user-import-preview');
        await expect(preview).toContainText('5 righe');
        await expect(preview).toContainText('3 righe con problemi');
        await expect(card.getByLabel('Mostra solo le righe da sistemare')).toBeChecked();
        await expect(card.getByTestId('user-import-row')).toHaveCount(3);
        const short = card.getByTestId('user-import-row').filter({ hasText: 'Riga 5' });
        await expect(short).toContainText('Il nome utente deve avere da 3 a 50 caratteri.');
        await expect(card.getByTestId('user-import-row').filter({ hasText: 'Riga 6' })).toContainText('La stessa email compare in più righe del file.');
        await expect(card.getByTestId('user-import-submit')).toBeDisabled();
        expect(await allUsers(request)).toBe(before);
        await axe(page);

        // Corrected in place, checked again, the remaining rows with problems left out, then imported.
        await short.getByLabel('Nome utente').fill(`${p}.corto`);
        await expect(short).toContainText('Modificata');
        await card.getByRole('button', { name: 'Ricontrolla le righe' }).click();
        await expect(preview).toContainText('2 righe con problemi');
        await card.getByRole('button', { name: 'Escludi 2 righe con problemi' }).click();
        await card.getByLabel('Mostra solo le righe da sistemare').uncheck();
        await expect(card.getByTestId('user-import-row')).toHaveCount(3);
        await card.getByRole('button', { name: 'Importa 3 utenti' }).click();
        const result = card.getByTestId('user-import-result');
        await expect(result).toContainText('Importati 3 utenti');
        await expect(result).toContainText(`${p}.bruno`);
        await expect(result).toContainText('Da attivare');
        expect(await allUsers(request)).toBe(before + 3);
        await axe(page);

        // Profiles to activate and placeholders are not offered at sign-in.
        const profiles = (await (await request.get(`${api}/bootstrap`)).json()).users.map((u) => u.username);
        expect(profiles).not.toContain(`${p}.bruno`);
        expect(profiles).not.toContain(`${p}.anna`);

        // A username taken between preview and import: nothing is written, the row says why; cancelling leaves nothing.
        await card.getByLabel('Carica il file compilato').setInputFiles(csv([`${p}.tardi;Arrivato tardi;;SI;PLACEHOLDER`, `${p}.ultimo;Ultimo;;SI;PLACEHOLDER`]));
        await expect(card.getByTestId('user-import-submit')).toBeEnabled();
        await request.post(`${api}/users`, { data: { username: `${p}.tardi`, displayName: 'Già registrato', password: 'Registrato12345!' } });
        await card.getByTestId('user-import-submit').click();
        await expect(page.getByText('Alcune righe non sono più valide: non è stato importato nessun utente. Correggile e riprova.')).toBeVisible();
        await expect(card.getByTestId('user-import-row').filter({ hasText: 'Riga 3' })).toContainText('Esiste già un profilo con questo nome utente.');
        await card.getByRole('button', { name: 'Annulla' }).click();
        await expect(card.getByTestId('user-import-preview')).toHaveCount(0);
        expect(await allUsers(request)).toBe(before + 4);

        // Two rows with the same email: leaving one out asks to check the other again before importing.
        const twins = `gemelli.${p}@example.org`;
        await card.getByLabel('Carica il file compilato').setInputFiles(csv([`${p}.gemello;Gemello;${twins};SI;PLACEHOLDER`, `${p}.gemella;Gemella;${twins};SI;PLACEHOLDER`]));
        await expect(card.getByTestId('user-import-submit')).toBeDisabled();
        await card.getByRole('button', { name: 'Escludi la riga 4' }).click();
        await expect(card.getByTestId('user-import-row').filter({ hasText: 'Riga 3' })).toContainText('Modificata');
        await expect(card.getByText('Hai modificato delle righe: ricontrollale prima di importare.')).toBeVisible();
        await expect(card.getByTestId('user-import-submit')).toBeDisabled();
        await card.getByRole('button', { name: 'Ricontrolla le righe' }).click();
        await card.getByTestId('user-import-submit').click();
        await expect(card.getByTestId('user-import-result')).toContainText('Importato 1 utente');
        expect(await allUsers(request)).toBe(before + 5);
    });
}
