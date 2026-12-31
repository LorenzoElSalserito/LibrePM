import { useCallback, useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag, labelOnly } from "../utils/format.js";
import McpSetup from "./McpSetup.jsx";

const SCOPES = {
    "projects:read": "Read projects",
    "workitems:read": "Read tasks",
    "workitems:write": "Create and change tasks",
    "reports:read": "Read metrics and reports",
    "meetings:read": "Read meetings",
    "meetings:write": "Add actions to meetings",
    "wiki:read": "Read the wiki",
    "wiki:write": "Write new versions of wiki pages",
    "documents:read": "Read the document register",
    "iterations:read": "Read iterations and versions",
    "time:read": "Read logged time",
    "grants:read": "Read grant deadlines",
};
const EMPTY = { name: "", scopes: ["projects:read", "workitems:read"], expiresInDays: 30 };

/**
 * Settings › Local API: other programs on this computer read and change data through personal tokens. Off by
 * default; turning it on needs the warning accepted. A token is shown once, acts for this profile within its scopes and
 * ends when it expires or is revoked.
 */
export default function LocalApiSettings() {
    const { t } = useTranslation();
    const modal = useModal();
    const id = useId();
    const [status, setStatus] = useState(null);
    const [confirming, setConfirming] = useState(false);
    const [accepted, setAccepted] = useState(false);
    const [form, setForm] = useState(EMPTY);
    const [created, setCreated] = useState(null);
    const [copied, setCopied] = useState(false);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);
    const tokensHeading = useRef(null);

    const load = useCallback(() => librepm.localApiStatus().then(setStatus).catch(() => setStatus(false)), []);
    useEffect(() => { load(); }, [load]);

    if (status === null) return null;

    const run = async (name, action, failure) => {
        setBusy(name);
        setMessage(null);
        try {
            await action();
        } catch (error) {
            setMessage({ ok: false, text: t(failure(error)) });
        } finally {
            setBusy(null);
        }
    };
    const date = (iso) => new Date(iso).toLocaleDateString(localeTag(), { dateStyle: "medium" });
    const turnOn = () => run("switch", async () => {
        setStatus(await librepm.localApiSetEnabled(true, accepted));
        setConfirming(false);
        setAccepted(false);
    }, () => "The local API could not be turned on.");
    const turnOff = () => run("switch", async () => {
        setStatus(await librepm.localApiSetEnabled(false, false));
    }, () => "The local API could not be turned off.");
    const toggleScope = (scope) => setForm((f) => ({
        ...f, scopes: f.scopes.includes(scope) ? f.scopes.filter((s) => s !== scope) : [...f.scopes, scope],
    }));
    const create = (event) => {
        event.preventDefault();
        run("create", async () => {
            const token = await librepm.localApiCreateToken(form.name.trim(), form.scopes, Number(form.expiresInDays));
            setCreated(token);
            setCopied(false);
            setForm(EMPTY);
            await load();
        }, (error) => error?.status === 409
            ? "At most 20 tokens per profile: revoke one first."
            : "Check the name, the permissions and the expiry, then try again.");
    };
    const copy = async () => {
        try {
            await navigator.clipboard.writeText(created.secret);
            setCopied(true);
        } catch {
            setCopied(false);
        }
    };
    const revoke = async (token) => {
        // An expired token no longer opens anything, so nothing stops working.
        if (!token.expired && !await modal.confirm({ title: t("Revoke this token?"), name: token.name,
            message: t("Programs that use it are refused at once, and it cannot be turned on again."), danger: true, confirmLabel: t("Revoke") })) return;
        await run(`revoke-${token.id}`, async () => {
            await librepm.localApiRevokeToken(token.id);
            if (created?.id === token.id) setCreated(null);
            setMessage({ ok: true, text: t("Token “{{name}}” revoked: programs that use it are refused from now on.", { name: token.name }) });
            await load();
        }, () => "The token could not be revoked.");
        // Its button is gone: the keyboard goes on from the list.
        tokensHeading.current?.focus();
    };

    return (
        <div className="card mb-4" data-testid="local-api-settings">
            <div className="card-header"><h2><i className="bi bi-plug me-2" aria-hidden="true"></i>{t("Local API")}</h2></div>
            <div className="card-body local-api-settings">
                <p className="text-body-secondary small">{t("Other programs on this computer, such as scripts or an assistant, can read and change your data through personal tokens. LibrePM answers them only on this computer.")}</p>
                {status === false && <p className="text-danger small" role="alert">{t("The local API settings could not be read.")}</p>}

                {status && status.enabled && (
                    <section className="mb-3" aria-labelledby={`${id}-on`}>
                        <p className="mb-1" id={`${id}-on`}>
                            <span className="badge text-bg-success me-2">{t("localApi.on")}</span>
                            {status.enabledByName
                                ? t("Turned on by {{name}} on {{date}}", { name: status.enabledByName, date: date(status.enabledAt) })
                                : t("Turned on on {{date}}", { date: date(status.enabledAt) })}
                        </p>
                        <p className="text-body-secondary small mb-1">{labelOnly(t("Address"))} <span className="font-monospace" data-testid="local-api-address">{status.baseUrl}</span></p>
                        <p className="text-body-secondary small mb-2">{labelOnly(t("Description of the routes (OpenAPI)"))} <span className="font-monospace">{status.baseUrl}/openapi.json, openapi-areas.json</span></p>
                        <p className="text-body-secondary small mb-2" data-testid="local-api-port-hint">{t("The port changes each time LibrePM starts: programs read the current one in config/backend.port, in LibrePM's data folder. The configuration for AI assistants below already does.")}</p>
                        <button type="button" className="btn btn-outline-danger btn-sm" onClick={turnOff} disabled={busy !== null}>{t("Turn off the local API")}</button>
                    </section>
                )}

                {status && !status.enabled && !confirming && (
                    <section className="mb-3">
                        <p className="mb-2"><span className="badge text-bg-secondary me-2">{t("localApi.off")}</span>{t("No program can use the local API.")}</p>
                        <button type="button" className="btn btn-outline-primary btn-sm" onClick={() => setConfirming(true)} disabled={busy !== null}>{t("Turn on the local API…")}</button>
                    </section>
                )}

                {status && !status.enabled && confirming && (
                    <section className="alert alert-warning mb-3" aria-labelledby={`${id}-warning`}>
                        <h3 className="h6" id={`${id}-warning`}>{t("Before turning on the local API")}</h3>
                        <ul className="small mb-2 ps-3">
                            <li>{t("A program with a token reads and changes what the token's permissions allow, as if it were you.")}</li>
                            <li>{t("Give tokens only to programs you trust, with the fewest permissions and the shortest expiry they need.")}</li>
                            <li>{t("Programs on other computers are always refused.")}</li>
                        </ul>
                        <div className="form-check mb-2">
                            <input className="form-check-input" id={`${id}-accept`} type="checkbox" checked={accepted} onChange={(e) => setAccepted(e.target.checked)} />
                            <label className="form-check-label" htmlFor={`${id}-accept`}>{t("I understand")}</label>
                        </div>
                        <div className="d-flex gap-2">
                            <button type="button" className="btn btn-primary btn-sm" onClick={turnOn} disabled={!accepted || busy !== null}>{t("Turn on")}</button>
                            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => { setConfirming(false); setAccepted(false); }}>{t("Cancel")}</button>
                        </div>
                    </section>
                )}

                {status && (
                    <section aria-labelledby={`${id}-tokens`}>
                        <h3 className="h6" id={`${id}-tokens`} ref={tokensHeading} tabIndex={-1}>{t("Your personal tokens")}</h3>
                        {!status.enabled && <p className="text-body-secondary small">{t("Tokens work only while the local API is on.")}</p>}

                        {created && (
                            <div className="alert alert-success" role="status" data-testid="local-api-created">
                                <p className="small mb-2"><strong>{t("Copy the token now: it will not be shown again.")}</strong></p>
                                <div className="input-group input-group-sm">
                                    <input className="form-control font-monospace" readOnly value={created.secret} aria-label={t("New token")} data-testid="local-api-secret"
                                        onFocus={(e) => e.target.select()} />
                                    <button type="button" className="btn btn-outline-secondary" onClick={copy}>{copied ? t("Copied") : t("Copy")}</button>
                                </div>
                            </div>
                        )}

                        <form className="mb-3" onSubmit={create} aria-labelledby={`${id}-new`}>
                            <h4 className="h6 small text-body-secondary" id={`${id}-new`}>{t("New token")}</h4>
                            <div className="grant-form">
                                <div className="grant-field-wide">
                                    <label className="form-label" htmlFor={`${id}-name`}>{t("Name")}</label>
                                    <input className="form-control form-control-sm" id={`${id}-name`} maxLength={80} value={form.name}
                                        onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))} placeholder={t("e.g. calendar script")} required />
                                </div>
                                <div>
                                    <label className="form-label" htmlFor={`${id}-expiry`}>{t("Expires after")}</label>
                                    <select className="form-select form-select-sm" id={`${id}-expiry`} value={form.expiresInDays}
                                        onChange={(e) => setForm((f) => ({ ...f, expiresInDays: Number(e.target.value) }))}>
                                        {status.expiryDays.map((days) => <option key={days} value={days}>{t("{{count}} days", { count: days })}</option>)}
                                    </select>
                                </div>
                                <fieldset className="grant-field-wide">
                                    <legend className="form-label fs-6">{t("Permissions")}</legend>
                                    <div className="local-api-scopes">
                                        {status.scopes.map((scope) => (
                                            <div className="form-check" key={scope}>
                                                <input className="form-check-input" type="checkbox" id={`${id}-${scope}`} checked={form.scopes.includes(scope)}
                                                    onChange={() => toggleScope(scope)} />
                                                <label className="form-check-label" htmlFor={`${id}-${scope}`}>
                                                    {t(SCOPES[scope] ?? scope)} <span className="text-body-secondary small font-monospace">{scope}</span>
                                                </label>
                                            </div>
                                        ))}
                                    </div>
                                </fieldset>
                            </div>
                            <button type="submit" className="btn btn-outline-primary btn-sm mt-2" disabled={busy !== null || !form.name.trim() || form.scopes.length === 0}>
                                {busy === "create" ? t("Creating…") : t("Create token")}
                            </button>
                        </form>

                        {status.tokens.length === 0
                            ? <p className="text-body-secondary small mb-0">{t("No tokens yet.")}</p>
                            : (
                                <ul className="list-group list-group-flush" data-testid="local-api-tokens">
                                    {status.tokens.map((token) => (
                                        <li key={token.id} className="list-group-item px-0 d-flex flex-wrap align-items-center gap-2">
                                            <span className="flex-grow-1">
                                                <strong>{token.name}</strong> <span className="text-body-secondary small font-monospace">…{token.hint}</span>
                                                <br />
                                                <span className="text-body-secondary small">
                                                    {token.scopes.map((s) => t(SCOPES[s] ?? s)).join(" · ")}
                                                    {" · "}
                                                    {token.lastUsedAt ? t("last used on {{date}}", { date: date(token.lastUsedAt) }) : t("never used")}
                                                </span>
                                            </span>
                                            {token.expired
                                                ? <span className="badge text-bg-danger">{t("Expired")}</span>
                                                : <span className="text-body-secondary small">{t("expires on {{date}}", { date: date(token.expiresAt) })}</span>}
                                            <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => revoke(token)} disabled={busy !== null}
                                                aria-label={t("Revoke {{name}}", { name: token.name })}>
                                                {t("Revoke")}
                                            </button>
                                        </li>
                                    ))}
                                </ul>
                            )}
                    </section>
                )}

                {status?.enabled && <McpSetup baseUrl={status.baseUrl} token={created?.secret} />}

                {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
            </div>
        </div>
    );
}
