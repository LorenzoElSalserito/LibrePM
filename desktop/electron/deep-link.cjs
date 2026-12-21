/**
 * Suite deep links: librepm://open/<type>/<id>, plus librepm://open alone ("home": just bring LibrePM up).
 * The handler only navigates. Types come from the closed vocabulary of the suite contract, the id must match
 * ^[A-Za-z0-9-]{1,64}$, and query strings or fragments are never used. Anything else is rejected.
 */
const SCHEME = "librepm";
const TYPES = new Set(["project", "phase", "task", "milestone", "deliverable", "report", "evidence_pack", "decision", "funding_source_local"]);
const ID = /^[A-Za-z0-9-]{1,64}$/;

function parseDeepLink(raw) {
    if (typeof raw !== "string" || raw.length > 256) return null;
    let url;
    try { url = new URL(raw); } catch { return null; }
    if (url.protocol !== `${SCHEME}:` || url.hostname !== "open" || url.username || url.password || url.port) return null;
    if (url.pathname === "" || url.pathname === "/") return { type: "home", id: null };
    const parts = url.pathname.split("/");
    if (parts.length !== 3 || parts[0] !== "") return null;
    const [, type, id] = parts;
    if (!TYPES.has(type) || !ID.test(id)) return null;
    return { type, id };
}

/** The first argument that looks like a suite link (Linux/Windows pass it on the command line). */
function findDeepLink(argv) {
    return (Array.isArray(argv) ? argv : []).find((arg) => typeof arg === "string" && arg.toLowerCase().startsWith(`${SCHEME}:`)) ?? null;
}

module.exports = { SCHEME, parseDeepLink, findDeepLink };
