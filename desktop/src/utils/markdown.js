// Markdown written by people (notes, wiki pages, task descriptions, charters) is shown through @uiw/react-md-editor,
// whose preview always parses raw HTML (rehype-raw) and keeps every URL. These options keep only the elements Markdown
// itself produces and only safe links, so a page can never run code or embed another document for its readers.

const ELEMENTS = new Set([
    "p", "br", "hr", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote", "pre", "code", "kbd", "samp", "span", "div",
    "em", "strong", "b", "i", "u", "s", "del", "ins", "mark", "sub", "sup", "small", "abbr",
    "ul", "ol", "li", "dl", "dt", "dd", "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption",
    "a", "img", "input", "section", "details", "summary",
    // The heading anchors and the copy button of code blocks that the preview adds itself.
    "svg", "path",
]);

const PROTOCOL = /^([a-z][a-z0-9+.-]*):/i;
const SAFE_PROTOCOLS = new Set(["http", "https", "mailto"]);

/** A link or image address kept only when relative, an anchor, or http(s)/mailto; anything else points nowhere ("#"). */
export function safeUrl(url) {
    const value = String(url ?? "").trim();
    // Browsers ignore control characters and whitespace inside a scheme ("java\tscript:"): judge the address without them.
    const compact = [...value].filter((c) => c.charCodeAt(0) > 0x20).join("");
    const scheme = PROTOCOL.exec(compact);
    if (!scheme) return value;
    return SAFE_PROTOCOLS.has(scheme[1].toLowerCase()) ? value : "#";
}

// Attributes kept on the elements above (hast names). Everything else goes: style (a page could lay an invisible link
// over the whole window), event handlers, xlink:href and other addresses the URL check does not know about.
const PROPERTIES = new Set([
    "className", "id", "title", "alt", "href", "src", "width", "height", "align", "colSpan", "rowSpan", "start",
    "type", "checked", "disabled", "open", "lang", "dir", "ariaHidden", "ariaLabel", "tabIndex", "dataCode",
    "viewBox", "version", "d", "fill", "fillRule",
    // The copy button of code blocks is built with raw attribute names.
    "class", "data-code",
]);
const ADDRESSES = new Set(["href", "src"]);

// Classes the preview and its highlighter add. Any other class goes, so a page cannot borrow the app's own styles (a
// fixed, full-window "stretched-link" for one) to lay a link over the app.
const CLASS = /^(anchor|copied|octicon(-[a-z]+)?|language-[\w+#-]+|code-(highlight|line)|line-number|highlight-line|contains-task-list|task-list-item|footnotes|sr-only|token)$/;
const TOKENS = new Set(["keyword", "string", "comment", "punctuation", "operator", "number", "boolean", "function",
    "class-name", "builtin", "property", "tag", "attr-name", "attr-value", "selector", "regex", "important", "variable",
    "constant", "symbol", "deleted", "inserted", "entity", "url", "atrule", "char", "prolog", "doctype", "cdata",
    "namespace", "parameter", "template-string", "interpolation", "interpolation-punctuation", "script", "bold", "italic"]);
// Ids of the page live under one prefix, as footnotes already do, so a heading or raw HTML never repeats an id of the
// app ("main-content"); links to them inside the page follow. Links between wiki pages ("#wiki-…") stay as they are.
const ID_PREFIX = "user-content-";

function classes(value) {
    const list = (Array.isArray(value) ? value : String(value ?? "").split(/\s+/)).map(String).filter(Boolean);
    const highlighted = list.includes("token");
    const kept = list.filter((c) => CLASS.test(c) || (highlighted && TOKENS.has(c)));
    return kept.length ? kept : undefined;
}

function localAnchor(href) {
    if (typeof href !== "string" || !href.startsWith("#") || href === "#") return href;
    if (href.startsWith(`#${ID_PREFIX}`) || href.startsWith("#wiki-")) return href;
    return `#${ID_PREFIX}${href.slice(1)}`;
}

/**
 * Elements of Markdown only: raw HTML such as script, iframe, object, form or style is dropped with its content, and
 * the elements kept lose every attribute outside the list, with their addresses checked again.
 */
export function allowElement(element) {
    if (!ELEMENTS.has(element.tagName)) return false;
    // Task lists are the one input Markdown makes.
    if (element.tagName === "input" && element.properties?.type !== "checkbox") return false;
    const properties = element.properties ?? {};
    for (const key of Object.keys(properties)) {
        if (!PROPERTIES.has(key)) delete properties[key];
        else if (ADDRESSES.has(key)) properties[key] = safeUrl(properties[key]);
    }
    for (const key of ["className", "class"]) {
        if (key in properties) {
            const kept = classes(properties[key]);
            if (kept) properties[key] = key === "class" ? kept.join(" ") : kept;
            else delete properties[key];
        }
    }
    if (properties.id != null && !String(properties.id).startsWith(ID_PREFIX)) properties.id = `${ID_PREFIX}${properties.id}`;
    if ("href" in properties) properties.href = localAnchor(properties.href);
    return true;
}

/** Options for MDEditor's `previewOptions` and for MDEditor.Markdown. */
export const SAFE_MARKDOWN = Object.freeze({ allowElement, urlTransform: safeUrl });
