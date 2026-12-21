"use strict";
/** Opening size of the main window, shared with AssociaGo: fits a basic 720p screen, never larger than the work area. */
const BASE_WINDOW = Object.freeze({ width: 1280, height: 720 });

function initialWindowSize(workArea) {
    const fit = (available, base) => (Number.isFinite(available) && available > 0 ? Math.min(base, Math.floor(available)) : base);
    return { width: fit(workArea?.width, BASE_WINDOW.width), height: fit(workArea?.height, BASE_WINDOW.height) };
}

module.exports = { BASE_WINDOW, initialWindowSize };
