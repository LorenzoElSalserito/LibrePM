import assert from 'node:assert/strict';
import test from 'node:test';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { storageLabel } from '../src/utils/workspace-status.js';

test('storage labels never infer local data from localhost alone', () => {
    assert.equal(storageLabel('mariadb', 'http://127.0.0.1:8080/api'), 'Shared or remote database');
    assert.equal(storageLabel('sqlite', 'https://remote.example/api'), 'Shared or remote database');
    for (const host of ['localhost', '127.0.0.1', '127.0.0.2', '[::1]']) assert.equal(storageLabel('sqlite', `http://${host}:8080/api`), 'Local database');
    for (const engine of [null, undefined, 'unknown', {}, 1]) assert.equal(storageLabel(engine, 'http://localhost/api'), 'Storage status unavailable');
    assert.equal(storageLabel('sqlite', null), 'Storage status unavailable');
    assert.equal(storageLabel('sqlite', 'invalid'), 'Storage status unavailable');
});

test('E2E gate rejects missing statistics, skipped/flaky tests and global errors', () => {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'librepm-report-'));
    try {
        fs.mkdirSync(path.join(root, 'scripts'));
        fs.mkdirSync(path.join(root, 'test-results'));
        const script = path.join(root, 'scripts', 'check-e2e-report.cjs');
        fs.copyFileSync(new URL('../scripts/check-e2e-report.cjs', import.meta.url), script);
        const valid = { stats: { expected: 1, skipped: 0, unexpected: 0, flaky: 0 }, errors: [] };
        const run = report => {
            fs.writeFileSync(path.join(root, 'test-results/e2e-results.json'), JSON.stringify(report));
            return spawnSync(process.execPath, [script], { encoding: 'utf8' });
        };
        assert.equal(run(valid).status, 0);
        for (const stats of [{}, { ...valid.stats, expected: 0 }, { ...valid.stats, expected: '1' }, { ...valid.stats, skipped: 1 }, { ...valid.stats, unexpected: 1 }, { ...valid.stats, flaky: 1 }]) assert.equal(run({ stats, errors: [] }).status, 1);
        assert.equal(run({ ...valid, errors: [{ message: 'global error' }] }).status, 1);
    } finally { fs.rmSync(root, { recursive: true, force: true }); }
});
