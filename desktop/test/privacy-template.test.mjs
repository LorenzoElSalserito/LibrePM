import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

test('distributed privacy ODT matches the shared suite template and its reproducible generator', t => {
    const desktop = fileURLToPath(new URL('../', import.meta.url));
    const directory = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-privacy-template-'));
    t.after(() => fs.rmSync(directory, { recursive: true, force: true }));
    const output = path.join(directory, 'privacy.odt');
    const result = spawnSync('python3', [path.join(desktop, 'scripts/privacy-template/build_privacy_template.py'), output], { encoding: 'utf8' });
    assert.equal(result.status, 0, result.stderr);
    const asset = fs.readFileSync(path.join(desktop, 'public/templates/informativa-privacy-modello.odt'));
    assert.equal(createHash('sha256').update(asset).digest('hex'), '4477ef67fb6979a2e049ec4bdfeae87bde0a2d3cb9ca5866da20f063b00bf474');
    assert.deepEqual(fs.readFileSync(output), asset);
});
