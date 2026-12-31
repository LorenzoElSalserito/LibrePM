import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { labelled } from "../../utils/format.js";
import { orEmpty } from "../../utils/load-failed.js";

/**
 * An awarded call starts its own project, from a template when one is chosen: the new project receives the call, its
 * requirements and the awarded amount as funding. Once started, the call opens that project. Only people who may
 * change grants see the form; readers see the project once it exists.
 */
export default function StartProject({ shell, projectId, call, onStarted }) {
    const { t } = useTranslation();
    const [templates, setTemplates] = useState([]);
    const [templateId, setTemplateId] = useState("");
    const [name, setName] = useState(call.title);
    const [busy, setBusy] = useState(false);

    useEffect(() => {
        librepm.templatesList().then((list) => {
            // Templates for grants first.
            const sorted = [...(list || [])].sort((a, b) => Number(b.category === "GRANTS") - Number(a.category === "GRANTS"));
            setTemplates(sorted);
        }).catch((error) => setTemplates(orEmpty([])(error)));
    }, []);

    const open = async (id) => {
        const projects = await shell.refreshProjects();
        const project = (projects || []).find((p) => p.id === id);
        if (project) shell.setCurrentProject(project);
        shell.navigate("dashboard", { projectId: id });
    };

    const start = async (event) => {
        event.preventDefault();
        setBusy(true);
        try {
            const started = await librepm.grantStartProject(projectId, call.id, { templateId: templateId || null, projectName: name });
            toast.success(t("Project started from the call"));
            onStarted(started.projectId);
        } catch (e) {
            toast.error(labelled(t("Error"), e.message));
        } finally {
            setBusy(false);
        }
    };

    return (
        <section className="time-panel" aria-labelledby="start-project-title">
            <h3 className="time-panel-title" id="start-project-title"><i className="bi bi-rocket-takeoff" aria-hidden="true"></i>{t("Project of the call")}</h3>
            {call.startedProjectId ? (
                <div className="grant-started">
                    <p className="mb-0">{t("A project was started from this call.")}</p>
                    <button type="button" className="btn btn-primary" onClick={() => open(call.startedProjectId)}>
                        <i className="bi bi-box-arrow-up-right me-1" aria-hidden="true"></i>{t("Open project")}
                    </button>
                </div>
            ) : (
                <form className="grant-add" onSubmit={start}>
                    <p className="grant-add-full mb-0 text-muted">{t("The new project receives the call, its requirements and the awarded amount as funding.")}</p>
                    <div className="grant-add-wide">
                        <label className="form-label" htmlFor="start-name">{t("Project name")}</label>
                        <input id="start-name" className="form-control" value={name} maxLength={200} required onChange={(e) => setName(e.target.value)} />
                    </div>
                    <div className="grant-add-wide">
                        <label className="form-label" htmlFor="start-template">{t("Template")}</label>
                        <select id="start-template" className="form-select" value={templateId} onChange={(e) => setTemplateId(e.target.value)}>
                            <option value="">{t("No template")}</option>
                            {templates.map((tpl) => <option key={tpl.id} value={tpl.id}>{tpl.name}</option>)}
                        </select>
                    </div>
                    <button type="submit" className="btn btn-primary" disabled={busy || !name.trim()}>
                        <i className="bi bi-rocket-takeoff me-1" aria-hidden="true"></i>{t("Start project")}
                    </button>
                </form>
            )}
        </section>
    );
}
