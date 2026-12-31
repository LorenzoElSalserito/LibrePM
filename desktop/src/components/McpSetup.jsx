import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ASSISTANTS, assistantConfig } from "../utils/assistantConfig.js";

const TOKEN_PLACEHOLDER = "lpm_…";
const NAMES = { "claude-desktop": "Claude Desktop", "claude-code": "Claude Code", codex: "Codex", gemini: "Gemini CLI" };
/** Where each configuration goes. Names of products, menus and files are not translated. */
const WHERE = {
    "claude-desktop": ["Open {{path}}, add this to the file that appears and restart the assistant.", { path: "Settings → Developer → Edit Config" }],
    "claude-code": ["Run this command once in a terminal. It contains the token, and the terminal may keep it in its history."],
    codex: ["Add this at the end of the file {{file}}.", { file: "~/.codex/config.toml" }],
    gemini: ["Add this to the file {{file}}.", { file: "~/.gemini/settings.json" }],
    other: ["Add this to the MCP configuration file of the assistant."],
};

/**
 * Local API › AI assistants (MCP): the configuration an assistant on this computer uses to start the LibrePM MCP
 * server with a personal token. LibrePM never starts the server itself; the assistant sees only the tools the
 * token's permissions allow.
 */
export default function McpSetup({ baseUrl, token }) {
    const { t } = useTranslation();
    const id = useId();
    const [launch, setLaunch] = useState(undefined);
    const [assistant, setAssistant] = useState(ASSISTANTS[0]);
    const [copied, setCopied] = useState(false);

    useEffect(() => {
        const bridge = window.librepm?.mcpLaunch;
        if (!bridge) { setLaunch(null); return; }
        bridge().then(setLaunch).catch(() => setLaunch(null));
    }, []);
    useEffect(() => { setCopied(false); }, [token, assistant]);

    if (launch === undefined) return null;
    const config = assistantConfig(assistant, {
        command: launch?.command ?? "LibrePM",
        args: launch?.args ?? ["mcp/mcp-server.cjs"],
        // The desktop app gives its data folder, where the port of each start is written; elsewhere the address.
        env: { ...(launch?.env ?? { ELECTRON_RUN_AS_NODE: "1", LIBREPM_API_URL: baseUrl }), LIBREPM_TOKEN: token || TOKEN_PLACEHOLDER },
    }, window.librepm?.platform);
    const isJson = assistant !== "claude-code" && assistant !== "codex";
    const copy = async () => {
        try {
            await navigator.clipboard.writeText(config);
            setCopied(true);
        } catch {
            setCopied(false);
        }
    };

    return (
        <section className="mt-3 pt-3 border-top" aria-labelledby={`${id}-title`} data-testid="local-api-mcp">
            <h3 className="h6" id={`${id}-title`}><i className="bi bi-robot me-2" aria-hidden="true"></i>{t("AI assistants (MCP)")}</h3>
            <p className="small text-body-secondary mb-2">
                {t("An assistant on this computer that supports MCP can work with LibrePM through a personal token: it sees only the tools the token's permissions allow. LibrePM never starts it by itself.")}
            </p>
            <p className="small text-body-secondary mb-2">{t("What an assistant reads is sent to the company that runs it.")}</p>
            {!launch && <p className="small text-body-secondary mb-2">{t("Open LibrePM as the desktop app to see the command for this computer.")}</p>}
            {!token && <p className="small text-body-secondary mb-2">{t("Create a token above and put it in place of lpm_….")}</p>}
            <div className="jl-mode-switch local-api-assistants mb-2" role="group" aria-label={t("Assistant")}>
                {ASSISTANTS.map((name) => (
                    <button key={name} type="button" className="btn btn-sm" aria-pressed={assistant === name} onClick={() => setAssistant(name)}>{NAMES[name] ?? t("Other assistants")}</button>
                ))}
            </div>
            <p className="small mb-2" id={`${id}-where`}>
                {t(...WHERE[assistant])}
                {isJson && ` ${t("If the file already has settings, keep them and add the mcpServers part inside the same outer braces; if that part is already there, add only librepm to it.")}`}
                {` ${t("LibrePM has to be open when the assistant starts.")}`}
            </p>
            <label className="form-label small" htmlFor={`${id}-config`}>{t("Configuration for the assistant")}</label>
            <textarea className="form-control form-control-sm font-monospace mb-2" id={`${id}-config`} aria-describedby={`${id}-where`} rows={10} readOnly value={config}
                onFocus={(e) => e.target.select()} data-testid="local-api-mcp-config" />
            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={copy}><span aria-live="polite">{copied ? t("Copied") : t("Copy")}</span></button>
        </section>
    );
}
