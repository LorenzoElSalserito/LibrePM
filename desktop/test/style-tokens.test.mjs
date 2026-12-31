import test from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const root = join(import.meta.dirname, '..');

// A token removed from the style sheets leaves no error behind: whoever used it silently loses its colour or its size.
test('ogni variabile CSS usata senza alternativa è definita', () => {
    const sources = readdirSync(join(root, 'src'), { recursive: true })
        .filter((file) => /\.(css|jsx|js)$/.test(file))
        .map((file) => [file, readFileSync(join(root, 'src', file), 'utf8')]);
    const bootstrap = readFileSync(join(root, 'node_modules/bootstrap/dist/css/bootstrap.css'), 'utf8');
    const defined = new Set();
    for (const [, text] of [...sources, ['bootstrap', bootstrap]])
        for (const [, name] of text.matchAll(/(--[\w-]+)["']?\s*:|setProperty\(["'](--[\w-]+)/g)) defined.add(name);
    const missing = sources.flatMap(([file, text]) => [...text.matchAll(/var\((--[\w-]+)\s*\)/g)]
        .filter(([, name]) => !defined.has(name)).map(([, name]) => `${file}: ${name}`));
    assert.deepEqual(missing, []);
});
