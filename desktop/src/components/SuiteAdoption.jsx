import { useEffect, useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "@api/librepm.js";
import { orEmpty } from "../utils/load-failed.js";

const TARGETS = { PROJECT: "Propose as projects", PERSON: "Propose as people", REFERENCE: "Keep as references" };
const TYPES = { event: "Events", activity: "Activities", member: "Members", volunteer: "Volunteers", assembly: "Assemblies" };
const ERRORS = {
    SUITE_REFUSED: "AssociaGo refused the pairing: unpair and pair again.",
    SUITE_ANSWER: "AssociaGo answered something unexpected: try again later.",
    SUITE_UNREACHABLE: "AssociaGo does not answer at this address: check that it is open.",
    SUITE_CERTIFICATE_CHANGED: "AssociaGo now presents another certificate: LibrePM refuses its calls. If AssociaGo regenerated it, unpair and pair again.",
};

/**
 * Settings › Suite › Adoption, for the profile that paired: read AssociaGo's references and choose, for each type,
 * whether they become proposals of projects or of people, or stay references. Each proposal waits in "Complete the
 * data" with the match by name, if there is one; nothing is linked by itself.
 */
export default function SuiteAdoption() {
    const { t } = useTranslation();
    const id = useId();
    const [types, setTypes] = useState(null);
    const [choices, setChoices] = useState({});
    const [busy, setBusy] = useState(null);
    const [message, setMessage] = useState(null);

    const show = (list) => {
        setTypes(list);
        setChoices(Object.fromEntries(list.map((row) => [row.type, row.suggested])));
    };
    useEffect(() => { librepm.suiteAdoption().then((answer) => show(answer.types)).catch((error) => setTypes(orEmpty([])(error))); }, []);

    const run = async (name, action) => {
        setBusy(name);
        setMessage(null);
        try {
            await action();
        } catch (error) {
            setMessage({ ok: false, text: t(ERRORS[error?.data?.code] ?? "The adoption did not succeed. Try again.") });
        } finally {
            setBusy(null);
        }
    };
    const read = () => run("read", async () => show((await librepm.suiteAdoptionFetch()).types));
    const propose = () => run("propose", async () => {
        const result = await librepm.suiteAdoptionPropose(choices);
        show((await librepm.suiteAdoption()).types);
        setMessage({ ok: true, text: result.proposals === 0
            ? t("No new proposal: every reference of these types is already linked or proposed.")
            : `${t("{{count}} proposals wait in Complete the data", { count: result.proposals })} ${t("{{count}} with a match by name.", { count: result.matched })}` });
    });
    if (types === null) return null;
    const open = types.filter((row) => row.count > row.linked + row.proposed);
    const any = open.some((row) => choices[row.type] !== "REFERENCE");

    return (
        <section className="mb-3 pt-3 border-top" aria-labelledby={`${id}-title`} data-testid="suite-adoption">
            <h3 className="h6" id={`${id}-title`}>{t("Adoption")}</h3>
            <p className="text-body-secondary small">
                {t("Used AssociaGo before LibrePM, or the other way round? Read AssociaGo's references and choose what each kind becomes. Nothing is linked by itself: each match waits in Complete the data for your choice.")}
            </p>
            <button type="button" className="btn btn-outline-primary btn-sm mb-3" onClick={read} disabled={busy !== null}>
                {busy === "read" ? t("Reading…") : types.length > 0 ? t("Read AssociaGo's references again") : t("Read AssociaGo's references")}
            </button>
            {types.length > 0 && (
                <>
                    <div className="table-responsive">
                        <table className="table table-sm align-middle mb-2">
                            <caption className="caption-top">{t("References of AssociaGo by kind")}</caption>
                            <thead>
                                <tr>
                                    <th scope="col">{t("Kind")}</th>
                                    <th scope="col" className="text-end">{t("References")}</th>
                                    <th scope="col" className="text-end">{t("Already linked")}</th>
                                    <th scope="col" className="text-end">{t("Already proposed")}</th>
                                    <th scope="col">{t("They become")}</th>
                                </tr>
                            </thead>
                            <tbody>
                                {types.map((row) => (
                                    <tr key={row.type}>
                                        <th scope="row" className="fw-normal">{TYPES[row.type] ? t(TYPES[row.type]) : row.type}</th>
                                        <td className="text-end">{row.count}</td>
                                        <td className="text-end">{row.linked}</td>
                                        <td className="text-end">{row.proposed}</td>
                                        <td>
                                            <select className="form-select form-select-sm" aria-label={t("What the {{kind}} become", { kind: TYPES[row.type] ? t(TYPES[row.type]) : row.type })}
                                                value={choices[row.type]} disabled={busy !== null || !open.includes(row)}
                                                onChange={(e) => setChoices((c) => ({ ...c, [row.type]: e.target.value }))}>
                                                {Object.entries(TARGETS).map(([value, label]) => <option key={value} value={value}>{t(label)}</option>)}
                                            </select>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                    <button type="button" className="btn btn-primary btn-sm" onClick={propose} disabled={busy !== null || !any}>
                        {busy === "propose" ? t("Creating…") : t("Create the proposals")}
                    </button>
                </>
            )}
            {message && <p className={`small mt-2 mb-0 ${message.ok ? "text-success-emphasis" : "text-danger"}`} role={message.ok ? "status" : "alert"}>{message.text}</p>}
        </section>
    );
}
