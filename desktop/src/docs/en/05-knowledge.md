# Chapter 5: Notes, indicators and data management

**Notes** hold documents and information linked to projects or tasks. This chapter also covers indicators, Markdown and export tools.


---

## Notes

**Notes** are pages where you can write anything you want, in Markdown.
Example: "Ideas for the new logo", "Meeting minutes", "Why we picked this supplier".

Go to the **"Notes"** page in the sidebar: the page title is **"Notes & Feed"**.

> **A project is required:** the Notes page always works in the context of the **current project**. If you don't have a project yet, you'll see the message *"Select or create a project to manage notes."*
Search on the Notes page includes shared project notes according to access permissions. Personal search returns only your own non-deleted notes by title or content; `%`, `_` and `!` are literal characters and do not broaden results.


### How to create a Note
1. Click **"New Note"** in the top right.
2. A dialog asks for:
    *   **Title** (required): Give it a name (e.g., "Logo Ideas").
    *   **Note Type**: What kind of note is it? Choose between *Memo* (default), *Rationale*, *Meeting Note*, *Risk Note*, *Grant Note*, *Sponsor Note*, *Audit Note*, *Decision* and *Brief*.
    *   **Associate to**: Link the note to the **Current Project** or to a **Specific Task**.
    *   If you choose "Specific Task", a dropdown with the project's tasks appears.
3. Click **"Create Note"**.

> **Tip:** If you have already filtered the sidebar by a task, the dialog pre-selects that task.

You can also create notes elsewhere in the app: from the notes tab of the **Task Editor** (Chapter 3) and from the **"Project Notes"** box on the Dashboard (see below).

### Linking Notes
Notes don't live in a vacuum: they are always linked to a **project** or a **task**.
Example: The note "Logo Ideas" belongs to the "Website" project.

### Notes shared with the team
Notes are shared with all **project members** (Chapter 6):
*   Every member (OWNER, EDITOR or VIEWER) can **read** the notes of the project and its tasks.
*   Only the **author** of a note can edit or delete it.
*   When someone creates a note, the other project members receive a **notification** in the bell.

> **Notes ≠ Messages:** notes are documents attached to a project or a task. For a free-form conversation with the team use the **Messages** page (Chapter 19).

### Note Scopes (Feed)
The Notes page has a left sidebar with three **scope buttons**:
*   **All**: All notes in the projects you are a member of.
*   **Inbox**: Notes written by **other** members in your projects.
*   **Sent**: Notes written by **you**.

> **Note:** the feed includes notes from **all** projects you belong to, not just the current one. Changing the scope resets the context filter.

### Filters
Below the scope buttons you can narrow the list further:
*   **All contexts**: The feed of the selected scope.
*   **Project**: Only notes attached directly to the current project.
*   **Task**: Only the notes of one task (a **"Select Task..."** dropdown appears to pick it).
*   **All Types**: A menu to show only one note type (e.g., only *Decisions*).
*   **Evidence Only** (shield icon): Show only notes marked as evidence.

In the top right there is also a **"Search notes..."** field that filters notes by title and content.

### The Note List
Each note in the list shows its title, a content preview and the last modified date. In addition:
*   A **green left border** marks your notes, a **grey** one marks other people's notes (for these, the author's name is shown too).
*   A shield icon marks an **Evidence** note, a padlock a **Frozen** note.

### The Editor
When you select a note, the main area shows a Markdown editor. You have **three modes** (buttons in the top right):
*   **Editor**: Write and edit the Markdown source.
*   **Editor + Preview**: Editor and live preview side by side.
*   **Preview**: Only the rendered result.

Next to the title you can change the note's **type**. The **"Save"** button turns **green** when there are unsaved changes and shows **"Saved"** when everything is up to date.

> **Read Only**: If a note was written by someone else, you can read it but not edit it. A **"Read Only"** badge appears next to the title and the editor only shows the preview.

### Evidence, Freezing and Revisions
On your own notes you get a few governance tools:
*   **Mark as Evidence** (shield icon): Flags the note as documentary evidence (e.g., minutes you must keep). Click again to **"Remove Evidence"**.
*   **Freeze Note** (padlock icon): Locks the note. A **Frozen** note cannot be edited until you unlock it with **"Unfreeze Note"**.
*   **Revisions** (clock icon, available to everyone): Opens the history panel. Every time you save a change to the content, LibrePM records a numbered revision. Click a revision to load it back into the editor, then click **"Save"** to restore it.

### Deleting Notes
You can delete notes you authored by clicking the **trash icon** on the note in the list. You will be asked to confirm.

### Who reads a note
The button next to the note type says who can read it; the author changes it at any time:
*   **Everyone in the project**: whoever reads the project, as before.
*   **Project team**: only the members who can write notes.
*   **Chosen roles**: only the roles you tick (owner, administrator, editor, viewer and the catalog roles).

The author always reads their own notes. Whoever cannot read a note does not see it in lists, search, the feed or notifications.

---

## Wiki, documents and file vault

At the top of the Notes page, with a project open, four buttons switch view: **Notes**, **Wiki**, **Documents** and **Files**. The views follow the role in the project: whoever has no access to the wiki and documents sees a message that says so.

### Project wiki
Pages form a tree: **New page** creates a page at the top, **New subpage** a page under the open one. The text is Markdown, with a preview.
*   `[[Title]]` links another page of the project; if the page does not exist, the preview says so.
*   `{{tasks}}` inserts the table of the project's tasks. Filters: `status`, `type`, `priority`, `tag`, `assignee` (a name or `me`), `due=overdue`, `limit`. Example: `{{tasks status="In progress" assignee=me}}`. The table updates by itself and runs no code.
*   Every save is a new **version**. In **History** you compare two versions line by line and **bring back** an earlier version, which becomes the newest: nothing is lost.
*   If someone saves the page while you write, your save is refused and your text stays on screen: copy what you need and reload the page.

### Document register
The register lists the project's work documents: type (plan, report, contract, deliverable, policy, minutes, other), state (draft, in review, approved, superseded), version, owner, due day and attached file.
A document can satisfy a **grant requirement** (Chapter 15): when it becomes **Approved**, the requirement is ticked. Linking a requirement is up to whoever can change grants.

### File vault
The **Files** view lists every file of the project and its tasks, with size, uploader and date.
*   **Check all files** reads each file again and compares it with the fingerprint taken at upload: *Intact*, *Changed since upload* or *Not on this computer*.
*   **New version** replaces the content everyone downloads; earlier versions stay in the history, on the computer that received them.
*   Files stay on this computer and in the project's database.

---

## Writing with Style (Markdown)

LibrePM supports **Markdown** formatting.

Instead of clicking buttons for bold or lists, you use symbols on your keyboard.

Here are the main tricks:

*   **Headings**: Put a `#` before the text.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Bold**: Put two asterisks `**` around the word.
    *   `**Important**` -> **Important**
*   **Italic**: Put one asterisk `*` around it.
    *   `*Italic*` -> *Italic*
*   **Bullet Lists**: Put a dash `-` and a space.
    *   `- Bread`
    *   `- Milk`
*   **Numbered Lists**: Put a number and a period.
    *   `1. First`
    *   `2. Second`
*   **Links**: Put the text in square brackets `[]` and the address in parentheses `()`.
    *   `[Google](https://google.com)`

Use **Preview** to check how the note is rendered.

---

## Dashboard indicators

The **Dashboard** is the summary of all your work. The first time you open LibrePM it starts here; afterwards it reopens the last page you were using. Its figures are computed by LibrePM from the same rules everywhere, so the dashboard, the Analytics reports and the notifications always agree.

*   **Project in focus**: the menu at the top chooses the project of the indicator tiles and of the budget, funding, obligations, effort variance and notes panels.
*   **Indicator tiles**: completion, overdue tasks, late milestones and their slippage in days, high risks, budget used, funding coverage, recorded hours, obligations due and overdue, reports overdue. Each tile shows its value and a status (**On track**, **Needs attention**, **Critical**) in words and with an icon, never by colour alone. Money figures and grant figures appear only if your role can read the budget or the grants, and only when those modules are on; a tile without data says why.
*   **Project health**: every active project you can read, by name, with its worst status among overdue tasks, late milestones and high risks. There is no ranking. Choose a name to make it the project in focus.
*   **Overdue tasks** and **Late milestones**: the ten oldest of each, with the total.
*   **Budget: actual against planned**, **Funding coverage**, **Grant obligations**: the figures of the project in focus, with the reason when they cannot be shown.
*   **Pending approvals**, **Project notes**, **Focus time**, **Estimates** and **Effort variance**, as before.
*   **Project files** and **Completed / archived projects** stay below the panels.

### Customize the dashboard
**Customize dashboard** at the top opens the editing panel: **Add a widget** offers indicator tiles and panels, **Restore default layout** goes back to the original choice and **Done** closes the panel. Each widget then shows **Move earlier**, **Move later** and **Remove**. Everything works from the keyboard, each change is announced and saved at once in your profile, for you only. With a shared database the layout is the same on every computer that uses it.

The **Refresh** button at the top reloads all data. If you don't have any project yet, a **"No projects yet"** popup invites you to create one with **"Go to projects"**.

> **Related page:** For a more advanced dashboard with OKRs, baselines, risks, deliverables and the project charter, go to the **Charter** page (Chapter 8).

---

## Saving and Exporting (Backup)

LibrePM saves everything automatically to its database: you never need to press "save" for your projects.
If you want a safety copy, the tools live in two places:

*   **Settings → Backup and Synchronization**: database file (.db) export/import and **encrypted backup** with restore (Chapter 13).
*   **Integrations → Import / Export Data**: JSON export/import of projects and CSV export/import of a project's tasks (Chapter 12).

There is also an **"Export data (JSON)"** item in the profile menu (top right).

> **Tip:** for a complete safety copy use the **full backup** (database and attachments, every file checked on restore); the database (.db) export and the encrypted backup save the database only; the JSON export is handy to move projects between profiles or computers. On a **shared database** (MariaDB) full backups are the server administrator's job (Chapter 21), but JSON export/import is still available.

For the **calendar feed (iCal)** see Chapter 13.

---

## Next chapter

See Chapter 6: **Team and collaboration**.
