# Chapter 12: Import, export and integrations

The **Integrations** page, titled **Integrations & Data**, manages calendar feeds, code repositories, imports, exports and mapping profiles.

The **Refresh** button in the header reloads the mapping profiles.

---

## External Calendar (iCal)

LibrePM generates a personal **iCal feed** (ICS standard): a link that a calendar app, such as Microsoft Outlook or Apple Calendar, reads to show your tasks and the milestones of your projects.

The **"External Calendar (iCal)"** card is the same as in **Settings** (Chapter 13): what you change here applies there too.
*   The read-only field with the link and the **Copy** button.
*   **Regenerate Token**: creates a new link, after confirmation. The previous link stops working at once and must be updated in every calendar where you added it.
*   **Turn off the feed**: switches the feed off, after confirmation. No link works until you choose **Turn on with a new link**.

---

## Outbound webhooks

In the **Outbound webhooks** card you choose a program that should hear what happens in your projects: a team chat, a spreadsheet, a script. For each destination you give a name, the address and the events: project created, task created, task completed, deliverable completed, grant report submitted. Only the events of projects your profile can read are sent.

*   Public addresses must use `https://`. An address on this computer or the private network is accepted only if you tick **Allow this computer and the private network**.
*   When you add the destination, LibrePM shows the **signing secret** **only once**: copy it into the receiving program.
*   Every request carries the `X-LibrePM-Signature` header: `sha256=` followed by the HMAC-SHA256, computed with the secret, of the value of `X-LibrePM-Timestamp`, a dot and the request body. The program recomputes the signature and discards requests that do not match. The `X-LibrePM-Event` header says which event it is.
*   Only the code, name and state of the project and the task travel, never descriptions, people or amounts.
*   **Send a test** checks the destination at once. Under **Last deliveries** you see how each delivery went: a failed one is retried on its own, waiting from one minute up to six hours, and stops after ten attempts. **Retry now** sends it again at once.

---

## Code repositories

The **Code repositories** card links the selected project to a Git folder on this computer, a GitHub repository or a GitLab project. You need the right to change the project; whoever reads the project sees the list and the code linked to tasks.

### Linking a repository

1. Press **Add repository** and choose **Local folder**, **GitHub** or **GitLab**.
2. For a local folder give its path or press **Choose…**: LibrePM only reads it, with the `git` command installed on the computer, and never changes it. On a server installation only the folders allowed by the administrator can be linked.
3. For GitHub write `owner/repository`; for GitLab the instance address (https) and `group/project`. The **access token** is optional and needed for private repositories: it is stored encrypted and never shown again.

### Naming a task in code

Every task has a register number. Write `#12`, `LP#12` or `LP-12` in a commit message, or in the title or description of a merge request, or use the branch LibrePM suggests: the task's **Development** tab shows the **branch name** (for example `lp-12-prepare-the-room`) to copy. **Scan** reads the newest commits and branches of a local folder; **Update** asks GitHub or GitLab for the newest merge requests. Each new link shows in the task's **History**.

### Signed webhooks

On an installation that GitHub or GitLab can reach you can turn on **Receive webhooks**. LibrePM shows once the address and the secret to copy into the repository's webhook settings; every call must be signed with that secret, or it is refused. If the secret is lost, make a new one by editing the repository. Tokens and secrets need the system keychain.

### When a request is merged

When a linked merge request is merged, the task's history records it and the person carrying the task gets a **Code** notification: the **Development** tab offers **Mark as done**. The status never changes by itself.

## Exporting Data

The **"Import / Export Data"** card has two groups of buttons. In the desktop app each button opens the system dialog to choose the file; a progress indicator is shown while it runs, followed by a message with the result and the file path.

### Workspace (JSON) → Export JSON
The **"Export JSON"** button (blue) saves a `LibrePM-export-….json` file with **all projects of the current profile**, including tasks, sub-tasks, status, priority, dates, tags and checklists. It works with both the local database and a **shared database** (MariaDB). The same export is available from the profile menu, **"Export data (JSON)"**.

### Project tasks (CSV) → Export CSV (Project)
The **"Export CSV (Project)"** button (grey, spreadsheet icon) exports the tasks of the **current project** to a CSV file you can open in Excel, LibreOffice or Google Sheets.
*   The button is **disabled** when no project is selected.
*   Multi-line descriptions are quoted, so the file can be imported back without losses.

---

## Importing Data

### Import JSON
The **"Import JSON"** button opens a file created with **"Export JSON"** and **adds** the projects it contains as **new projects** of the current profile (with their tasks, sub-tasks, tags and checklists). Existing data is **not changed or deleted**: importing the same file twice creates two copies. If the file is invalid nothing is imported. When it finishes the page reloads to show the new projects.
*   Tags are reused when you already have one with the same name. If the name is already used by **another profile** the tag is not applied and a warning tells you.
*   An **encrypted backup** (`.enc.json`) cannot be imported here: use **"Import encrypted backup"** in Settings (Chapter 13).

### Import CSV (Project)
The **"Import CSV (Project)"** button adds the tasks of a CSV file, for example one created with **"Export CSV (Project)"**, to the **current project**. Recognised columns: `title` (required), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Rows without a title are skipped and reported.

---

### Users from an ODS or XLSX sheet

The **Users from a spreadsheet** card creates the profiles of the people of an association or a working group in one go. ODS is the primary format and opens in LibreOffice; XLSX is the alternative for other programs; a CSV with the same columns is accepted too. The **Import CSV** and **Import JSON** buttons of the «Import / Export Data» card do not load this user format: use this card.

1. Download the **ODS template** or the **XLSX template**.
2. Enter one person per row in the **members** sheet, starting on row three. Row one holds the field names; row two holds readable labels and is not imported. The **examples** sheet holds fictional examples and is never imported; **instructions** holds the instructions and the field dictionary (for now in Italian only).
3. **Upload the filled-in file**: LibrePM reads it without saving anything and shows every row with its problems. You can fix values in the table, leave a row out or show only the rows to fix; after an edit press **Check the rows again**.
4. When every row is correct, the **Import** button creates the profiles all together. If a row is no longer valid in the meantime, for example because a username was just taken, no profile is created and the rows to fix are shown.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Example Member 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Example Volunteer 02 | | SI | PLACEHOLDER |

Examples are fictional. `username` takes 3 to 50 characters without spaces; `displayName` up to 100; the email is optional, up to 100. `active` takes SI or NO (empty means SI). `PLACEHOLDER` creates a placeholder without credentials that can be assigned to teams; `UTENTE_DA_ATTIVARE` creates a profile that cannot sign in until it is activated. Activation is not available in the app yet. Never put passwords, tokens or recovery codes in the file. Usernames and emails already in use are reported: the import never updates or merges existing profiles.

### Tasks from OpenProject or Jira

The **From OpenProject or Jira** card brings into the selected project the work packages exported from OpenProject or the issues exported from Jira, as CSV or XLSX. The source is recognised by the column headers. You need permission to edit the project's tasks.

*   Uploading is a **dry run that writes nothing**: for every row you see type, status, priority, dates, estimated hours, assignee and parent task, with the warnings (unknown status or type, invalid date, assignee who is not a project member, missing parent task).
*   Rows without a title or with a repeated identifier are skipped; parent tasks are created before their children and a loop between parents is broken.
*   **Import** creates the tasks all together; sending the same request again does not create them twice.

### Wiki pages from Markdown

The **Wiki pages from Markdown** card brings into the project wiki one `.md` file or a `.zip` archive of folders and Markdown files. You need permission to edit the project's knowledge.

*   Folders become the page tree; the `README.md` or `index.md` of a folder is the folder's page; the first `#` heading names the page.
*   Files that are not Markdown, hidden files, files not in UTF-8, files over 1 MB and paths that leave the archive are left out and reported.
*   Here too uploading writes nothing; **Import** creates all the pages together. Links between Markdown files stay as they are and are not rewritten.

### Workspace package

The **Workspace package** card saves every project of the profile in a `LibrePM-workspace-….zip` file that holds the data (`workspace.json`) and a checklist (`manifest.json`): format, LibrePM version, number of projects and tasks and the SHA-256 fingerprint of each file.

*   **Export the package** downloads the file.
*   **Import a package** checks it whole before writing anything. If the checklist is missing, a file was changed after the export, files were added or removed, or the counts do not match, the package is refused and nothing changes. If it is valid, the projects are added as new ones, as with **Import JSON**. Sending the same request again, for example after a network interruption, does not import the package a second time.

At the end LibrePM reads back what it saved and compares it with the file; the same comparison runs after **Import JSON**. Differences appear in the panel described below.

### Guided recovery after an import — fallback only

Guided recovery is **only a fallback**, used when the comparison after an import finds differences between the file and the saved data: for example a name shortened because it was longer than allowed, or a tag not applied because another profile already uses the name. The file stays as it is. Switching between SQLite and MariaDB is not a migration and does not trigger this recovery.

In the **To check after the import** panel the differences appear **one at a time**:

1. LibrePM shows the value **in the file** and the value **saved now**, with the field already filled in with the value of the file.
2. Correct the value (the counter shows the character limit) and press **Confirm and check again**. The correction is applied only if nobody changed the value in the meantime; then LibrePM reads it back and the difference closes only if the new check passes.
3. **Later** moves to the next difference and leaves the current one open: skipping it does not resolve it. Open differences stay in the panel, also the next time the page opens.

No other field is overwritten. If the project or task is deleted, the difference closes by itself. Other recovery cases, such as a user missing after a database migration, a lost project membership or an email already taken by another profile, are not available yet.

---

## Import Mapping Profiles

The last card, **"Import Mapping Profiles"**, lists the saved column mapping profiles for CSV imports, with **Name**, **Entity Type** and creation date (**Created**). You can delete a profile with the trash icon (after confirmation).

If there are no profiles you'll see *"No mapping profiles saved yet."* The app currently offers no way to create new profiles from this page.

---

## Also Available in Settings

The calendar feed, database file (.db) export/import and the **encrypted backup** (export and import) are in **Settings → Backup and Synchronization** (Chapter 13). If you use a **shared database** (MariaDB), see Chapter 21.

---

## Next chapter

See Chapter 13: **Settings and preferences**.
