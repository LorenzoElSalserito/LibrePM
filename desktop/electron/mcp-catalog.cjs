"use strict";

/** What an AI assistant can do in LibrePM: every tool with the scope it needs and the local API request it makes. */

const REPORT_KINDS = ["budget", "time-cost", "grants"];
const WORK_ITEM_FIELDS = {
    title: { type: "string", description: "Title of the task" },
    description: { type: "string", description: "Description of the task" },
    type: { type: "string", description: "Type of the task, one of the types listed by get_work_item_options" },
    statusId: { type: "string", description: "Status id, from get_work_item_options" },
    priorityId: { type: "string", description: "Priority id, from get_work_item_options" },
    deadline: { type: "string", description: "Deadline as YYYY-MM-DD" },
    progress: { type: "integer", minimum: 0, maximum: 100, description: "Progress in percent" },
};
const id = (name, description) => ({ [name]: { type: "string", description } });
const object = (properties, required = []) => ({ type: "object", properties, required, additionalProperties: false });

/** The tools for projects, tasks and reports. */
const TOOLS = [
    {
        name: "whoami", title: "Who am I", scope: null, readOnly: true,
        description: "The LibrePM profile this server acts as, and the scopes of its token.",
        inputSchema: object({}),
        request: () => ({ method: "GET", path: "/me" }),
    },
    {
        name: "list_projects", title: "List projects", scope: "projects:read", readOnly: true,
        description: "The projects the profile can read, with register code, name and status.",
        inputSchema: object({ includeArchived: { type: "boolean", description: "Also archived projects" } }),
        request: (a) => ({ method: "GET", path: "/projects", query: { includeArchived: a.includeArchived } }),
    },
    {
        name: "get_project", title: "Read a project", scope: "projects:read", readOnly: true,
        description: "One project by id.",
        inputSchema: object(id("projectId", "Project id"), ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}` }),
    },
    {
        name: "list_work_items", title: "List tasks", scope: "workitems:read", readOnly: true,
        description: "The tasks of a project, optionally filtered by status name or a search in the title.",
        inputSchema: object({ ...id("projectId", "Project id"), status: { type: "string", description: "Status name" },
            search: { type: "string", description: "Text to look for in the title" },
            includeArchived: { type: "boolean", description: "Also archived tasks" } }, ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/workitems`,
            query: { status: a.status, search: a.search, includeArchived: a.includeArchived } }),
    },
    {
        name: "get_work_item", title: "Read a task", scope: "workitems:read", readOnly: true,
        description: "One task by id.",
        inputSchema: object(id("taskId", "Task id"), ["taskId"]),
        request: (a) => ({ method: "GET", path: `/workitems/${encodeURIComponent(a.taskId)}` }),
    },
    {
        name: "get_work_item_options", title: "List task statuses, priorities and types", scope: "workitems:read", readOnly: true,
        description: "The statuses, priorities and types a task can have.",
        inputSchema: object({}),
        request: () => ({ method: "GET", path: "/workitem-options" }),
    },
    {
        name: "create_work_item", title: "Create a task", scope: "workitems:write", readOnly: false,
        description: "Creates a task in a project, within what the profile may change.",
        inputSchema: object({ ...id("projectId", "Project id"), ...WORK_ITEM_FIELDS }, ["projectId", "title"]),
        request: ({ projectId, ...fields }) => ({ method: "POST", path: `/projects/${encodeURIComponent(projectId)}/workitems`, body: fields }),
    },
    {
        name: "update_work_item", title: "Change a task", scope: "workitems:write", readOnly: false,
        description: "Changes the given fields of a task; the others stay as they are.",
        inputSchema: object({ ...id("taskId", "Task id"), ...WORK_ITEM_FIELDS }, ["taskId"]),
        request: ({ taskId, ...fields }) => ({ method: "PATCH", path: `/workitems/${encodeURIComponent(taskId)}`, body: fields }),
    },
    {
        name: "get_project_metrics", title: "Read project metrics", scope: "reports:read", readOnly: true,
        description: "The metrics of a project: progress, schedule, effort and the others the profile may read.",
        inputSchema: object(id("projectId", "Project id"), ["projectId"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/metrics` }),
    },
    {
        name: "get_project_report", title: "Read a project report", scope: "reports:read", readOnly: true,
        description: "A report of a project as CSV text: budget, time-cost or grants.",
        inputSchema: object({ ...id("projectId", "Project id"), kind: { type: "string", enum: REPORT_KINDS, description: "Which report" } }, ["projectId", "kind"]),
        request: (a) => ({ method: "GET", path: `/projects/${encodeURIComponent(a.projectId)}/reports/${encodeURIComponent(a.kind)}`, query: { format: "csv" } }),
    },
];

const project = (a) => `/projects/${encodeURIComponent(a.projectId)}`;
const PROJECT = id("projectId", "Project id");
const SPAN = {
    from: { type: "string", description: "First day, as YYYY-MM-DD" },
    to: { type: "string", description: "Last day, as YYYY-MM-DD" },
};

/** The tools for the areas of a project besides its tasks. */
const AREA_TOOLS = [
    {
        name: "list_meetings", title: "List meetings", scope: "meetings:read", readOnly: true,
        description: "The meetings of a project with start, end, place and status, optionally only those in a span of days.",
        inputSchema: object({ ...PROJECT, ...SPAN }, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/meetings`, query: { from: a.from, to: a.to } }),
    },
    {
        name: "get_meeting", title: "Read a meeting", scope: "meetings:read", readOnly: true,
        description: "One meeting with its agenda, minutes, decisions and actions. Who takes part is given only as a number.",
        inputSchema: object({ ...PROJECT, ...id("meetingId", "Meeting id") }, ["projectId", "meetingId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/meetings/${encodeURIComponent(a.meetingId)}` }),
    },
    {
        name: "add_meeting_action", title: "Add a meeting action", scope: "meetings:write", readOnly: false,
        description: "Adds an action to a meeting: a new task of the project, linked to the meeting and assigned to nobody.",
        inputSchema: object({ ...PROJECT, ...id("meetingId", "Meeting id"), title: { type: "string", description: "Title of the action" },
            deadline: { type: "string", description: "Deadline as YYYY-MM-DD" },
            agendaItemId: { type: "string", description: "The agenda item it comes from, from get_meeting" } }, ["projectId", "meetingId", "title"]),
        request: ({ projectId, meetingId, ...fields }) => ({ method: "POST",
            path: `${project({ projectId })}/meetings/${encodeURIComponent(meetingId)}/actions`, body: fields }),
    },
    {
        name: "list_wiki_pages", title: "List wiki pages", scope: "wiki:read", readOnly: true,
        description: "The wiki pages of a project, without their text.",
        inputSchema: object(PROJECT, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/wiki` }),
    },
    {
        name: "get_wiki_page", title: "Read a wiki page", scope: "wiki:read", readOnly: true,
        description: "One wiki page with its Markdown text and its version number (revision).",
        inputSchema: object({ ...PROJECT, ...id("pageId", "Page id") }, ["projectId", "pageId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/wiki/${encodeURIComponent(a.pageId)}` }),
    },
    {
        name: "update_wiki_page", title: "Write a new version of a wiki page", scope: "wiki:write", readOnly: false,
        description: "Writes a new version of a wiki page; the earlier ones stay. Read the page first: baseRevision is the revision it had then, and the change is refused if someone changed the page since.",
        inputSchema: object({ ...PROJECT, ...id("pageId", "Page id"),
            baseRevision: { type: "integer", minimum: 1, description: "The revision the change starts from, from get_wiki_page" },
            title: { type: "string", description: "New title, only to change it" },
            content: { type: "string", description: "The whole new text in Markdown, not only the changed part" } }, ["projectId", "pageId", "baseRevision"]),
        request: ({ projectId, pageId, ...fields }) => ({ method: "PATCH", path: `${project({ projectId })}/wiki/${encodeURIComponent(pageId)}`, body: fields }),
    },
    {
        name: "list_documents", title: "List documents", scope: "documents:read", readOnly: true,
        description: "The document register of a project: title, type, status, version, due date and the grant requirement each document meets. Not the files.",
        inputSchema: object(PROJECT, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/documents` }),
    },
    {
        name: "list_iterations", title: "List iterations", scope: "iterations:read", readOnly: true,
        description: "The iterations of a project with goal, dates, status, and how many tasks and estimated minutes are planned and done.",
        inputSchema: object(PROJECT, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/iterations` }),
    },
    {
        name: "list_versions", title: "List versions", scope: "iterations:read", readOnly: true,
        description: "The versions of a project with target date, status and how many of their tasks are done.",
        inputSchema: object(PROJECT, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/versions` }),
    },
    {
        name: "get_logged_time", title: "Read logged time", scope: "time:read", readOnly: true,
        description: "The minutes logged on a project, in total and by task, and the single entries of this profile only. Optionally in a span of days.",
        inputSchema: object({ ...PROJECT, ...SPAN }, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/time`, query: { from: a.from, to: a.to } }),
    },
    {
        name: "list_grant_deadlines", title: "List grant deadlines", scope: "grants:read", readOnly: true,
        description: "The deadlines of a project's grants by date: calls, obligations towards the funder and reports to hand in.",
        inputSchema: object(PROJECT, ["projectId"]),
        request: (a) => ({ method: "GET", path: `${project(a)}/grant-deadlines` }),
    },
];

module.exports = { TOOLS, AREA_TOOLS };
