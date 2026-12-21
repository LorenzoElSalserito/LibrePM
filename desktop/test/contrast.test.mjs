import test from "node:test";
import assert from "node:assert/strict";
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
