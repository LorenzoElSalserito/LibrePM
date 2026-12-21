import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { contrastRatio } from "../src/utils/contrast.js";

// Contrast floor of both themes, read straight from the design tokens:
// body text, muted text and links at least 7:1 (AAA), other text 4.5:1, controls and indicators 3:1.
const css = fs.readFileSync(new URL("../src/styles/tokens.css", import.meta.url), "utf8");

function block(selector) {
    const start = css.indexOf(`${selector} {`);
    assert.ok(start >= 0, `missing ${selector}`);
    const body = css.slice(start, css.indexOf("}", start));
    return Object.fromEntries([...body.matchAll(/--([\w-]+):\s*(#[0-9a-fA-F]{3,8})\s*;/g)].map((m) => [m[1], m[2]]));
}

const base = block(":root");
const themes = {
    light: { ...base, ...block(':root, [data-theme="light"], .jl-root.light-theme') },
    dark: { ...base, ...block('[data-theme="dark"], .jl-root.dark-theme') },
};

for (const [name, tk] of Object.entries(themes)) {
    const surfaces = ["body-bg", "card-bg", "surface-muted", "input-bg"];
    const check = (fg, bg, min) => {
        const ratio = contrastRatio(tk[fg], tk[bg]);
        assert.ok(ratio >= min, `${name}: ${fg} on ${bg} is ${ratio.toFixed(2)}:1, needs ${min}:1`);
    };

    test(`${name} theme: body text, muted text and links reach 7:1 on every surface`, () => {
        for (const bg of surfaces) for (const fg of ["text-color", "text-muted", "primary-color"]) check(fg, bg, 7);
    });

    test(`${name} theme: status colours reach 4.5:1 as text and as fills`, () => {
        for (const fg of ["success-color", "danger-color", "warning-color", "info-color", "link-hover"])
            for (const bg of surfaces) check(fg, bg, 4.5);
        for (const bg of ["success-color", "danger-color", "warning-color", "info-color"]) check("text-on-semantic", bg, 4.5);
    });

    test(`${name} theme: control borders and focus indicators reach 3:1`, () => {
        for (const bg of surfaces) {
            check("control-border", bg, 3);
            check("primary-color", bg, 3);
        }
    });
}

test("brand fills keep white text readable in both themes", () => {
    for (const bg of ["brand-primary", "brand-hover", "brand-navy"]) assert.ok(contrastRatio(base[bg], base["text-on-brand"]) >= 4.5, bg);
    assert.ok(contrastRatio(base["sidebar-text"], "#102d48") >= 7);
    assert.ok(contrastRatio(base["sidebar-muted"], "#102d48") >= 4.5);
});
