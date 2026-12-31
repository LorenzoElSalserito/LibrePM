import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { contrastRatio, parseHex, textOn } from "../src/utils/contrast.js";

test("contrast ratio follows the WCAG formula", () => {
    assert.equal(Math.round(contrastRatio("#000000", "#ffffff") * 100) / 100, 21);
    assert.equal(contrastRatio("#777777", "#777777"), 1);
    assert.deepEqual(parseHex("#abc"), [170, 187, 204]);
    assert.equal(parseHex("not a colour"), null);
});

test("text on any user colour reaches at least 4.5:1", () => {
    for (let r = 0; r < 256; r += 15)
        for (let g = 0; g < 256; g += 15)
            for (let b = 0; b < 256; b += 15) {
                const bg = `#${[r, g, b].map((v) => v.toString(16).padStart(2, "0")).join("")}`;
                assert.ok(contrastRatio(bg, textOn(bg)) >= 4.5, bg);
            }
    assert.equal(textOn("#f1c40f"), "#000000");
    assert.equal(textOn("#102d48"), "#ffffff");
});

test("an empty checkbox, option or switch is as visible as a field, in both themes", () => {
    const style = (name) => readFileSync(new URL(`../src/styles/${name}.css`, import.meta.url), "utf8");
    const values = (name) => [...style("tokens").matchAll(new RegExp(`${name}: (#[0-9a-f]{6});`, "gi"))].map(([, value]) => value);
    const [borders, fields] = [values("--control-border"), values("--input-bg")];
    assert.equal(borders.length, 2);
    borders.forEach((border, theme) => assert.ok(contrastRatio(border, fields[theme]) >= 3, border));
    assert.match(style("premium"), /^\.form-check-input \{ background-color: var\(--input-bg\); border-color: var\(--control-border\); \}$/m);
    assert.doesNotMatch(style("premium"), /\.form-check-input:is\(:checked, :indeterminate\)/);
});

test("the focus ring shows on the filled segment of a switch and on the chosen day, in both themes", () => {
    const style = (name) => readFileSync(new URL(`../src/styles/${name}.css`, import.meta.url), "utf8");
    const value = (name) => style("tokens").match(new RegExp(`${name}: (#[0-9a-f]{3,6});`, "i"))[1];
    assert.ok(contrastRatio(value("--text-on-brand"), value("--brand-primary")) >= 3);
    const rule = style("workitems").match(/^.*\.btn-check:checked:focus-visible \+ \.btn \{.*$/m)[0];
    assert.match(rule, /\.btn\[aria-pressed="true"\]:focus-visible/);
    assert.match(rule, /outline-color: var\(--text-on-brand\)/);
    assert.match(style("planning"), /react-datepicker__day--selected:focus-visible \{ outline-color: var\(--text-on-brand\)/);
});
