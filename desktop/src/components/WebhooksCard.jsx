import { useCallback, useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag } from "../utils/format.js";

const EVENTS = {
    "project.created": "Project created",
    "task.created": "Task created",
    "task.completed": "Task completed",
    "deliverable.completed": "Deliverable completed",
    "report.published": "Grant report submitted",
    "webhook.test": "Test",
};
const STATES = { DELIVERED: "Delivered", WAITING: "Waiting", FAILED: "Not delivered" };
const FAILURES = {
    UNREACHABLE: "Not reachable",
    ADDRESS_REFUSED: "The address now points to this computer or a private network",
    SECRET_UNREADABLE: "The secret cannot be read on this installation: add the destination again",
};
const EMPTY = { name: "", url: "", events: ["task.completed"], allowPrivateNetwork: false };

/** The reason a destination was refused, in the words of the card. */
function refusal(error) {
    if (error?.status === 409) return "At most 10 destinations per profile: remove one first.";
    const text = String(error?.message ?? "");
    if (text.includes("private network")) return "This address is on this computer or a private network: allow it below if you trust the program.";
    if (text.includes("https://")) return "Public addresses need https://.";
    if (text.includes("host")) return "The address cannot be reached: check its name.";
    return "Check the name, the address and the events, then try again.";
}

/**
 * Integrations › Outbound webhooks: the destinations of this profile that hear of the chosen events of the projects
 * it reads, each request signed with a secret shown once; a test delivery, the last deliveries and a retry.
 */
export default function WebhooksCard() {
    const { t } = useTranslation();
    const id = useId();
    const modal = useModal();
    const [status, setStatus] = useState(null);
    const [form, setForm] = useState(EMPTY);
    const [created, setCreated] = useState(null);
    const [copied, setCopied] = useState(false);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);

    const load = useCallback(() => librepm.webhooksStatus().then(setStatus).catch(() => setStatus(false)), []);
    useEffect(() => { load(); }, [load]);

    if (status === null) return null;

    const run = async (name, action) => {
        setBusy(name);
        setMessage(null);
        try {
            await action();
        } catch (error) {
            setMessage({ ok: false, text: t("Something went wrong: try again.") });
            console.warn("[Webhooks]", error);
        } finally {
            setBusy(null);
        }
    };
    const failure = (code) => (FAILURES[code] ? t(FAILURES[code]) : code);
    const time = (iso) => new Date(iso).toLocaleString(localeTag(), { dateStyle: "short", timeStyle: "short" });
    const toggleEvent = (event) => setForm((f) => ({
        ...f, events: f.events.includes(event) ? f.events.filter((e) => e !== event) : [...f.events, event],
    }));
    const create = async (event) => {
        event.preventDefault();
        setBusy("create");
        setMessage(null);
        try {
            const endpoint = await librepm.webhooksCreate({ ...form, name: form.name.trim(), url: form.url.trim() });
            setCreated(endpoint);
            setCopied(false);
            setForm(EMPTY);
            await load();
        } catch (error) {
            setMessage({ ok: false, text: t(refusal(error)) });
        } finally {
            setBusy(null);
        }
    };
    const copy = async () => {
        try {
            await navigator.clipboard.writeText(created.secret);
            setCopied(true);
        } catch {
            setCopied(false);
        }
    };
    const remove = async (endpoint) => {
        const ok = await modal.confirm({ title: t("Remove the destination?"), name: endpoint.url,
            message: t("Nothing more is sent to it, and its deliveries are removed too."), danger: true, confirmLabel: t("Remove") });
        if (!ok) return;
        run(`remove-${endpoint.id}`, async () => {
            await librepm.webhooksDelete(endpoint.id);
            if (created?.id === endpoint.id) setCreated(null);
            await load();
        });
    };
    const test = (endpoint) => run(`test-${endpoint.id}`, async () => {
        const delivery = await librepm.webhooksTest(endpoint.id);
        setMessage(delivery.state === "DELIVERED"
            ? { ok: true, text: t("The test reached “{{name}}”.", { name: endpoint.name }) }
            : { ok: false, text: t("The test did not reach “{{name}}”: {{error}}", { name: endpoint.name, error: failure(delivery.lastError) }) });
        await load();
    });
    const retry = (delivery) => run(`retry-${delivery.id}`, async () => {
        await librepm.webhooksRetry(delivery.id);
        await load();
    });

    return (
        <div className="card mb-4" data-testid="webhooks-card">
            <div className="card-header">
                <h2><i className="bi bi-send me-2" aria-hidden="true"></i>{t("Outbound webhooks")}</h2>
            </div>
            <div className="card-body">
                <p className="small text-body-secondary">
                    {t("Another program hears of the events of the projects you can read. Each request is signed with a secret that only that program knows; names, codes and states travel, never descriptions, people or amounts.")}
                </p>
                {status === false || !status.secretsAvailable ? (
                    <p className="small mb-0" role="status">{t("This installation cannot keep secrets yet, so webhooks are not available.")}</p>
                ) : (
                    <>
                        {created && (
                            <div className="alert alert-success" role="status" data-testid="webhooks-created">
                                <p className="small mb-2"><strong>{t("Copy the signing secret now: it will not be shown again.")}</strong></p>
                                <div className="input-group input-group-sm">
                                    <input className="form-control font-monospace" readOnly value={created.secret} aria-label={t("Signing secret")}
                                        data-testid="webhooks-secret" onFocus={(e) => e.target.select()} />
                                    <button type="button" className="btn btn-outline-secondary" onClick={copy}>{copied ? t("Copied") : t("Copy")}</button>
                                </div>
                            </div>
                        )}

                        <form className="mb-3" onSubmit={create} aria-labelledby={`${id}-new`}>
                            <h3 className="h6 small text-body-secondary" id={`${id}-new`}>{t("New destination")}</h3>
                            <div className="grant-form">
                                <div>
                                    <label className="form-label" htmlFor={`${id}-name`}>{t("Name")}</label>
                                    <input className="form-control form-control-sm" id={`${id}-name`} maxLength={80} value={form.name}
                                        onChange={(e) => setForm((f) => ({ ...f, name: e.target.value }))} placeholder={t("e.g. team chat")} required />
                                </div>
                                <div className="grant-field-wide">
                                    <label className="form-label" htmlFor={`${id}-url`}>{t("Address")}</label>
                                    <input className="form-control form-control-sm font-monospace" id={`${id}-url`} type="url" maxLength={500} value={form.url}
                                        onChange={(e) => setForm((f) => ({ ...f, url: e.target.value }))} placeholder="https://hooks.example.org/librepm" required />
                                </div>
                                <fieldset className="grant-field-wide">
                                    <legend className="form-label fs-6">{t("Events")}</legend>
                                    {status.events.map((event) => (
                                        <div className="form-check" key={event}>
                                            <input className="form-check-input" type="checkbox" id={`${id}-${event}`} checked={form.events.includes(event)}
                                                onChange={() => toggleEvent(event)} />
                                            <label className="form-check-label" htmlFor={`${id}-${event}`}>
                                                {t(EVENTS[event] ?? event)} <span className="text-body-secondary small font-monospace">{event}</span>
                                            </label>
                                        </div>
                                    ))}
                                </fieldset>
                                <div className="grant-field-wide form-check">
                                    <input className="form-check-input" type="checkbox" id={`${id}-private`} checked={form.allowPrivateNetwork}
                                        aria-describedby={`${id}-private-help`}
                                        onChange={(e) => setForm((f) => ({ ...f, allowPrivateNetwork: e.target.checked }))} />
                                    <label className="form-check-label" htmlFor={`${id}-private`}>{t("Allow this computer and the private network")}</label>
                                    <div className="form-text" id={`${id}-private-help`}>
                                        {t("Only for a program you trust: it can then be reached over http:// too.")}
                                    </div>
                                </div>
                            </div>
                            <button type="submit" className="btn btn-outline-primary btn-sm mt-2"
                                disabled={busy !== null || !form.name.trim() || !form.url.trim() || form.events.length === 0}>
                                {busy === "create" ? t("Adding…") : t("Add destination")}
                            </button>
                        </form>

                        <section aria-labelledby={`${id}-list`}>
                            <h3 className="h6" id={`${id}-list`}>{t("Destinations")}</h3>
                            {status.endpoints.length === 0 ? (
                                <p className="small text-body-secondary">{t("No destinations yet.")}</p>
                            ) : (
                                <ul className="list-group list-group-flush" data-testid="webhooks-endpoints">
                                    {status.endpoints.map((endpoint) => (
                                        <li key={endpoint.id} className="list-group-item px-0 d-flex flex-wrap align-items-center gap-2">
                                            <span className="flex-grow-1 text-break">
                                                <strong>{endpoint.name}</strong> <span className="text-body-secondary small font-monospace">{endpoint.url}</span>
                                                <br />
                                                <span className="text-body-secondary small">{endpoint.events.map((e) => t(EVENTS[e] ?? e)).join(" · ")}</span>
                                            </span>
                                            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => test(endpoint)} disabled={busy !== null}
                                                aria-label={t("Send a test to {{name}}", { name: endpoint.name })}>
                                                {busy === `test-${endpoint.id}` ? t("Sending…") : t("Send a test")}
                                            </button>
                                            <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => remove(endpoint)} disabled={busy !== null}
                                                aria-label={t("Remove {{name}}", { name: endpoint.name })}>
                                                {t("Remove")}
                                            </button>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </section>

                        {status.deliveries.length > 0 && (
                            <section aria-labelledby={`${id}-deliveries`} className="mt-3">
                                <h3 className="h6" id={`${id}-deliveries`}>{t("Last deliveries")}</h3>
                                <ul className="list-group list-group-flush" data-testid="webhooks-deliveries">
                                    {status.deliveries.map((delivery) => (
                                        <li key={delivery.id} className="list-group-item px-0 d-flex flex-wrap align-items-center gap-2">
                                            <span className="flex-grow-1">
                                                {t(EVENTS[delivery.type] ?? delivery.type)} · {delivery.endpointName}
                                                {" · "}<span className="text-body-secondary small">{time(delivery.createdAt)}</span>
                                                {delivery.state !== "DELIVERED" && delivery.lastError && (
                                                    <><br /><span className="text-body-secondary small">{failure(delivery.lastError)} · {t("{{count}} attempts", { count: delivery.attempts })}</span></>
                                                )}
                                            </span>
                                            <span className={`badge ${delivery.state === "DELIVERED" ? "text-bg-success" : delivery.state === "FAILED" ? "text-bg-danger" : "text-bg-secondary"}`}>
                                                {t(STATES[delivery.state])}
                                            </span>
                                            {delivery.state !== "DELIVERED" && (
                                                <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => retry(delivery)} disabled={busy !== null}>
                                                    {t("Retry now")}
                                                </button>
                                            )}
                                        </li>
                                    ))}
                                </ul>
                            </section>
                        )}
                    </>
                )}

                {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
            </div>
        </div>
    );
}
