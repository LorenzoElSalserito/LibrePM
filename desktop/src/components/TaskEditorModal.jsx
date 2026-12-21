import { useState, useEffect, useRef, useCallback } from "react";
import MDEditor from "@uiw/react-md-editor";
import { SAFE_MARKDOWN } from "../utils/markdown.js";
import { markdownCommands, markdownExtraCommands } from "./markdownToolbar.js";
import DatePicker from "react-datepicker";
import { format, parseISO } from "date-fns";
import "react-datepicker/dist/react-datepicker.css";
import { useDropzone } from "react-dropzone";
import { toast } from "react-toastify";
import PortalModal from "./PortalModal.jsx";
import { librepm } from "@api/librepm.js";
import { useTranslation } from 'react-i18next';
import { useWorkflow } from "../hooks/useWorkflow.js";
import { useModal } from "../hooks/useModal.js";
import { TASK_SCHEMA } from "../generated/metamodel/task.js";
import { validateDraft } from "../utils/schema-validation.js";
import BacklinksPanel from "./BacklinksPanel.jsx";
import AttachmentsPanel, { MAX_ATTACHMENT_BYTES } from "./AttachmentsPanel.jsx";
import TaskRelationsPanel from "./TaskRelationsPanel.jsx";
import { TASK_TYPES, transitionAllowed } from "../utils/board.js";
import TaskPredecessorsPanel from "./TaskPredecessorsPanel.jsx";
import { activityText } from "../utils/task-activity.js";
import { localeTag, labelled } from "../utils/format.js";
import { remainingHours } from "../utils/time-tracking.js";
import WatchButton from "./collab/WatchButton.jsx";
import TaskCodeSection from "./code/TaskCodeSection.jsx";
import TaskPluginsPanel from "./TaskPluginsPanel.jsx";
import { pluginsForTask } from "../utils/form-fields.js";

const readDate = value => value ? (value instanceof Date ? value : parseISO(value)) : null;
const nullableFields = ["deadline", "plannedStart", "plannedFinish", "actualStart", "actualEnd", "estimatedEffort", "estimatedEffortHours", "actualEffortHours", "progress"];
const isValidationRejection = error => error.status === 400 && error.data?.error === "VALIDATION_ERROR";
export default function TaskEditorModal({
                                            show,
                                            onHide,
                                            task = null,
                                            projectId,
                                            projectReference = null, // register code of the project, e.g. LPM-2026-014
                                            onSaved,
                                            onNavigateToNote, // Callback per navigare alla pagina note
                                            defaults = null   // { plannedStart, plannedFinish, deadline } for pre-filling new tasks
                                        }) {
    const { t, i18n } = useTranslation();
    const { statuses, priorities, transitions, getStatusByName, getPriorityByName } = useWorkflow();
    const modal = useModal();

    // Form state
    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");
    const [markdownNotes, setMarkdownNotes] = useState("");
    const [statusId, setStatusId] = useState("");
    const [priorityId, setPriorityId] = useState("");
    const [deadline, setDeadline] = useState(null);
    const [owner, setOwner] = useState("");
    const [assignedToId, setAssignedToId] = useState("");
    const [tags, setTags] = useState([]);
    const [newTag, setNewTag] = useState("");

    // New fields for Gantt support
    const [taskType, setTaskType] = useState("TASK");
    const [schedulingMode, setSchedulingMode] = useState("AUTO");
    const [sprintId, setSprintId] = useState("");
    const [sprints, setSprints] = useState([]);
    const [versionId, setVersionId] = useState("");
    const [versions, setVersions] = useState([]);
    // A reminder is a date and time; empty means none. One already delivered is not shown again.
    const [reminderAt, setReminderAt] = useState("");
    const [enabledTypes, setEnabledTypes] = useState([]);
    const [plannedStart, setPlannedStart] = useState(null);
    const [plannedFinish, setPlannedFinish] = useState(null);
    const [estimatedEffort, setEstimatedEffort] = useState("");
    const [effortManual, setEffortManual] = useState(false); // true = user edited manually

    // Extended fields (PRD-01-FR-006)
    const [planningEnabled, setPlanningEnabled] = useState(false);
    const [financeEnabled, setFinanceEnabled] = useState(false);
    const [phaseId, setPhaseId] = useState("");
    const [deliverableId, setDeliverableId] = useState("");
    const [stakeholderId, setStakeholderId] = useState("");
    const [fundingContext, setFundingContext] = useState("");
    const [actualStart, setActualStart] = useState(null);
    const [actualEnd, setActualEnd] = useState(null);
    const [estimatedEffortHours, setEstimatedEffortHours] = useState("");
    const [actualEffortHours, setActualEffortHours] = useState("");
    const [progress, setProgress] = useState("");
    const remaining = remainingHours(estimatedEffortHours, progress);
    // Once time is recorded on the task, its actual hours are the sum of the entries, not a typed value.
    const timeLogged = (task?.actualEffort || 0) > 0;

    // Checklist
    const [checklistItems, setChecklistItems] = useState([]);
    const [newChecklistItem, setNewChecklistItem] = useState("");

    // Team Members
    const [members, setMembers] = useState([]);

    // Assets state
    const [uploadedFiles, setUploadedFiles] = useState([]);

    // UI state
    const [showPreview, setShowPreview] = useState(false);
    const [errors, setErrors] = useState({});
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [attachmentBusy, setAttachmentBusy] = useState(false);
    const attachmentBusyRef = useRef(false);
    const [pendingAttachments, setPendingAttachments] = useState(0);
    const handleAttachmentBusy = useCallback(busy => {
        attachmentBusyRef.current = busy;
        setAttachmentBusy(busy);
    }, []);
    const saving = useRef(false);
    const savedTaskId = useRef(null);
    const confirmedTask = useRef(null);
    const uncertainUpdate = useRef(false);
    const creationAttempt = useRef(null);
    const checklistAttempts = useRef(new Map());
    const knownChecklistIds = useRef(new Set());
    const fileAttempts = useRef(new Map());
    const initializedSession = useRef(null);
    const saveSession = useRef(null);
    const invalidateSaveSession = useCallback(() => { saveSession.current = {}; }, []);
    useEffect(() => invalidateSaveSession, [invalidateSaveSession]);
    const assignedToTouched = useRef(false);
    const formRef = useRef(null);
    const [activeTab, setActiveTab] = useState("details"); // 'details' | 'notes'
    const [projectPlugins, setProjectPlugins] = useState([]);
    useEffect(() => {
        if (!task?.id || !projectId) { setProjectPlugins([]); return undefined; }
        let live = true;
        librepm.projectPlugins(projectId)
            .then((choices) => { if (live) setProjectPlugins(choices.plugins.filter((entry) => entry.enabled).map((entry) => entry.plugin)); })
            .catch(() => { if (live) setProjectPlugins([]); });
        return () => { live = false; };
    }, [task?.id, projectId]);
    const savedType = task?.type || "TASK";
    const taskPlugins = task?.id ? pluginsForTask(projectPlugins, savedType) : [];

    // Notes (Chat) state
    const [taskNotes, setTaskNotes] = useState([]);
    const [newNoteContent, setNewNoteContent] = useState("");
    const [loadingNotes, setLoadingNotes] = useState(false);
    const notesEndRef = useRef(null);
    const currentUserId = librepm.getCurrentUser();

    // History state (PRD-01-FR-008)
    const [activityLog, setActivityLog] = useState([]); // newest first
    const [loadingHistory, setLoadingHistory] = useState(false);

    // The types the project offers (every type when it lists none; tasks and summary tasks always), plus the task's own.
    const taskTypes = TASK_TYPES.filter((type) => enabledTypes.length === 0 || enabledTypes.includes(type)
        || type === "TASK" || type === "SUMMARY_TASK" || type === taskType);
    const currentSprint = sprints.find((sprint) => sprint.id === sprintId);
    const sprintClosed = currentSprint?.status === "CLOSED";

    const resetForm = useCallback(() => {
        invalidateSaveSession();
        saving.current = false;
        setIsSubmitting(false);
        savedTaskId.current = null;
        confirmedTask.current = null;
        uncertainUpdate.current = false;
        creationAttempt.current = null;
        checklistAttempts.current.clear();
        knownChecklistIds.current.clear();
        fileAttempts.current.clear();
        assignedToTouched.current = false;
        setPendingAttachments(0);
        setTitle("");
        setDescription("");
        setMarkdownNotes("");
        const defaultStatus = getStatusByName("TODO");
        setStatusId(defaultStatus?.id || (statuses[0]?.id ?? ""));
        const defaultPriority = getPriorityByName("MEDIUM");
        setPriorityId(defaultPriority?.id || (priorities[0]?.id ?? ""));
        setDeadline(null);
        setOwner("");
        setAssignedToId("");
        setTags([]);
        setNewTag("");
        setNewChecklistItem("");

        // Reset Gantt fields
        setTaskType("TASK");
        setSchedulingMode("AUTO");
        setSprintId("");
        setVersionId("");
        setReminderAt("");
        setPlannedStart(null);
        setPlannedFinish(null);
        setEstimatedEffort("");
        setEffortManual(false);

        // Reset extended fields
        setPlanningEnabled(false);
        setFinanceEnabled(false);
        setPhaseId("");
        setDeliverableId("");
        setStakeholderId("");
        setFundingContext("");
        setActualStart(null);
        setActualEnd(null);
        setEstimatedEffortHours("");
        setActualEffortHours("");

        setChecklistItems([]);
        setUploadedFiles([]);
        setErrors({});
        setActiveTab("details");
        setTaskNotes([]);
        setNewNoteContent("");
    }, [statuses, priorities, getStatusByName, getPriorityByName, invalidateSaveSession]);

    const loadHistory = useCallback(async (taskId) => {
        if (!projectId) return;
        try {
            setLoadingHistory(true);
            const activity = await librepm.tasksActivity(projectId, taskId);
            setActivityLog(activity || []);
        } catch (e) {
            console.error("Error loading history:", e);
        } finally {
            setLoadingHistory(false);
        }
    }, [projectId]);

    const loadTaskNotes = useCallback(async (taskId) => {
        try {
            setLoadingNotes(true);
            // Use new specific endpoint
            const notes = await librepm.notesListTask(taskId);
            setTaskNotes(notes);
        } catch (e) {
            console.error("[TaskEditor] Could not load the notes:", e);
        } finally {
            setLoadingNotes(false);
        }
    }, []);

    // Load members when modal opens
    const calcEffortFromDates = useCallback((start, finish) => {
        if (!start || !finish || finish <= start) return null;
        let days = 0;
        const cur = new Date(start);
        cur.setHours(0, 0, 0, 0);
        const end = new Date(finish);
        end.setHours(0, 0, 0, 0);
        while (cur < end) {
            const dow = cur.getDay();
            if (dow !== 0 && dow !== 6) days++; // skip weekends
            cur.setDate(cur.getDate() + 1);
        }
        return Math.max(1, days) * 480; // min 1 day = 480 min
    }, []);

    useEffect(() => {
        let cancelled = false;
        if (show && projectId) {
            const loadMembers = async () => {
                try {
                    const list = await librepm.projectMembersList(projectId);
                    if (cancelled) return;
                    setMembers(list || []);
                    if (!task && !assignedToTouched.current && !saving.current && !creationAttempt.current && list?.length > 0) {
                        const projectOwner = list.find(m => m.role === 'OWNER');
                        if (projectOwner) {
                            setOwner(projectOwner.user.displayName || projectOwner.user.username);
                            setAssignedToId(projectOwner.user.id);
                        }
                    }
                } catch (e) {
                    console.error("Failed to load project members", e);
                }
            };
            loadMembers();
            librepm.sprintsList(projectId).then((list) => { if (!cancelled) setSprints(Array.isArray(list) ? list : []); }).catch(() => {});
            librepm.versionsList(projectId).then((list) => { if (!cancelled) setVersions(Array.isArray(list) ? list : []); }).catch(() => {});
            librepm.projectsGet(projectId).then((project) => { if (!cancelled) setEnabledTypes(project?.enabledTaskTypes || []); }).catch(() => {});
        }
        return () => { cancelled = true; };
    }, [show, projectId, task]);

    useEffect(() => {
        if (!show) {
            initializedSession.current = null;
            invalidateSaveSession();
            return;
        }
        const session = `${projectId}:${task?.id || "new"}`;
        if (initializedSession.current === session) return;
        initializedSession.current = session;
        resetForm();
        if (task) {
            confirmedTask.current = task;
            setTitle(task.title || "");
            setDescription(task.description || "");
            setMarkdownNotes(task.markdownNotes ?? task.notes ?? "");
            setStatusId(task.statusId || (getStatusByName(task.statusName)?.id) || "");
            setPriorityId(task.priorityId || (getPriorityByName(task.priorityName)?.id) || "");
            setDeadline(readDate(task.deadline));
            setOwner(task.owner || "");
            setAssignedToId(task.assignedToId || "");
            setTags((task.tags || []).map(tag => typeof tag === "string" ? { name: tag } : tag));

            // Populate Gantt fields
            setTaskType(task.type || "TASK");
            setSchedulingMode(task.schedulingMode || "AUTO");
            setSprintId(task.sprintId || "");
            setVersionId(task.versionId || "");
            setReminderAt(task.reminderEnabled && task.reminderDate ? String(task.reminderDate).slice(0, 16) : "");
            setPlannedStart(readDate(task.plannedStart));
            setPlannedFinish(readDate(task.plannedFinish));
            setEstimatedEffort(task.estimatedEffort ?? "");
            setEffortManual(task.estimatedEffort != null); // respect existing effort

            // Extended fields
            setPlanningEnabled(task.planningEnabled || false);
            setFinanceEnabled(task.financeEnabled || false);
            setPhaseId(task.phaseId || "");
            setDeliverableId(task.deliverableId || "");
            setStakeholderId(task.stakeholderId || "");
            setFundingContext(task.fundingContext || "");
            setActualStart(readDate(task.actualStart));
            setActualEnd(readDate(task.actualEnd));
            setEstimatedEffortHours(task.estimatedEffortHours ?? "");
            setActualEffortHours(task.actualEffortHours ?? "");
            setProgress(task.progress ?? "");

            knownChecklistIds.current = new Set((task.checklistItems || []).map(item => item.id));
            setChecklistItems((task.checklistItems || []).map(item => ({ ...item, content: item.text, persisted: true })));

            // Load notes if tab is active or just pre-load
            loadTaskNotes(task.id);
        } else {
            // Apply defaults for new task (e.g. dates from calendar click)
            if (defaults) {
                if (defaults.plannedStart) setPlannedStart(defaults.plannedStart);
                if (defaults.plannedFinish) setPlannedFinish(defaults.plannedFinish);
                if (defaults.deadline) setDeadline(defaults.deadline);
                // Auto-calc effort from default dates
                if (defaults.plannedStart && defaults.plannedFinish) {
                    const mins = calcEffortFromDates(defaults.plannedStart, defaults.plannedFinish);
                    if (mins) setEstimatedEffort(String(mins));
                }
            }
        }
    }, [show, task, loadTaskNotes, resetForm, getStatusByName, getPriorityByName, defaults, calcEffortFromDates, projectId, invalidateSaveSession]);

    useEffect(() => {
        if (activeTab === "notes" && notesEndRef.current) {
            notesEndRef.current.scrollIntoView({ behavior: "smooth" });
        }
        if (activeTab === "history" && task?.id) {
            loadHistory(task.id);
        }
    }, [taskNotes, activeTab, task?.id, loadHistory]);

    const handleSendNote = async (e) => {
        e.preventDefault();
        if (!newNoteContent.trim() || !task) return;

        try {
            const noteData = {
                title: t("Task Note"), // Titolo opzionale o fisso
                content: newNoteContent
            };
            // Use new specific endpoint
            await librepm.notesCreateTask(task.id, noteData);
            setNewNoteContent("");
            loadTaskNotes(task.id); // Refresh notes
        } catch (e) {
            toast.error(t("Error sending note"));
        }
    };

    const handleDeleteNote = async (noteId) => {
        const confirmed = await modal.confirm({
            title: t("Delete this note?"),
            message: t("Are you sure you want to delete this note? This action is irreversible.")
        });
        if (!confirmed) return;
        try {
            await librepm.notesDelete(noteId);
            setTaskNotes(prev => prev.filter(n => n.id !== noteId));
        } catch (e) {
            toast.error(t("Error deleting note"));
        }
    };

    const handleEditNote = (note) => {
        if (onNavigateToNote) {
            onNavigateToNote(note);
            onHide(); // Close the modal
        }
    };

    // Auto-calculate effort from planned dates (business days × 480 min = 8h/day)

    // Auto-behavior handlers
    const handleTypeChange = (e) => {
        const newType = e.target.value;
        setTaskType(newType);

        if (newType === "MILESTONE") {
            if (plannedStart) {
                setPlannedFinish(plannedStart);
            }
            setEstimatedEffort("");
        }
    };

    const handlePlannedStartChange = (date) => {
        setPlannedStart(date);

        if (date) {
            let newFinish = plannedFinish;
            if (taskType === "MILESTONE") {
                newFinish = date;
                setPlannedFinish(date);
            } else if (!plannedFinish) {
                const nextDay = new Date(date);
                nextDay.setDate(nextDay.getDate() + 1);
                newFinish = nextDay;
                setPlannedFinish(nextDay);
            } else if (plannedFinish < date) {
                const nextDay = new Date(date);
                nextDay.setDate(nextDay.getDate() + 1);
                newFinish = nextDay;
                setPlannedFinish(nextDay);
            }
            // Auto-calc effort if not manually set
            if (!effortManual && taskType !== "MILESTONE" && newFinish) {
                const mins = calcEffortFromDates(date, newFinish);
                if (mins) setEstimatedEffort(String(mins));
            }
        }
    };

    const handlePlannedFinishChange = (date) => {
        setPlannedFinish(date);
        if (!effortManual && taskType !== "MILESTONE" && plannedStart && date) {
            const mins = calcEffortFromDates(plannedStart, date);
            if (mins) setEstimatedEffort(String(mins));
        }
    };

    const handleEffortManualChange = (e) => {
        setEffortManual(true);
        setEstimatedEffort(e.target.value);
    };

    const { getRootProps, getInputProps, isDragActive } = useDropzone({
        onDrop: (acceptedFiles) => {
            setUploadedFiles((prev) => [...prev, ...acceptedFiles]);
        },
        onDropRejected: rejected => rejected.forEach(({ file }) =>
            toast.error(labelled(t("Upload failed"), `${file.name} — ${t("File too large (max 50 MB)")}`))),
        multiple: true,
        maxSize: MAX_ATTACHMENT_BYTES,
        disabled: isSubmitting,
    });

    const addTag = () => {
        const trimmed = newTag.trim();
        if (trimmed && !tags.some(tag => tag.name === trimmed)) {
            setTags([...tags, { name: trimmed }]);
            setNewTag("");
        }
    };

    const removeTag = (tagToRemove) => {
        setTags(tags.filter((t) => t !== tagToRemove));
    };

    // Checklist functions
    const addChecklistItem = () => {
        if (!newChecklistItem.trim()) return;
        const newItem = {
            id: crypto.randomUUID(),
            persisted: false,
            content: newChecklistItem.trim(),
            done: false
        };
        setChecklistItems([...checklistItems, newItem]);
        setNewChecklistItem("");
    };

    const toggleChecklistItem = (index) => {
        const newItems = [...checklistItems];
        newItems[index].done = !newItems[index].done;
        setChecklistItems(newItems);
    };

    const removeChecklistItem = (index) => {
        const newItems = [...checklistItems];
        newItems.splice(index, 1);
        setChecklistItems(newItems);
    };

    const validateForm = () => {
        const newErrors = {};
        const titleError = validateDraft(TASK_SCHEMA, { title }, ["title"]).title;
        if (titleError?.code === "required") newErrors.title = t("Title is required");
        if (titleError?.code === "maxLength") newErrors.title = t("Title cannot exceed {{max}} characters", { max: titleError.limit });

        if (plannedStart && plannedFinish && plannedFinish < plannedStart) {
            newErrors.dates = t("End date cannot be before start date");
            toast.error(t("End date cannot be before start date"));
        }

        setErrors(newErrors);
        return Object.keys(newErrors).length === 0;
    };

    // A merged pull or merge request proposes closing the task: only on request, and only along the workflow.
    const doneStatus = statuses.find((s) => s.category === "DONE");
    const statusDone = ["DONE", "ARCHIVED"].includes(statuses.find((s) => s.id === statusId)?.category);
    const completeFromCode = async () => {
        try {
            await librepm.tasksUpdateStatus(projectId, task.id, doneStatus.id);
            setStatusId(doneStatus.id);
            savedTaskId.current = task.id;
            toast.success(t("code.markedDone"));
        } catch (e) {
            toast.error(e.message);
        }
    };

    const handleClose = useCallback(() => {
        if (saving.current || attachmentBusyRef.current) return;
        const persisted = savedTaskId.current;
        resetForm();
        onHide();
        if (persisted) onSaved?.();
    }, [resetForm, onHide, onSaved]);

    const handleSave = async () => {
        if (saving.current || attachmentBusyRef.current) return;
        if (pendingAttachments > 0) return;
        if ((formRef.current && !formRef.current.reportValidity()) || !validateForm()) {
            toast.error(t("Please fix form errors"));
            return;
        }

        saving.current = true;
        setIsSubmitting(true);
        let uploading = false;
        const session = saveSession.current;

        try {
            const resolvedTags = [];
            const ownedTags = tags.some(tag => !tag.id) ? await librepm.tagsList() : [];
            if (saveSession.current !== session) return;
            for (const tag of tags) {
                const resolved = tag.id ? tag : ownedTags.find(existing => existing.name === tag.name) || await librepm.tagsCreate(tag.name);
                if (saveSession.current !== session) return;
                resolvedTags.push(resolved);
                setTags(current => current.map(candidate => candidate === tag ? resolved : candidate));
            }
            const taskData = {
                title: title.trim(),
                description: description.trim(),
                markdownNotes: markdownNotes,
                statusId,
                priorityId,
                deadline: deadline ? format(deadline, "yyyy-MM-dd") : null,
                owner: owner.trim(),
                assignedToId,

                // Gantt fields
                type: taskType,
                schedulingMode,
                sprintId,
                versionId,
                reminderEnabled: Boolean(reminderAt),
                reminderDate: reminderAt ? `${reminderAt}:00` : null,
                plannedStart: plannedStart ? format(plannedStart, "yyyy-MM-dd'T'HH:mm:ss") : null,
                plannedFinish: plannedFinish ? format(plannedFinish, "yyyy-MM-dd'T'HH:mm:ss") : null,
                estimatedEffort: estimatedEffort === "" ? null : Number(estimatedEffort),

                // Extended fields (PRD-01-FR-006)
                planningEnabled,
                financeEnabled,
                phaseId,
                deliverableId,
                stakeholderId,
                fundingContext,
                actualStart: actualStart ? format(actualStart, "yyyy-MM-dd") : null,
                actualEnd: actualEnd ? format(actualEnd, "yyyy-MM-dd") : null,
                estimatedEffortHours: estimatedEffortHours === "" ? null : Number(estimatedEffortHours),
                actualEffortHours: actualEffortHours === "" ? null : Number(actualEffortHours),
                progress: progress === "" ? null : Math.max(0, Math.min(100, Math.round(Number(progress)))),

                tagIds: resolvedTags.map(tag => tag.id),
            };

            const updateTask = async taskId => {
                if (uncertainUpdate.current) {
                    const reconciled = await librepm.tasksGet(projectId, taskId);
                    if (saveSession.current !== session) return false;
                    confirmedTask.current = reconciled;
                    uncertainUpdate.current = false;
                }
                if (saveSession.current !== session) return false;
                const clearFields = nullableFields.filter(field => taskData[field] === null && confirmedTask.current?.[field] != null);
                uncertainUpdate.current = true;
                const updated = await librepm.tasksUpdate(projectId, taskId, taskData, { clearFields });
                if (saveSession.current !== session) return false;
                confirmedTask.current = updated;
                uncertainUpdate.current = false;
                return true;
            };
            let taskId = savedTaskId.current || task?.id;
            if (!taskId) {
                creationAttempt.current ??= { key: crypto.randomUUID(), body: structuredClone(taskData) };
                const attempt = creationAttempt.current;
                let saved;
                try {
                    saved = await librepm.tasksCreate(projectId, attempt.body, { idempotencyKey: attempt.key });
                } catch (error) {
                    if (saveSession.current === session && isValidationRejection(error) && creationAttempt.current === attempt) creationAttempt.current = null;
                    throw error;
                }
                if (saveSession.current !== session) return;
                taskId = savedTaskId.current = saved.id;
                confirmedTask.current = saved;
                // Reconcile the original request before applying edits made after an uncertain response.
                if (JSON.stringify(taskData) !== JSON.stringify(attempt.body)) {
                    if (!(await updateTask(taskId))) return;
                }
            } else {
                if (!(await updateTask(taskId))) return;
                savedTaskId.current = taskId;
            }

            const desiredChecklist = new Map(checklistItems.map((item, index) => [item.id, { ...item, sortOrder: index }]));
            for (const item of checklistItems.filter(item => !item.persisted)) {
                if (!checklistAttempts.current.has(item.id)) {
                    checklistAttempts.current.set(item.id, { key: crypto.randomUUID(), text: item.content, sortOrder: desiredChecklist.get(item.id).sortOrder });
                }
            }
            // Recover uncertain creates even when their draft item was subsequently removed.
            for (const [localId, attempt] of checklistAttempts.current) {
                let created;
                try {
                    created = await librepm.checklistCreate(projectId, taskId, attempt.text, { idempotencyKey: attempt.key, sortOrder: attempt.sortOrder });
                } catch (error) {
                    if (saveSession.current === session && isValidationRejection(error) && checklistAttempts.current.get(localId) === attempt) checklistAttempts.current.delete(localId);
                    throw error;
                }
                if (saveSession.current !== session) return;
                knownChecklistIds.current.add(created.id);
                const desired = desiredChecklist.get(localId);
                if (desired) {
                    desiredChecklist.delete(localId);
                    desiredChecklist.set(created.id, { ...desired, id: created.id, persisted: true });
                    setChecklistItems(current => current.map(item => item.id === localId ? { ...item, id: created.id, persisted: true } : item));
                }
                checklistAttempts.current.delete(localId);
            }
            const storedTask = await librepm.tasksGet(projectId, taskId);
            if (saveSession.current !== session) return;
            for (const item of storedTask.checklistItems || []) {
                if (knownChecklistIds.current.has(item.id) && !desiredChecklist.has(item.id)) {
                    await librepm.checklistDelete(projectId, taskId, item.id);
                    if (saveSession.current !== session) return;
                    knownChecklistIds.current.delete(item.id);
                }
            }
            for (const item of desiredChecklist.values()) {
                const stored = storedTask.checklistItems?.find(candidate => candidate.id === item.id);
                if (!stored || stored.text !== item.content || stored.done !== item.done || stored.sortOrder !== item.sortOrder) {
                    await librepm.checklistUpdate(projectId, taskId, item.id, { text: item.content, done: item.done, sortOrder: item.sortOrder });
                    if (saveSession.current !== session) return;
                }
            }

            uploading = true;
            for (const file of uploadedFiles) {
                if (!fileAttempts.current.has(file)) fileAttempts.current.set(file, { key: crypto.randomUUID() });
            }
            for (const [file, attempt] of fileAttempts.current) {
                attempt.asset ??= await librepm.attachmentsUpload({ projectId, taskId, file, idempotencyKey: attempt.key });
                if (saveSession.current !== session) return;
                if (!uploadedFiles.includes(file)) {
                    try { await librepm.attachmentsDelete(attempt.asset.id); }
                    catch (error) { if (error.status !== 404) throw error; }
                    if (saveSession.current !== session) return;
                }
                fileAttempts.current.delete(file);
                setUploadedFiles(pending => pending.filter(candidate => candidate !== file));
            }
            toast.success(task ? t("Task updated!") : t("Task created!"));
            saving.current = false;
            handleClose();
        } catch (error) {
            if (saveSession.current !== session) return;
            const reason = uploading
                ? `${t(task ? "Task updated" : "Task created")}. ${t("Upload failed")}`
                : t("Error saving task");
            setErrors(previous => ({ ...previous, save: `${reason}: ${error.message}` }));
        } finally {
            if (saveSession.current === session) {
                saving.current = false;
                setIsSubmitting(false);
            }
        }
    };

    const removeFile = (index) => {
        setUploadedFiles(uploadedFiles.filter((_, i) => i !== index));
    };

    if (!show) return null;

    return (
        <PortalModal labelledBy="task-editor-title"
            className="modal-xl modal-dialog-scrollable"
            onClick={handleClose}
            style={{ maxWidth: "71.25rem" }}
        >
            <div style={{ maxHeight: "90vh", display: "flex", flexDirection: "column" }}>
                <div className="modal-header">
                    <h5 id="task-editor-title" className="modal-title">
                        {task ? t("Edit Task") : t("New Task")}
                    </h5>
                    {task?.referenceNumber && projectReference && (
                        <span className="jl-ref-chip ms-3 me-auto" data-testid="task-reference">
                            {t("Task register code", { project: projectReference, number: task.referenceNumber })}
                        </span>
                    )}
                    {task?.id && <WatchButton projectId={projectId} kind="TASK" entityId={task.id} className="ms-auto me-3" />}
                    <button type="button" className="btn-close" aria-label={t("Close window")} onClick={handleClose} disabled={isSubmitting || attachmentBusy}></button>
                </div>

                {errors.save && <div className="alert alert-danger mx-4 mt-3 mb-0" role="alert">{errors.save}</div>}

                {/* Tabs Navigation */}
                {task && (
                    <div className="modal-header border-bottom-0 pb-0 pt-0">
                        <ul className="nav nav-tabs w-100 border-bottom-0">
                            <li className="nav-item">
                                <button 
                                    className={`nav-link ${activeTab === 'details' ? 'active fw-bold' : ''}`}
                                    disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                                    onClick={() => setActiveTab('details')}
                                >
                                    <i className="bi bi-pencil me-2" aria-hidden="true"></i>
                                    {t("Details")}
                                </button>
                            </li>
                            <li className="nav-item">
                                <button 
                                    className={`nav-link ${activeTab === 'notes' ? 'active fw-bold' : ''}`}
                                    disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                                    onClick={() => setActiveTab('notes')}
                                >
                                    <i className="bi bi-chat-square-text me-2" aria-hidden="true"></i>
                                    {t("Notes & Discussion")}
                                    {taskNotes.length > 0 && <span className="badge bg-secondary ms-2 rounded-pill">{taskNotes.length}</span>}
                                </button>
                            </li>
                            <li className="nav-item">
                                <button
                                    className={`nav-link ${activeTab === 'history' ? 'active fw-bold' : ''}`}
                                    disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                                    onClick={() => setActiveTab('history')}
                                >
                                    <i className="bi bi-clock-history me-2" aria-hidden="true"></i>
                                    {t("History")}
                                </button>
                            </li>
                            <li className="nav-item">
                                <button
                                    className={`nav-link ${activeTab === 'code' ? 'active fw-bold' : ''}`}
                                    disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                                    onClick={() => setActiveTab('code')}
                                >
                                    <i className="bi bi-git me-2" aria-hidden="true"></i>
                                    {t("code.development")}
                                </button>
                            </li>
                            {taskPlugins.length > 0 && (
                                <li className="nav-item">
                                    <button
                                        className={`nav-link ${activeTab === 'plugins' ? 'active fw-bold' : ''}`}
                                        disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                                        onClick={() => setActiveTab('plugins')}
                                    >
                                        <i className="bi bi-puzzle me-2" aria-hidden="true"></i>
                                        {t("Plugins")}
                                    </button>
                                </li>
                            )}
                        </ul>
                    </div>
                )}

                <div className="modal-body bg-light" style={{ overflowY: "auto", flexGrow: 1, padding: "1.5rem" }}>
                    <fieldset disabled={isSubmitting || attachmentBusy} className="border-0 p-0 m-0" style={{ minWidth: 0 }}>

                    {/* TAB DETTAGLI */}
                    {activeTab === 'details' && (
                        <form ref={formRef} onSubmit={event => event.preventDefault()} className="bg-white p-4 rounded shadow-sm">
                            {/* Titolo Task */}
                            <div className="mb-3">
                                <label className="form-label fw-bold" htmlFor="task-editor-field-title">
                                    {t("Title")} <span className="text-danger" aria-hidden="true">*</span>
                                </label>
                                <input
                                    id="task-editor-field-title"
                                    type="text"
                                    className={`form-control ${errors.title ? "is-invalid" : ""}`}
                                    placeholder={t("Ex: Complete project presentation...")}
                                    value={title}
                                    onChange={(e) => setTitle(e.target.value)}
                                    aria-required="true"
                                    aria-invalid={errors.title ? "true" : undefined}
                                    aria-describedby={errors.title ? "task-editor-field-title-error" : undefined}
                                    autoFocus
                                />
                                {errors.title && <div className="invalid-feedback" id="task-editor-field-title-error">{errors.title}</div>}
                            </div>

                            {/* Descrizione breve */}
                            <div className="mb-3">
                                <label className="form-label fw-bold">{t("Short Description")}</label>
                                <textarea aria-label={t("Short Description")}
                                    className="form-control"
                                    rows="2"
                                    placeholder={t("Brief task description...")}
                                    value={description}
                                    onChange={(e) => setDescription(e.target.value)}
                                ></textarea>
                            </div>

                            {/* Row: Status, Priority, Deadline, Owner */}
                            <div className="row mb-3">
                                <div className="col-md-3">
                                    <label className="form-label fw-bold">{t("Status")}</label>
                                    <select aria-label={t("Status")}
                                        className="form-select"
                                        value={statusId}
                                        onChange={(e) => setStatusId(e.target.value)}
                                    >
                                        {statuses.filter(s => !task?.statusId || transitionAllowed(transitions, taskType, task.statusId, s.id)).map(s => (
                                            <option key={s.id} value={s.id} style={{ color: s.color }}>
                                                {s.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>

                                <div className="col-md-3">
                                    <label className="form-label fw-bold">{t("Priority")}</label>
                                    <select aria-label={t("Priority")}
                                        className="form-select"
                                        value={priorityId}
                                        onChange={(e) => setPriorityId(e.target.value)}
                                    >
                                        {priorities.map(p => (
                                            <option key={p.id} value={p.id} style={{ color: p.color }}>
                                                {p.name}
                                            </option>
                                        ))}
                                    </select>
                                </div>

                                <div className="col-md-3">
                                    <label htmlFor="task-deadline" className="form-label fw-bold">{t("Deadline")}</label>
                                    <div className="d-block">
                                        <DatePicker id="task-deadline"
                                            selected={deadline}
                                            onChange={(date) => setDeadline(date)}
                                            dateFormat="dd/MM/yyyy"
                                            placeholderText={t("Select date")}
                                            className="form-control w-100"
                                            isClearable
                                        />
                                    </div>
                                </div>

                                <div className="col-md-3">
                                    <label className="form-label fw-bold">{t("Owner")}</label>
                                    <select aria-label={t("Owner")}
                                        className="form-select"
                                        value={assignedToId}
                                        onChange={(e) => {
                                            assignedToTouched.current = true;
                                            const userId = e.target.value;
                                            setAssignedToId(userId);
                                            const member = members.find(m => m.user.id === userId);
                                            setOwner(member ? (member.user.displayName || member.user.username) : "");
                                        }}
                                    >
                                        <option value="">{t("Select owner...")}</option>
                                        {/* Only members who read the project can be given a task (the backend refuses the others). */}
                                        {members.filter(m => m.readsProject !== false || m.user.id === assignedToId).map(m => (
                                            <option key={m.user.id} value={m.user.id}>
                                                {m.user.displayName || m.user.username}
                                            </option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            {/* Row: Type, Planned Start, Planned Finish, Estimated Effort */}
                            <div className="row mb-3 bg-light p-2 rounded border">
                                <div className="col-12 mb-2">
                                    <small className="text-muted text-uppercase fw-bold" style={{fontSize: '0.75rem'}}>
                                        {t("Planning & Gantt")}
                                    </small>
                                </div>
                                <div className="col-md-3">
                                    <label htmlFor="task-editor-type" className="form-label fw-bold small">{t("Type")}</label>
                                    <select
                                        id="task-editor-type"
                                        className="form-select form-select-sm"
                                        value={taskType}
                                        onChange={handleTypeChange}
                                    >
                                        {taskTypes.map(type => (
                                            <option key={type} value={type}>
                                                {t(type)}
                                            </option>
                                        ))}
                                    </select>
                                </div>

                                <div className="col-md-3">
                                    <label htmlFor="task-planned-start" className="form-label fw-bold small">{t("Planned Start")}</label>
                                    <div className="d-block">
                                        <DatePicker id="task-planned-start"
                                            selected={plannedStart}
                                            onChange={handlePlannedStartChange}
                                            dateFormat="dd/MM/yyyy HH:mm"
                                            timeFormat="HH:mm"
                                            showTimeSelect
                                            placeholderText={t("Start Date")}
                                            className="form-control form-control-sm w-100"
                                            isClearable
                                        />
                                    </div>
                                </div>

                                <div className="col-md-3">
                                    <label htmlFor="task-planned-finish" className="form-label fw-bold small">{t("Planned Finish")}</label>
                                    <div className="d-block">
                                        {taskType !== "MILESTONE" ? (
                                            <DatePicker id="task-planned-finish"
                                                selected={plannedFinish}
                                                onChange={handlePlannedFinishChange}
                                                dateFormat="dd/MM/yyyy HH:mm"
                                                timeFormat="HH:mm"
                                                showTimeSelect
                                                placeholderText={t("End Date")}
                                                className={`form-control form-control-sm w-100 ${errors.dates ? "is-invalid" : ""}`}
                                                minDate={plannedStart}
                                                isClearable
                                            />
                                        ) : (
                                            <input aria-label={t("Planned start")} 
                                                type="text" 
                                                className="form-control form-control-sm" 
                                                value={plannedStart ? plannedStart.toLocaleString(localeTag()) : "-"} 
                                                disabled 
                                            />
                                        )}
                                        {errors.dates && <div className="invalid-feedback">{errors.dates}</div>}
                                    </div>
                                </div>

                                <div className="col-md-3">
                                    <label htmlFor="task-estimated-effort" className="form-label fw-bold small">
                                        {t("Estimated Effort")}
                                        {!effortManual && estimatedEffort && taskType !== "MILESTONE" && (
                                            <i className="bi bi-calculator ms-1 text-info" title={t("Auto-calculated from dates")} style={{fontSize: '0.75rem'}}></i>
                                        )}
                                    </label>
                                    {taskType !== "MILESTONE" ? (
                                        <>
                                            <div className="input-group input-group-sm">
                                                <input id="task-estimated-effort"
                                                    type="number"
                                                    className="form-control"
                                                    placeholder="0"
                                                    value={estimatedEffort}
                                                    onChange={handleEffortManualChange}
                                                    min="0"
                                                />
                                                <span className="input-group-text">{t("min")}</span>
                                            </div>
                                            {estimatedEffort && Number(estimatedEffort) >= 480 && (
                                                <small className="text-muted" style={{fontSize: '0.75rem'}}>
                                                    {t("≈ {{value}} days (8 h/day)", { count: Number(estimatedEffort) / 480, value: (Number(estimatedEffort) / 480).toFixed(1) })}
                                                </small>
                                            )}
                                        </>
                                    ) : (
                                        <input aria-label={t("Effort")} type="text" className="form-control form-control-sm" value="0 min" disabled />
                                    )}
                                </div>
                            </div>

                            <div className="row mb-3">
                                <div className="col-md-4">
                                    <label htmlFor="task-scheduling-mode" className="form-label fw-bold small">{t("Scheduling")}</label>
                                    <select id="task-scheduling-mode" className="form-select form-select-sm" value={schedulingMode}
                                        onChange={(e) => setSchedulingMode(e.target.value)} aria-describedby="task-scheduling-mode-help">
                                        <option value="AUTO">{t("Automatic")}</option>
                                        <option value="MANUAL">{t("Manual")}</option>
                                    </select>
                                    <small id="task-scheduling-mode-help" className="form-text">
                                        {schedulingMode === "AUTO" ? t("Moves after its predecessors to the first working day.") : t("Keeps the dates you set.")}
                                    </small>
                                    <label htmlFor="task-sprint" className="form-label fw-bold small mt-2 d-block">{t("Iteration")}</label>
                                    <select id="task-sprint" className="form-select form-select-sm" value={sprintId} disabled={sprintClosed}
                                        onChange={(e) => setSprintId(e.target.value)} aria-describedby={sprintClosed ? "task-sprint-help" : undefined}>
                                        <option value="">{t("Backlog (no iteration)")}</option>
                                        {sprints.filter((sprint) => sprint.status !== "CLOSED" || sprint.id === sprintId).map((sprint) => (
                                            <option key={sprint.id} value={sprint.id}>{sprint.name}</option>
                                        ))}
                                    </select>
                                    {sprintClosed && <small id="task-sprint-help" className="form-text">{t("The iteration is closed: the task stays in its record.")}</small>}
                                    <label htmlFor="task-version" className="form-label fw-bold small mt-2 d-block">{t("Version")}</label>
                                    <select id="task-version" className="form-select form-select-sm" value={versionId}
                                        onChange={(e) => setVersionId(e.target.value)}>
                                        <option value="">{t("No version")}</option>
                                        {versions.filter((version) => version.status !== "ARCHIVED" || version.id === versionId).map((version) => (
                                            <option key={version.id} value={version.id} disabled={version.status === "ARCHIVED"}>{version.name}</option>
                                        ))}
                                    </select>
                                    <label htmlFor="task-reminder" className="form-label fw-bold small mt-2 d-block">{t("Reminder")}</label>
                                    <input id="task-reminder" type="datetime-local" className="form-control form-control-sm"
                                        value={reminderAt} aria-describedby="task-reminder-help"
                                        onChange={(e) => setReminderAt(e.target.value)} />
                                    <small id="task-reminder-help" className="form-text">{t("At this time LibrePM shows a notification, once. Leave it empty for no reminder.")}</small>
                                </div>
                                <div className="col-md-8">
                                    {task?.id && <TaskPredecessorsPanel projectId={projectId} taskId={task.id} />}
                                </div>
                            </div>

                            {/* Extended Planning Section (PRD-01-FR-006) — Progressive Disclosure */}
                            <div className="mb-3">
                                <button type="button" aria-expanded={planningEnabled}
                                    className="d-flex align-items-center gap-2 border-0 bg-transparent p-0"
                                    onClick={() => setPlanningEnabled(!planningEnabled)}
                                    style={{ cursor: "pointer" }}
                                >
                                    <i className={`bi ${planningEnabled ? "bi-chevron-down" : "bi-chevron-right"} text-muted`}></i>
                                    <small className="text-muted text-uppercase fw-bold" style={{ fontSize: "0.75rem" }}>
                                        {t("Advanced Planning")}
                                    </small>
                                </button>
                                {planningEnabled && (
                                    <div className="row mt-2 bg-light p-2 rounded border">
                                        <div className="col-md-3 mb-2">
                                            <label htmlFor="task-actual-start" className="form-label fw-bold small">{t("Actual Start")}</label>
                                            <DatePicker id="task-actual-start"
                                                selected={actualStart}
                                                onChange={(d) => setActualStart(d)}
                                                dateFormat="dd/MM/yyyy"
                                                placeholderText={t("Actual Start")}
                                                className="form-control form-control-sm w-100"
                                                isClearable
                                            />
                                        </div>
                                        <div className="col-md-3 mb-2">
                                            <label htmlFor="task-actual-end" className="form-label fw-bold small">{t("Actual End")}</label>
                                            <DatePicker id="task-actual-end"
                                                selected={actualEnd}
                                                onChange={(d) => setActualEnd(d)}
                                                dateFormat="dd/MM/yyyy"
                                                placeholderText={t("Actual End")}
                                                className="form-control form-control-sm w-100"
                                                isClearable
                                            />
                                        </div>
                                        <div className="col-md-3 mb-2">
                                            <label htmlFor="task-estimated-hours" className="form-label fw-bold small">{t("Est. Hours")}</label>
                                            <input id="task-estimated-hours"
                                                type="number"
                                                className="form-control form-control-sm"
                                                placeholder="0"
                                                value={estimatedEffortHours}
                                                onChange={(e) => setEstimatedEffortHours(e.target.value)}
                                                min="0"
                                                step="0.5"
                                            />
                                        </div>
                                        <div className="col-md-3 mb-2">
                                            <label htmlFor="task-actual-hours" className="form-label fw-bold small">{t("Actual Hours")}</label>
                                            <input id="task-actual-hours"
                                                type="number"
                                                className="form-control form-control-sm"
                                                placeholder="0"
                                                value={actualEffortHours}
                                                onChange={(e) => setActualEffortHours(e.target.value)}
                                                readOnly={timeLogged}
                                                aria-describedby={timeLogged ? "task-actual-hours-help" : undefined}
                                                min="0"
                                                step="0.5"
                                            />
                                            {timeLogged && <div id="task-actual-hours-help" className="form-text">{t("Sum of the time recorded on this task.")}</div>}
                                        </div>
                                        <div className="col-md-3 mb-2">
                                            <label htmlFor="task-progress" className="form-label fw-bold small">{t("Progress (%)")}</label>
                                            <input id="task-progress"
                                                type="number"
                                                inputMode="numeric"
                                                className="form-control form-control-sm"
                                                placeholder="0"
                                                value={progress}
                                                onChange={(e) => setProgress(e.target.value)}
                                                min="0"
                                                max="100"
                                                step="5"
                                                aria-describedby={remaining == null ? undefined : "task-progress-help"}
                                            />
                                            {remaining != null && <div id="task-progress-help" className="form-text">{t("About {{hours}} h of the estimate left.", { hours: remaining.toLocaleString(i18n.language) })}</div>}
                                        </div>
                                        <div className="col-md-6 mb-2">
                                            <label className="form-label fw-bold small">{t("Deliverable")}</label>
                                            <input aria-label={t("Deliverable")}
                                                type="text"
                                                className="form-control form-control-sm"
                                                placeholder={t("Linked deliverable ID")}
                                                value={deliverableId}
                                                onChange={(e) => setDeliverableId(e.target.value)}
                                            />
                                        </div>
                                        <div className="col-md-6 mb-2">
                                            <label className="form-label fw-bold small">{t("Stakeholder")}</label>
                                            <input aria-label={t("Stakeholder")}
                                                type="text"
                                                className="form-control form-control-sm"
                                                placeholder={t("Linked stakeholder ID")}
                                                value={stakeholderId}
                                                onChange={(e) => setStakeholderId(e.target.value)}
                                            />
                                        </div>
                                    </div>
                                )}
                            </div>

                            {/* Finance Section (PRD-01-FR-006) — Progressive Disclosure */}
                            <div className="mb-3">
                                <button type="button" aria-expanded={financeEnabled}
                                    className="d-flex align-items-center gap-2 border-0 bg-transparent p-0"
                                    onClick={() => setFinanceEnabled(!financeEnabled)}
                                    style={{ cursor: "pointer" }}
                                >
                                    <i className={`bi ${financeEnabled ? "bi-chevron-down" : "bi-chevron-right"} text-muted`}></i>
                                    <small className="text-muted text-uppercase fw-bold" style={{ fontSize: "0.75rem" }}>
                                        {t("Finance Context")}
                                    </small>
                                </button>
                                {financeEnabled && (
                                    <div className="row mt-2 bg-light p-2 rounded border">
                                        <div className="col-12">
                                            <label className="form-label fw-bold small">{t("Funding Context")}</label>
                                            <input aria-label={t("Funding Context")}
                                                type="text"
                                                className="form-control form-control-sm"
                                                placeholder={t("e.g. Grant XYZ, Budget line 42")}
                                                value={fundingContext}
                                                onChange={(e) => setFundingContext(e.target.value)}
                                            />
                                        </div>
                                    </div>
                                )}
                            </div>

                            {/* Checklist */}
                            <div className="mb-3">
                                <label className="form-label fw-bold">{t("Checklist")}</label>
                                <div className="input-group mb-2">
                                    <input aria-label={t("Checklist")}
                                        type="text"
                                        className="form-control"
                                        placeholder={t("Add checklist item...")}
                                        value={newChecklistItem}
                                        onChange={(e) => setNewChecklistItem(e.target.value)}
                                        onKeyPress={(e) => {
                                            if (e.key === "Enter") {
                                                e.preventDefault();
                                                addChecklistItem();
                                            }
                                        }}
                                    />
                                    <button
                                        className="btn btn-outline-secondary"
                                        type="button"
                                        onClick={addChecklistItem}
                                        disabled={!newChecklistItem.trim()}
                                        aria-label={t("Add checklist item")}
                                    >
                                        <i className="bi bi-plus-lg" aria-hidden="true"></i>
                                    </button>
                                </div>
                                <div className="list-group">
                                    {checklistItems.map((item, index) => (
                                        <div key={index} className="list-group-item d-flex align-items-center justify-content-between p-2">
                                            <div className="form-check d-flex align-items-center flex-grow-1">
                                                <input
                                                    className="form-check-input me-2"
                                                    type="checkbox"
                                                    checked={item.done}
                                                    onChange={() => toggleChecklistItem(index)}
                                                    id={`checklist-item-${index}`}
                                                />
                                                <label 
                                                    className={`form-check-label ${item.done ? 'text-decoration-line-through text-muted' : ''}`}
                                                    htmlFor={`checklist-item-${index}`}
                                                    style={{ cursor: "pointer", width: "100%" }}
                                                >
                                                    {item.content}
                                                </label>
                                            </div>
                                            <button
                                                type="button"
                                                className="btn btn-link text-danger p-0 ms-2"
                                                aria-label={`${t("Remove")} ${item.content}`}
                                                onClick={() => removeChecklistItem(index)}
                                            >
                                                <i className="bi bi-x-lg" aria-hidden="true"></i>
                                            </button>
                                        </div>
                                    ))}
                                    {checklistItems.length > 0 && (
                                        <div className="mt-2 small text-muted">
                                            {t("{{percent}}% completed", { percent: Math.round((checklistItems.filter(i => i.done).length / checklistItems.length) * 100) })}
                                        </div>
                                    )}
                                </div>
                            </div>

                            {/* Tags */}
                            <div className="mb-3">
                                <label className="form-label fw-bold">{t("Tags")}</label>
                                <div className="d-flex gap-2 mb-2 flex-wrap">
                                    {tags.map((tag, idx) => (
                                        <span
                                            key={idx}
                                            className="badge bg-info text-dark d-flex align-items-center gap-1"
                                            style={{ fontSize: "0.9rem" }}
                                        >
                                            {tag.name}
                                            <button type="button" className="btn btn-link text-dark p-0 ms-1" aria-label={`${t("Remove")} ${tag.name}`} onClick={() => removeTag(tag)}>
                                                <i className="bi bi-x-lg" aria-hidden="true"></i>
                                            </button>
                                        </span>
                                    ))}
                                </div>
                                <div className="input-group">
                                    <input aria-label={t("Add tag...")}
                                        type="text"
                                        className="form-control"
                                        placeholder={t("Add tag...")}
                                        value={newTag}
                                        onChange={(e) => setNewTag(e.target.value)}
                                        onKeyPress={(e) => {
                                            if (e.key === "Enter") {
                                                e.preventDefault();
                                                addTag();
                                            }
                                        }}
                                    />
                                    <button
                                        className="btn btn-outline-secondary"
                                        type="button"
                                        onClick={addTag}
                                        disabled={!newTag.trim()}
                                        aria-label={t("Add tag")}
                                    >
                                        <i className="bi bi-plus-lg" aria-hidden="true"></i>
                                    </button>
                                </div>
                            </div>

                            <div className="mb-3">
                                <div className="d-flex justify-content-between align-items-center mb-2">
                                    <label className="form-label fw-bold mb-0">
                                        {t("Markdown Notes (Personal)")}
                                    </label>
                                    <div className="form-check form-switch">
                                        <input
                                            className="form-check-input"
                                            type="checkbox"
                                            id="previewSwitch"
                                            checked={showPreview}
                                            onChange={(e) => setShowPreview(e.target.checked)}
                                        />
                                        <label className="form-check-label" htmlFor="previewSwitch">{t("Preview")}</label>
                                    </div>
                                </div>
                                <div data-color-mode="light">
                                    <MDEditor defaultTabEnable
                                        commands={markdownCommands}
                                        extraCommands={markdownExtraCommands}
                                        value={markdownNotes}
                                        onChange={setMarkdownNotes}
                                        preview={showPreview ? "preview" : "edit"}
                                        height={300}
                                        visibleDragbar={false}
                                        previewOptions={SAFE_MARKDOWN}
                                        textareaProps={{
                                            placeholder: t("Write your notes in Markdown...")
                                        }}
                                    />
                                </div>
                            </div>

                            {task?.id && <TaskRelationsPanel projectId={projectId} taskId={task.id} />}

                            {/* Attachments: shared with project members through the database */}
                            <div className="mb-3">
                                {task?.id ? (
                                    <AttachmentsPanel taskId={task.id} projectId={projectId} title={t("Attachments")} onBusyChange={handleAttachmentBusy} onPendingChange={setPendingAttachments} />
                                ) : (
                                    <>
                                    <label className="form-label fw-bold">{t("Attachments")}</label>
                                    {/* Dropzone */}
                                    <div
                                        {...getRootProps()}
                                        className={`border rounded p-4 text-center ${
                                            isDragActive ? "bg-light border-primary" : "bg-white border-secondary"
                                        }`}
                                        style={{ cursor: "pointer", borderStyle: "dashed" }}
                                    >
                                        <input {...getInputProps()} />
                                        <i className="bi bi-cloud-upload fs-2 mb-2 text-muted d-block" aria-hidden="true"></i>
                                        <p className="mb-0 text-muted">
                                            {isDragActive
                                                ? t("Drop files here...")
                                                : t("Drag files here or click to select")}
                                        </p>
                                        <small className="text-muted">{t("Max 50 MB per file")}</small>
                                    </div>

                                    {/* Uploaded files */}
                                    {uploadedFiles.length > 0 && (
                                        <div className="mt-3">
                                            <h6>{t("Files to upload:")}</h6>
                                            {uploadedFiles.map((file, idx) => (
                                                <div
                                                    key={idx}
                                                    className="d-flex align-items-center justify-content-between p-2 bg-light border rounded mb-2"
                                                >
                                                    <div className="d-flex align-items-center gap-2">
                                                        <i className="bi bi-file-earmark" aria-hidden="true"></i>
                                                        <span>{file.name}</span>
                                                        <small className="text-muted">
                                                            ({(file.size / 1024).toFixed(1)} KB)
                                                        </small>
                                                    </div>
                                                    <button
                                                        type="button"
                                                        className="btn btn-outline-danger btn-sm"
                                                        onClick={() => removeFile(idx)}
                                                        aria-label={t("Remove file {{name}}", { name: file.name })}
                                                    >
                                                        <i className="bi bi-trash" aria-hidden="true"></i>
                                                    </button>
                                                </div>
                                            ))}
                                        </div>
                                    )}
                                    </>
                                )}
                            </div>
                        </form>
                    )}

                    {/* TAB NOTE (CHAT) */}
                    {activeTab === 'notes' && (
                        <div className="d-flex flex-column h-100 bg-white rounded shadow-sm overflow-hidden">
                            <div className="flex-grow-1 p-3 overflow-auto" style={{ minHeight: '18.75rem' }}>
                                {/* Backlinks (PRD-02-FR-005) */}
                                {task?.id && (
                                    <div className="mb-3 pb-2 border-bottom">
                                        <BacklinksPanel
                                            entityType="TASK"
                                            entityId={task.id}
                                            onNavigate={(noteId) => handleEditNote({ id: noteId })}
                                        />
                                    </div>
                                )}
                                {loadingNotes && <div className="text-center text-muted">{t("Loading notes...")}</div>}
                                {!loadingNotes && taskNotes.length === 0 && (
                                    <div className="text-center text-muted mt-5">
                                        <i className="bi bi-chat-square-text fs-1 mb-3 opacity-25 d-block" aria-hidden="true"></i>
                                        <p>{t("No notes yet. Start the discussion!")}</p>
                                    </div>
                                )}
                                {taskNotes.map(note => {
                                    const isMe = note.owner.id === currentUserId;
                                    return (
                                        <div key={note.id} className={`d-flex mb-3 ${isMe ? 'justify-content-end' : 'justify-content-start'}`}>
                                            {!isMe && (
                                                <div className="me-2">
                                                    <div className="avatar-circle d-flex align-items-center justify-content-center" style={{width: "2rem", height: "2rem", borderRadius: '50%', fontSize: '0.8rem'}}>
                                                        {(note.owner.displayName || note.owner.username).substring(0, 2).toUpperCase()}
                                                    </div>
                                                </div>
                                            )}
                                            <div className={`card border-0 shadow-sm ${isMe ? 'bg-primary text-white' : 'bg-light'}`} style={{ maxWidth: '75%' }}>
                                                <div className="card-body p-2 px-3">
                                                    {!isMe && <div className="fw-bold small mb-1 text-primary">{note.owner.displayName || note.owner.username}</div>}
                                                    <div style={{ whiteSpace: 'pre-wrap' }}>{note.content}</div>
                                                    <div className={`d-flex justify-content-between align-items-center mt-1 ${isMe ? 'text-white-50' : 'text-muted'}`} style={{ fontSize: '0.75rem' }}>
                                                        <span>{new Date(note.createdAt).toLocaleString(localeTag())}</span>
                                                        <div className="d-flex gap-2 ms-2">
                                                            {isMe && (
                                                                <>
                                                                    <button className="btn btn-link p-0 text-white-50" onClick={() => handleEditNote(note)} title={t("Edit")}>
                                                                        <i className="bi bi-pencil" aria-hidden="true"></i>
                                                                    </button>
                                                                    <button className="btn btn-link p-0 text-white-50" onClick={() => handleDeleteNote(note.id)} title={t("Delete")}>
                                                                        <i className="bi bi-trash" aria-hidden="true"></i>
                                                                    </button>
                                                                </>
                                                            )}
                                                        </div>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>
                                    );
                                })}
                                <div ref={notesEndRef} />
                            </div>
                            <div className="p-3 border-top bg-light">
                                <form onSubmit={handleSendNote} className="d-flex gap-2">
                                    <input
                                        type="text"
                                        className="form-control"
                                        placeholder={t("Write a note...")}
                                        aria-label={t("Write a note...")}
                                        value={newNoteContent}
                                        onChange={(e) => setNewNoteContent(e.target.value)}
                                    />
                                    <button type="submit" className="btn btn-primary" disabled={!newNoteContent.trim()} aria-label={t("Send note")}>
                                        <i className="bi bi-send" aria-hidden="true"></i>
                                    </button>
                                </form>
                            </div>
                        </div>
                    )}

                    {/* TAB DEVELOPMENT: branch name, linked commits and pull or merge requests */}
                    {activeTab === 'code' && task?.id && (
                        <div className="bg-white rounded shadow-sm p-3">
                            <TaskCodeSection projectId={projectId} taskId={task.id} done={statusDone}
                                canComplete={Boolean(doneStatus) && transitionAllowed(transitions, taskType, statusId, doneStatus.id)}
                                onComplete={completeFromCode} />
                        </div>
                    )}

                    {/* TAB PLUGINS: fields and types of the plugins on in the project, drawn by the generated form */}
                    {activeTab === 'plugins' && task?.id && (
                        <TaskPluginsPanel projectId={projectId} task={{ id: task.id, type: savedType }} plugins={taskPlugins} />
                    )}

                    {/* TAB HISTORY (PRD-01-FR-008) */}
                    {activeTab === 'history' && (
                        <div className="bg-white rounded shadow-sm p-3" style={{ minHeight: '18.75rem' }}>
                            {loadingHistory && <div className="text-center text-muted">{t("Loading...")}</div>}
                            {!loadingHistory && activityLog.length === 0 && (
                                <div className="text-center text-muted mt-5">
                                    <i className="bi bi-clock-history fs-1 mb-3 opacity-25 d-block" aria-hidden="true"></i>
                                    <p>{t("No history yet")}</p>
                                </div>
                            )}
                            {!loadingHistory && activityLog.length > 0 && (
                                <ol className="list-group list-group-flush" aria-label={t("Activity")}>
                                    {activityLog.map((entry) => (
                                        <li key={entry.id} className="list-group-item px-0 border-start-0 border-end-0" data-testid="task-activity-entry">
                                            <div className="d-flex justify-content-between align-items-start gap-3">
                                                <span>{activityText(t, entry, i18n.language)}</span>
                                                <small className="text-muted text-nowrap">
                                                    <time dateTime={entry.at}>{new Date(entry.at).toLocaleString(localeTag())}</time>
                                                </small>
                                            </div>
                                            {entry.actorName && <small className="text-muted d-block">{entry.actorName}</small>}
                                        </li>
                                    ))}
                                </ol>
                            )}
                        </div>
                    )}
                    </fieldset>
                </div>

                <div className="modal-footer bg-light">
                    <button type="button" className="btn btn-outline-secondary" onClick={handleClose} disabled={isSubmitting || attachmentBusy}>
                        {t("Close")}
                    </button>
                    {task && activeTab === 'details' && (
                        <div className="dropdown me-auto">
                            <button className="btn btn-outline-info dropdown-toggle btn-sm" type="button" data-bs-toggle="dropdown" disabled={isSubmitting || attachmentBusy}>
                                <i className="bi bi-eye me-1" aria-hidden="true"></i>{t("Request Review")}
                            </button>
                            <ul className="dropdown-menu">
                                {members.filter(m => m.user.id !== librepm.getCurrentUser()).map(m => (
                                    <li key={m.user.id}>
                                        <button
                                            className="dropdown-item"
                                            onClick={async () => {
                                                try {
                                                    await librepm.tasksRequestReview(projectId, task.id, m.user.id);
                                                    toast.success(t("Review requested"));
                                                } catch (e) {
                                                    toast.error(labelled(t("Error"), e.message));
                                                }
                                            }}
                                        >
                                            {m.user.displayName || m.user.username}
                                        </button>
                                    </li>
                                ))}
                                {members.filter(m => m.user.id !== librepm.getCurrentUser()).length === 0 && (
                                    <li><span className="dropdown-item text-muted">{t("No members available")}</span></li>
                                )}
                            </ul>
                        </div>
                    )}
                    {activeTab === 'details' && (
                        <button
                            type="button"
                            className="btn btn-primary"
                            onClick={handleSave}
                            disabled={isSubmitting || attachmentBusy || pendingAttachments > 0}
                        >
                            {isSubmitting ? t("Saving...") : (task ? t("Update") : savedTaskId.current ? t("Save") : t("Create Task"))}
                        </button>
                    )}
                </div>
            </div>
        </PortalModal>
    );
}
