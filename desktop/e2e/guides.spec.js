import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

test('all 42 guide chapters load, keep professional headings and document support', async ({ page, request }) => {
    test.setTimeout(120000);
    const response = await request.post(`${api}/users`, { data: { username: `guides${Date.now()}`, displayName: 'Guide reader', password: 'Guides123!' } });
    expect(response.status()).toBe(201);
    const user = await response.json();
    const project = await request.post(`${api}/users/${user.id}/projects`, { data: { name: 'Guide verification' } });
    expect(project.status()).toBe(201);
    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_language', 'it');
    }, user.id);
    await page.goto('/');
    await page.locator('[data-page="guides"]').click();
    const language = page.getByLabel('Lingua della guida');
    const chapter = page.getByLabel('Capitolo della guida');
    const content = page.getByTestId('guide-content');
    await expect(chapter.locator('option')).toHaveCount(21);
    const chapters = await chapter.locator('option').evaluateAll(options => options.map(option => option.value));
    expect(chapters).toHaveLength(21);
    for (const lang of ['it', 'en']) {
        await language.selectOption(lang);
        for (const [index, value] of chapters.entries()) {
            await chapter.selectOption(value);
            await expect(content.getByRole('heading', { level: 2 })).toHaveText(new RegExp(`^${lang === 'it' ? 'Capitolo' : 'Chapter'} ${index + 1}:`));
            await expect(content.locator('h3').first()).toBeVisible();
            await expect(page.locator('h1')).toHaveCount(1);
            const text = await content.innerText();
            expect(text).not.toMatch(/[\u{1F000}-\u{1FAFF}\u2139\u2600-\u27bf]|\ufe0f/u);
            if (index === 11) {
                await expect(content).toContainText('ODS');
                await expect(content).toContainText('XLSX');
                await expect(content).toContainText('members');
                await expect(content).toContainText('examples');
                await expect(content).toContainText(lang === 'it' ? 'non sono ancora disponibili' : 'not available yet');
                await expect(content).toContainText('socio.demo01');
                await expect(content).toContainText(lang === 'it' ? 'solo fallback' : 'fallback only');
                await expect(content).toContainText(lang === 'it' ? 'non è una migrazione' : 'is not a migration');
                await expect(content).toContainText(lang === 'it' ? 'non caricano questo formato utenti' : 'do not load this user format');
            }
            if (index === 5 || index === 12) await expect(content).toContainText(lang === 'it' ? 'Privacy e informativa' : 'Privacy notice');
            if (index === 12) {
                await expect(content).toContainText(lang === 'it' ? 'Sostegno al progetto' : 'Project support');
                await expect(content).toContainText(lang === 'it' ? '10 € — Suggerito' : '10 € — Suggested');
                await expect(content).toContainText('25 €');
                await expect(content).toContainText('50 €');
            }
        }
    }
    // Rapid choices must never let a previous dynamic import replace the last selection.
    await language.selectOption('it');
    await chapter.selectOption(chapters[1]);
    await language.selectOption('en');
    await chapter.selectOption(chapters[20]);
    await expect(content.getByRole('heading', { level: 2 })).toHaveText(/^Chapter 21:/);
    await page.waitForTimeout(300);
    await expect(content.getByRole('heading', { level: 2 })).toHaveText(/^Chapter 21:/);
});
