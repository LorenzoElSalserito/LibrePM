import test from "node:test";
import assert from "node:assert/strict";
import React from "react";
import { renderToStaticMarkup } from "react-dom/server";
import ReactMarkdown from "react-markdown";
import rehypeRaw from "rehype-raw";
import remarkGfm from "remark-gfm";
import { SAFE_MARKDOWN, safeUrl } from "../src/utils/markdown.js";
import { renderWiki } from "../src/utils/wiki.js";

// The preview of @uiw/react-md-editor always parses raw HTML and keeps every URL: the same pipeline, with our options.
const render = (markdown, options = SAFE_MARKDOWN) => renderToStaticMarkup(React.createElement(ReactMarkdown,
    { rehypePlugins: [rehypeRaw], remarkPlugins: [remarkGfm], skipHtml: false, urlTransform: (url) => url, ...options }, markdown));

test("a page written by someone else never runs code nor embeds a document for its readers", () => {
    const page = [
        'Vedi [[Procedure]].',
        '<iframe srcdoc="<script>parent.librepm</script>"></iframe>',
        '<script>alert(1)</script><object data="x"></object><form action="x"><button formaction="javascript:alert(2)">go</button></form>',
        '<style>body{display:none}</style><img src="x" onerror="alert(3)">',
        '[a](javascript:alert(4)) <a href="JaVaScRiPt:alert(5)">b</a> <a href="data:text/html,hi">c</a> <a href=" vbscript:x">d</a>',
    ].join("\n\n");
    const html = render(renderWiki(page, { pages: [{ id: "p-1", title: "Procedure" }] }));
    for (const banned of ["<iframe", "<script", "<object", "<form", "<button", "<style", "javascript:", "JaVaScRiPt", "data:text", "vbscript", "onerror"]) {
        assert.ok(!html.includes(banned), `${banned} in ${html}`);
    }
    assert.match(html, /<a href="#wiki-p-1">Procedure<\/a>/, "links between pages still work");
    assert.ok(render(page, {}).includes("<iframe"), "without the options the same text would embed a frame");
});

test("SVG links, styles and handlers on the elements kept are stripped", () => {
    const html = render([
        '<svg><a xlink:href="javascript:alert(1)"><path d="M0 0h99v99H0z"/></a></svg>',
        '<svg><a href="javascript:alert(2)"><path d="M0 0"/></a></svg>',
        '<div style="position:fixed;inset:0" onclick="alert(3)" data-x="1"><a href="https://example.org" style="opacity:0" target="_blank">x</a></div>',
        '<img src="javascript:alert(4)" onload="alert(5)" style="width:100vw"> <details open ontoggle="alert(6)"><summary>s</summary>t</details>',
    ].join("\n\n"));
    for (const banned of ["xlink", "javascript", "style=", "onclick", "onload", "ontoggle", "data-x", "target="]) {
        assert.ok(!html.includes(banned), `${banned} in ${html}`);
    }
    assert.ok(html.includes('href="https://example.org"') && html.includes("<details open"), html);
    const copy = { type: "element", tagName: "div", properties: { class: "copied", "data-code": "x", style: "left:0" }, children: [] };
    assert.equal(SAFE_MARKDOWN.allowElement(copy), true);
    assert.deepEqual(copy.properties, { class: "copied", "data-code": "x" }, "the copy button of code blocks keeps working");
});

test("a page borrows neither the app's classes nor its ids", () => {
    const html = render('<div class="position-fixed top-0 start-0 w-100 h-100" id="main-content"><a class="stretched-link" href="https://example.org">x</a></div>\n\n'
        + '<span class="token keyword position-fixed">if</span> <code class="language-js modal">a</code>\n\n[giù](#capitolo) [pagina](#wiki-p-1)');
    for (const banned of ["position-fixed", "w-100", "stretched-link", "modal", 'id="main-content"']) {
        assert.ok(!html.includes(banned), `${banned} in ${html}`);
    }
    for (const kept of ['id="user-content-main-content"', 'class="token keyword"', 'class="language-js"', 'href="#user-content-capitolo"', 'href="#wiki-p-1"']) {
        assert.ok(html.includes(kept), `${kept} missing in ${html}`);
    }
});

test("Markdown keeps its own elements, safe links, images and task lists", () => {
    const html = render("# Titolo\n\n**forte** [sito](https://example.org) [posta](mailto:a@b.it) [qui](./pagina) ![logo](img/logo.png)\n\n- [x] fatto\n\n| a | b |\n| - | - |\n| 1 | 2 |\n\n```js\nconst a = 1;\n```");
    for (const kept of ["<h1>", "<strong>forte</strong>", 'href="https://example.org"', 'href="mailto:a@b.it"', 'href="./pagina"',
        'src="img/logo.png"', 'type="checkbox"', "<table>", "<code"]) {
        assert.ok(html.includes(kept), `${kept} missing in ${html}`);
    }
});

test("only relative addresses, anchors, http(s) and mailto survive", () => {
    assert.equal(safeUrl("https://example.org/x"), "https://example.org/x");
    assert.equal(safeUrl("#wiki-1"), "#wiki-1");
    assert.equal(safeUrl("docs/a.md"), "docs/a.md");
    for (const bad of ["javascript:alert(1)", " JavaScript:alert(1)", "java\tscript:alert(1)", "java\nscript:x", "data:text/html,x", "vbscript:x", "file:///etc/passwd"]) {
        assert.equal(safeUrl(bad), "#", bad);
    }
});
