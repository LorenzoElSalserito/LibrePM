# Chapter 4: Planning and Gantt

The **Gantt** displays project tasks, dates and dependencies on a timeline.

---

## What is a Gantt?

The chart shows dates across the top and tasks on the vertical axis.
Each task is a colored bar that goes from a start date to an end date.

The longer the bar, the more time it takes.

Go to the **"Gantt"** page in the sidebar: the chart shows the tasks of the **current project**, which you can change with the selector at the top.

### Where do the dates come from?
Bars use the task's **Planned Start** and **Planned Finish** (the "Planning & Gantt" section of the Task Editor, Chapter 3). If a task doesn't have them, LibrePM estimates them so it can still be drawn:
*   **Start**: from the deadline minus the estimated duration (effort), or the day before the deadline, or the creation date.
*   **End**: from the deadline, or start + effort, or start + 1 day.

These estimates are only used for display: for precise planning, set the dates in the editor.

---

## Dependencies

In a complex project, you can't do everything at once.
Example: "First I have to buy the paint (Task A), then I can paint the wall (Task B)".


A dependency says: **"Task B depends on Task A"**.
In the Gantt it appears as an **arrow** connecting A to B.

The planning engine supports four dependency types:
*   **FS (Finish-to-Start)**: The most common. B starts after A finishes.
*   **SS (Start-to-Start)**: B starts when A starts.
*   **FF (Finish-to-Finish)**: B finishes when A finishes.
*   **SF (Start-to-Finish)**: B finishes when A starts.

### Where do they come from?
A task's dependencies are managed in the Task Editor, in the **Predecessors** box of the "Planning & Gantt" section (shown for tasks already saved):
1.  Choose the **Predecessor**, the task that must come first.
2.  Choose the **Link type**: Finish to start, Start to start, Finish to finish or Start to finish.
3.  If needed, enter a **Lag in working days** (a negative number makes the two tasks overlap).
4.  Press **Add predecessor**. The X next to a predecessor removes it.

A link that would make two tasks wait for each other (A after B and B after A, even through other tasks) is refused with a message. Dependencies are also created when you start a project from a **gallery template** (Chapter 10) that includes them.

### What happens when a task changes?
Every task has a **Scheduling** mode, in the "Planning & Gantt" section of the Task Editor:
*   **Automatic** (the default): when a predecessor moves past the task's start, the task is pushed forward to the **first working day** allowed, skipping weekends and holidays of the working calendar, and keeps its length in working days. A task is never pulled back: if the predecessor moves earlier, it stays where it is.
*   **Manual**: the task keeps the dates you set, even when a predecessor moves.

If a task has a start and an estimated effort but no finish, the planned finish is worked out from the effort, counting working time only. Milestones stay at zero duration (finish = start).

---

## Milestones

**Milestones** represent project checkpoints.
They are not things to do (they last zero minutes), but they are **important goals**.
Example: "Project delivery", "Client approval", "Website launch".

In the Gantt, Milestones are highlighted in **orange** (shown as diamonds in the legend).
They help you see crucial dates immediately.

### How to create them?
In the Task Editor, in the **"Type"** field, choose **"Milestone"**.
The planned finish automatically equals the start and the effort becomes "0 min".

---

## Moving in Time

### View Modes
In the top right, you'll find three **view buttons** to change the time scale:
*   **Day**: See every single day — ideal for short-term planning.
*   **Week**: See the project by weeks — the default view.
*   **Month**: See the big picture — ideal for long-term projects.

The selected mode is shown in bold.

The floating **"Today"** button in the corner of the chart brings the view back to today's date (the Gantt also centers on today when it opens).

### Interactive Features
*   **Dragging a bar** moves the task in time; the handles at the ends of the bar (shown when you hover over it) change its start or finish. When you let go, LibrePM saves the new dates, keeping the time of day the task had, and reads the chart again: the automatic tasks that follow it move. If saving fails, a message appears and the bar goes back to its place. Summary tasks cannot be dragged: their dates follow their subtasks.
*   **Click** shows a summary (title, critical path badge if any, type, start, finish, progress, status and, when you choose a baseline, the approved dates and the slippage).
*   **Double click** opens the Task Editor to update details, dates, effort, scheduling mode and predecessors. The chart is refreshed when you close it.
*   **Progress**: the percentage you set in the task editor (**Progress (%)**, Chapter 3) or by dragging the small handle at the end of the coloured part of the bar; the change is saved straight away. While a task has no progress set, the chart estimates it from the checklist, otherwise from the ratio of actual to estimated effort. Tasks in a completed status always count as 100%.

People who can only read the project see the chart with the read-only notice: bars do not move and the buttons to add tasks are not shown.

### Toolbar Buttons
*   **Project selector** and **+ Task** in the page header.
*   **Compare with baseline**: chooses a baseline of the project to show under the bars (see below).
*   **Day**, **Week**, **Month**: the time scale.
*   **PNG** and **PDF**: export the chart (see below).
*   **Refresh**: Reloads all Gantt data from the server.
*   **+ Add Task**: Create a new task directly from the Gantt view (opens the Task Editor).

If the project has no tasks, you'll see a message inviting you to add tasks with start and end dates.

---

## The Legend

When the project has tasks, a **legend** appears next to the "| Timeline" title:
*    **Critical** (red): tasks on the critical path.
*    **Milestone** (orange): zero-duration checkpoints.
*    **Task** (blue): standard tasks.
*    **Non-working day** (shaded columns, in the Day and Week views): weekends and holidays of the working calendar.
*    **Baseline** (thin line under the bar): the approved dates, when you choose a baseline.

**Summary tasks** (type "Summary Task") are drawn in **dark grey**.

---

## Comparing with a baseline

A **baseline** is a snapshot of the approved plan, created on the **Charter** page (Chapter 8, "Baselines and Variance"). In the Gantt, the **Compare with baseline** menu chooses one: a thin line with the approved dates appears under each bar, and each task's summary shows the baseline dates and the **slippage in days** of its finish (positive when the task finishes later than planned). Choose **No baseline** to remove it.

---

## Exporting the chart

The **PNG** and **PDF** buttons save the chart as you see it, with the chosen view and baseline: PNG as an image, PDF as one landscape A4 page. The file name holds the project name and today's date. The export happens on your computer: nothing is sent anywhere.

---

## WBS Codes

When a task is part of a WBS (Work Breakdown Structure), its **WBS code** (e.g., "1.1", "1.2.3") appears before the title on the bar and in the summary. It helps identify the position of each task in the project structure.

> **Note:** In the current version the interface has no WBS structure editor: codes only appear for tasks that already have a WBS node assigned. If no task has one, bars simply show the title.

---

## The Critical Path

Some tasks are more important than others to finish on time.
If you delay "Buying chairs", maybe nothing happens.
But if you delay "Building the roof", you delay the whole house!

Tasks that cannot be delayed without delaying the entire project form the **Critical Path**.
LibrePM colors them **Red** in the Gantt and shows the **CRITICAL** badge in the summary.

The critical path is calculated automatically by LibrePM's **Planning Engine** using the CPM (Critical Path Method) algorithm, based on planned dates and the dependencies between tasks.

---

## Next chapter

See Chapter 5: **Notes, indicators and data management**.
