/** Interface zoom, an accessibility setting shared with AssociaGo: same closed list in both apps. */
export const ZOOM_LEVELS = [25, 50, 75, 100, 125, 150, 200];
const KEY = "librepm_zoom";

export function savedZoom() {
    const value = Number(localStorage.getItem(KEY));
    return ZOOM_LEVELS.includes(value) ? value : 100;
}

/** Applies the zoom (Electron zoom factor, CSS zoom in a browser) and remembers it on this device. */
export function applyZoom(percent) {
    const value = ZOOM_LEVELS.includes(percent) ? percent : 100;
    localStorage.setItem(KEY, String(value));
    const root = document.documentElement;
    if (window.librepm?.setZoom) {
        window.librepm.setZoom(value).catch(() => {});
        // The window factor narrows the CSS viewport: the root size grows with the real window width instead.
        if (value === 100) root.style.removeProperty("--ui-zoom");
        else root.style.setProperty("--ui-zoom", String(value / 100));
    } else root.style.zoom = value === 100 ? "" : String(value / 100);
    return value;
}

/**
 * Ctrl/Cmd + 0 resets to 100%, Ctrl/Cmd + minus and plus step through the list: the way back from a
 * zoom too small to read, since the desktop window has no application menu.
 */
export function installZoomShortcuts(target = window) {
    const onKey = (event) => {
        if (!(event.ctrlKey || event.metaKey) || event.altKey) return;
        const current = savedZoom();
        const index = ZOOM_LEVELS.indexOf(current);
        let next = null;
        if (event.key === "0") next = 100;
        else if (event.key === "-" || event.key === "_") next = ZOOM_LEVELS[Math.max(0, index - 1)];
        else if (event.key === "+" || event.key === "=") next = ZOOM_LEVELS[Math.min(ZOOM_LEVELS.length - 1, index + 1)];
        if (next === null) return;
        event.preventDefault();
        if (next !== current) {
            applyZoom(next);
            target.dispatchEvent(new CustomEvent("librepm:zoom", { detail: next }));
        }
    };
    target.addEventListener("keydown", onKey);
    return () => target.removeEventListener("keydown", onKey);
}
