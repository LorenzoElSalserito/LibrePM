import { useState, useEffect, useRef } from "react";
import MDEditor from "@uiw/react-md-editor";
import { useTranslation } from "react-i18next";
import { AVAILABLE_LANGUAGES, languageCode } from "../languages.js";

const guideLoaders = import.meta.glob("../docs/*/*.md", { query: "?raw", import: "default" });
const guides = [
    {"id": "01-intro", "labelKey": "01. Welcome & Basics", "en": "01-intro"},
    {"id": "02-progetti", "labelKey": "02. Projects Management", "en": "02-projects"},
    {"id": "03-task", "labelKey": "03. Tasks & Lists", "en": "03-task"},
    {"id": "04-gantt", "labelKey": "04. Advanced Planning (Gantt)", "en": "04-gantt"},
    {"id": "05-conoscenza", "labelKey": "05. Knowledge & Backup", "en": "05-knowledge"},
    {"id": "06-team", "labelKey": "06. Team & Collaboration", "en": "06-team"},
    {"id": "07-calendario", "labelKey": "07. Calendar", "en": "07-calendar"},
    {"id": "08-charter", "labelKey": "08. Executive Dashboard & Charter", "en": "08-charter"},
    {"id": "09-risorse", "labelKey": "09. Resources & Workload", "en": "09-resources"},
    {"id": "10-template", "labelKey": "10. Templates & Gallery", "en": "10-templates"},
    {"id": "11-analytics", "labelKey": "11. Analytics", "en": "11-analytics"},
    {"id": "12-integrazioni", "labelKey": "12. Integrations", "en": "12-integrations"},
    {"id": "13-impostazioni", "labelKey": "13. Settings & Personalization", "en": "13-settings"},
    {"id": "14-finanza", "labelKey": "14. Project Finance", "en": "14-finance"},
    {"id": "15-bandi", "labelKey": "15. Grants & Stakeholders", "en": "15-grants"},
    {"id": "16-controllo-modifiche", "labelKey": "16. Change Control & Branches", "en": "16-change-control"},
    {"id": "17-portfolio", "labelKey": "17. Portfolio Management", "en": "17-portfolio"},
    {"id": "18-conformita", "labelKey": "18. Privacy & Compliance", "en": "18-compliance"},
    {"id": "19-messaggi", "labelKey": "19. Project Messages", "en": "19-messages"},
    {"id": "20-tempo", "labelKey": "20. Time Tracking", "en": "20-time-tracking"},
    {"id": "21-collaborazione", "labelKey": "21. Shared Database & Sync", "en": "21-collaboration"},
];

// The page has its own main heading: those of the chapter start one level below.
const HEADINGS = { h1: "h2", h2: "h3", h3: "h4", h4: "h5", h5: "h6" };

/** Chapter title without its two-digit prefix: the index shows the number on its own. */
const chapterTitle = (label) => label.replace(/^\d+\.\s*/, "");

/** Wide windows show the index as an open list; narrow ones fold it into a dropdown. */
function useWideIndex() {
    const query = "(min-width: 900px)";
    const [wide, setWide] = useState(() => window.matchMedia(query).matches);
    useEffect(() => {
        const media = window.matchMedia(query);
        const update = () => setWide(media.matches);
        media.addEventListener("change", update);
        return () => media.removeEventListener("change", update);
    }, []);
    return wide;
}

/**
 * User manual: a reading page. The index of chapters stays in view on the left, the chapter reads
 * at a comfortable measure, and each chapter ends with the way to the previous and the next one.
 */
export default function GuidesPage({ shell }) {
    const { t, i18n } = useTranslation();
    const wide = useWideIndex();
    const articleRef = useRef(null);
    const [selectedLang, setSelectedLang] = useState(() => languageCode(i18n.resolvedLanguage || i18n.language));
    const [selectedGuide, setSelectedGuide] = useState("01-intro");
    const [chapterText, setChapterText] = useState({ key: "", markdown: "", error: false });
    const index = Math.max(0, guides.findIndex(guide => guide.id === selectedGuide));
    const chapter = guides[index];
    const key = `../docs/${selectedLang}/${selectedLang === "it" ? chapter.id : chapter.en}.md`;
    const previous = guides[index - 1];
    const next = guides[index + 1];

    useEffect(() => {
        shell?.setTitle?.(t("Guides & Documentation"));
        shell?.setHeaderActions?.(null);
        return () => shell?.setHeaderActions?.(null);
    }, [shell, t]);

    useEffect(() => {
        let cancelled = false;
        async function loadGuide() {
            try {
                const markdown = await guideLoaders[key]();
                if (!cancelled) setChapterText({ key, markdown, error: false });
            } catch {
                if (!cancelled) setChapterText({ key, markdown: "", error: true });
            }
        }
        loadGuide();
        return () => { cancelled = true; };
    }, [key]);

    // Moving between chapters starts the new one from its title.
    const open = (id, focus = false) => {
        setSelectedGuide(id);
        articleRef.current?.closest(".jl-page")?.scrollTo({ top: 0 });
        if (focus) requestAnimationFrame(() => articleRef.current?.focus());
    };

    return (
        <div className="lp-manual">
            <aside className="lp-manual-index" aria-labelledby="manual-index-title">
                <h2 id="manual-index-title" className="lp-manual-index-title">{t("Contents")}</h2>
                <label className="lp-manual-label" htmlFor="manual-language">{t("guides.language")}</label>
                <select id="manual-language" className="form-select form-select-sm" value={selectedLang}
                    onChange={event => setSelectedLang(event.target.value)}>
                    {AVAILABLE_LANGUAGES.map((language) => (
                        <option key={language.code} value={language.code} lang={language.code}>{language.name}</option>
                    ))}
                </select>
                <label className="visually-hidden" htmlFor="manual-chapter">{t("guides.chapter")}</label>
                <select id="manual-chapter" className={wide ? "lp-manual-chapters" : "form-select"} size={wide ? guides.length : undefined}
                    value={selectedGuide} onChange={event => open(event.target.value)}>
                    {guides.map(guide => <option key={guide.id} value={guide.id}>{t(guide.labelKey)}</option>)}
                </select>
            </aside>

            <article className="lp-manual-article" ref={articleRef} tabIndex={-1} aria-label={chapterTitle(t(chapter.labelKey))}>
                <p className="lp-manual-progress">
                    {t("Chapter {{current}} of {{total}}", { current: index + 1, total: guides.length })}
                </p>
                <div className="lp-manual-body" data-color-mode={shell?.currentTheme === "dark" ? "dark" : "light"} data-testid="guide-content">
                    {chapterText.key !== key ? <p role="status">{t("guides.loading")}</p>
                        : chapterText.error ? <p role="alert">{t("guides.error")}</p>
                            : <MDEditor.Markdown source={chapterText.markdown} components={HEADINGS} />}
                </div>
                <nav className="lp-manual-pager" aria-label={t("Chapters")}>
                    {previous ? (
                        <button type="button" className="lp-manual-pager-link" onClick={() => open(previous.id, true)}>
                            <span className="lp-manual-pager-hint"><i className="bi bi-arrow-left" aria-hidden="true" /> {t("Previous chapter")}</span>
                            <span className="lp-manual-pager-title">{chapterTitle(t(previous.labelKey))}</span>
                        </button>
                    ) : <span />}
                    {next && (
                        <button type="button" className="lp-manual-pager-link next" onClick={() => open(next.id, true)}>
                            <span className="lp-manual-pager-hint">{t("Next chapter")} <i className="bi bi-arrow-right" aria-hidden="true" /></span>
                            <span className="lp-manual-pager-title">{chapterTitle(t(next.labelKey))}</span>
                        </button>
                    )}
                </nav>
            </article>
        </div>
    );
}
