import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { parseDeepLink, findDeepLink } = require('../electron/deep-link.cjs');

test('suite links open a known type and a safe id', () => {
    assert.deepEqual(parseDeepLink('librepm://open/project/3f2a-77'), { type: 'project', id: '3f2a-77' });
    assert.deepEqual(parseDeepLink('librepm://open/task/A1'), { type: 'task', id: 'A1' });
    assert.deepEqual(parseDeepLink('librepm://open/evidence_pack/9'), { type: 'evidence_pack', id: '9' });
    // "home": the link without type and id only brings LibrePM up.
    assert.deepEqual(parseDeepLink('librepm://open'), { type: 'home', id: null });
    assert.deepEqual(parseDeepLink('librepm://open/'), { type: 'home', id: null });
    // Query strings and fragments are never honoured, only ignored.
    assert.deepEqual(parseDeepLink('librepm://open/task/A1?delete=1#x'), { type: 'task', id: 'A1' });
});

test('anything outside the closed list is rejected', () => {
    for (const raw of [
        'associago://open/member/42', 'librepm://open/member/42', 'librepm://open/project', 'librepm://open/home/1', 'librepm://open//1', 'librepm://', 'librepm:open', 'librepm://open/project/1/2',
        'librepm://delete/project/1', 'librepm://open/project/..%2F..', 'librepm://open/project/a_b', 'librepm://open/project/' + 'a'.repeat(65),
        'librepm://user:pw@open/project/1', 'librepm://open:8080/project/1', 'https://open/project/1', 'not a url', '', null, 42,
    ]) {
        assert.equal(parseDeepLink(raw), null, String(raw));
    }
});

test('the link is found among command-line arguments', () => {
    assert.equal(findDeepLink(['/opt/LibrePM/librepm', '--no-sandbox', 'librepm://open/task/7']), 'librepm://open/task/7');
    assert.equal(findDeepLink(['/opt/LibrePM/librepm']), null);
    assert.equal(findDeepLink(undefined), null);
});
