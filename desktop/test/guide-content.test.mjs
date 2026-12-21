import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";

const root = path.resolve(import.meta.dirname, "../src/docs");
const decorations = /[\u{1F000}-\u{1FAFF}\u2139\u2300-\u23ff\u2600-\u27bf]|\ufe0e|\ufe0f|\u200d|\u20e3/u;

test("the user guide has 21 complete professional chapters per language", () => {
    for (const language of ["it", "en"]) {
        const files = fs.readdirSync(path.join(root, language)).filter(file => file.endsWith(".md")).sort();
        assert.equal(files.length, 21, language);
        for (const [index, file] of files.entries()) {
            const markdown = fs.readFileSync(path.join(root, language, file), "utf8");
            const prose = markdown.replace(/^```[^\n]*\n[\s\S]*?^```\s*$/gm, "");
            const prefix = language === "it" ? "Capitolo" : "Chapter";
            assert.match(markdown, new RegExp(`^# ${prefix} ${index + 1}: .+`), file);
            assert.ok(markdown.length > 500, file);
            assert.ok(!decorations.test(prose), `${file}: decorative emoji`);
            assert.ok(!/^#{1,6}[^ #\n]/m.test(prose), `${file}: malformed heading`);
        }
    }
});
