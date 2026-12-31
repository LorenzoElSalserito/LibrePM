import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, readdirSync } from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";

const root = fileURLToPath(new URL("../src/", import.meta.url));
const sources = readdirSync(root, { recursive: true })
    .map((file) => file.replaceAll("\\", "/"))
    .filter((file) => /\.jsx?$/.test(file))
    .map((file) => ({ file, text: readFileSync(join(root, file), "utf8") }));

/** The argument of each `modal.confirm(` call, read up to its closing parenthesis. */
function confirmations({ file, text }) {
    return [...text.matchAll(/modal\.confirm\(/g)].map(({ index }) => {
        const start = index + "modal.confirm(".length;
        let [end, depth] = [start, 1];
        while (depth > 0) depth += { "(": 1, ")": -1 }[text[end++]] ?? 0;
        return { file, options: text.slice(start, end - 1) };
    });
}

test("a confirmation that deletes names what goes away and says the action on its button", () => {
    const dangerous = sources.flatMap(confirmations).filter(({ options }) => options.includes("danger: true"));
    assert.ok(dangerous.length > 40, `only ${dangerous.length} found`);
    assert.deepEqual(sources.flatMap(confirmations).filter(({ options }) => !options.includes("confirmLabel:")).map(({ file }) => file), []);
    // The name is a line of its own, or is put in the title or in the message.
    const named = /\bname\b|\$\{|message: (?!t\()|\bt\([^)]*, \{/;
    // Each person has only one calendar feed and one account.
    const single = ["components/CalendarFeedCard.jsx", "pages/SettingsPage.jsx"];
    assert.deepEqual([...new Set(dangerous.filter(({ options }) => !named.test(options)).map(({ file }) => file))].sort(), single);
});

test("a read that fails is never shown as an empty list without a word", () => {
    // Live indicators, polls and probes of the desktop shell ask again or say nothing by design; pages in this list say it in their own words.
    const allowed = ["api/librepm.js", "components/WorkspaceStatus.jsx", "components/McpSetup.jsx", "components/SuiteSettings.jsx", "components/RemoteStorageSettings.jsx",
        "components/collab/WatchButton.jsx", "components/knowledge/FilesView.jsx", "components/knowledge/DocumentsView.jsx", "hooks/useProjectPermissions.js",
        "layout/AppShell.jsx", "layout/LeftNav.jsx", "layout/pages.js", "pages/NotificationsPage.jsx", "utils/navigation.js", "utils/typed-texts.js", "utils/window-closing.js", "utils/zoom.js"];
    const silent = /\.catch\(\((?:\w+)?\) => (?:\[\]|null|\(\{\}\)|\{\s*(?:\/\*[^*]*\*\/)?\s*\}|set\w+\((?:\[\]|null|\{\})\))/;
    const found = sources.filter(({ text }) => silent.test(text)).map(({ file }) => file).filter((file) => !allowed.includes(file));
    assert.deepEqual(found, []);
});
