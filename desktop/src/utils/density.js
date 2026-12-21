/**
 * Table and Gantt density, shared with AssociaGo (same values and the same `data-density` attribute on <html>).
 * Compact is the default: more rows on screen, targets still at least 24 px; comfortable leaves more room.
 */
export const DENSITIES = ["compact", "comfortable"];
const KEY = "librepm_density";

export function savedDensity() {
    const value = localStorage.getItem(KEY);
    return DENSITIES.includes(value) ? value : "compact";
}

/** Applies the density to the page and remembers it on this device. */
export function applyDensity(density) {
    const value = DENSITIES.includes(density) ? density : "compact";
    localStorage.setItem(KEY, value);
    document.documentElement.dataset.density = value;
    return value;
}

/** Gantt rows follow the density: compact bars stay 24 px tall, a usable target. */
export function ganttMetrics(density = savedDensity()) {
    return density === "comfortable" ? { barHeight: 30, padding: 18 } : { barHeight: 24, padding: 12 };
}
