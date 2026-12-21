import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { localeTag } from "../utils/format.js";

const DEFAULT_PORT = 47812;
const ERRORS = {
    SUITE_LAN_WARNING: "Read the warning and tick it before turning on the local network.",
    SUITE_ADDRESS: "Choose one of this computer's addresses on the local network.",
    SUITE_LAN_PORT: "LibrePM cannot listen on that port: choose another between 1024 and 65535.",
    SUITE_SECRET_STORE: "This installation cannot keep the pairing secret yet: restart LibrePM and try again.",
    SUITE_LAN_UNAVAILABLE: "The local network cannot start in this installation.",
};

/**
 * Settings › Suite › Local network, for this installation: off by default. When a profile turns it on, LibrePM answers
 * only the suite routes at one address of this computer, with HTTPS (TLS 1.3) and its own certificate, whose fingerprint
 * the other app compares and pins. "Regenerate" makes a new certificate and ends the pairings on the network.
 */
export default function SuiteLanSettings({ lan, onChange, canKeepSecrets }) {
    const { t } = useTranslation();
    const id = useId();
    const [form, setForm] = useState({ address: "", port: String(DEFAULT_PORT), acknowledged: false });
    const [confirming, setConfirming] = useState(false);
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);

    useEffect(() => {
        if (!lan) return;
        setForm((f) => ({ ...f, address: lan.candidates.includes(lan.address) ? lan.address : (f.address || lan.candidates[0] || ""), port: String(lan.port) }));
    }, [lan]);

    if (!lan) return null;
    const run = async (name, action, done) => {
        setBusy(name);
        setMessage(null);
        try {
            onChange(await action());
            if (done) setMessage({ ok: true, text: t(done) });
        } catch (error) {
            setMessage({ ok: false, text: t(ERRORS[error?.data?.code] ?? "The local network could not be changed. Try again.") });
        } finally {
            setBusy(null);
        }
    };
    const turnOn = (event) => {
        event.preventDefault();
        run("on", () => librepm.suiteLanSet({ enabled: true, address: form.address, port: Number(form.port), acknowledged: form.acknowledged }),
            "LibrePM answers AssociaGo on the local network.");
    };
    const turnOff = () => run("off", () => librepm.suiteLanSet({ enabled: false }), "The local network is off.");
    const regenerate = () => run("regenerate", async () => {
        const view = await librepm.suiteLanRegenerate();
        setConfirming(false);
        return view;
    }, "New certificate made. Pair AssociaGo again on the local network.");
    const day = (iso) => new Date(iso).toLocaleDateString(localeTag(), { dateStyle: "long" });
    const port = Number(form.port);
    const portValid = Number.isInteger(port) && port >= 1024 && port <= 65535;

    return (
        <section className="mb-3 pt-3 border-top" aria-labelledby={`${id}-title`} data-testid="suite-lan">
            <h3 className="h6" id={`${id}-title`}>{t("Local network")}</h3>
            <p className="text-body-secondary small">
                {t("Off by default. Turn it on only when AssociaGo runs on another computer of this network: LibrePM then answers the suite, and nothing else, at the address you choose, over an encrypted connection with its own certificate.")}
            </p>

            {lan.enabled ? (
                <>
                    {lan.listening
                        ? <p className="small mb-2">{t("Listening at")} <span className="font-monospace">{lan.baseUrl}</span></p>
                        : <p className="text-danger small mb-2" role="alert">{t("Not listening: the address {{address}} is no longer on this computer, or the port is busy. Turn it off and on again with another address.", { address: lan.address })}</p>}
                    {lan.fingerprint && (
                        <dl className="suite-lan-certificate small mb-2">
                            <dt>{t("Certificate fingerprint")}</dt>
                            <dd className="font-monospace" data-testid="suite-lan-fingerprint">{lan.fingerprint}</dd>
                            <dt>{t("Certificate valid until")}</dt>
                            <dd>{day(lan.expiresAt)}</dd>
                        </dl>
                    )}
                    {lan.expiresSoon && (
                        <p className="alert alert-warning small py-2" role="alert">
                            {t("The certificate expires on {{date}}: regenerate it, then pair AssociaGo again.", { date: day(lan.expiresAt) })}
                        </p>
                    )}
                    {confirming ? (
                        <div className="suite-lan-confirm" role="group" aria-labelledby={`${id}-confirm`}>
                            <p className="small mb-2" id={`${id}-confirm`}>{t("A new certificate ends the pairings on the local network: AssociaGo will have to pair again.")}</p>
                            <div className="d-flex flex-wrap gap-2">
                                <button type="button" className="btn btn-danger btn-sm" onClick={regenerate} disabled={busy !== null}>
                                    {busy === "regenerate" ? t("Regenerating…") : t("Regenerate the certificate")}
                                </button>
                                <button type="button" className="btn btn-outline-secondary btn-sm" onClick={() => setConfirming(false)} disabled={busy !== null}>{t("Cancel")}</button>
                            </div>
                        </div>
                    ) : (
                        <div className="d-flex flex-wrap gap-2">
                            <button type="button" className="btn btn-outline-secondary btn-sm" onClick={turnOff} disabled={busy !== null}>{t("Turn off the local network")}</button>
                            <button type="button" className="btn btn-outline-danger btn-sm" onClick={() => setConfirming(true)} disabled={busy !== null || !canKeepSecrets}>{t("Regenerate…")}</button>
                        </div>
                    )}
                </>
            ) : lan.candidates.length === 0 ? (
                <p className="text-body-secondary small mb-0">{t("This computer has no address on a local network.")}</p>
            ) : (
                <form onSubmit={turnOn}>
                    <div className="grant-form">
                        <div className="grant-field-wide">
                            <label className="form-label" htmlFor={`${id}-address`}>{t("Address of this computer")}</label>
                            <select className="form-select form-select-sm font-monospace" id={`${id}-address`} value={form.address}
                                onChange={(e) => setForm((f) => ({ ...f, address: e.target.value }))}>
                                {lan.candidates.map((address) => <option key={address} value={address}>{address}</option>)}
                            </select>
                        </div>
                        <div>
                            <label className="form-label" htmlFor={`${id}-port`}>{t("Port")}</label>
                            <input className="form-control form-control-sm font-monospace" id={`${id}-port`} type="number" inputMode="numeric"
                                min={1024} max={65535} value={form.port} onChange={(e) => setForm((f) => ({ ...f, port: e.target.value }))}
                                aria-invalid={!portValid} required />
                        </div>
                    </div>
                    <div className="form-check mt-2">
                        <input className="form-check-input" type="checkbox" id={`${id}-ack`} checked={form.acknowledged}
                            onChange={(e) => setForm((f) => ({ ...f, acknowledged: e.target.checked }))} />
                        <label className="form-check-label small" htmlFor={`${id}-ack`}>
                            {t("I understand: other computers of this network can reach the suite routes of LibrePM, which answer only an app that is paired and presents its certificate.")}
                        </label>
                    </div>
                    <button type="submit" className="btn btn-outline-primary btn-sm mt-2"
                        disabled={busy !== null || !canKeepSecrets || !form.acknowledged || !form.address || !portValid}>
                        {busy === "on" ? t("Turning on…") : t("Turn on the local network")}
                    </button>
                </form>
            )}
            {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
        </section>
    );
}
