import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const read = (path) => fs.readFileSync(new URL(path, import.meta.url), "utf8");
const migrations = "../../src/main/resources/db/migration/";
const NOT_CATEGORIES = new Set(["SYSTEM", "SIMPLE", "MODERATE", "ADVANCED", "LOCAL_ONLY"]);

test("every category of the templates that come with LibrePM has a name in the eight languages", () => {
    const seeds = fs.readdirSync(new URL(migrations, import.meta.url)).map((file) => read(migrations + file)).filter((sql) => /INSERT INTO project_templates/.test(sql));
    const categories = [...new Set(seeds.flatMap((sql) => [...sql.matchAll(/'([A-Z][A-Z_]{4,})'/g)].map(([, value]) => value)))].filter((value) => !NOT_CATEGORIES.has(value));
    for (const known of ["MARKETING", "NONPROFIT", "PLANNING"]) assert.ok(categories.includes(known), categories.join());
    for (const language of fs.readdirSync(new URL("../src/locales/", import.meta.url)).filter((name) => /^[a-z]{2}$/.test(name))) {
        const words = JSON.parse(read(`../src/locales/${language}/translation.json`));
        for (const category of categories) assert.ok(words[`templates.category.${category}`], `${language}: ${category}`);
    }
});

test("every template that comes with LibrePM has its texts in the eight languages", () => {
    const seeds = fs.readdirSync(new URL(migrations, import.meta.url)).map((file) => read(migrations + file)).join("\n");
    const inserts = [...seeds.matchAll(/INSERT INTO project_templates[\s\S]*?;\r?\n/g)].join("\n");
    const ids = [...new Set([...inserts.matchAll(/^\s*\(?\s*'(tpl-[a-z-]+)'/gm)].map(([, id]) => id))];
    assert.equal(ids.length, 11);
    for (const language of fs.readdirSync(new URL("../src/locales/", import.meta.url)).filter((name) => /^[a-z]{2}$/.test(name))) {
        const texts = JSON.parse(read(`../src/locales/${language}/translation.json`)).systemTemplate;
        assert.deepEqual(Object.keys(texts).sort(), [...ids].sort(), language);
        for (const id of ids) assert.ok(texts[id].description && texts[id].useCases, `${language}: ${id}`);
    }
});
