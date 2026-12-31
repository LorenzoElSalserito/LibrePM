# Chapter 13: Settings and preferences

The **Settings** page contains preferences, profile controls, backups, calendar feeds, notifications and issue reporting. Open it from the sidebar or profile menu.

---

## Saving Preferences

In the top right of the page there are two buttons:
*   **"Save Changes"**: turns **green** when there are unsaved changes (theme, language, automatic backup) and is disabled when everything is saved.
*   **"Restore Defaults"**: resets settings to their original values (after confirmation).

The other sections (workspace profile, password, notifications, exports) act **immediately**, without going through "Save Changes".

---

## Appearance

### Theme
Choose between two visual themes:
*   **Light**: Clean, bright interface.
*   **Dark**: Darker interface, easier on the eyes in low light.

The change is shown **immediately** as a preview; click **"Save Changes"** to make it permanent.

### Interface zoom
Makes the whole interface larger or smaller, from 25% to 200%. It applies at once and stays on this computer. From the keyboard: **Ctrl +** and **Ctrl −** (**Cmd** on macOS) step to the next level, **Ctrl 0** goes back to 100%.

### Density
**Compact** (the default) shows more rows in tables and in the Gantt chart; **Comfortable** leaves more room between items. It applies at once and stays on this computer.

### Language
Choose one of the available languages, each shown by its own name (for example **Deutsch** or **Français**). The interface, dates and amounts update at once and the Guides open in the same language; save to keep your choice on the next start.

> **Note:** the language of this **Guide** is chosen separately, with the selector at the top of the Guides page.

---

## Workspace Profile

A set of cards with the available profiles (e.g., **Personal**, **Team Operations**, **PM / PMO Light**, **Nonprofit & Donations**, **Grant & Calls**, **Agency / Consultancy**, **R&D Consortium**). Each card shows a description and its associated modules; the active one has a blue border and a check mark. Click a card to activate it: the choice is saved immediately.

### Modules
Below the profiles, the **Modules** switches turn **Planning** (the Gantt and Resources pages), **Finance**, **Grants** and **Portfolio** on or off. A module switched off leaves the menu; Finance and Grants also close their data until you switch them on again. Nothing is deleted: switching the module back on brings everything back as it was. Choosing a profile sets that profile's modules; until you choose a profile or touch a switch, every module stays on. You can also choose the profile while creating your user profile (Chapter 1).

---

## Workflow

The **Workflow** card decides which status changes each task type allows, for the whole workspace.
*   Choose the **Task type**: the table has a row for the starting status and a column for the target status.
*   Tick the allowed changes and press **Save workflow**. For example, for bugs you can allow only "To Do → In Progress" and "In Progress → Done".
*   A type with nothing ticked stays **free**: it can move to any status. **Allow every change** goes back to that.

With a workflow set, Kanban and the editor offer only the allowed statuses and LibrePM refuses other changes from anywhere.

## Security

### Change Password
Fill in **Current Password**, **New Password** and **Confirm Password** (each field has an eye button to show or hide the text), then click **"Change Password"**.
*   The new password must be at least **4 characters** long and both fields must match.
*   If your profile has no password yet, leave "Current Password" empty.

### Remove Password
The **"Remove Password"** button removes the password from your profile; it requires your **Current Password**. Without a password, anyone using the computer can open your profile.

> **Forgot your password?** You can reset it from the sign-in screen by confirming your username (Chapter 1).

---

## External Calendar (iCal)

LibrePM exposes a personal **iCal feed** with:
*   the (non-archived) tasks **assigned to you** that have a deadline or a planned start;
*   the **milestones** of the projects you can read, with the ◆ symbol before the title.

In the card you'll find:
*   **Link**: your personal address, read-only, with the **Copy** button. Below it, when a calendar last read it.
*   **Regenerate Token**: creates a new link after confirmation; the previous one stops working.
*   **Turn off the feed**: after confirmation the link stops working at once and the card says so. **Turn on with a new link** switches the feed back on with a new address.

> **Reachability:** the link points to the backend running on your computer (`localhost`). It works with calendar apps installed on the same computer while LibrePM is open; online services such as Google Calendar cannot reach it.

The Integrations page shows the same card (Chapter 12).

---

## Database connection

In the desktop app choose local **SQLite** or shared **MariaDB**. **Active database** identifies the engine actually in use; the form describes the configuration to apply.

1. Select **Database type**. For MariaDB enter **Host**, **Port**, **Database name**, **Database username** and **Database password**. Every field remains editable to correct mistakes.
2. Keep **TLS with certificate and hostname verification** enabled for a protected connection. Disable it only on a controlled test network.
3. Click **Test connection**: it checks access and compatibility without changing the remote schema. Unrelated or incompatible databases are rejected.
4. An empty database offers **Initialize empty schema**. The system confirmation creates the LibrePM schema only: no SQLite data is copied. Initialization remains even if subsequently switching the connection fails.
5. Click **Apply and restart** and confirm. The app restarts its local backend and requires signing in to the selected database again. Configuration is saved after backend verification. On failure it attempts to restore the previous connection; correct the settings and retry.

**Remember password in the system keyring** is available only with a protected operating-system store. Otherwise the password stays in memory for the session: reopen **Configura database** in the startup window and enter it again. Passwords are never saved as plain text; leaving the field empty keeps an available password only for the same destination. Changing host, port, database, username or TLS requires re-entering it.

**Recovery:** when the server is unreachable or settings are wrong, **Configura database** remains accessible before signing in. Correct the fields or select SQLite and apply. Returning to SQLite opens the preserved local database; remote data stays on the server. Switching does not merge or transfer databases.

In the browser or with an externally managed backend, configuration remains the administrator’s responsibility. See **Chapter 21** for shared work and backups.

---

## Backup and Synchronization

### Automatic Backup
A toggle that stores your preference (on by default). It is saved with **"Save Changes"**.

> **Current status:** in this version no process runs scheduled backups based on this toggle: do not treat it as a safety copy.

### Full backup (database and attachments)
*   **"Save a full backup (.zip)"** (blue border): saves in one `LibrePM-backup-….zip` file the local database (every profile), **every attachment** and a list with the size and SHA-256 fingerprint of each file.
*   **"Restore a full backup"** (red border): after you confirm, LibrePM **checks every file** of the backup against its fingerprint before touching any data. If a file was changed, is missing or was added, the restore stops with a message that says what does not match and **nothing is restored**. When the check succeeds, LibrePM restarts the backend: the current database and attachments are set aside in `config/backup` (next to the `.db` file, in the data folder) and replaced by those of the backup, file for file.
*   The disk needs at least as much free space as the backup, plus a margin: otherwise the check does not start and your data stays as it is.

### Database file (.db)
*   **"Export Database (.db)"** (blue outline): saves a complete, consistent copy of the local database (every profile) to a `LibrePM-db-….db` file chosen with the system dialog.
*   **"Import Database (.db)"** (red outline): restores a previously exported `.db` file, **replacing all current data**. After you confirm, LibrePM:
    1.  checks that the file really is an intact LibrePM database not created by a newer version (otherwise it is rejected and nothing changes);
    2.  saves a **backup copy** of the current database to `config/backup/librepm-before-import-….db` in the data folder (find it with **"Open Data Folder"** in the profile menu);
    3.  restarts the backend, applies the file and reloads the app.

A progress indicator is shown during the restore; do not close the app until it reloads.

> **Shared database (MariaDB):** when the administrator has configured a shared database, the `.db` and encrypted-backup buttons are **disabled** with a notice: on a shared server backups are the administrator's job (Chapter 21). The **JSON** export/import in Integrations (Chapter 12) still works.

### Encrypted backup

The passphrase stays in its field when you toggle visibility or change other settings. After leaving the page or reloading the app, enter it again.
Enter a **Passphrase** (at least 4 characters) and click **"Export Encrypted"**: LibrePM saves a `LibrePM-encrypted-….enc.json` file containing the database encrypted with **AES-256-GCM**. Keep the passphrase safe: without it the file cannot be decrypted.

To restore it, enter **the same passphrase**, click **"Import encrypted backup"** and pick the file. The restore works like the `.db` import (validation, backup copy, restart). With a wrong passphrase an error is shown and your current data stays unchanged.

---

## Updates and automatic copy

When you install a new version, LibrePM may need to update the structure of your data. Before it does, it saves a **safety copy** on its own in `backups/pre-migration_v…_….db`, inside the data folder (open it with **"Open Data Folder"** in the profile menu). With a shared MariaDB database the copy is a `.zip` file with every table. It keeps the last five copies, and while an update has not succeeded it also keeps the copy made before the first attempt. Only your user account can read the copies. If the copy fails, the update does not start and your data stays as it was.

### If the update fails

LibrePM shows a window with up to four choices:

*   **"Restore the copy"** (only for a local database with a copy): puts your data back as it was before the update. The data that failed to update is not deleted: it stays in `backups/failed-upgrade_….db`. LibrePM then closes: reopen it with the version you used before, or wait for a fix.
*   **"Open the log folder"**: shows the log files.
*   **"Export diagnostics"**: saves a text file with only the lines that help explain the problem. LibrePM removes the recognizable data it can find (email addresses, tax codes, IBANs, phone numbers, long numbers, quoted text, the address of the shared database, your user name in file paths): check the file anyway before sending it.
*   **"Quit"**.

### Complete the data

An update never deletes data. When LibrePM is not sure where some of it belongs, it puts it in the most likely place and asks you to confirm on the **"Complete the data"** page. The page appears under Tools only while cases are waiting, with their number next to it.

1.  A banner shows how many cases are waiting for you; click **"Begin review"**.
2.  You see one case at a time: on the left the data as it was, on the right where it goes. Keep the proposal and click **"Confirm"**, or choose another project and click **"Move here"**.
3.  **"Later"** moves to the next case without deciding.

Resolved cases stay listed, with the choice made and the date. Only people who can edit a project can resolve its cases; sponsors and donors also require permission to edit stakeholders.

The adoption with AssociaGo also brings link proposals: on the left the AssociaGo reference, on the right the LibrePM project or person, already chosen when the name matches. **Link** links it, **Keep as a reference** leaves it as it is. Only the profile that paired sees and settles these proposals.

---

## Notification Preferences

A table with one event type per row (e.g., *New Note*, *Task Assigned*, *Mention*, *Connection Request*, *Deadline Approaching*, *Budget Threshold*, *Approval Requested*) and two channel columns: **In-App** (the bell) and **Desktop** (system notification). Check or uncheck a box: each change is saved immediately.

Three buttons apply a preset to the whole table:
*   **All**: every event enabled.
*   **Essential**: task assignments, mentions, approaching deadlines and approval requests.
*   **Critical Only**: only approaching deadlines and budget thresholds.

---

## Diagnostics

The **"Generate Diagnostics Bundle"** button downloads a ZIP file useful for troubleshooting. The bundle does **not** contain personal data or project contents.

---

## Bug Report

To submit an issue report:
*   Click **"Report a Bug"** (yellow button with an envelope icon).
*   In the desktop app this opens your email client with a pre-filled message addressed to the developer.
*   Describe the problem and send the email.

---

## Information

A card showing:
*   **Version**: the current LibrePM version.
*   **Copyright**: © Lorenzo DM 2026.
*   **License**: AGPLv3.
*   **Website**: link to https://www.lorenzodm.it
*   **Support**: an invitation to support development, with a **"Donations"** button.
*   **Platform**: Desktop (Electron) or Web.

The same information is available from the profile menu → **Info LibrePM**.

---

## Your Data

At the bottom of the page, the **"Your Data"** card offers **"Export My Data"** and **"Request Data Deletion"**. They are described in **Chapter 18** (Privacy & Compliance).

---

## Remote storage for documents

In **Settings → Remote storage** you can send a copy of approved documents to a server or cloud of your own. The documents stay on this computer too.
*   **WebDAV server** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): address, user and an **app password**, created in the server's security settings. For a Nextcloud, LibrePM suggests the right address.
*   **Synced cloud folder**: a folder kept by your cloud's desktop app. LibrePM only writes in the folder; the cloud's app sends the files on.

**Test connection** checks that the storage answers and accepts writing. Without https only servers in your own network are allowed. A server with its own certificate is confirmed with **Trust this certificate**, after checking its fingerprint; if the certificate changes, copying stops and tells you.
The password stays in the system keyring and never reaches the rest of the app. Copies go to `Suite/LibrePM/<project>/documents/<year>/`, each with a `.sha256` file to check it. With **Copy each document when it is approved** the copy starts by itself; otherwise use the cloud button in the document register. A failed copy never holds up your work: the last outcome stays visible here.

## Suite with AssociaGo

In **Settings → Suite with AssociaGo** you pair LibrePM with AssociaGo installed on this computer. Once paired, each app can look up and link the other's records: projects, tasks, milestones and deliverables travel only as references, that is register code, name and state. People, amounts, descriptions and personal data never pass.
*   **Pair from AssociaGo**: press **Show a pairing code** and type the eight-character code in AssociaGo, in Settings › Suite. The code is valid for five minutes and works once; after five wrong codes pairing is locked for five minutes.
*   **Pair with the code AssociaGo shows**: with AssociaGo open, the address fills itself in; otherwise type the one AssociaGo shows. Only addresses on this computer are accepted.

AssociaGo sees only the projects the profile that paired can read. When you create a project, complete a deliverable or submit a grant report, LibrePM tells AssociaGo; if AssociaGo is closed the notice waits and retries by itself, and **Events for AssociaGo** shows its state with **Retry now**. Only the profile that paired can unpair; references already received stay readable.

**Adoption**: if you used AssociaGo before LibrePM, or the other way round, the profile that paired finds the **Adoption** section. **Read AssociaGo's references** shows how many references there are of each kind; for each kind choose whether to propose them as projects, as people or keep them as references, then press **Create the proposals**. LibrePM looks for the project or person with the same name, ignoring accents, capitals and punctuation, and proposes the link only when it finds just one. Nothing is linked by itself: each proposal waits in **Complete the data**. A linked project shows the AssociaGo reference in **Project detail → Info**.

**Local network**: if AssociaGo runs on another computer of the same network, turn on **Local network** at the bottom of the tab: choose this computer's address and the port (47812 unless you change it), read the warning and tick it. LibrePM then answers only the suite, over an encrypted connection with its own certificate, and only to addresses of the local network, never to public ones. To pair, the app that shows the code also shows its **certificate fingerprint**; in the app where you type the code, press **Read the fingerprint**, check group by group that it is the same, and confirm it. From then on each app accepts only that certificate: if it changes, calls are refused and the apps must pair again. The certificate lasts five years; a warning appears a month before it expires. **Regenerate** makes a new certificate and ends the pairings on the local network. **Turn off the local network** closes the port at once.

## Local API

In **Settings → Local API** you let other programs on this computer, such as a script or an assistant, read and change your data with a personal token. The local API stays off until a profile turns it on: a warning comes first, to read and confirm with **I understand**. LibrePM answers only programs on this computer; programs on other computers are always refused.
*   **Personal tokens**: in **New token** choose a name, the permissions, area by area (projects, tasks, metrics and reports, meetings, wiki, document register, iterations and versions, logged time, grant deadlines) and the expiry, from 7 to 365 days. The token is shown only once: copy it straight away, because LibrePM keeps only a fingerprint of it.
*   **Permissions**: a token acts as your profile, in the projects you can open and with the permissions you have there. A read-only token changes nothing, and no token goes beyond the permissions of the profile.
*   **Limits**: each token makes at most 120 requests a minute, after which the program has to wait; each profile keeps up to 20 tokens.
*   **Address**: the port changes each time LibrePM starts. A program reads the current one in the file `config/backend.port` of LibrePM's data folder (`.librepm` in your home folder); the configuration for AI assistants does it by itself.
*   **Revoking**: **Revoke** asks first, then stops the token at once; an expired token stops working by itself. Removing a profile also removes its tokens.

While the API is on, the card shows its address and that of the description of the routes in OpenAPI format (`openapi.json`, and `openapi-areas.json` for meetings, wiki, documents, iterations, time and grants), which a program reads with its token. When you turn it off, no token is accepted until you turn it on again.

**AI assistants (MCP)**: while the API is on, the card shows the configuration to copy into an AI assistant on this computer that supports MCP. The assistant starts LibrePM as an MCP server with one of your tokens and sees only the tools the token's permissions allow: for example, with a read-only token it cannot create or change tasks. LibrePM never starts the assistant or the server by itself; revoking the token takes the assistant's access away at once. What an assistant reads is sent to the company that runs it. Give it only the permissions it needs.

To connect an assistant, create a token, choose the assistant in the card, press **Copy** and paste where the card says. Open LibrePM before the assistant and leave it open while you use it: if the assistant started first, restart it. With the AppImage, the configuration contains the path of the file: after an update, give the new file the name and place of the old one, or replace the path in the assistant's configuration. To change a configuration already added, for example with a new token, replace the old one instead of adding another; with Claude Code, run `claude mcp remove --scope user librepm` first. To find a project the assistant also needs the permission **Read projects**. An example for each one:

*   **Claude Desktop**: paste the configuration in the file that opens from **Settings → Developer → Edit Config**, restart Claude Desktop and ask “Which grant deadlines fall in the next two months?”. Permission: **Read grant deadlines**.
*   **Claude Code**: run the command in a terminal, then ask “Read the wiki page with the installation steps and add what changed today”. Permissions: **Read the wiki** and **Write new versions of wiki pages**; the earlier versions of the page stay.
*   **Codex**: add the lines at the end of `~/.codex/config.toml`, then ask “How far along is the active iteration, and how many hours did I log this week?”. Permissions: **Read iterations and versions** and **Read logged time**.
*   **Gemini CLI**: add the configuration to `~/.gemini/settings.json`, then ask “Summarise the minutes of the last meeting and add an action for each open point”. Permissions: **Read meetings** and **Add actions to meetings**; each action becomes a task of the project, assigned to nobody.
*   **Other assistants**: add the configuration to their MCP file, then ask “Which documents are still in review?”. Permission: **Read the document register**.

LibrePM does not tell the assistant who takes part in a meeting, who is responsible for a document or who logged time: of the time, the assistant sees the totals and your own entries. It does read names written in texts, such as minutes.

## Plugins

In **Settings → Plugins** you install a plugin: a JSON file, the *manifest*, that adds its own fields to tasks, task types built on the existing ones (for example a “volunteer shift” built on a meeting) and saved lists of tasks. A plugin is a description only: it runs no code and cannot read or send your data.

*   **Before installing**: choose the file in **Plugin manifest (JSON)**. If something is wrong, the card lists every problem with its place in the file. Otherwise it shows the name, version, author and what the plugin will be able to do, with its fields, types and lists; **Install plugin** becomes available only after you tick **I have read what the plugin adds**.
*   **In projects**: an installed plugin changes nothing until a project turns it on. Whoever manages the project turns it on in **Project Detail → Modules → Plugins**; turning it off keeps the values for when it comes back.
*   **In tasks**: with a plugin on, the task editor has a **Plugins** tab with the fields the plugin adds. When the task is of the type a plugin type is built on (for example a meeting), **Plugin type** turns it into that type and shows its fields. Each value is checked against the plugin's limits before saving, which **Save plugin values** does apart from the task's own fields.
*   **Lists**: the saved lists of the plugins on in the project appear in **Project detail → Lists**, as a table of the tasks that match them, with the columns and the order the plugin chose.
*   **Updating**: a manifest with the same identifier and a newer version replaces the installed one; values of removed fields, or that no longer meet the new limits, are deleted, and the card says so first.
*   **Removing**: **Remove** takes the plugin out of every project and deletes every value it kept.

## Project support

**Support LibrePM** opens an internal window with the amounts below. The prompt appears after sign-in once per local calendar month for each profile on this device; dismissing it does not disable future monthly prompts. It is not displayed over another application dialog.

| Amount | Suggested support |
| --- | --- |
| 5 € | an evening of fixes |
| 10 € — Suggested | one step closer to a new feature |
| 25 € | a month of maintenance across three systems |
| 50 € | a full week of development |
| Other amount | a custom amount on PayPal |

Each fixed amount opens LibrePM’s existing PayPal recipient with the amount and EUR currency prefilled. **Other amount** opens the same page without an amount. Choose and confirm on PayPal; the prompt does not confirm that a payment has taken place. PayPal requires Internet access; the support window and local features remain available offline.

The **Support LibrePM** button stays at the top of the right panel, above context information that scrolls separately. If you close the panel, the button appears at the bottom of the left sidebar. Return to work using **Continue working**, the close button, **Esc**, or a click outside the window. Closing a prompt opened from either panel returns focus to its button.

## Next chapter

See Chapter 14: **Project finance**.


## Privacy notice

Each MariaDB connection save first opens a privacy notice: read the record owner’s responsibilities, download the ODT template and select the acknowledgement checkbox to continue. This repeats for every remote save, including recovery before sign-in. The notice covers the server provider, its location and data processing responsibilities.

Acknowledgement does not prove that registered people received or signed their notice. Providing the adapted document and retaining signed copies remain the record owner’s responsibility. The shared suite template is an Italian starting point to complete and review before use.
