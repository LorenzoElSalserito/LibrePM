/**
 * Chart.js draws its text on a canvas, out of reach of the CSS: its default size follows the root size (13 px at
 * the 16 px root), its font and colours follow the theme, and open charts redraw when one of them changes.
 */
const BASE_ROOT = 16;
const BASE_SIZE = 13;

function rootSize() {
    return parseFloat(getComputedStyle(document.documentElement).fontSize) || BASE_ROOT;
}

/** The value of a colour or font token in the theme on screen. */
export const themeToken = (name) => getComputedStyle(document.documentElement).getPropertyValue(name).trim();

export function followRootSize(Chart, target = window) {
    let applied = "";
    const apply = () => {
        const size = Math.round((BASE_SIZE * rootSize() / BASE_ROOT) * 10) / 10;
        const [color, borderColor, family] = ["--text-muted", "--border-color", "--font-family-sans"].map(themeToken);
        const wanted = [size, color, borderColor, family].join("|");
        if (wanted === applied) return;
        applied = wanted;
        Object.assign(Chart.defaults.font, { size, family });
        Object.assign(Chart.defaults, { color, borderColor });
        Object.values(Chart.instances).forEach((chart) => chart.update("none"));
    };
    let frame = 0;
    const later = () => {
        cancelAnimationFrame(frame);
        frame = requestAnimationFrame(apply);
    };
    apply();
    // Once more after the first frame: the style sheets and the saved zoom are in place by then.
    later();
    target.addEventListener("resize", later);
    target.addEventListener("librepm:zoom", later);
    new MutationObserver(later).observe(document.documentElement, { attributes: true, attributeFilter: ["data-theme"] });
}
