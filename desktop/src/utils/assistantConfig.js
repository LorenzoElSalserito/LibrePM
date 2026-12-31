/** The assistants with a ready configuration, by the file or command each one reads. */
export const ASSISTANTS = ["claude-desktop", "claude-code", "codex", "gemini", "other"];

/** One word of a terminal command. */
function shellWord(word, platform) {
    if (/^[\w@%+=:,./-]+$/.test(word)) return word;
    if (platform !== "win32") return `'${word.replaceAll("'", "'\\''")}'`;
    // A Windows path never holds a double quote. A backslash before the closing one would escape it, and PowerShell
    // reads $ and the backtick inside double quotes.
    const path = word.replace(/\\+$/, "$&$&");
    return /[$`]/.test(path) ? `'${path.replaceAll("'", "''")}'` : `"${path}"`;
}

/** What to paste so that the assistant starts LibrePM's MCP server with `command`, `args` and `env`. */
export function assistantConfig(assistant, { command, args, env }, platform) {
    if (assistant === "claude-code") {
        const variables = Object.entries(env).flatMap(([name, value]) => ["-e", `${name}=${value}`]);
        return ["claude", "mcp", "add", "--scope", "user", "librepm", ...variables, "--", command, ...args]
            .map((word) => shellWord(word, platform)).join(" ");
    }
    if (assistant === "codex") {
        // A TOML basic string is written like a JSON one.
        const variables = Object.entries(env).map(([name, value]) => `${name} = ${JSON.stringify(value)}`);
        return [
            "[mcp_servers.librepm]",
            `command = ${JSON.stringify(command)}`,
            `args = [${args.map((arg) => JSON.stringify(arg)).join(", ")}]`,
            `env = { ${variables.join(", ")} }`,
        ].join("\n");
    }
    return JSON.stringify({ mcpServers: { librepm: { command, args, env } } }, null, 2);
}
