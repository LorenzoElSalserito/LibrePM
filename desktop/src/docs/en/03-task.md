# Chapter 3: Tasks, Planner and Kanban

**Tasks** describe work to be done. Planner and Kanban provide different ways to view and update them.

Each task can include:
*   **Status**: Where are we at? (TODO, IN_PROGRESS, REVIEW, DONE, BLOCKED, CANCELLED)
*   **Priority**: How urgent is it? (Visible at a glance).
*   **Time**: Deadlines, planning and real-time tracking (Focus Timer).
*   **Sub-tasks**: Detailed checklists.
*   **Context**: Notes, attachments, and discussions.

LibrePM gives you three main entry points to your tasks:
1.  **Inbox**: To capture an idea on the fly without deciding yet which project it belongs to.
2.  **Planner (List)**: For a structured and sortable overview.
3.  **Kanban (Board)**: For a visual and dynamic workflow.

Planner, Kanban, Gantt and Calendar always work on the **current project**, which you can change from the selector at the top of each page.

---

## Inbox: Quick Capture

The **"Inbox"** page in the sidebar records tasks before they are assigned to a project: *"Quick capture tasks — move them to a project when ready."*

### Adding a task
1. Type the title in the **"Quick add task..."** field at the top.
2. Press Enter or click **"Add"**.

The task lands in your personal Inbox, without having to choose a project. A badge in the top-right corner shows how many tasks are in the Inbox.

### What you see for each task
*   Title and description, if any.
*   Colored **status** and **priority** badges.
*   The **deadline**, if set.

### Moving a task into a project
1. Click **"Move"** next to the task.
2. Pick the project from the **"Select project"** menu.
3. Confirm with the green check-mark button, or cancel with the **X** button.

The task leaves the Inbox and appears in the chosen project (Planner, Kanban, etc.).

If the Inbox is empty you'll see: *"Your inbox is empty. Add a task to get started."*

---

## Advanced Task Creation

From the Planner and the Kanban board, the **"+ Task"** button at the top opens the full editor (the Gantt also has **"Add Task"**; in the Calendar just click a day).

### The Task Editor
The editor contains task details and actions. For a new task the title is **"New Task"**; for an existing task it is **"Edit Task"** and **three tabs** appear: **Details**, **Notes & Discussion** and **History**.

#### Tab 1: Details
1.  **Title** (Required): What do you need to do? (e.g., "Write email"). Maximum 500 characters.
2.  **Short Description**: A task explanation, up to 5000 characters.
3.  **Status**: Select from a dropdown with the workflow statuses loaded from the system (TODO, IN_PROGRESS, REVIEW, DONE, BLOCKED, CANCELLED). The default for new tasks is TODO.
4.  **Priority**: How urgent is it? Select from the system priorities — each has its own color for quick identification:
    *    **Low**: Can wait (grey).
    *    **Medium**: Normal (blue, default).
    *    **High**: Important (orange).
    *    **Critical**: Critical priority (red).
5.  **Deadline**: By when? Choose a date with the picker. You can clear it if the task has no deadline.
6.  **Owner**: Who is responsible? Select from the project team members.
7.  **Planning & Gantt** (dedicated box):
    *   **Type**: Choose the task type: Task, Milestone, Meeting, Call, Appointment, Deadline, Reminder, Task Block, Summary Task, Deliverable Task, Review Task, Finance Task, Bug, Feature. Selecting **Milestone** makes the finish equal to the start and the effort becomes "0 min".
    *   **Planned Start**: When should it start? Select date and time.
    *   **Planned Finish**: When should it end? If it is empty when you pick the start, it is automatically set to start + 1 day. It cannot be earlier than the start.
    *   **Estimated Effort**: The time needed, in minutes. A calculator icon appears when the effort is **auto-calculated from dates**: LibrePM counts working days (Mon–Fri) between start and finish (at least 1), multiplied by 8 hours (480 min/day). You can always override it manually. From 480 minutes upwards a label shows the equivalent in days (e.g., "≈ 5.0 days").
    *   **Iteration** and **Version**: the iteration (see Backlog and iterations, below) and the version (Chapter 7) the task belongs to. Archived versions are not offered.
    *   **Reminder**: choose a date and time; empty means no reminder. At that time LibrePM shows a system notification and a message in the window, once, and keeps it among the notifications of the bell; once delivered, the field is empty again. The reminder goes to the assignee or, when the task has none, to the project owner; if LibrePM is closed at that time, it arrives the next time you open it.
8.  **Advanced Planning** (collapsible section, click its title to open it): **Actual Start**, **Actual End**, **Est. Hours**, **Actual Hours**, and the **Deliverable** and **Stakeholder** fields where you enter the ID of a linked deliverable or stakeholder. Once time has been recorded on the task (Chapter 20), **Actual Hours** is their sum and can no longer be typed. **Progress (%)** says how far the task has come, from 0 to 100; with an estimate, the field shows the hours still left. The Gantt bar shows it (Chapter 4); a task in a completed status counts as 100%.
9.  **Finance Context** (collapsible section): the **Funding Context** field to note where the money comes from (e.g., "Grant XYZ, Budget line 42").
10. **Checklist**: Break down a complex task into smaller steps, up to 1000 characters per item.
    *   *Example*: Task "Prepare Release" → Checklist: "Update version", "Write changelog", "Upload build".
    *   Type an item and press Enter (or click the **+** button) to add it.
    *   Check items off as you go. A percentage indicator shows progress (e.g., "67% completed").
    *   Click the **X** button to remove an item.
11. **Tags**: Add labels to categorize your tasks.
    *   Type a tag name and press Enter (or click **+**) to add it.
    *   Tags appear as badges. Click the **X** on a tag to remove it.
    *   Useful for grouping tasks by topic (e.g., "frontend", "urgent", "design").
On a shared task you can keep or remove existing tags; this does not delete tags from their author’s profile. New tags belong to your profile.

12. **Markdown Notes (Personal)**: A text editor for formatted notes with styles, links, and code. Turn on the **Preview** switch to see how it renders.
13. **Relations** (existing tasks only): link the task to another task of the same project.
    *   **Relates to**: the two tasks deal with the same topic; the relation shows on both.
    *   **Duplicates**: this task repeats another one; the other task shows it as **Duplicated by**.
    *   Pick the type and the task, then click **Add relation**. The **X** next to a relation removes it. The same relation cannot be added twice.
    *   Subtasks and blockers have their own fields: relations do not change the schedule.
14. **Attachments**: Drag files (Drag & Drop) directly onto the upload zone or click to browse.
    *   **New task**: files are uploaded when you save the task.
    *   **Existing task**: the **Attachments** box lists the files already there with size, uploader and date. Click **Upload file** (or drop files on the box) to upload them right away, without saving the task.
    *   Click the **download** icon to open or save a file. This also works for files a colleague uploaded from another PC: the content travels with the database (Chapter 21).
    *   Only **the uploader** sees the trash icon: after confirming **"Delete for everyone?"** the file disappears for every project member.
    *   Maximum **50 MB** per file. Accepted formats: images (png, jpg, jpeg, webp, gif), pdf, text (txt, md, json, csv), Office and OpenDocument documents (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) and zip.
    *   Project attachments (not tied to a task) are managed from the **Project files** box on the Dashboard.

In an existing task’s Attachments panel, a failed file stays queued with **Retry**. If the file is permanently rejected, **Discard upload** clears the local attempt and lets you save other task edits. It does not delete a file already received by the server; the list reloads to show it.

#### Tab 2: Notes & Discussion (existing tasks only)
A **chat interface** built into the task to communicate with the team. Each message is a **note attached to the task**, so you will also find it in the Notes page (Chapter 5):
*   At the top, the **Linked Notes** box lists the notes that reference this task; clicking one opens it in the Notes page.
*   Your messages appear on the right (blue), those of other members on the left (grey) with their initials.
*   Each message shows author, date/time, and content.
*   Type in the **"Write a note..."** field and press Enter or the send button.
*   On **your** messages you'll find the pencil (opens the note in the Notes page to edit it) and the trash can (delete, with confirmation). Other people's messages are read-only.
*   The other project members get a notification about the new note.

> **Note:** This discussion belongs to a single task. For a general project chat use the **Messages** page (Chapter 19).

#### Tab 3: History (existing tasks only)
Shows the task's **activity**, newest first: creation, changes to title, type, status, priority, assignee, dates, estimated effort and parent task (with the old and new value), description edits, notes added, and relations and blockers added or removed. Each entry says who made it and when. If there is no activity yet you'll see *"No history yet"*.

### Saving the Task

Click **Create Task** or **Update**. Controls stay disabled while saving. The editor closes after the task, checklist and requested files are confirmed.

If a step fails, the editor stays open with the error and your draft. Correct the problem and retry in the same editor: confirmed results are kept without creating duplicate tasks, checklist items or attachments. These steps are separate operations: a task may already exist while a file still needs uploading. Closing the editor intentionally discards unsaved edits and pending files; confirmed items remain saved.

Tags and checklist items are preserved when reopening. Dates keep the selected local day and time. Optional fields can be cleared; if scheduling constraints prevent this, an error lets you correct related fields. Opening a task from Gantt loads the complete record: dates inferred only to draw a bar do not become planned dates.

**Close** discards unsaved changes. **Request Review**, available for existing tasks, notifies the selected member.

---

## The Planner: Order and Precision

Go to the **"Planner"** page (or, from Project Detail, click **"Go to Planner"**).

The **Planner** view is ideal for planning and organizing.

### Header Controls
*   **Project Selector**: A dropdown to switch between your projects. Choosing the **"Select project..."** entry takes you to the Projects page.
*   **Search** (**"Search..."**): Filters tasks by looking for the text in the title or description.
*   **+ Task**: The blue button to create a new task (disabled if no project is selected).

### The Task List
Here you see your tasks one below the other, each with:

*   **Drag Handle** (⋮⋮): Grab the row to **reorder tasks** by dragging them up or down. LibrePM saves the new order automatically.
*   **Checkbox**: Click the box to toggle a task between DONE and TODO. Completed tasks appear struck through and grey.
*   **Title**: Click on it to open the full Task Editor.
*   **Visual Indicators**:
    *    **Overdue Badge**: If the deadline has passed and the task is not DONE, a red "OVERDUE" badge appears and the row gets a red border.
    *    **Priority Badge**: A colored badge with the priority name.
    *    **Deadline**: The due date with a calendar icon.
    *    **Owner** and  **Assignee**: Who is responsible for the task.
    *    **Checklist Progress**: How many sub-items are completed (e.g., "3/5").

### Quick Actions
*   **Notes Button**: A button on each task that takes you directly to the Notes page filtered on that task, without opening the full editor.
*   **Three-Dot Menu** (⋮):
    *   **Mark as complete** / **Reopen**: Changes the task status.
    *   **Delete Task**: Removes the task (with confirmation).

### Empty State
If there are no tasks, you'll see a message: *"No tasks found. Click on '+ Task' to create one."*

### Table view
The **Table** button, next to **List** at the top, shows the project's tasks in a table. LibrePM remembers the choice on this computer for your profile.

*   **Columns and sorting**: click a column heading to sort in ascending order, click it again for descending order. Priorities follow their level and empty values stay at the bottom. Use **Columns** to choose which ones to show; the title is always visible.
*   **Filters**: **Text** searches the title and the description; **Type**, **Status**, **Priority** and **Assignee** show only the chosen value (**Any** turns them off); **Overdue only** shows tasks whose deadline has passed and that are not completed. Above the table you see how many tasks are shown and the active filters: click a filter to remove it, or use **Clear filters**.
*   **Group by**: gathers the tasks by status, type, priority or assignee, with the number of tasks in each group.
*   **Saved views**: **Save as view** keeps the filters, sorting, grouping and columns under a name. Views are private, belong to the project you save them in and reopen from the views menu; **Delete view** removes one after a confirmation.
*   **Detail**: click a task's title to open it to the right of the table. From there you change the status and the priority without leaving the table, or open the full editor with **Open the editor**.
*   **Width**: drag the line between the table and the detail to change the proportions. With the keyboard, move the focus to the line and use the left and right arrows, Home or End. LibrePM remembers the width. In narrow windows the detail appears below the table.

Example: to follow late milestones, choose **Type** → **Milestone**, turn on **Overdue only** and save it as a view called “Late milestones”.

---

## The Kanban Board: The Workflow

Open **Kanban** to see tasks grouped by status.

### 1. Dynamic Columns
Columns are loaded from the system statuses: **To Do**, **In Progress**, **Review**, **Done**, **Blocked** and **Cancelled**. Each column header shows:
*   The **status icon** and **name** on a colored background.
*   A **count badge** showing how many tasks are in that column.

### 2. Intelligent Drag & Drop
*   **Grab and Move**: Click a card, hold, and drag it to another column.
*   Release the mouse. The task status changes **automatically and instantly** (a message confirms "Task moved to...").
*   The dragged card tilts slightly with a shadow effect.
*   A dashed blue border highlights the target column.

The status changes directly from the board without opening the editor.

### 3. The Enhanced Card
Each card provides these actions and details:
*   **Colored Border**: The left side of the card has the **Priority** color (red for Critical, orange for High, blue for Medium, grey for Low).
*   **Title**: The task name, highlighted.
*   **Description**: A truncated (2-line) preview of the task description.
*   **Priority Badge**: A colored label with the priority name.
*   **Checklist Badge**: See sub-task progress at a glance (e.g., `2/4`).
*   **Deadline**: Day and month of the deadline. If overdue, it turns **red** with a warning icon.
*   **Timer**:
    *   Each card has a **Play (▶)** button ("Start timer"). Click it to start the timer on that task: it is the same single timer as the **Time Tracking** page (Chapter 20), and it keeps running when you change page. The button appears to people who can record time on the project.
    *   **Automation**: When you start the timer, a task that is not yet "In Progress" moves there by itself, if you can edit tasks and its workflow allows the move.
    *   The right border of the running task's card turns **green** and its button becomes **Stop (■)** ("Stop timer"). The top bar shows the running timer on every page. Only one timer runs at a time: if it is running on another task, LibrePM asks you to stop it first.
    *   Clicking **Stop (■)** opens the window where you choose whether to save the time, with the minutes, the day and the kind of work, or to discard it. Nothing is recorded without your choice.
    *   Saved time adds up to the task's Actual Hours and feeds the time heatmap in Analytics (Chapter 11).
*   **Quick Menu** (⋮): The three dots in the top right offer **Edit** (opens the editor) and **Delete** (with confirmation).

### 4. Filters and Controls
*   **Project Selector**: Changes the project shown on the board.
*   **"Search tasks..."**: Filters the board instantly by title.
*   **+ Task**: Creates a new task.
*   **Refresh**: Reloads tasks and running timers from the server.

### 5. Columns, rows and iteration
Above the board you find the board options:
*   **Columns**: groups the cards by **Status** (default), **Assignee**, **Priority**, **Iteration** or **Type**. Dragging a card to another column changes that field of the task: for example, with columns by assignee, the card goes to the person of the target column. **Version** is among the choices too: each column is a version of the project, plus **No version**; archived versions are no longer offered. On the Kanban, the column of an archived version still shows its tasks but takes no new ones.
*   **Rows**: splits the board into rows by assignee, priority or type. Dropping a card in another row changes that field too.
*   **Iteration**: shows all tasks, only those of the active iteration, only the backlog or a single iteration.

The board reads the project's tasks and keeps no copies: what you move here is the same task you see in the Planner and the Gantt. Instead of dragging, the **⋮ → Move to** menu lists the target columns.

If a workflow is set for the task's type (Chapter 13), the board offers only the allowed statuses; a drag to a status that is not allowed is refused with a warning.

### 6. WIP limits
With columns by status, the **WIP limits** button opens the fields to set the most tasks you want in each status at once (empty = no limit), then **Save limits**.
*   The header shows the count and the limit, for example `3 / 2`.
*   A column on its limit has a yellow border; past the limit it has a red border and the words **Over the WIP limit**.
*   The limit is a warning: no move is blocked.

## Backlog and iterations

The **Backlog and iterations** button, next to **Board**, opens planning in short periods of work.

### The backlog
On the right is the **backlog**: the open tasks that are in no iteration. The **Add to iteration…** menu of each row moves it into an open iteration.

### Creating an iteration
**New iteration** asks for **Name**, **Goal**, **Start**, **End** and **Capacity in hours** (the time the team can give, in total). After **Create iteration** the card shows:
*   the estimated hours committed against the capacity, with a bar; when the work exceeds the capacity, **More work than capacity** appears;
*   how many tasks are done out of the total;
*   the list of tasks, each with a button to send it back to the backlog.

The task editor also has the **Iteration** and **Version** fields, in the planning section.

### Starting and closing
*   **Start iteration** makes it active. A project has one active iteration at a time.
*   **Close iteration** asks for confirmation, then sends unfinished tasks back to the backlog and keeps a summary: tasks committed, completed, back to the backlog and hours completed. The summary holds totals only, never figures per person.
*   Closed iterations stay under **Closed iterations**, with their summary; they take no new tasks.
*   In the **Retrospective** field note what went well and what to change, then **Save retrospective**.

People who can only read the project see the backlog, iterations and limits, without the controls that change them.

---

## Checklist

Use a checklist to split a task, such as “Prepare release”, into verifiable steps.

1. Open the task in Planner or choose **Edit** on its Kanban card.
2. In Checklist, add “Update changelog” and “Verify artifacts” with Enter.
3. Choose **Update** to save.
4. When editing again, check completed steps and save. Move the task to DONE once all work is complete.

---

## Work sequence

1.  **Record incoming tasks**: During the day, drop every idea into the **Inbox**; move it to a project when you have time.
2.  **Start the day**: Open the Kanban, look at the "In Progress" column.
3.  **Focus**: Click "Play" on the most important task. The timer starts, the status updates.
4.  **Execution**: Work. If you need info, open the task and check Attachments or the Checklist.
5.  **Completion**: When you're done, drag the card to "Done". Stop the timer if you haven't already.
6.  **Review**: At the end of the day, look at the "Done" column to review completed work.

---

## Next chapter

See Chapter 4: **Planning and Gantt**.
