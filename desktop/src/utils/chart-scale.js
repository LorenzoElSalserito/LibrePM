/**
 * Chart.js draws its text in px on a canvas, outside the CSS that sizes everything else in rem. Its default
 * size follows the root size (12 px at the 16 px root), and open charts redraw when a wider window grows it.
 */
const BASE_ROOT = 16;
const BASE_SIZE = 12;

function rootSize() {
    return parseFloat(getComputedStyle(document.documentElement).fontSize) || BASE_ROOT;
}

export function followRootSize(Chart, target = window) {
    let applied = 0;
    const apply = () => {
        const size = Math.round((BASE_SIZE * rootSize() / BASE_ROOT) * 10) / 10;
        if (size === applied) return;
        applied = size;
        Chart.defaults.font.size = size;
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
}
