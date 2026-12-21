import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { TASK_SCHEMA } from "../src/generated/metamodel/task.js";
import { validateDraft } from "../src/utils/schema-validation.js";

const javaConstants = readFileSync(
    new URL("../../src/main/java/com/lorenzodm/librepm/metamodel/generated/TaskSchema.java", import.meta.url),
    "utf8",
);

test("generated task metadata is frozen and matches the backend constants", () => {
    assert.ok(Object.isFrozen(TASK_SCHEMA));
    assert.ok(Object.isFrozen(TASK_SCHEMA.fields));
    assert.ok(TASK_SCHEMA.fields.every((field) => Object.isFrozen(field) && Object.isFrozen(field.ui)));
    for (const field of TASK_SCHEMA.fields.filter((candidate) => candidate.maxLength !== null)) {
        const constant = field.name.replace(/([a-z0-9])([A-Z])/g, "$1_$2").toUpperCase();
        assert.match(javaConstants, new RegExp(`int ${constant}_MAX_LENGTH = ${field.maxLength};`), field.name);
    }
    for (const field of TASK_SCHEMA.fields) {
        assert.ok(field.label.it && field.label.en, `${field.name} is translated`);
    }
});

test("title validation follows the schema: required, trimmed, counted like the backend", () => {
    const title = TASK_SCHEMA.fields.find((field) => field.name === "title");
    assert.equal(title.required, true);
    assert.deepEqual(validateDraft(TASK_SCHEMA, { title: "" }, ["title"]), { title: { code: "required" } });
    assert.deepEqual(validateDraft(TASK_SCHEMA, { title: "   " }, ["title"]), { title: { code: "required" } });
    assert.deepEqual(validateDraft(TASK_SCHEMA, { title: "a".repeat(title.maxLength) }, ["title"]), {});
    assert.deepEqual(validateDraft(TASK_SCHEMA, { title: "a".repeat(title.maxLength + 1) }, ["title"]), {
        title: { code: "maxLength", limit: title.maxLength },
    });
    // Jakarta @Size counts UTF-16 units: an emoji takes two, on both sides.
    assert.deepEqual(validateDraft(TASK_SCHEMA, { title: "😀".repeat(title.maxLength / 2) }, ["title"]), {});
    assert.equal(validateDraft(TASK_SCHEMA, { title: "😀".repeat(title.maxLength / 2) + "a" }, ["title"]).title.code, "maxLength");
});

test("optional fields, enums and numeric ranges", () => {
    const schema = {
        fields: [
            { name: "kind", type: "enum", required: false, maxLength: null, min: null, max: null, values: ["A", "B"] },
            { name: "score", type: "integer", required: false, maxLength: null, min: 0, max: 10, values: [] },
        ],
    };
    assert.deepEqual(validateDraft(schema, { kind: null, score: undefined }, ["kind", "score"]), {});
    assert.deepEqual(validateDraft(schema, { kind: "C" }, ["kind"]), { kind: { code: "values" } });
    assert.deepEqual(validateDraft(schema, { score: -1 }, ["score"]), { score: { code: "min", limit: 0 } });
    assert.deepEqual(validateDraft(schema, { score: 11 }, ["score"]), { score: { code: "max", limit: 10 } });
    assert.throws(() => validateDraft(schema, {}, ["missing"]), /Unknown schema field: missing/);
});
