# Chapter 2: Projects

A **project** groups tasks, notes and related data around an objective, such as a renovation or a marketing campaign.

Tasks and notes are linked to their project.

---

## Let's Create the First Project!

### 1. Where to go?
Click on **"Projects"** in the menu on the left.

### 2. How to do it?
1. Top right, there is a blue button: **"+ New Project"**. Click the button.
   *   If you don't have any project yet, you will also find a **"Create Project"** button in the middle of the page.
2. A small window (a "popup") will appear asking you two things:
    *   **Title**: Write a clear name (e.g., "Company Website"). It is required: while it is empty, the "Create" button stays disabled.
    *   **Description**: Explain what you need to do (e.g., "Redesign the company website"). It's optional, but it helps to remember.
    *   **Parent project**: keep **"None (top level)"** for a standalone project, or pick an active project to create a subproject.
3. Click on **"Create"** (or press Enter; **"Cancel"** to give up).

The new project automatically becomes the **current project** (the one shown by Planner, Kanban, Gantt and Calendar).

> **Tip:** You can also create a project from the **Command Palette**: press **Ctrl+K** and, without typing anything in the search box, pick **"New Project"** from the initial list.

> **Who can do what:** whoever creates the project is its **OWNER**. Other members can be **EDITOR** (they can make changes) or **VIEWER** (read-only). See Chapter 6.

---

## Subprojects, status and stage

A project can contain **subprojects**, at any depth: for example a programme with its work packages.

*   **Create a subproject**: in the project card's three-dot menu (⋮) choose **"New subproject"**: the parent is already selected. You can also pick the **Parent project** in the "New Project" window.
*   **Move a project**: on the **Info** tab of Project Detail change the **Parent project**, or choose **"None (top level)"**. The list never offers the project itself or its own subprojects, so no cycle can be created.
*   **In the list** each subproject follows its parent, has a blue left border and the line **"Subproject of …"**; the parent shows how many subprojects it has.
*   **Who can do it**: creating or moving needs the OWNER, ADMIN or EDITOR role on the new parent. Someone who edits only the subproject saves it without rights on the parent; if they cannot see the parent, the field shows "Current parent (not shared with you)".

On the **Info** tab you can also set:

*   **Status**: On track, At risk, Off track, Paused, Closed. This is your own assessment, separate from the health color computed from overdue tasks.
*   **Lifecycle stage**: Concept, Initiation, Planning, Execution, Monitoring, Closing.

Both appear on the card as labels with text and an icon. **"Not set"** removes them. Archiving stays a separate action (see below).

---

## The Color of Health

The card border and progress bar show project health, computed from overdue tasks using the thresholds below. It is separate from the **Status** you choose.

*   **No colored border (OK)**: There are no overdue tasks.
*   **Yellow border (WARNING)**: There are 1 to 3 overdue tasks.
*   **Red border (CRITICAL)**: There are more than 3 overdue tasks. The progress bar also turns red.

A task is "overdue" when its deadline has passed and it is not in the DONE status.

### What does the project card show?
Each project card shows useful information at a glance:
*   **Description**: The text you wrote when creating it.
*   **Task progress**: A counter showing completed tasks out of the total (e.g., "3/10 Task").
*   **Overdue count**: If there are overdue tasks, a red warning appears (e.g., "2 Late").
*   **Progress bar**: A thin bar showing how many of the tasks have been completed.
*   **Archive icon**: If the project is archived, the title appears struck through with an archive icon and the card is grey.

---

## Open, Close, and Archive

### 1. Opening the Project
To view project details, click the **"Open Project"** button at the bottom of the card (the button is disabled for archived projects). This opens the **Project Detail** window.

#### The Project Detail Window
The window contains **four tabs**:

*   **Info**: Here you can edit **Project Name**, **Description**, **Parent project**, **Status** and **Lifecycle stage**. Click **"Save Changes"** when done.
*   **Notes**: Shows the latest notes attached to the project. The **+** button creates a new project note on the fly (it opens in the Notes page); clicking a note opens it in the Notes page. If there are more than five notes, a **"See all"** link appears.
*   **Team**: The **"Open Team Management"** button opens a window where you see the project **Members** with their role (and can remove anyone who is not the OWNER with the trash icon) and, in the **Add** tab, you can add a LibrePM user (**"Connect LibrePM User"**) or create a local user (**"Create Local User"**), choosing the **Role** (Editor or Viewer). Only the OWNER can add members.
*   **Modules**: Switches to enable or disable the project's feature modules: **Time Tracking**, **Planning**, **Finance** and **Grants & Stakeholders**. Click **"Save Changes"** to store your choice.
*   **Task types offered**: On the same tab choose which task types the project offers. Tasks and summary tasks are always available; existing tasks keep their type even when you switch it off.
*   **Plugins**: At the bottom of the tab, whoever manages the project turns on the plugins installed in **Settings → Plugins**. The switch takes effect at once, without **"Save changes"** (Chapter 13).

> **Note:** In the current version the Modules settings are saved on the project, but all pages remain reachable from the sidebar anyway.

At the bottom of the window you'll find:
*   **Delete** (red button, left): Permanently deletes the project (with confirmation).
*   **Archive / Reopen** (grey button, left): Archive a finished project or reopen an archived one.
*   **Go to Planner** (green button, right): Makes the project current and jumps straight to the Planner view to start working on tasks.

### 2. Editing the Project
Wrong name? Click **"Open Project"**, stay on the **Info** tab, change the name or description and click **"Save Changes"**.

VIEWERs cannot edit, archive or reopen the project.

### 3. Quick Actions from the Card
Each project card has a **three-dot menu** (⋮) in the top-right corner with quick actions:
*   **Archive** (or **Reopen** if already archived): Put the project in the attic without deleting it.
*   **Delete**: Remove the project permanently (with confirmation).

### 4. Archiving the Project
Finished the job? Don't throw it away! You can put it in the attic (**Archive**).
1. Click on the three dots (⋮).
2. Choose **"Archive"**.
The project will disappear from the main list, but it's not lost! Its subprojects stay where they are and still name their archived parent.

### 5. Reviewing old work
Want to see finished projects?
1. At the top of the Projects page, turn on the **"Show archived"** switch.
2. Now the list shows **only** archived projects: they are grey with a struck-through title so you know they are closed. Turn the switch off to go back to active projects.
3. If you want to reopen one, click the three dots and choose **"Reopen"**.

---

## Delete Forever (Caution!)
If you created a project by mistake and want to delete it permanently:
1. Click on the three dots (⋮).
2. Choose **"Delete"**.
3. It will ask for confirmation (**"Delete project?"**) with the **"Delete project"** button. If you confirm, the project **disappears** along with all its tasks and notes. Its **subprojects stay** and move to the top level. Use with caution!

You can also delete from inside the **Project Detail** window using the red **"Delete"** button at the bottom left.

> **Note:** Only the project **OWNER** can delete it. If you are an EDITOR or VIEWER, the deletion is refused.

---

## Starting from a Template
Don't want to start from scratch? LibrePM offers a **Gallery** of pre-configured project templates! Go to the **Gallery** page in the sidebar to browse and use templates. More details in Chapter 10.

---

## Next chapter

See Chapter 3: **Tasks, Planner and Kanban**.
