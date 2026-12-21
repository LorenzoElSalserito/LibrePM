import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { contrastRatio } from "../src/utils/contrast.js";

// StatusChip draws its text in the tone colour on a 10% tint of the card: that pair must reach 4.5:1 in both themes.
const css = fs.readFileSync(new URL("../src/styles/tokens.css", import.meta.url), "utf8");
const shell = fs.readFileSync(new URL("../src/styles/shell.css", import.meta.url), "utf8");

function block(selector) {
    const start = css.indexOf(`${selector} {`);
    assert.ok(start >= 0, `missing ${selector}`);
    const body = css.slice(start, css.indexOf("}", start));
    return Object.fromEntries([...body.matchAll(/--([\w-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)].map((m) => [m[1], m[2]]));
}
const base = block(":root");
const themes = {
    light: { ...base, ...block(':root, [data-theme="light"], .jl-root.light-theme') },
    dark: { ...base, ...block('[data-theme="dark"], .jl-root.dark-theme') },
};
const rgb = (hex) => [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16));
const mix = (a, b, share) => "#" + rgb(a).map((v, i) => Math.round(v * share + rgb(b)[i] * (1 - share)).toString(16).padStart(2, "0")).join("");

test("the chip tints the card by 10% of its tone", () => {
    assert.match(shell, /background: color-mix\(in srgb, var\(--tone\) 10%, var\(--card-bg\)\)/);
});

for (const [name, tk] of Object.entries(themes)) {
    test(`${name} theme: every StatusChip tone reaches 4.5:1 on its tinted fill`, () => {
        for (const tone of ["success-color", "warning-color", "danger-color", "info-color", "primary-color", "text-muted"]) {
            const ratio = contrastRatio(tk[tone], mix(tk[tone], tk["card-bg"], 0.1));
            assert.ok(ratio >= 4.5, `${name}: ${tone} chip is ${ratio.toFixed(2)}:1`);
        }
    });
}
