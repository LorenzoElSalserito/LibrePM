import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

const read = (rel) => readFileSync(new URL(rel, import.meta.url), "utf8");

test("Outfit is the bundled interface typeface, with no network source", () => {
    const tokens = read("../src/styles/tokens.css");
    assert.match(tokens, /--font-family-sans:\s*"Outfit",/);
    const faces = tokens.match(/@font-face\s*\{[^}]*\}/g) ?? [];
    assert.equal(faces.length, 2, "latin and latin-ext subsets");
    for (const face of faces) {
        assert.match(face, /font-family:\s*"Outfit"/);
        assert.match(face, /font-weight:\s*100 900/);
        assert.match(face, /font-display:\s*swap/);
        assert.doesNotMatch(face, /https?:/);
        for (const [, file] of face.matchAll(/url\("\.\.\/assets\/fonts\/outfit\/([^"]+)"\)/g)) {
            assert.ok(existsSync(new URL(`../src/assets/fonts/outfit/${file}`, import.meta.url)), file);
        }
    }
    assert.doesNotMatch(tokens, /Noto Sans|NotoSans/);
});

test("The OFL license ships with the font and in the packages", () => {
    assert.match(read("../src/assets/fonts/outfit/OFL.txt"), /SIL Open Font License, Version 1\.1/);
    const build = JSON.parse(read("../package.json")).build;
    assert.ok(build.files.includes("src/assets/fonts/**/*"));
    assert.ok(build.extraResources.some((r) => r.from === "src/assets/fonts/outfit" && r.to === "licenses/outfit" && r.filter.includes("OFL.txt")));
});
