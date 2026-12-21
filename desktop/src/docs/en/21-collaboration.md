# Chapter 21: Shared database and collaboration

The desktop uses a local database by default. An administrator can configure MariaDB so several computers can work on the same projects.

In this chapter we look at LibrePM's two ways of working and what changes when you use a **shared database**.

---

## Local Mode (Default)

By default LibrePM stores everything in a **SQLite** database in your computer's data folder (you can find the path via Profile Menu → **Open Data Folder**).
*   It works without internet and without a server.
*   Several profiles on the same computer share the same database: each one signs in with its own password.
*   Other computers don't see your data: to move it use the database export or the encrypted backup (Chapter 13), or the JSON export/import (Chapter 12).

---

## Shared Mode (MariaDB)

An **administrator** can connect LibrePM to a shared **MariaDB** database. That way several desktop installations read and write the same data: projects, tasks, notes, messages, file attachments, notifications, team members.

### Desktop configuration and administration

Open **Settings → Database connection** to select MariaDB, correct all connection fields, test access and apply the connection with a local backend restart. If startup fails, **Configura database** appears in the startup window for recovery before sign-in. Normal startup does not show this button. **Chapter 13** covers passwords, TLS, initialization and returning to SQLite.

The administrator prepares an empty database and a user with the required permissions. Initialization from the UI requires confirmation and creates only the schema, without copying local data. Each installation connects to the same database using its connection settings. Server TLS, firewall rules, backups and recovery remain the administrator’s responsibility.

Provisioning and importing an existing SQLite database remain explicit administrative CLI operations using `LIBREPM_DB_*`, documented in the project `README.md` and `deploy/README.md`. Switching connections from the UI never runs that import.

---

## What Changes for You

When your LibrePM is connected to the shared database:

### Profiles
The **"Select a profile"** screen (Chapter 1) shows the profiles of **everyone** registered in the shared database. Each person signs in with their own password. Avoid automatic login on computers used by several people.

### Projects and roles
You see the projects you are a **member** of. The owner shares them by adding colleagues from the **Team** page (Chapter 6), with one of these roles:
*   **OWNER** and **ADMIN**: can do everything in the project.
*   **EDITOR**: can read and edit.
*   **VIEWER**: can only read.

### What LibrePM protects, and what it does not
LibrePM checks every request: who makes it, their role in the project, and whether the item really belongs to that project.
*   People who are not members cannot see or change anything in the project: budgets, costs, grants, sponsors, donors, phases, status reviews, evidence packs, reports.
*   A **VIEWER** can read but not change.
*   An item of another project cannot be reached through a project you are a member of.
*   Sponsors and donors belong to the project where you register them: they do not appear in other projects.

These checks prevent mistakes and unintended access from the interface. **They are not a barrier against someone who has the database credentials**: every computer connected to MariaDB has them, and an SQL client can read and change the data directly. For this reason:
*   connect only trusted computers and people to the shared database, as you would with a network folder;
*   use a MariaDB user dedicated to LibrePM, TLS and a protected network (Chapter 13);
*   if you need stricter boundaries between people, the administrator can publish LibrePM as a server reachable over HTTPS, with authenticated access (`deploy/README.md`): the database credentials stay on the server only.

### Shared notes
Notes attached to a **project** or a **task** (Chapter 5) are visible to all project members:
*   All members (OWNER, EDITOR, VIEWER…) can **read** each other's notes.
*   Every member, **VIEWERs included**, can also **write** notes on tasks and projects: unlike Messages, notes don't follow the read-only role.
*   Only **the author** can edit or delete their own note; for everyone else it's read-only.
*   A task's **Linked Notes** box only shows notes from projects you are a member of, and only a note's author can link it to other items.
*   Notes on a task or project are listed in chronological order, even when two colleagues write at the same moment.
*   When someone creates a note, the other members get a **"New comment"** notification in the bell.
*   In the Notes page, the **All / Inbox / Sent** scopes help you separate the notes you received from the ones you wrote.

### Shared files and attachments
**Task** attachments (Chapter 3) and the Dashboard's **Project files** are stored **in the database**, not only on the uploader's disk. That's why a colleague on another PC sees them in the list and opens them with one click.
*   All project members (VIEWERs included) can **see and download** the files.
*   **Uploading** files requires edit permission (OWNER, ADMIN, EDITOR); VIEWERs cannot upload.
*   Only **the uploader** can delete a file, and the deletion applies to everyone.
*   People who are not project members don't see the files and can neither download nor upload them.
*   When someone adds a file, the other members get a **"New file"** notification in the bell: the **Open files** button takes you to the task (in the Planner) or to the project's Dashboard.
*   Maximum **50 MB** per file. On your PC LibrePM keeps a copy of the files you already opened in the data folder (`assets`), so later openings are instant.
*   Files uploaded before this version were only on the uploader's PC: they are copied into the database automatically the next time LibrePM starts **on that PC**. Until then, others see the file in the list but the download says its content is not available yet.

> **Note:** in local mode too, files are stored in the SQLite database: if the `assets` folder is lost, LibrePM recreates it the first time you open them.

### Messages
The **Messages** page (Chapter 19) shows the same project conversation on every computer.

### How "real-time" is it?
LibrePM doesn't use a live connection: pages update by reading the database.
*   **Messages** refresh on their own every 10 seconds.
*   The **bell** counter refreshes every 30 seconds.
*   Other pages show your colleagues' changes when you reopen them or use their refresh button.

---
If an upload fails, the file stays in **Files to upload** with the reason. **Retry** recovers the same attempt without adding another copy. **Discard upload** only removes the attempt from the local queue: files already received stay on the server and in the refreshed list. This lets you save other edits even when a file is permanently rejected. The queue lasts until the task closes or the page reloads. **Reload attachments** refreshes saved files.


## Sync Conflicts

The **Sync Conflicts** page (titled **"Conflict Review"**) is for manually resolving cases where the same information exists in two different versions, a **local** one and a **remote** one, that LibrePM can't merge on its own.

*   If everything is fine you'll see *"No pending conflicts"*: that's the normal situation.
*   If there are conflicts, a yellow badge next to the title shows how many. On the left there's the list: item type, when the conflict was found and, for tasks, the title.
*   Click a conflict to see the two versions field by field, with **"Local Version"** and **"Remote Version"** side by side; rows that differ are highlighted.
*   Choose:
    *   **"Keep Local"**: writes the local version back. This works for tasks only, and only for the fields a branch can propose: title, description, planned dates, deadline and estimate. If dates or estimates change, LibrePM recalculates the plan.
    *   **"Accept Remote"**: keeps the current version and changes nothing. For other kinds of item it is the only choice.
*   A notice confirms the resolution and the conflict disappears from the list. You need permission to change the item.

> **Note:** with the shared database everyone writes directly to the same data, so this page normally stays empty.

---
