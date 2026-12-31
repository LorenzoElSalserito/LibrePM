import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { toast } from "react-toastify";
import { librepm } from "@api/librepm.js";
import { useWorkflow } from "../../hooks/useWorkflow.js";
import { useModal } from "../../hooks/useModal";
import { localeTag, labelled } from "../../utils/format.js";
import { DEFAULT_VIEW, filterTasks, fromSavedView, groupTasks, sortTasks, toSavedView } from "../../utils/workItemViews.js";
import SplitView from "./SplitView.jsx";
import TaskDetailPanel from "./TaskDetailPanel.jsx";
import ViewControls from "./ViewControls.jsx";
import WorkItemTable from "./WorkItemTable.jsx";
import { orEmpty } from "../../utils/load-failed.js";

const unique = (values) => [...new Set(values)];

/**
 * The table mode of the Planner: the project's tasks filtered, sorted and grouped, the selected one in a detail beside
 * the table, and the combinations people save as private views of this project.
 */
export default function WorkItemsView({ tasks, project, user, readOnly, onReload, onEdit }) {
    const { t } = useTranslation();
    const modal = useModal();
    const { statuses, priorities } = useWorkflow();
    const [view, setView] = useState(DEFAULT_VIEW);
    const [savedViews, setSavedViews] = useState([]);
    const [activeViewId, setActiveViewId] = useState(null);
    const [selectedId, setSelectedId] = useState(null);
    const root = useRef(null);
    const closedId = useRef(null);
    const [names, setNames] = useState({});

    useEffect(() => {
        let alive = true;
        setView(DEFAULT_VIEW);
        setActiveViewId(null);
        setSelectedId(null);
        librepm.savedViewsListByProject(project.id)
            .then((list) => { if (alive) setSavedViews((list || []).filter((saved) => saved.viewType === "TABLE" && saved.userId === user.id)); })
            .catch((error) => { orEmpty()(error); if (alive) setSavedViews([]); });
        librepm.projectMembersList(project.id)
            .then((members) => {
                if (!alive) return;
                const byId = { [user.id]: user.displayName || user.username };
                for (const member of members || []) if (member.user) byId[member.user.id] = member.user.displayName || member.user.username;
                setNames(byId);
            })
            .catch((error) => { orEmpty()(error); if (alive) setNames({ [user.id]: user.displayName || user.username }); });
        return () => { alive = false; };
    }, [project.id, user]);

    const options = useMemo(() => ({
        types: unique(tasks.map((task) => task.type || "TASK")),
        statuses: unique([...statuses.map((status) => status.name), ...tasks.map((task) => task.statusName).filter(Boolean)]),
        priorities: unique([...priorities.map((priority) => priority.name), ...tasks.map((task) => task.priorityName).filter(Boolean)]),
        assignees: ["", ...Object.keys(names)],
        names,
    }), [tasks, statuses, priorities, names]);

    const shown = useMemo(() => sortTasks(filterTasks(tasks, view.filters), view.sort, names, localeTag()), [tasks, view, names]);
    const groups = useMemo(() => (view.group ? groupTasks(shown, view.group, names) : [{ key: "all", value: null, tasks: shown }]), [shown, view.group, names]);
    const selected = tasks.find((task) => task.id === selectedId) ?? null;

    const applyView = (id) => {
        setActiveViewId(id);
        const saved = savedViews.find((item) => item.id === id);
        setView(saved ? fromSavedView(saved) : DEFAULT_VIEW);
    };

    const saveView = async (name) => {
        try {
            const created = await librepm.savedViewsCreate(toSavedView(view, name, project.id));
            setSavedViews((list) => [...list, created]);
            setActiveViewId(created.id);
            toast.success(t("View saved"));
            return true;
        } catch (error) {
            toast.error(labelled(t("Error"), error.message));
            return false;
        }
    };

    const deleteView = async (id) => {
        const saved = savedViews.find((item) => item.id === id);
        const confirmed = await modal.confirm({ title: t("Delete view"), message: t("Delete the view «{{name}}»?", { name: saved?.name ?? "" }), danger: true, confirmLabel: t("Delete view") });
        if (!confirmed) return;
        try {
            await librepm.savedViewsDelete(id);
            setSavedViews((list) => list.filter((item) => item.id !== id));
            setActiveViewId(null);
            toast.success(t("View deleted"));
        } catch (error) {
            toast.error(labelled(t("Error"), error.message));
        }
    };

    const update = useCallback(async (changes) => {
        try {
            if (changes.statusId) await librepm.tasksUpdateStatus(project.id, selectedId, changes.statusId);
            else await librepm.tasksUpdate(project.id, selectedId, changes);
            onReload();
        } catch (error) {
            toast.error(labelled(t("Error"), error.message));
        }
    }, [project.id, selectedId, onReload, t]);

    // Closing the detail unmounts the focused close button: give the focus back to the task's row (WCAG 2.4.3).
    const closeDetail = () => { closedId.current = selectedId; setSelectedId(null); };
    // A task deleted elsewhere closes its detail as the close button would.
    useEffect(() => {
        if (selectedId === null || selected) return;
        closedId.current = selectedId;
        setSelectedId(null);
    }, [selectedId, selected]);
    // Focus goes back to the row that was open, else the first row, else the count of tasks shown.
    useEffect(() => {
        if (selectedId !== null || closedId.current === null) return;
        const buttons = [...(root.current?.querySelectorAll(".jl-wi-open") ?? [])];
        const target = buttons.find((button) => button.dataset.taskId === String(closedId.current)) ?? buttons[0]
            ?? root.current?.querySelector(".jl-wi-summary .jl-wi-count");
        target?.focus();
        closedId.current = null;
    }, [selectedId]);

    return (
        <div className="jl-wi" ref={root}>
            <ViewControls view={view} onChange={setView} options={options} count={shown.length} total={tasks.length}
                savedViews={savedViews} activeViewId={activeViewId} onApplyView={applyView} onSaveView={saveView} onDeleteView={deleteView} />
            <SplitView
                userId={user.id}
                primary={shown.length > 0 ? (
                    <WorkItemTable groups={groups} groupKey={view.group} columns={view.columns} sort={view.sort}
                        onSort={(sort) => setView({ ...view, sort })} selectedId={selectedId} onSelect={setSelectedId}
                        projectReference={project.reference} names={names} />
                ) : (
                    <p className="jl-wi-empty">{tasks.length === 0 ? t("No tasks found. Click on '+ Task' to create one.") : t("No task matches the filters.")}</p>
                )}
                secondary={selected && (
                    <TaskDetailPanel task={selected} statuses={statuses} priorities={priorities} names={names}
                        projectReference={project.reference} readOnly={readOnly}
                        onChangeStatus={(statusId) => update({ statusId })}
                        onChangePriority={(priorityId) => update({ priorityId })}
                        onEdit={() => onEdit(selected)} onClose={closeDetail} />
                )}
            />
        </div>
    );
}
