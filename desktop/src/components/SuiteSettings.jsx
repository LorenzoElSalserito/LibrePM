import { useCallback, useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { useModal } from "../hooks/useModal.js";
import { localeTag } from "../utils/format.js";
import SuiteAdoption from "./SuiteAdoption.jsx";
import SuiteLanSettings from "./SuiteLanSettings.jsx";

const ERRORS = {
    SUITE_PAIRING_CODE: "Wrong or expired code: ask AssociaGo for a new one.",
    SUITE_PAIRING_LOCKED: "Too many wrong codes: wait five minutes, then use a new code.",
    SUITE_ALREADY_PAIRED: "AssociaGo is already paired: unpair it first.",
    SUITE_ADDRESS: "The address must be AssociaGo's on this computer, like http://127.0.0.1:8090/api/suite/v1.",
    SUITE_UNREACHABLE: "AssociaGo does not answer at this address: check that it is open.",
    SUITE_SECRET_STORE: "This installation cannot keep the pairing secret yet: restart LibrePM and try again.",
    SUITE_FORBIDDEN: "Only the profile that paired can unpair.",
    SUITE_FINGERPRINT: "The fingerprint does not match the one you confirmed: read it again and compare it with AssociaGo's.",
    SUITE_PAIRING_REQUEST: "AssociaGo answered with another certificate's fingerprint: do not pair, and check which computer answers at this address.",
    SUITE_LAN_OFF: "Turn on the local network of LibrePM first, below.",
};
const LAN_ADDRESS = "The address must be AssociaGo's on the local network, like https://192.168.1.20:47811/api/suite/v1.";
const STATES = { DELIVERED: "Delivered", WAITING: "Waiting", FAILED: "Not delivered" };
const EVENTS = { "project.created": "Project created", "deliverable.completed": "Deliverable completed", "report.published": "Grant report submitted" };

/**
 * Settings › Suite: pairing with AssociaGo on this computer, in either direction (a code shown here, or the code
 * AssociaGo shows), unpairing, and the events waiting for AssociaGo. Only references travel: register code, name and
 * state, never people or amounts.
 */
export default function SuiteSettings() {
    const { t } = useTranslation();
    const id = useId();
    const [status, setStatus] = useState(null);
    const [shown, setShown] = useState(null);
    const [form, setForm] = useState({ code: "", address: "" });
    const [lan, setLan] = useState(null);
    const [seen, setSeen] = useState(null);
    const [found, setFound] = useState(false);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);

    const modal = useModal();
    const heading = useRef(null);
    const load = useCallback(() => librepm.suiteStatus().then(setStatus).catch(() => setStatus(false)), []);
    useEffect(() => { librepm.suiteLan().then(setLan).catch(() => setLan(null)); }, []);

    useEffect(() => {
        load();
        const bridge = window.librepm;
        if (typeof bridge?.discoverSuitePeer !== "function") return;
        bridge.discoverSuitePeer().then((peer) => {
            if (!peer?.suiteBaseUrl) return;
            setFound(true);
            setForm((f) => (f.address ? f : { ...f, address: peer.suiteBaseUrl }));
        }).catch(() => {});
    }, [load]);

    if (status === null) return null;

    // The fingerprint step belongs to the local network: with it off, an https address is refused like any other.
    const onNetwork = Boolean(lan?.listening) && form.address.trim().startsWith("https:");
    const failure = (error) => {
        const code = error?.data?.code;
        setMessage({ ok: false, text: t(code === "SUITE_ADDRESS" && onNetwork ? LAN_ADDRESS : ERRORS[code] ?? "The pairing did not succeed. Try again.") });
    };
    const run = async (name, action) => {
        setBusy(name);
        setMessage(null);
        try {
            await action();
        } catch (error) {
            failure(error);
        } finally {
            setBusy(null);
        }
    };
    const showCode = () => run("code", async () => setShown(await librepm.suitePairingCode()));
    const readFingerprint = () => run("fingerprint", async () => {
        const answer = await librepm.suiteLanFingerprint(form.address.trim());
        setSeen({ address: form.address.trim(), fingerprint: answer.certFingerprint, confirmed: false });
    });
    const confirmed = !onNetwork || (seen?.address === form.address.trim() && seen.confirmed);
    const pair = (event) => {
        event.preventDefault();
        run("pair", async () => {
            await librepm.suitePairWith(form.code.trim(), form.address.trim(), onNetwork ? seen.fingerprint : undefined);
            setForm((f) => ({ ...f, code: "" }));
            setSeen(null);
            setShown(null);
            setMessage({ ok: true, text: t("LibrePM and AssociaGo are paired.") });
            await load();
        });
    };
    const unpair = async () => {
        const { id: peerId, label } = status.peer;
        const ok = await modal.confirm({ title: t("Unpair {{name}}?", { name: label }),
            message: t("The two apps stop exchanging references. Each keeps its own data; pairing again takes a new code."), danger: true, confirmLabel: t("Unpair") });
        if (!ok) return;
        await run("unpair", async () => {
            await librepm.suiteUnpair(peerId);
            setMessage({ ok: true, text: t("The pairing has ended. References already received stay readable.") });
            await load();
        });
        // Its button is gone, or was off while the server answered: the keyboard goes on from the top of the card.
        heading.current?.focus();
    };
    const retry = (eventId) => run(`retry-${eventId}`, async () => {
        const result = await librepm.suiteRetryEvent(eventId);
        setStatus((s) => ({ ...s, outbox: result.outbox }));
    });
    const time = (iso) => new Date(iso).toLocaleString(localeTag(), { dateStyle: "short", timeStyle: "short" });
    const peer = status?.peer;

    return (
        <div className="card mb-4" data-testid="suite-settings">
            <div className="card-header"><h2 ref={heading} tabIndex={-1}><i className="bi bi-link-45deg me-2" aria-hidden="true"></i>{t("Suite with AssociaGo")}</h2></div>
            <div className="card-body suite-settings">
                <p className="text-body-secondary small">{t("Pair LibrePM with AssociaGo on this computer: each app can look up and link the other's records by register code, name and state. People, amounts and personal data do not travel.")}</p>
                {status === false && <p className="text-danger small" role="alert">{t("The suite settings could not be read.")}</p>}
                {status && !status.secretsAvailable && <p className="text-danger small" role="alert">{t(ERRORS.SUITE_SECRET_STORE)}</p>}

                {status && peer && (
                    <div className="suite-peer mb-3">
                        <p className="mb-1"><strong>{t("Paired with {{name}}", { name: peer.label })}</strong> · {t("since {{date}}", { date: time(peer.pairedAt) })}</p>
                        <p className="text-body-secondary small mb-2 font-monospace">{peer.baseUrl}</p>
                        {peer.lan && (
                            <p className="small mb-2">
                                <span className="badge text-bg-secondary me-2">{t("Local network")}</span>
                                {t("Pinned fingerprint")} <span className="font-monospace text-body-secondary">{peer.certFingerprint}</span>
                            </p>
                        )}
                        {peer.certificateChanged && (
                            <p className="alert alert-danger small py-2" role="alert">
                                {t("AssociaGo now presents another certificate: LibrePM refuses its calls. If AssociaGo regenerated it, unpair and pair again.")}
                            </p>
                        )}
                        {peer.pairedByMe
                            ? <button type="button" className="btn btn-outline-danger btn-sm" onClick={unpair} disabled={busy !== null}>{t("Unpair")}</button>
                            : <p className="text-body-secondary small mb-0">{t(ERRORS.SUITE_FORBIDDEN)}</p>}
                    </div>
                )}

                {status && peer?.pairedByMe && <SuiteAdoption />}

                {status && !peer && (
                    <div className="suite-pairing">
                        <section className="mb-3" aria-labelledby={`${id}-show`}>
                            <h3 className="h6" id={`${id}-show`}>{t("Pair from AssociaGo")}</h3>
                            <p className="text-body-secondary small">{t("Show a code here and type it in AssociaGo, in Settings › Suite.")}</p>
                            <button type="button" className="btn btn-outline-primary btn-sm" onClick={showCode} disabled={busy !== null || !status.secretsAvailable}>
                                {t("Show a pairing code")}
                            </button>
                            {shown && (
                                <p className="suite-code mt-2 mb-0" aria-live="polite">
                                    <span className="font-monospace fs-4" data-testid="suite-code">{shown.code}</span>
                                    <span className="text-body-secondary small ms-2">{t("valid until {{time}}", { time: new Date(shown.expiresAt).toLocaleTimeString(localeTag(), { timeStyle: "short" }) })}</span>
                                </p>
                            )}
                            {shown?.certFingerprint && (
                                <dl className="suite-lan-certificate small mt-2 mb-0">
                                    <dt>{t("Address on the local network")}</dt>
                                    <dd className="font-monospace">{shown.lanBaseUrl}</dd>
                                    <dt>{t("Fingerprint for AssociaGo to compare")}</dt>
                                    <dd className="font-monospace">{shown.certFingerprint}</dd>
                                </dl>
                            )}
                        </section>
                        <form className="mb-3" onSubmit={pair} aria-labelledby={`${id}-type`}>
                            <h3 className="h6" id={`${id}-type`}>{t("Pair with the code AssociaGo shows")}</h3>
                            <div className="grant-form">
                                <div className="grant-field-wide">
                                    <label className="form-label" htmlFor={`${id}-address`}>{lan?.listening ? t("AssociaGo address") : t("AssociaGo address on this computer")}</label>
                                    <input className="form-control form-control-sm font-monospace" id={`${id}-address`} type="url" inputMode="url" spellCheck={false}
                                        value={form.address} onChange={(e) => setForm((f) => ({ ...f, address: e.target.value }))}
                                        placeholder="http://127.0.0.1:8090/api/suite/v1" aria-describedby={`${id}-address-hint`} required />
                                    <p className="grant-meta" id={`${id}-address-hint`}>
                                        {found ? t("Filled in from AssociaGo, which is open.") : t("Open AssociaGo to fill it in, or type the address it shows.")}
                                        {lan?.listening && ` ${t("On another computer of the network, type the https address AssociaGo shows.")}`}
                                    </p>
                                </div>
                                <div>
                                    <label className="form-label" htmlFor={`${id}-code`}>{t("Pairing code")}</label>
                                    <input className="form-control form-control-sm font-monospace text-uppercase" id={`${id}-code`} autoComplete="off" spellCheck={false}
                                        maxLength={8} value={form.code} onChange={(e) => setForm((f) => ({ ...f, code: e.target.value }))} required />
                                </div>
                            </div>
                            {onNetwork && (
                                <div className="suite-lan-check mt-2">
                                    <button type="button" className="btn btn-outline-primary btn-sm" onClick={readFingerprint} disabled={busy !== null}>
                                        {busy === "fingerprint" ? t("Reading…") : t("Read the fingerprint")}
                                    </button>
                                    {seen?.address === form.address.trim() && (
                                        <>
                                            <p className="small mt-2 mb-1">{t("Fingerprint received")} <span className="font-monospace" data-testid="suite-seen-fingerprint">{seen.fingerprint}</span></p>
                                            <div className="form-check">
                                                <input className="form-check-input" type="checkbox" id={`${id}-same`} checked={seen.confirmed}
                                                    onChange={(e) => setSeen((s) => ({ ...s, confirmed: e.target.checked }))} />
                                                <label className="form-check-label small" htmlFor={`${id}-same`}>{t("It is the same fingerprint AssociaGo shows")}</label>
                                            </div>
                                        </>
                                    )}
                                </div>
                            )}
                            <button type="submit" className="btn btn-outline-primary btn-sm mt-2" disabled={busy !== null || !status.secretsAvailable || form.code.trim().length !== 8 || !confirmed}>
                                {busy === "pair" ? t("Pairing…") : t("Pair")}
                            </button>
                        </form>
                    </div>
                )}

                {message && <p className={`small ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}

                {status && <SuiteLanSettings lan={lan} onChange={(view) => { setLan(view); load(); }} canKeepSecrets={status.secretsAvailable} />}

                {status?.outbox?.length > 0 && (
                    <section aria-labelledby={`${id}-outbox`}>
                        <h3 className="h6" id={`${id}-outbox`}>{t("Events for AssociaGo")}</h3>
                        <ul className="list-group list-group-flush suite-outbox">
                            {status.outbox.map((event) => (
                                <li key={event.id} className="list-group-item px-0 d-flex flex-wrap align-items-center gap-2">
                                    <span className="flex-grow-1">{t(EVENTS[event.type] ?? event.type)} · <span className="text-body-secondary small">{time(event.createdAt)}</span></span>
                                    <span className={`badge ${event.state === "DELIVERED" ? "text-bg-success" : event.state === "FAILED" ? "text-bg-danger" : "text-bg-secondary"}`}>{t(STATES[event.state])}</span>
                                    {event.state !== "DELIVERED" && event.lastError && <span className="text-body-secondary small">{t("{{count}} attempts", { count: event.attempts })}</span>}
                                    {event.state !== "DELIVERED" && peer && (
                                        <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => retry(event.id)} disabled={busy !== null}>
                                            {t("Retry now")}
                                        </button>
                                    )}
                                </li>
                            ))}
                        </ul>
                    </section>
                )}
            </div>
        </div>
    );
}
