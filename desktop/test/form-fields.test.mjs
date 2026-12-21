import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { TASK_SCHEMA } from "../src/generated/metamodel/task.js";
import {
    COMPONENTS, changedValues, fieldErrorText, fromMetamodel, fromPlugin, pluginFieldsFor, pluginsForTask, pluginTypesFor, validateFields,
} from "../src/utils/form-fields.js";

const shifts = JSON.parse(readFileSync(new URL("../../src/test/resources/plugins/volunteer-shifts.json", import.meta.url), "utf8"));

test("the renderer draws every component the metamodel declares", () => {
    const declared = new Set(TASK_SCHEMA.fields.map((field) => field.ui.component));
    for (const component of declared) assert.ok(COMPONENTS.includes(component), component);
    const title = fromMetamodel(TASK_SCHEMA.fields.find((field) => field.name === "title"), "it");
    assert.deepEqual([title.label, title.component, title.required, title.maxLength], ["Titolo", "TextInput", true, 500]);
    const type = fromMetamodel(TASK_SCHEMA.fields.find((field) => field.name === "type"), "en");
    assert.ok(type.options.some((option) => option.value === "MEETING"));
});

test("plugin fields become descriptors in the interface language", () => {
    const byKey = Object.fromEntries(shifts.fields.map((field) => [field.key, fromPlugin(field, "it")]));
    assert.equal(byKey.shift_date.component, "DateInput");
    assert.deepEqual([byKey.places.component, byKey.places.integer, byKey.places.min, byKey.places.max], ["NumberInput", true, 1, 50]);
    assert.equal(byKey.area.component, "Select");
    assert.deepEqual(byKey.area.options.map((option) => option.value), ["entrance", "kitchen"]);
    assert.equal(byKey.covered.component, "Checkbox");
    assert.deepEqual([byKey.note.component, byKey.note.maxLength], ["TextInput", 120]);
    assert.equal(fromPlugin({ key: "long", type: "text", maxLength: 2000, label: { en: "Long" } }, "de").component, "TextArea");
    assert.equal(fromPlugin({ key: "x", type: "text", maxLength: 10, label: { en: "Only English" } }, "pl").label, "Only English");
});

test("a field listed by a type applies only to tasks of that type", () => {
    const typed = new Set(shifts.types.flatMap((type) => type.fields));
    const untyped = shifts.fields.filter((field) => !typed.has(field.key)).map((field) => field.key);
    assert.deepEqual(pluginFieldsFor(shifts, null).map((field) => field.key), untyped);
    assert.deepEqual(pluginFieldsFor(shifts, "shift").map((field) => field.key).sort(), [...new Set([...untyped, ...shifts.types[0].fields])].sort());
    assert.deepEqual(pluginTypesFor(shifts, "MEETING").map((type) => type.key), ["shift"]);
    assert.deepEqual(pluginTypesFor(shifts, "BUG"), []);
    assert.equal(pluginsForTask([shifts], "MEETING").length, 1);
    const onlyTyped = { ...shifts, fields: shifts.fields.filter((field) => typed.has(field.key)) };
    assert.equal(pluginsForTask([onlyTyped], "BUG").length, 0);
});

test("values are checked as the server checks them, and only changes are sent", () => {
    const fields = shifts.fields.map((field) => fromPlugin(field, "en"));
    assert.deepEqual(validateFields(fields, { places: 0, note: "x".repeat(121), area: "garden", shift_date: "2026-12-20", covered: false }), {
        places: { code: "min", limit: 1 }, note: { code: "maxLength", limit: 120 }, area: { code: "values" },
    });
    assert.deepEqual(validateFields(fields, { places: 2.5 }), { places: { code: "integer" } });
    assert.deepEqual(validateFields(fields, { places: 51 }), { places: { code: "max", limit: 50 } });
    assert.deepEqual(validateFields([{ ...fields[0], required: true }], {}), { [fields[0].name]: { code: "required" } });
    assert.deepEqual(validateFields(fields, { places: 3, note: "  ok  ", area: "kitchen" }), {});

    const names = ["places", "note", "area", "covered"];
    assert.deepEqual(changedValues(names, { places: 3, note: "Door", area: "kitchen" }, { places: 3, note: "  Door  ", area: "", covered: true }), { area: null, covered: true });
    assert.deepEqual(changedValues(names, { places: 3 }, { places: 3 }), {});
    const t = (key, values) => key.replace(/\{\{(\w+)\}\}/g, (_, name) => values[name]);
    assert.equal(fieldErrorText(t, { code: "maxLength", limit: 120 }), "At most 120 characters.");
    assert.equal(fieldErrorText(t, undefined), null);
});
