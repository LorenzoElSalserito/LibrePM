// WCAG 2.x relative luminance and contrast ratio for hex colours (#rgb, #rrggbb, #rrggbbaa).

/**
 * @param {string} hex
 * @returns {[number, number, number] | null}
 */
export function parseHex(hex) {
    const match = /^#?([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})$/i.exec(String(hex || "").trim());
    if (!match) return null;
    let value = match[1];
    if (value.length === 3) value = [...value].map((c) => c + c).join("");
    return [0, 2, 4].map((i) => parseInt(value.slice(i, i + 2), 16));
}

/** @param {[number, number, number]} rgb */
export function luminance([r, g, b]) {
    const channel = (v) => {
        const s = v / 255;
        return s <= 0.04045 ? s / 12.92 : ((s + 0.055) / 1.055) ** 2.4;
    };
    return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
}

/**
 * @param {string} a
 * @param {string} b
 * @returns {number}
 */
export function contrastRatio(a, b) {
    const la = luminance(parseHex(a));
    const lb = luminance(parseHex(b));
    return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

/**
 * Text colour for a user-chosen background: black or white, whichever reads better.
 * One of the two always reaches at least 4.58:1, so any colour a user picks stays legible.
 * @param {string} background
 * @returns {"#000000" | "#ffffff"}
 */
export function textOn(background) {
    const rgb = parseHex(background);
    if (!rgb) return "#ffffff";
    return contrastRatio(background, "#000000") >= contrastRatio(background, "#ffffff") ? "#000000" : "#ffffff";
}
