import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import PrivacyNoticeModal from "./PrivacyNoticeModal.jsx";
import { librepm } from "../api/librepm.js";

export default function DatabaseSettings({ activeEngine, standalone = false }) {
    const { t, i18n } = useTranslation();
    const bridge = window.librepm?.database;
    const [configuration, setConfiguration] = useState(null);
    const [form, setForm] = useState(null);
    const [busy, setBusy] = useState(false);
    const [result, setResult] = useState(null);
    const [readError, setReadError] = useState(false);
    const [privacyOpen, setPrivacyOpen] = useState(false);
    useEffect(() => {
        if (!bridge) return;
        let cancelled = false;
        bridge.read().then(response => {
            if (cancelled) return;
            if (!response.ok) { setReadError(true); return; }
            setConfiguration(response.configuration);
            setForm({ ...response.configuration, rememberPassword: response.configuration.rememberPassword && response.configuration.canRememberPassword, password: "" });
            if (response.configuration.problem) setResult({ ok: false, code: response.configuration.problem });
        }).catch(() => { if (!cancelled) setReadError(true); });
        return () => { cancelled = true; };
    }, [bridge]);

    function change(key, value) {
        setForm(previous => ({ ...previous, [key]: value }));
        setResult(null);
    }
    async function perform(operation) {
        setBusy(true);
        setResult(null);
        try {
            const response = await bridge[operation]({ ...form, keepPassword: true, rememberPassword: form.engine === "mariadb" && form.rememberPassword,
                language: i18n.resolvedLanguage?.startsWith("en") ? "en" : "it" });
            if (response.backendRestarted) await librepm.reconnectBackend();
            setResult(response);
            if (response.ok && operation === "apply") {
                // Reload resolves the new backend port and clears all in-memory user/project state.
                window.location.replace(`${window.location.pathname}?databaseChanged=1`);
            }
        } catch { setResult({ ok: false, code: "DB_OPERATION_FAILED" }); }
        finally { setBusy(false); }
    }
    const content = <><section className="card mb-4" aria-labelledby="database-title" data-testid="database-settings">
        <div className="card-header"><h2 id="database-title">{t("database.title")}</h2></div>
        <div className="card-body">
            {activeEngine && <p data-testid="database-active">{t("database.active", { engine: activeEngine === "mariadb" ? "MariaDB" : "SQLite" })}</p>}
            <p className="small text-muted">{t("database.description")}</p>
            {!bridge ? <p role="note">{t("database.desktopOnly")}</p> : readError ? <p role="alert">{t("database.errors.DB_OPERATION_FAILED")}</p> : !form ? <p role="status">{t("database.loading")}</p> : <>
                {!configuration.managed && <p role="note">{t("database.external")}</p>}
                <fieldset disabled={busy || !configuration.managed}>
                    <div className="row g-3">
                        <div className="col-md-6"><label className="form-label" htmlFor="db-engine">{t("database.engine")}</label>
                            <select className="form-select" id="db-engine" value={form.engine} onChange={event => change("engine", event.target.value)}>
                                <option value="sqlite">SQLite</option><option value="mariadb">MariaDB</option>
                            </select></div>
                        {form.engine === "mariadb" && <>
                            {[['host', 'text'], ['port', 'number'], ['database', 'text'], ['username', 'text']].map(([key, type]) => <div className="col-md-6" key={key}>
                                <label className="form-label" htmlFor={`db-${key}`}>{t(`database.${key}`)}</label>
                                <input className="form-control" id={`db-${key}`} type={type} value={form[key]} autoComplete="off"
                                    {...(key === "port" ? { min: 1, max: 65535 } : {})} onChange={event => change(key, event.target.value)} />
                            </div>)}
                            <div className="col-md-6"><label className="form-label" htmlFor="db-password">{t("database.password")}</label>
                                <input className="form-control" id="db-password" type="password" autoComplete="new-password" value={form.password}
                                    placeholder={configuration.hasPassword ? t("database.keepPassword") : ""} onChange={event => change("password", event.target.value)} /></div>
                            <div className="col-12"><div className="form-check">
                                <input className="form-check-input" id="db-tls" type="checkbox" checked={form.tls} onChange={event => change("tls", event.target.checked)} />
                                <label className="form-check-label" htmlFor="db-tls">{t("database.tls")}</label>
                            </div><div className="form-check mt-2">
                                <input className="form-check-input" id="db-remember" type="checkbox" disabled={!configuration.canRememberPassword}
                                    checked={form.rememberPassword && configuration.canRememberPassword} onChange={event => change("rememberPassword", event.target.checked)} />
                                <label className="form-check-label" htmlFor="db-remember">{t("database.remember")}</label>
                            </div><p className="small text-muted mt-2">{t(configuration.canRememberPassword ? "database.secretStorage" : "database.sessionOnly")}</p></div>
                        </>}
                    </div>
                    <div className="d-flex gap-2 flex-wrap mt-3">
                        <button className="btn btn-outline-primary" type="button" onClick={() => perform("test")} data-testid="database-test">{t("database.test")}</button>
                        {result?.ok && result.needsInitialization && <button className="btn btn-outline-primary" type="button" onClick={() => perform("initialize")} data-testid="database-initialize">{t("database.initialize")}</button>}
                        <button className="btn btn-primary" type="button" onClick={() => form.engine === "mariadb" ? setPrivacyOpen(true) : perform("apply")} data-testid="database-apply">{t("database.apply")}</button>
                    </div>
                </fieldset>
                {busy && <p className="mt-3 mb-0" role="status">{t("database.working")}</p>}
                {result && <p className={`alert mt-3 mb-0 ${result.ok ? "alert-success" : "alert-warning"}`} role={result.ok ? "status" : "alert"}>
                    {result.ok ? t(result.needsInitialization ? "database.empty" : "database.ready") : t(`database.errors.${result.code}`, { defaultValue: t("database.errors.DB_OPERATION_FAILED") })}
                </p>}
            </>}
        </div>
    </section>{privacyOpen && <PrivacyNoticeModal remote onAcknowledge={() => { setPrivacyOpen(false); perform("apply"); }} />}</>;
    const colorMode = document.documentElement.dataset.theme || (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
    return standalone ? <main className="jl-root database-setup" data-theme={colorMode}>
        <div className="container py-4" style={{ maxWidth: "53.125rem" }}>{content}</div>
    </main> : content;
}
