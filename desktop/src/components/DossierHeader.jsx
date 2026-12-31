import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { librepm } from "../api/librepm.js";
import { orEmpty } from "../utils/load-failed.js";

// Phase state: tone, icon and words together (never colour alone).
const PHASE = {
    COMPLETED: { tone: "success", icon: "bi-check-circle-fill" },
    IN_PROGRESS: { tone: "primary", icon: "bi-play-circle-fill" },
    ON_HOLD: { tone: "warning", icon: "bi-pause-circle" },
    NOT_STARTED: { tone: "neutral", icon: "bi-circle" },
};

/**
 * «Registro di progetto» signature: the dossier header of the active project, with its register code
 * and a band of its phases in order (the current one marked as the current step).
 */
export default function DossierHeader({ project }) {
    const { t } = useTranslation();
    const [phases, setPhases] = useState(null);

    useEffect(() => {
        let active = true;
        setPhases(null);
        if (!project?.id) return undefined;
        librepm.phasesList(project.id)
            .then((list) => { if (active) setPhases([...list].sort((a, b) => a.sortOrder - b.sortOrder)); })
            .catch((error) => { orEmpty()(error); if (active) setPhases([]); });
        return () => { active = false; };
    }, [project?.id]);

    if (!project) return null;
    const current = phases?.find((phase) => phase.status === "IN_PROGRESS")?.id;
    return (
        <section className="jl-dossier" aria-labelledby="dossier-title" data-testid="dossier-header">
            <div className="jl-dossier-head">
                <p className="jl-dossier-eyebrow">{t("Project dossier")}</p>
                {project.reference && <span className="jl-ref-chip">{project.reference}</span>}
            </div>
            <h2 id="dossier-title" className="jl-dossier-title">{project.name}</h2>
            {phases && phases.length > 0 ? (
                <ol className="jl-phase-band" aria-label={t("Project phases")}>
                    {phases.map((phase, index) => {
                        const state = PHASE[phase.status] || PHASE.NOT_STARTED;
                        return (
                            <li key={phase.id} className={`jl-phase jl-status-${state.tone}`} aria-current={phase.id === current ? "step" : undefined}>
                                <span className="jl-phase-index">{t("Phase {{n}}", { n: index + 1 })}</span>
                                <span className="jl-phase-name">{phase.name}</span>
                                <span className="jl-phase-state"><i className={`bi ${state.icon}`} aria-hidden="true" />{t(`phase.status.${phase.status}`)}</span>
                            </li>
                        );
                    })}
                </ol>
            ) : phases && <p className="jl-dossier-empty">{t("No phases defined yet")}</p>}
        </section>
    );
}
