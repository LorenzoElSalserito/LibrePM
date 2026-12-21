import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";

const TOKEN_PLACEHOLDER = "lpm_…";

/**
 * Local API › AI assistants (MCP): the configuration an assistant on this computer uses to start the LibrePM MCP
 * server with a personal token. LibrePM never starts the server itself; the assistant sees only the tools the
 * token's permissions allow.
 */
export default function McpSetup({ baseUrl, token }) {
    const { t } = useTranslation();
    const id = useId();
    const [launch, setLaunch] = useState(undefined);
    const [copied, setCopied] = useState(false);

    useEffect(() => {
        const bridge = window.librepm?.mcpLaunch;
        if (!bridge) { setLaunch(null); return; }
        bridge().then(setLaunch).catch(() => setLaunch(null));
    }, []);
    useEffect(() => { setCopied(false); }, [token]);

    if (launch === undefined) return null;
    const config = JSON.stringify({
        mcpServers: {
            librepm: {
                command: launch?.command ?? "LibrePM",
                args: launch?.args ?? ["mcp/mcp-server.cjs"],
                // The desktop app gives its data folder, where the port of each start is written; elsewhere the address.
                env: { ...(launch?.env ?? { ELECTRON_RUN_AS_NODE: "1", LIBREPM_API_URL: baseUrl }), LIBREPM_TOKEN: token || TOKEN_PLACEHOLDER },
            },
        },
    }, null, 2);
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
            {!launch && <p className="small text-body-secondary mb-2">{t("Open LibrePM as the desktop app to see the command for this computer.")}</p>}
            {!token && <p className="small text-body-secondary mb-2">{t("Create a token above and put it in place of lpm_….")}</p>}
            <label className="form-label small" htmlFor={`${id}-config`}>{t("Configuration for the assistant")}</label>
            <textarea className="form-control form-control-sm font-monospace mb-2" id={`${id}-config`} rows={10} readOnly value={config}
                onFocus={(e) => e.target.select()} data-testid="local-api-mcp-config" />
            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={copy}>{copied ? t("Copied") : t("Copy")}</button>
        </section>
    );
}
