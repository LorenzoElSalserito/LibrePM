import { test, expect } from '@playwright/test';

const api = 'http://127.0.0.1:8080/api';

test('note search keeps private content isolated while the shared feed remains collaborative', async ({ page, request }) => {
    async function post(path, userId, data, expected = 201) {
        const response = await request.post(`${api}${path}`, { headers: userId ? { 'X-User-Id': userId } : {}, data });
        expect(response.status()).toBe(expected);
        return response.json();
    }
    async function note(projectId, userId, title, content) {
        return post(`/projects/${projectId}/notes`, userId, { title, content });
    }
    const stamp = Date.now();
    const alice = await post('/users', null, { username: `note-alice-${stamp}`, displayName: 'Note Alice', password: 'NoteAlice123!' });
    const bob = await post('/users', null, { username: `note-bob-${stamp}`, displayName: 'Note Bob', password: 'NoteBob123!' });
    const shared = await post(`/users/${alice.id}/projects`, alice.id, { name: 'Search isolation shared' });
    const privateProject = await post(`/users/${bob.id}/projects`, bob.id, { name: 'Search isolation private' });
    await post(`/users/${alice.id}/projects/${shared.id}/members`, alice.id, { userId: bob.id, role: 'EDITOR' }, 200);
    const marker = `isolation-${stamp}`;
    const byTitle = await note(shared.id, alice.id, `${marker} owned title`, 'Ordinary body');
    const byContent = await note(shared.id, alice.id, 'Owned content match', `Prefix ${marker.toUpperCase()} suffix`);
    const removed = await note(shared.id, alice.id, 'Removed owned match', marker);
    const foreignShared = await note(shared.id, bob.id, 'Shared colleague match', marker);
    const foreignPrivate = await note(privateProject.id, bob.id, 'Private outsider match', marker);
    expect((await request.delete(`${api}/notes/${removed.id}`, { headers: { 'X-User-Id': alice.id } })).status()).toBe(204);
    const literal = await note(shared.id, alice.id, 'Literal%_!', 'Literal symbols');
    await note(shared.id, alice.id, 'LiteralXY!', 'Not a literal match');

    await page.addInitScript(id => {
        localStorage.setItem('librepm_autologin_enabled', 'true');
        localStorage.setItem('librepm_last_user_id', id);
        localStorage.setItem('librepm_lastPage', 'notes');
        localStorage.setItem('librepm_language', 'it');
    }, alice.id);
    await page.goto('/');
    const support = page.getByRole('dialog', { name: 'Dai futuro al tuo spazio di lavoro.' });
    await expect(support).toBeVisible();
    await support.getByRole('button', { name: 'Continua a lavorare', exact: true }).click();
    await expect(support).toHaveCount(0);

    async function searchOwned(query) {
        return page.evaluate(async ({ userId, query }) => {
            const response = await fetch(`http://localhost:8080/api/notes?search=${encodeURIComponent(query)}`, { headers: { 'X-User-Id': userId } });
            return { status: response.status, notes: await response.json() };
        }, { userId: alice.id, query });
    }
    const results = await searchOwned(marker.toUpperCase());
    expect(results.status).toBe(200);
    expect(results.notes.map(item => item.id).sort()).toEqual([byTitle.id, byContent.id].sort());
    const symbols = await searchOwned('literal%_!');
    expect(symbols.status).toBe(200);
    expect(symbols.notes.map(item => item.id)).toEqual([literal.id]);

    await page.getByPlaceholder('Cerca note...').fill(marker.toUpperCase());
    const cards = page.locator('.note-card');
    await expect(cards).toHaveCount(3);
    for (const title of [byTitle.title, byContent.title, foreignShared.title]) await expect(cards.filter({ hasText: title })).toBeVisible();
    await expect(cards.filter({ hasText: foreignPrivate.title })).toHaveCount(0);
    await expect(cards.filter({ hasText: removed.title })).toHaveCount(0);
    await page.reload();
    const restored = await searchOwned(marker);
    expect(restored.status).toBe(200);
    expect(restored.notes.map(item => item.id).sort()).toEqual([byTitle.id, byContent.id].sort());
});
