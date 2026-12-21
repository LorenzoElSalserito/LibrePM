# Chapter 7: Calendar

The **Calendar** page shows tasks, milestones and version releases in day, week, month and agenda views. With the **Roadmap** button the same page lists versions, milestones and iterations month by month.

Above the calendar, choose which projects to see:
*   **This project**: only the current project (default). To change it, use the selector in Planner, Kanban or Gantt, or open a project from the Projects page.
*   **All projects**: every project you can read. Each item starts with the name of its project.

---

## What appears on the Calendar

The Calendar reads tasks where they are and makes no copies (archived tasks are excluded).
*   If the task has a **Planned Start** and **Planned Finish**, it appears as a bar covering every day from start to finish.
*   If it only has a **Deadline**, it appears as a single-day item on that date.
*   A **milestone** (a task of type Milestone) appears on its day with the **◆** symbol before the title and a solid border.
*   A **version** appears on its planned release day, or on the day it was released, as **Version** followed by its name, with a dashed border.
*   Tasks with neither planned dates nor a deadline don't appear.

When a day has too many items, a "+ N more" link appears: click it to see them all.

---

## Calendar Views

The Calendar supports four different views:
*   **Month**: See the whole month at a glance.
*   **Week**: Focus on one week with more detail per day.
*   **Day**: Dive into a single day.
*   **Agenda**: A simple list of the items, sorted chronologically.

Switch between views using the buttons in the calendar toolbar. The same toolbar has **Back**, **Today** and **Next** to move through the displayed period.

---

## Navigation

The header at the top gives you precise control over navigation:

*   **Month Selector**: A dropdown listing all months (in your language). Pick any month to jump straight to it.
*   **Year Selector**: A dropdown with years (current year ± 10). Switch between years instantly.
*   **Today Button**: Click to return to today's date immediately.
*   **Refresh Button**: Reloads the tasks from the server.

---

## Telling items apart

Each item has a light background and a coloured bar on its left; the **Legend** in the right panel sums up the signs.
*   **Red bar**: tasks whose deadline has passed and that are still open. A task due today is not late yet; **Done** or **Cancelled** tasks never are.
*   **Green bar**: **Done** tasks.
*   **Blue bar**: tasks **In Progress**.
*   **Grey bar**: every other task.
*   **◆ and solid border**: milestone. **Dashed border**: version release.

Colour is never the only sign: the symbol, the border and the text already say what an item is. Clicking a task shows its **status** and **priority** in the side panel.

---

## Creating a Task from the Calendar

Click a day (or select a range) in the calendar to create a new task:

1. The **Task Editor** opens ("New Task", see Chapter 3) with the dates already filled in: **Planned Start** on the clicked day, **Planned Finish** and **Deadline** on the following day.
2. Enter at least the **Title**. If you like, in the **Type** field choose for example **Meeting**, **Call**, **Appointment** or **Task Block**.
3. Click **"Create Task"**.

The task will appear on the calendar (and also in Planner, Kanban and Gantt).

With **All projects**, clicking a day creates no task: show only the current project to add one.

---

## Viewing Details

Click an item on the calendar to see its **title** and **date** in the **right panel**.

To edit the task, open it from the Planner or the Kanban board.

---

## Calendar Statistics

The right panel (**Task Calendar**) also shows a **Statistics** box:
*   **Events on calendar**: How many of the project's tasks appear on the calendar.
*   **Tasks with deadline**: Total number of tasks that have a deadline set.
*   **This month**: How many tasks fall in the displayed month (based on the planned start or, if missing, the deadline).
*   **Overdue**: How many tasks are past their deadline.

---

## Roadmap and versions

The **Roadmap** button, next to **Calendar**, lists month by month:
*   **versions**, with their planned release date (or release date) and how many of their tasks are done;
*   **milestones**, with the state **Open** or **Reached**;
*   **iterations**, with their period (Chapter 3).

Items without a date come last, under **No date**. With **All projects** the roadmap also shows the project of each item.

### The versions of the project
With **This project**, the **Versions** panel appears on the right. A version gathers the tasks that will come out together, for example a new opening of a help desk or a release of a website.
*   **New version** asks for **Name**, **Planned release** and **Description**; **Create version** adds it as **Planned**.
*   **Edit** changes the name, planned release and description, also after the release; a field left empty is cleared. An archived version can no longer be changed.
*   You put tasks in a version with the **Version** field of the task editor, or on the Kanban with columns by version (Chapter 3).
*   **Release** marks the version **Released** with today's date; **Archive** removes it from the choices of the editor and the Kanban, while it stays in the roadmap and in the tasks that name it.
*   **Delete** is possible only for a version that is still planned: its tasks stay, without a version.

People who can only read the project see the roadmap and the versions, without the controls that change them.

---

## Meetings

The **Meetings** button, next to **Roadmap**, gathers the work meetings of the current project: **Upcoming** and **Past** ones on the left, the chosen meeting on the right. Meetings also appear on the calendar at their hour, with a solid border; a cancelled meeting stays visible, struck through. Click one and the right panel shows when and where it takes place, with the **Open meeting** button.

### Creating a meeting or a series
**New meeting** asks for **Title**, **Date**, **Starts at**, **Ends at** and **Place or link**. With **Repeat** choose **Every week**, **Every two weeks** or **Every month**; under **Ends** say after how many meetings (2 to 104) or on which day, within two years. Each meeting of the series is a meeting of its own, with its own agenda and notes. A monthly series started on the 31st comes back to the 31st in the months that have one.

In the **Details** of a meeting in a series, choose whether changes and deletion apply to **This meeting only** or to **This and the following meetings of the series**: title, place, purpose and a move in time also reach the later meetings, while status and notes always stay with that meeting.

### Agenda, participants and notes
*   The **Agenda** is made of sections (such as "Updates") with their items in order; the arrows move sections and items. **Edit** opens the fields of an item: **Minutes planned**, **Presented by**, **Section**, **Related task**, **Preparation notes** and **What was said**. At the top right you see how many minutes the agenda plans against the length of the meeting, with a warning when it runs over.
*   **Participants** lists people of the project (once each) and guests, with their attendance: **Invited**, **Present**, **Absent** or **Excused**. Nobody is sent an invitation or a message.
*   **General notes** holds what was said outside the agenda items; save it with **Save notes**.

### Decisions and actions
*   **Record decision** puts the decision in the decision log of **Change Control** (Chapter 16), linked to the meeting and, if you like, to an agenda item. **Open a change request** opens a draft change request with the same title, the decision as description and the rationale.
*   Each **action** is a task of the project: **Create task** creates it with an assignee and a due date, and you follow it in the Planner like any other. Removing an action from the meeting does not delete the task.

Deleting a meeting deletes its agenda and notes; decisions stay in the log and tasks stay in the project.

### The notes as a PDF
**Meeting notes (PDF)** downloads the meeting notes in the language of the interface: when and where, participants, the agenda with what was said, decisions and actions. They are work notes of the project: for the minutes of an association's bodies, use the tool made for them.

People who can only read the project see meetings, agendas and notes and download the PDF, without the commands to change them.

---

## Next chapter

See Chapter 8: **Charter and executive dashboard**.
