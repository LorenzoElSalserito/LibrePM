# Changelog

All notable changes to LibrePM are documented in this file.

The format follows Keep a Changelog and the project uses Semantic Versioning.
Changes in progress go under `Unreleased`; the release pipeline moves them into
the new version and into the Debian changelog.

## [Unreleased]

## [0.2.28] - 2026-12-30

- Added: An AI assistant connected through the local API can read a project's meetings, wiki, document register, iterations, versions, logged time and grant deadlines, add actions to a meeting and write a new version of a wiki page. Each area has its own permission, off until you choose it for a token. LibrePM does not tell the assistant who takes part in a meeting, owns a document or logged time.
- Added: Settings shows the configuration ready to copy for Claude Desktop, Claude Code, Codex, Gemini CLI and other assistants, and says where each one goes.
- Added: The guide explains how to connect each assistant, with an example request for each.
- Added: The local API describes its new routes in a second OpenAPI document, `openapi-areas.json`.
- Changed: The server for AI assistants speaks the current version of the Model Context Protocol (2026-07-28) and 2025-11-25, besides the earlier ones.
- Changed: An assistant that is already using LibrePM is told what to do when LibrePM is closed or the local API is turned off, and goes on as soon as it is back, without a restart.
- Changed: After an update, an assistant already set up uses the new server once LibrePM has started. With the AppImage, whose file name changes at each version, give the new file the name and place of the old one, or replace the path in the assistant's configuration.
- Changed: Settings warns that what an assistant reads is sent to the company that runs it.
- Added: Software centers on Linux show LibrePM with its description in eight languages, its license and what changed in each version.
- Changed: The deb and rpm packages declare every system library LibrePM uses, so it also starts on minimal systems.
- Changed: The AppImage no longer needs the FUSE 2 library, which current distributions do not install.
- Changed: The deb carries the full text of its license, and the rpm the SHA-256 digest of each file.
- Fixed: LibrePM installed from the deb starts on Ubuntu 24.04 and later, where the system stopped it before its window opened.
- Fixed: An AI assistant can start LibrePM's server from the AppImage on Ubuntu 24.04 and later, where the system stopped it. If you use the AppImage, copy the configuration from Settings again.
- Fixed: The configuration for AI assistants names the right program when LibrePM was opened by an app that runs from an AppImage, such as AssociaGo.
- Fixed: On Windows, LibrePM finds and opens AssociaGo also when its Start menu shortcut is missing.
- Fixed: An AI assistant's message that contains a Unicode line separator is no longer lost.
- Fixed: Fedora no longer reports the update of the rpm as failed, and removing the rpm takes the `librepm` command away, which used to stay behind pointing nowhere. Removing the rpm no longer leaves its empty folders behind.
- Changed: Small texts are larger: badges, notes, group names and hints are never below 13 pixels.
- Changed: Statuses and priorities look the same on every page: a coloured mark and the word on a light tint, readable in both themes.
- Changed: When the menu and the side panel leave little room, the columns of a page go one under the other instead of shrinking. Under 1024 pixels the side panel starts closed and opens over the page.
- Changed: Each page says its title once, has one main button and one Refresh. In Resources the project is chosen once.
- Changed: The buttons of the text editor are named in your language, with their shortcut, and are easier to press, like checkboxes and the days of the calendar.
- Changed: In Settings the password fields keep a visible name.
- Changed: A page that your role in the project does not include says so, instead of showing an error at each visit. If your role does not let you open a project, its card among the projects says so.
- Changed: In Messages, people who can only read the project are told so, instead of finding out when they send.
- Fixed: In German the Gantt chart stayed empty. It is now drawn in every language, with the months in that language.
- Fixed: The details of a template say how many tasks it creates; the number was missing.
- Fixed: In the dark theme the text editor of a task and of the project charter is dark too.
- Fixed: In a drop-down menu a long text no longer runs under the arrow.
- Fixed: The Finance page no longer scrolls sideways when its table is wide.
- Fixed: Statuses, priorities, template categories, hours and dates that were still shown in English or as codes are written in your language.
- Fixed: The German and Dutch texts and guide speak to you in one way throughout: German with “Sie”, Dutch with “je”.
- Fixed: The New note window keeps the keyboard inside it, closes with Esc and gives the focus back.
- Fixed: The Gantt chart opens on today, or on the first task when today is outside its dates, and the Today button works in the weekly and monthly views too.
- Fixed: A Gantt chart longer than three years shades the days off too.
- Fixed: The templates that come with LibrePM describe themselves in your language, and their labels stay inside the card.
- Fixed: The charts of Analytics follow the theme: in the dark one their texts were hard to read.
- Fixed: The average deviation from the estimates was always 0%. It is now the real one, over the tasks that have recorded hours. With a project chosen, the chart of the most underestimated tasks is no longer empty. In Effort Variance a task without hours says so, instead of looking faster than planned.
- Fixed: The start-up screen always gives way to the app, even when the system is slow to draw the window, for example with a locked screen.
- Fixed: Closing the window while you are writing in a field that saves by itself, such as the description of a change request, no longer loses that text. If something cannot be saved, LibrePM stays open and says so.
- Fixed: The menu of a card or a row opens above everything else and whole. On the Kanban board the next card used to cover it.
- Fixed: In the calendar the events of the month can be reached and opened with the keyboard, and choosing an event shows its details even when the side panel is closed.
- Fixed: In the week of the calendar the names of the days are whole: the events of the whole day used to cover them. The hours scroll with the keyboard too, and start from the morning instead of midnight.
- Changed: The profile menu opens and moves with the arrow keys, Home and End, and Esc closes it and returns to its button.
- Fixed: In a note the title keeps its room, and the panels to choose its readers and to mention a person open whole, on a line of their own under the commands.
- Fixed: The language chosen on the sign-in screen stays when Settings opens, and the one saved in Settings is still there at the next start. Before, the interface could go back to Italian.
- Fixed: In the calendar the lines follow the theme, instead of being nearly white in the dark one, and the event reached with the keyboard is outlined.
- Fixed: In a narrow page no button is cut, and the More actions menu names every command.
- Fixed: In a task's notes the date and the Edit and Delete buttons of your own notes are readable and easier to press.
- Fixed: The calendar that opens from a task's date fields is in your language, starts the week on Monday and follows the theme. Before, it was always in English and white.
- Fixed: The sign-in screen has its dark blue background again, as on the start-up screen. Since 0.2.27 it was nearly white.
- Changed: In a window or on a page the filled button is only the main one. Go to Planner, Accept, Upload file and Send note have an outline, and Save is blue instead of green.
- Fixed: The window that asks for a confirmation follows the dark theme, keeps the keyboard inside, and its button has the blue of LibrePM. When something is deleted or removed the window names it, and the button is red and says the action instead of Confirm. The request to delete your data uses the same window. Ticks, switches, chosen rows and progress bars have that blue too.
- Fixed: In Resources, Add Member no longer offers people who are already in the project, and says so when there is nobody left to add.
- Fixed: While a timer runs, the title of the page is no longer cut.
- Fixed: A risk or a deliverable that cannot be deleted says why, instead of nothing. The cards of Settings and Integrations have titles of one size.
- Fixed: In the calendar the days are written in the order of your language, such as "mercoledì 30 dicembre" in Italian. Titles with a date have one capital letter instead of one for each word.
- Fixed: File sizes, hours in Analytics and the average deviation use the decimal mark of your language, and a note says Task or Project in your language.
- Fixed: Deleting a programme, one of its milestones, a change request, a decision or a key result asks first, and names it. Before, one click deleted it. The same goes for removing a predecessor, a relation between two tasks, a project from a programme, an action from a meeting or a saved report, for unpairing AssociaGo and for revoking a token of the local API.
- Fixed: A notification about a project you joined while LibrePM was open takes you to that project. Before, its page opened on the project you already had open.
- Fixed: Keyboard focus is clearly visible on the chosen segment of a switch and on the chosen day of a calendar in the light theme.
- Fixed: Empty checkboxes, options and switches have a clearly visible edge in the light theme.
- Fixed: After revoking a token of the local API with the keyboard, you go on from the list of tokens instead of from the top of the page.
- Fixed: A deleted programme takes its milestones with it. Before, they stayed in the database, and with MariaDB the programme could not be deleted; nor could a project that belonged to one.
- Fixed: In a programme, each project shows its health in place of a technical code, and can be removed from the programme.
- Fixed: When a list cannot be read or a search fails, such as the notes of a task or the notifications, LibrePM says so. Before, it looked empty. A change to a milestone that is not saved is told too.
- Fixed: What you type in a note, a wiki page or a section of the project charter is saved when you open something else, sign out or close the window. Before, it was lost. If it cannot be saved, the text is there when you come back. In the charter, Cancel leaves a section as it was.
- Fixed: Changing the type, the readers or the lock of a note no longer throws away what you are typing in it.
- Fixed: When the project charter, the limits of the Kanban board or your settings cannot be read, LibrePM says so and lets you try again. Before, it showed empty or default values, and saving put them in place of the real ones.
- Fixed: A programme or a Kanban board no longer shows what belongs to the one chosen before.
- Fixed: In the Guide each page has one main heading, and those of the chapter follow it in order for screen readers.

## [0.2.27] - 2026-12-20

- Changed: On a shared server, a GitLab repository can point only to gitlab.com or to the GitLab servers listed by the administrator in `LIBREPM_GITLAB_HOSTS`.
- Changed: The software bill of materials published next to the packages names its system: `librepm_v<version>-linux.cdx.json`, `-windows` or `-macos`.
- Changed: Settings no longer repeats its title under the header.
- Changed: The first screen appears sooner, with about two thirds less code to load before it: the app loads only the language in use, and the pages, including the markdown editor and the calendar, are loaded right after the first screen while you sign in.
- Changed: Settings opens at once with the current theme and language and unlocks its fields when the saved settings arrive, instead of showing a spinner.
- Changed: A link to a task from AssociaGo finds its project with a single request, however many projects there are.
- Changed: The interface keeps its usual size in windows up to 1440 pixels wide and, in wider windows, grows in proportion up to a quarter larger on very large screens, with text, buttons, spacing, panels and chart labels growing together. Narrow windows rearrange the interface and keep the text at a readable size. Some of the smallest labels, for example in the task editor, the project charter, notes, templates, the inbox and analytics, are slightly larger.
- Changed: In a window 768 pixels wide or narrower the right panel starts closed instead of covering half of the page, closes when the window becomes that narrow and opens again when it widens, unless you closed it yourself.
- Changed: The guide and the README say that the macOS package is for Macs with Apple silicon (M1 or later) and that Intel Macs are not supported.
- Fixed: When several people create projects or tasks at the same moment on a shared MariaDB database, each one gets its own register number instead of an error.
- Fixed: A code repository that has no commits yet shows an empty history, tree and branch list instead of an error.
- Fixed: A GitHub or GitLab server that answers too slowly no longer holds a code repository refresh for minutes; the refresh stops after 30 seconds and says the server could not be reached. A Git command that takes too long is reported as such instead of as a missing repository.
- Fixed: The same pull request event delivered several times at once leaves one link on the task, and a webhook for a repository deleted in the meantime is answered as not found.
- Fixed: A webhook address written with a final dot (`hooks.example.org.`) is delivered normally, and an address that cannot be used fails only that delivery instead of stopping the queue.
- Fixed: Search finds words written with letters such as ł, ø, đ, ß or æ when they are typed in plain letters, and the other way round: "lodz" finds "Łódź" and "strasse" finds "Straße", in tasks and notes too.
- Fixed: Mentions written in italics (`_@anna_`) name the person, an e-mail address written right after a name (`@anna@example.org`) names nobody, and capital letters such as ß or İ no longer stop a mention from matching. When two usernames differ only in such letters, the one written exactly is told, or both.
- Fixed: In the notification center, Show more no longer skips notifications after some were removed or marked as read, and notifications that lead to a deleted task, note, wiki page, document, budget or call are removed with it.
- Fixed: The command palette shows recent pages and actions in the language in use, and a stakeholder chosen there opens on their own row of the register.
- Fixed: The Follow button keeps its place while it loads, so the row around it no longer moves.
- Fixed: Settings saves any of the eight interface languages; saving failed for every language other than Italian and English.
- Fixed: French follows its own typography throughout the interface, with a non-breaking space before colons, semicolons, question and exclamation marks and inside quotation marks, also where a label is followed by its value, and with the typographic apostrophe.
- Fixed: The start screen and its error message, the greeting after signing in, the examples in the new profile form, the messages of exports and imports and the notice of a moved task follow the language in use instead of always appearing in Italian or English; the greeting no longer assumes a gender.
- Fixed: Counts agree with their number in every language, for example the tasks and late tasks of a project, the contents of a template and the estimated hours and days.
- Fixed: The close button of notices is named in the language in use and shows where the keyboard focus is; the error shown when a page fails, the review scope of external collaborators and a missing status message are translated.
- Fixed: Restoring a full backup never mixes the old attachments with those of the backup when a file is still open: the old attachments stay set aside and the backup can be restored again.
- Fixed: On macOS the app is named LibrePM in the Applications folder, as the guide says, instead of librepm.
- Fixed: Text in Resources, Analytics, Team and Contacts has its full contrast from the moment the page opens.

## [0.2.26] - 2026-12-20

- Added: Save a full backup from Settings › Backup and Synchronization: one .zip with the database, the attachments and the fingerprint of every file. Restoring it checks every file before anything changes; a backup that is incomplete, changed, newer than this version or too large for the free space is refused and says why. After the restart the current data and attachments are kept aside. The copy the backup was made from no longer stays in the data folder after the download.
- Added: Each release lists the software it contains in a CycloneDX software bill of materials, next to the packages and inside the installed app.
- Changed: Reports saved as ODS or XLSX end their first sheet with a notice: the organisation (the project's coordinating partner), the document, when it was made and a reminder to check it before sending it on, in the language of the report.
- Changed: A task can be given only to people who can read its project; the task editor and the Kanban assignee columns no longer offer the others.
- Fixed: A task's phase, deliverable or stakeholder can no longer point to a record of another project, and a task moved from the inbox to another project no longer keeps those of the old one.
- Fixed: A task's activity no longer shows the title of a related task you cannot open.
- Fixed: The Tab key moves on from the Markdown text fields of tasks, notes, wiki pages and charts instead of inserting a tab, so the rest of the form can be reached with the keyboard alone.
- Fixed: After LibrePM closes, AI assistants are told that LibrePM is not running instead of reaching an address that is no longer in use.
- Fixed: Regenerating the local network certificate ends only the pairings made with this computer's certificate, not those of other computers on the same shared database.
- Fixed: Webhooks connect to the address that was checked, so a name that changes address between the check and the delivery cannot reach an internal address.

## [0.2.25] - 2026-12-19

- Added: Pair LibrePM with AssociaGo in Settings › Suite with AssociaGo, from either app, with a one-time code that lasts five minutes. Each app can then look up and link the other's records by register code, name and state; people, amounts, descriptions and personal data never travel. LibrePM tells AssociaGo when a project is created, a deliverable is completed or a grant report is submitted; if AssociaGo is closed the notice waits and retries, and Retry now sends it at once.
- Added: Adoption with AssociaGo. If you used one app before the other, the profile that paired reads AssociaGo's references and chooses, for each kind, whether they become projects, people or stay references. Each proposal waits in "Complete the data", already matched when exactly one project or person has the same name; nothing is linked until you confirm it. A linked project shows its AssociaGo reference in its details.
- Added: The suite also works across the local network when AssociaGo runs on another computer. Turn on Local network, choose this computer's address and port, and LibrePM answers only the suite, over an encrypted TLS 1.3 connection with its own certificate, and only to addresses of the local network. When pairing, compare the certificate fingerprint shown by both apps; from then on each app accepts only that certificate. Regenerate makes a new certificate and ends the pairings on the network; a warning appears a month before the certificate expires.
- Added: A local API lets scripts and other programs on this computer read and change your data. It is off until you turn it on and accept the warning. Personal tokens carry the permissions and the expiry you choose, are shown once and can be revoked; a read-only token never changes anything, a token never goes beyond your own permissions, and each token is limited to 120 requests a minute. The API describes its routes in an OpenAPI document.
- Added: Outgoing webhooks tell other services about new projects, created and completed tasks, completed deliverables and submitted grant reports. Each destination receives only the events you choose, signed with HMAC-SHA256, with automatic retries, a delivery log and a test delivery. Internal network addresses are refused unless you allow them.
- Added: Plugins described by a manifest add task fields, task types and lists. The permissions are shown before installing, no plugin code ever runs, each project turns on the plugins it needs, and removing a plugin removes its values. The task editor shows the plugin fields in their own tab, and the project details list the plugin views.
- Added: AI assistants can work with LibrePM through the MCP protocol. The assistant starts LibrePM's local MCP server with one of your personal tokens and is offered only the tools that token's permissions allow. The local API settings show the configuration to copy.
- Changed: Only the project owner or an administrator can move a change request out of review or out of approved.
- Changed: The user guide describes the suite with AssociaGo, the adoption, the local network, the local API, webhooks, plugins and AI assistants in all eight languages.
- Fixed: The branch preview adds up the budget the merge will actually change, which is the revision in progress when there is one.
- Fixed: On a shared database, two branches saved at the same moment can no longer both be linked to the same change request.
- Removed: Signing in on the web with an external identity provider and the linked identities settings, as the web service is not offered for now. Existing data is kept.

## [0.2.24] - 2026-12-18

- Added: A branch can now propose new planned dates, a deadline and an estimate for tasks, and a new planned amount for budget lines, next to titles and descriptions.
- Added: The branch preview shows the impact of its proposals before anything changes: the project end, the estimated hours and the planned total of each budget involved, and, if you pick a baseline, how each proposed finish compares with it.
- Added: "Propose the merge" turns a branch into a submitted change request that carries its schedule impact, ready for whoever manages the project to approve. Each change request covers one branch. Once a request is submitted, its proposals are locked until it goes back to draft, so an approval covers exactly what will be applied.
- Changed: Change requests follow a clear path. Anyone who can edit the project submits a draft or withdraws it; only the project owner or an administrator reviews, approves or rejects it; a request becomes implemented only when a linked branch is merged. Approved, rejected and implemented requests are read only, and the status menu only offers the steps you can take.
- Changed: A branch linked to a change request can be merged only after the request is approved. Merging budget figures also needs permission to change the budget; a budget in force is never edited in place, the new amounts go into a draft revision to approve in Finance.
- Changed: Change requests list their linked branches and decisions, branch cards show the linked request by name and status, and each decision shows the request and branch it belongs to.
- Fixed: Resolving a conflict on the conflict review page no longer fails. The two versions are compared field by field; for tasks you can write the local version back, for other items you can keep the current one.

## [0.2.23] - 2026-12-18

- Added: The dashboard can be arranged to suit you. Add indicator tiles and panels, move them earlier or later, remove them or restore the default layout, all from the keyboard; the layout is saved in your profile, for you only.
- Added: Indicator tiles for completion, overdue tasks, late milestones and their slippage, high risks, share of the budget used, recorded hours, funding coverage, and grant obligations and reports due or overdue. Each shows its status in words and with an icon. Budget and grant figures appear only to roles that can read them and only when those modules are on.
- Added: A Reports tab in Analytics downloads budget, time and costs, grant health and portfolio reports as ODS, XLSX, PDF, CSV or Markdown, in the language of the interface. Numbers, amounts and dates are real spreadsheet cells, and text that looks like a formula is never run.
- Added: Save the choices of a report under a name, mark favourites, and download them again in one click.
- Added: An alert threshold on the budget (80% unless you choose another). When recorded spending reaches it, and again at 100%, the project owner is notified once, under the new reason "You are responsible"; the warning is ready again if spending falls back below.
- Added: The command palette offers "Assign to me" for the tasks its search finds.
- Changed: Dashboard figures, project health and the late lists are computed the same way as the reports and notifications, so they always agree; project health lists projects by name with their status and no longer ranks them.
- Changed: Whether a person is overloaded is shown only to people who manage the project's team. The project summary no longer counts overloaded people, and the portfolio report shows only the total load of teams of at least three people.
- Changed: The user guide describes the dashboard, reports, the budget alert threshold and the new command palette action in all eight languages.

## [0.2.22] - 2026-12-16

- Added: Create many profiles at once from a spreadsheet. Download the ODS or XLSX template, fill in one person per row, and check every row before anything is saved: problems are shown per cell and can be fixed or left out in place. Imported people become placeholders or profiles that cannot sign in until they are activated (activation is not available yet); the file never holds passwords.
- Added: Bring work packages exported from OpenProject or issues exported from Jira (CSV or XLSX) into a project; CSV files saved in the Windows code page keep their accents. A dry run shows what each row becomes, with parent tasks, dates, estimates, assignees and warnings, before anything is written.
- Added: Import Markdown pages into a project wiki from one file or a ZIP of folders: folders become the page tree and a folder's README its page. Files that are hidden, not Markdown, not UTF-8 or nested too deep are left out and reported.
- Added: Export the whole workspace as a package with a checklist of its contents and a SHA-256 fingerprint of each file. Importing checks the package whole first and refuses it, writing nothing, if anything was changed, added or removed.
- Added: After importing a package or a JSON export, LibrePM compares what was saved with the file. Each difference, such as a name shortened to fit or a tag already used by another profile, is shown one at a time with the value from the file ready to correct, and closes only after the corrected value is checked again. A value changed elsewhere in the meantime is shown as it is now, and every correction appears in the history of the project or task.
- Changed: Sending a spreadsheet, OpenProject, Jira, wiki or package import again, for example after a network interruption, never imports it twice.
- Changed: The user guide describes all imports and the guided check in all eight languages.

## [0.2.21] - 2026-12-16

- Added: Link a project to a Git folder on your computer, a GitHub repository or a GitLab project from the Integrations page. A local folder is only read, never changed: browse its branches, commits and files.
- Added: Commits, branches and pull or merge requests that name a task, such as #12, LP#12 or a branch named lp-12-…, show in the task's new Development tab and in its history. The tab also suggests a branch name to copy.
- Added: GitHub and GitLab can report pull and merge requests through webhooks, which are refused unless signed with the repository's secret, or LibrePM can fetch the latest ones on request.
- Added: When a linked pull or merge request is merged, the person carrying the task is notified and can mark it as done from the Development tab; the status never changes by itself.
- Changed: Access tokens and webhook secrets are stored encrypted with a key kept in the system keyring, are never shown again and are left out of workspace exports.
- Changed: The user guide describes code repositories in all eight languages.

## [0.2.20] - 2026-12-15

- Added: A notification center gathers all your notifications, read ones included. Filter them by reason, by project or to unread only, open what each one is about, mark it as unread again or delete it. The bell links to it.
- Added: Follow a task, wiki page, document, budget or grant call to hear when other people change it. One unread notice per item is kept up to date instead of piling up, and following can be switched off in the notification preferences.
- Added: Name a colleague with @ and their username in a note, a task comment or a wiki page, or pick them with the Mention button. Only people who can read the text are notified, and only the first time they are named.
- Added: The command palette creates a task from the typed text in the active project, starts a new meeting, opens time tracking and data export, remembers your recent items and lists every page you can open.
- Changed: Search in the command palette also finds wiki pages, documents, meetings, grant calls and stakeholders, whatever the case and accents of the words, only in the projects and areas your role can read, and opens each result in its project.
- Changed: Notifications read in your language and say who did what; the bell shows the date as well as the time.
- Changed: Notifications of projects you can no longer read are hidden, and deleting a project removes its notifications and followers.
- Changed: The command palette works fully from the keyboard and with screen readers.
- Changed: The user guide describes notifications, following, mentions and the command palette in all eight languages.

## [0.2.19] - 2026-12-13

- Added: Each project has a wiki: pages in a tree, written in Markdown with a preview, linked to each other by title.
- Added: A wiki page can show a table of the project's tasks, filtered by status, type, priority, tag, assignee or overdue deadline, and it stays up to date by itself.
- Added: Every save of a wiki page is kept as a version. Two versions can be compared line by line and an earlier one brought back as the newest, and a page saved by someone else in the meantime is never overwritten.
- Added: Projects have a document register, with type, status, version, owner, due date and attached file. An approved document ticks the grant requirement it is linked to.
- Added: The Files view lists every file of a project and its tasks, checks each one against the fingerprint taken at upload, and keeps the earlier versions of a file when a new one is uploaded.
- Added: Approved documents can be copied to a storage of your own: a WebDAV server such as Nextcloud, ownCloud or a NAS, or a cloud folder kept in sync by its desktop app. The password stays in the system keyring and each copy comes with a checksum file.
- Changed: The author of a note chooses who reads it: everyone in the project, the project team or chosen roles. Notes are hidden from everyone else, in lists, search, the feed and notifications.
- Changed: Deleting a project also removes its wiki and document register; both travel in the workspace export and import.
- Changed: The user guide describes the wiki, the document register, the file vault and remote storage in all eight languages.
- Fixed: Notes, wiki pages, task descriptions and the project charter no longer run scripts, embedded pages or unsafe links written into them when someone else opens them.
- Fixed: Project reports and meeting minutes print names and text in Greek and Cyrillic; every PDF now uses the app's typeface, with a bundled companion font for those alphabets.

## [0.2.18] - 2026-12-13

- Added: Projects have meetings, with a title, a start and end time, a place or link, a purpose and a status: planned, held or cancelled.
- Added: A meeting can repeat every week, every two weeks or every month, until a chosen day or for a number of meetings. Each meeting of the series keeps its own agenda and notes, and changes can apply to one meeting or to it and the following ones.
- Added: Each meeting has an agenda in sections, with items in order, planned minutes, who presents, preparation notes, what was said and a related task. The agenda shows when it runs longer than the meeting.
- Added: Meetings list their participants, people of the project or guests by name, with their attendance. Nobody is sent an invitation.
- Added: Decisions taken in a meeting go to the project's decision log, linked to the meeting and to an agenda item, and a decision can open a draft change request.
- Added: Actions from a meeting become tasks of the project, with an assignee and a due date, and the meeting shows how they are going.
- Added: The notes of a meeting download as a PDF in the language of the interface.
- Added: Meetings appear on the calendar at their hour and open from there, and the personal calendar feed includes them, cancelled ones marked as such.
- Changed: Deleting a project also removes its meetings, its decision log and its change requests; meetings travel in the workspace export and import.
- Changed: The user guide chapter on the calendar describes meetings in all eight languages.

## [0.2.17] - 2026-12-13

- Added: Each grant call has an eligibility checklist. Requirements are mandatory or optional, with the evidence that proves them, and the call says whether it is eligible or how many mandatory requirements are still missing.
- Added: Submissions to a call start as drafts, are sent only once the call is eligible, record who sent them and when, and can then only be withdrawn.
- Added: An awarded call starts its own project, from a template if you choose one, with the call, its requirements, the awarded amount and the co-financing as funding. A call starts one project only, and then opens it.
- Added: Calls record the awarded amount, the co-financing and the start and end dates of the funded activity.
- Added: Obligations remind the person responsible, or the project owner, a chosen number of days before the deadline: in the app, on the desktop and under the bell, which opens the project's obligations. Overdue obligations are marked on their own.
- Added: A Funding Coverage panel on the dashboard shows how much of the budget the active funding covers, in the budget's currency, for people who may read the budget.
- Changed: The Grants and Stakeholders pages follow project permissions, ask for confirmation before every deletion, say why a value was refused and restore the saved one, accept empty dates and amounts, and show dates in the interface language.
- Changed: The stakeholder matrix is a table you can read and use from the keyboard, with the suggested approach for each person. Engagement strategy, notes, contact details and donation restrictions can now be edited.
- Changed: Deleting a call also deletes its requirements and submissions, deleting a sponsor or a donor also deletes its commitments or donations, and deleting a project removes its grants and stakeholder records.
- Changed: Grant calls, obligations, reporting periods, stakeholders, sponsors, donors and partners travel in the workspace export and import.
- Changed: Funding coverage counts only funding in the budget's currency, and Analytics says how many sources in other currencies were left out.
- Changed: The user guide chapter on grants and stakeholders describes the new behaviour in all eight languages.
- Fixed: Projects created from the built-in templates now receive the template's phases and tasks.
- Fixed: Wrong values sent to grant and stakeholder records are refused with a clear message instead of failing.

## [0.2.16] - 2026-12-13

- Added: Budgets have three states. A draft changes freely; an approved budget is the one in force, with its planned figures locked while committed and forecast amounts still change; a superseded version stays readable. A project has one budget in force at a time.
- Added: Revise the budget in force with a new revision: it copies the lines, you change the plan, and approving it replaces the previous version and moves the recorded costs to the matching lines.
- Added: The history of a budget lists every change, from what to what, with approvals and replacements, the version and who made it.
- Added: Plan a budget line as a quantity times a unit cost; the planned amount follows.
- Added: A Rates tab in Finance sets hourly rates for the whole project or for one person, each over a period. Recorded time is priced with them, and Analytics compares the cost of recorded time with what the budget plans for personnel.
- Added: Analytics shows how much of the budget is still available, and a table of costs month by month for a period you choose, with categories, the cost of recorded time and totals.
- Changed: The Budget tab opens with a summary of planned, committed, spent and available amounts, says what the selected budget allows, and asks for confirmation before deleting a budget, a line or a funding source.
- Changed: Without permission to edit budgets, budgets, funding and rates are shown read only. The Costs tab offers only the lines of drafts and of the budget in force.
- Changed: Budgets with their versions, costs, funding and the project's rates travel in the workspace export and import.
- Changed: A currency must be a three-letter code, and a cost takes the currency of its line. Cancelled funding no longer counts towards coverage.
- Changed: The Dutch interface uses one word for budget lines throughout.
- Changed: The user guide explains budget states and revisions, the history, rates, the cost of recorded time and the costs report.
- Fixed: A new budget version no longer copies the spent amounts of the previous one, which counted the same costs twice.
- Fixed: Clearing Actual Hours in a task editor opened before time was recorded no longer stops the task from saving.

## [0.2.15] - 2026-12-13

- Added: One timer per person, kept when you change page or restart the app. Start it from the Time Tracking page or from a Kanban card; the top bar shows it running on every page.
- Added: Stopping the timer opens a window where you check the minutes, the day, the kind of work and a description, then save the time or discard it. Nothing is recorded until you choose, and a timer running for more than 12 hours is pointed out.
- Added: Every time entry has a kind of work: work, meeting, review, travel, training, support or other. The Time Tracking page shows the total for each kind and filters the list by kind.
- Added: Change a time entry in place, and delete it after a confirmation. You change your own entries; the project owner and administrators can also correct the entries of others.
- Added: Set a task's progress from 0 to 100% in the task editor, which also shows the hours of the estimate still left. The Gantt bar shows it, and dragging the handle at the end of its coloured part changes it. A completed task counts as 100%.
- Added: A Costs tab in Finance lists every cost of the project. Record a cost on a budget line, correct its amount, date, description or line, and delete it after a confirmation; the actual amounts of the lines follow.
- Changed: The time recorded on a task is its spent time: Actual Hours becomes their sum and can no longer be typed once time has been recorded.
- Changed: Time entries and progress travel in the workspace export and import. Deleting a task or a project also removes its time entries and finance records.
- Changed: The time heatmap in Analytics is built from your time entries. Analytics widgets say when their data could not be loaded, and durations read in hours and minutes in every language.
- Changed: The user guide explains the timer, the time entries, task progress and project costs.
- Fixed: Only the person concerned can start, stop or read their own timer and time heatmap.
- Removed: The rate card endpoint, which no screen used and which did not check who was calling.

## [0.2.14] - 2026-12-12

- Added: Group a project's tasks into versions. Give a version a name, a planned release date and a description, change them when plans move, release it when it is out and archive it when it is done. A version still planned can be deleted, and its tasks stay.
- Added: Put a task in a version from the task editor, or show the Kanban board with one column per version and drag cards between them.
- Added: The Calendar page has a Roadmap view that lists versions, milestones and iterations month by month, with how many tasks of each version are done.
- Added: Show the calendar and the roadmap for the current project or for every project you can read. Milestones carry a ◆ mark and version releases a dashed border, so they stand apart from tasks without relying on colour.
- Added: Set a reminder on a task with a date and time. When it comes due, LibrePM shows it once, as a system notification and a message in the window, and keeps it among your notifications. Your notification preferences for deadlines decide where it appears.
- Added: Turn off your calendar feed so that no link works, and turn it back on with a new link. The feed now includes the milestones of the projects you can read and leaves out archived tasks.
- Changed: Settings and Integrations show the same calendar feed card, with the last time a calendar read it. The link on the Integrations page now works.
- Changed: Calendar items keep a light background with a coloured bar, readable in both the light and the dark theme. A task due today is no longer shown as late.
- Changed: Versions travel in the workspace export and import, and a task's history shows when it moves to another version.
- Changed: The user guide explains the roadmap and versions, the calendar of all projects, task reminders and how to turn the calendar feed off.

## [0.2.13] - 2026-12-12

- Added: Plan work in iterations from the new Backlog and iterations view of the Kanban page. Give an iteration a name, a goal, dates and a capacity in hours, add tasks from the backlog, and see the committed hours against the capacity.
- Added: Start an iteration and close it when it ends. Closing keeps a summary of tasks committed, completed and sent back to the backlog and of the hours completed, and returns unfinished tasks to the backlog. The summary holds totals only, never figures per person. Each iteration has a retrospective to note what went well and what to change.
- Added: The Kanban board can show its columns by status, assignee, priority, iteration or type, split into rows by assignee, priority or type, and filtered by iteration. Dragging a card, or choosing Move to in its menu, changes that field of the task.
- Added: Set a WIP limit for each status of a project. The column header shows the count against the limit, and a column over its limit is marked in color and in words. The limit warns and blocks nothing.
- Added: Choose in Settings which status changes each task type allows. A type with no choices stays free; once set, the board, the editor and every other way of changing a task follow it.
- Added: Choose which task types a project offers. Tasks and summary tasks are always available, and existing tasks keep their type.
- Added: The task editor has an Iteration field, and a task's history shows when you move it into or out of an iteration.
- Changed: The status columns of the Kanban board follow the order of work: to do, in progress, blocked, done and archived.
- Changed: Iterations, WIP limits and project task types travel in the workspace export and import.
- Changed: The user guide explains the board options, WIP limits, the backlog and iterations, the workflow settings and the task types a project offers.

## [0.2.12] - 2026-12-12

- Added: Move or stretch a task's bar in the Gantt chart to change its dates. When you let go, the new dates are saved with the task's usual times of day and the tasks that follow it move too. If the change cannot be saved, a message appears and the bar goes back.
- Added: Each task has a scheduling mode. An automatic task moves after its predecessors to the first working day they allow, skipping weekends and holidays of the working calendar and keeping its length in working days. A manual task keeps the dates you set.
- Added: Add and remove a task's predecessors in the task editor, choosing the link type (finish to start, start to start, finish to finish or start to finish) and a lag in working days. A link that would make tasks wait for each other is refused.
- Added: The Gantt chart shades non-working days in the day and week views, and its legend explains them.
- Added: Compare the Gantt chart with a baseline: the approved dates appear as a thin line under each bar, and each task's summary shows how many days its finish has slipped.
- Added: Export the Gantt chart as a PNG image or as a landscape PDF page, named after the project and the date.
- Changed: Finish-to-finish and start-to-finish links now move the following task as well, and lags count in working days. A task is never pulled earlier when its predecessor moves back.
- Changed: Saving a task no longer recalculates a planned finish you have set after its start from its estimated effort. The effort sets the finish only when the task has none, or when it is not after the start.
- Changed: People who can only view a project see the Gantt chart with the read-only notice, without the buttons to add tasks, and its bars do not move.
- Fixed: Adding an item to a project's work breakdown failed with an error.

## [0.2.11] - 2026-12-12

- Added: The Team page has a "Roles and permissions" report that shows what each project role, catalog role or project member can do, area by area. Export the whole matrix to CSV or print the report on its own.
- Added: In Settings, switch the Planning, Finance, Grants and Portfolio modules on or off one by one. A module switched off leaves the menu, and Finance and Grants also keep their data closed until you switch them back on. Nothing is deleted.
- Added: People who can only view a project now see its tasks without the buttons that would change them, with a short notice in the Planner, table and Kanban.
- Changed: Roles shipped with LibrePM can no longer be changed or deleted. A custom role can be changed, and given to project members, only by the person who created it. It cannot be deleted while a member uses it.
- Changed: A project keeps a single owner: no second owner can be added or promoted.
- Changed: Choosing a workspace profile now applies its modules, and each profile says which modules it leaves out. Until you choose one, every module stays on.
- Changed: In the table view, the selected row is marked by a bar as well as its color, and focus no longer gets lost when the open task is deleted or the table empties.
- Changed: Tasks, assignments and review requests can be given only to people who can open the project, so their title never reaches anyone else.
- Fixed: Viewers could add, edit and delete notes. They now get read access only, as for tasks.
- Fixed: Members given the old "Owner", "Editor" or "Viewer" system role lost access even to reading the project. Those roles are no longer offered. Members who still have one keep the permissions of their project role, limited to reading for the old "Viewer" role.
- Fixed: Viewers and people outside a project could change task estimates, time entries, assignments, dependencies, risks, deliverables, objectives, the work breakdown, baselines and the charter, and import tasks from CSV. Outsiders could also read or export them. Changes now need edit access, and reading or exporting needs access to the project; viewers no longer see the CSV import.
- Fixed: Someone who could only view a project could still delete or rename the attachments they had uploaded earlier. Adding, changing and deleting files now needs edit access; viewers see the files without the upload and delete buttons.
- Fixed: Search, the notes feed, the workspace export, calendar feeds, notifications of new files, notes and mentions, your own workload, allocations, assignments and time entries, the sync conflict list and the change log kept by the server could show tasks and notes of projects the person could not otherwise read, such as an Auditor's projects or a project they had been removed from. They now show only what the person can open.
- Fixed: Another person could read or renew your calendar feed link. Only you can now.
- Fixed: Key results of another project's objectives could be read, changed or deleted by reaching them through an objective in a different project. Key results now open only through their own objective, and the work breakdown links only tasks of its own project.
- Fixed: The calendar subscription link in Integrations pointed to an address that did not exist. It now opens your calendar feed.
- Fixed: With sign-in enabled, members with a role such as Finance Manager could not do everything the report says their role allows. They now can.
- Fixed: Assigning a member a system role that does not exist is now refused.

## [0.2.10] - 2026-12-12

- Added: The Planner has a table view next to the list. Sort by any column, filter by type, status, priority, assignee, text or overdue tasks, group by status, type, priority or assignee, and choose the columns to show.
- Added: Save a combination of filters, sorting, grouping and columns as a private view of the project, and reopen or delete it later.
- Added: In the table view, a task opens in a detail panel beside the table, where you can change its status and priority. Drag the divider, or use the arrow keys on it, to resize the two sides; the width is remembered.
- Changed: After you edit, complete, delete or reorder a task in the Planner, the page updates in place instead of reloading, so the table keeps its filters and selection.
- Fixed: Priorities are shown with their translated names in the Planner, Kanban, Inbox and Calendar instead of internal names such as "MEDIUM".
- Fixed: Saved views can be created only for projects you can open, and a project's shared views are visible only to people who can open the project.

## [0.2.9] - 2026-12-12

- Added: LibrePM is now available in German, Spanish, French, Dutch, Polish and Portuguese (Portugal), as well as Italian and English, with the full user manual in every language. Each language is listed under its own name in Settings › Appearance › Language.
- Changed: Dates and amounts follow the language you choose instead of the operating system. In English, dates are shown day first (for example 05/03/2026).
- Changed: The manual opens in the language of the interface.
- Changed: On the sign-in screen, a language button with a globe opens the list of all languages, usable with the mouse or the keyboard.
- Fixed: "Open AssociaGo" now appears whenever AssociaGo is installed on Windows, macOS or Linux, including in a custom installation folder on Windows, and no longer appears after AssociaGo has been uninstalled.
- Fixed: A few labels stayed in English whatever the language, among them the checklist, the Gantt empty message and some delete confirmations.
- Fixed: Opening LibrePM could sometimes show "Database busy" on the first load after sign-in.
- Fixed: A project's overdue tasks are now counted the same way in the project list, the portfolio and the executive dashboard; archived tasks no longer count as overdue.

## [0.2.8] - 2026-12-12

- Changed: A new look for the whole app: a side menu that can be collapsed to icons (a drawer on narrow windows), a command bar with the page path and title, and page actions in a toolbar at the top of each page, with the less common ones in a "More actions" menu.
- Added: A "Find a function" button in the command bar opens the command palette, also with Ctrl+K or ⌘K.
- Added: Every project and task has a register code, such as LPM-2026-001, shown next to the page title, in the task editor and at the top of every PDF report.
- Added: The dashboard opens with the project dossier: register code, name and the project phases in order, each with its state written out. PDF reports show the same band of phases.
- Added: Kanban cards can be moved to another column from their menu, and Planner tasks can be moved up or down with buttons, without dragging.
- Added: Zoom from 25% to 200%, with keyboard shortcuts to zoom in, zoom out and reset.
- Changed: The manual is easier to read, with the list of chapters always in view and links to the previous and next chapter.
- Changed: The main window opens at 1280×720, or smaller to fit the screen, centred. The logo appears on a white tile, and the window icon shows in the taskbar.
- Changed: Accessibility improvements in both themes, toward the WCAG 2.2 AA guidelines: every control has a label, text and links have stronger contrast, scrollable areas can be reached with the keyboard, small buttons and switches are at least 24 pixels, and screen readers get the page language from the interface language.
- Changed: The sign-in password field accepts pasted passwords and tells password managers which field is which.
- Changed: The invitation to create your first project appears only when you have no projects yet.
- Added: Links such as librepm://open/project/… and librepm://open/task/… open LibrePM at that project or task, after sign-in if needed. Opening LibrePM a second time brings the open window to the front.
- Added: When AssociaGo is installed on the same computer, the side menu shows "Open AssociaGo".
- Added: A density setting under Settings › Appearance: compact (the default) shows more rows in tables and the Gantt chart, comfortable leaves more room.
- Fixed: The order of tasks set in the Planner is kept after restarting LibrePM, and new tasks go to the end of the list.

## [0.2.7] - 2026-12-11

- Added: Before updating your data to a new version, LibrePM saves a safety copy on its own and keeps the last five. If the copy cannot be made, the update does not start.
- Added: If an update fails, a window lets you restore the copy made before the update, open the log folder, export diagnostics without the personal data it can recognize, or quit. The data that failed to update is kept, not deleted.
- Added: A "Complete the data" page. When an update cannot be sure where some data belongs, it puts it in the most likely place and asks you to confirm or choose another project, one case at a time. The page appears under Tools only while cases are waiting, with their number next to it.
- Added: Sponsors and donors that the previous update placed in your oldest project, because nothing linked them to a project, are listed in "Complete the data" so you can confirm or move them.
- Changed: The actual amount of a budget line comes only from its recorded costs and can no longer be typed by hand.
- Changed: Budget lines, costs, commitments and donations accept only phases, deliverables and attachments of the same project.
- Fixed: Project members given a system role such as Lead or Admin can open status reviews, reports, forecasts, resources, messages and evidence packs again, as their role allows.
- Fixed: Moving to a shared MariaDB database checks every value first: attachment names that are too long are shortened automatically, and other values that would not fit are listed before anything is copied.

## [0.2.6] - 2026-12-11

- Added: The manual explains how to install and update LibrePM on Windows, macOS and Linux, including how to open the Windows and macOS packages, which are not digitally signed yet.
- Added: The manual explains what LibrePM protects on a shared database, and what it does not.
- Changed: The interface uses the Outfit typeface, bundled with the app.
- Changed: Hardware graphics acceleration is always off, for more reliable startup on every system.
- Changed: Italian interface labels and the Italian manual capitalize only the first word of a label or title, as Italian style requires.
- Changed: Budgets, costs, grants, stakeholders, sponsors, donors, phases, status reviews, evidence packs, reports and forecasts follow the project roles: people outside the project cannot see them, viewers can read but not change them, and an item of one project can no longer be reached through another project.
- Changed: Sponsors and donors belong to the project where they are registered. Existing ones move to the project they are already used in, or to the oldest project when they are not used anywhere yet, so none is lost.
- Changed: Recording or deleting a cost updates the actual amount of its budget line, and a budget approval records who approved it.
- Changed: The status review author is the person who saves it.
- Fixed: Global search in the command palette works when LibrePM uses a shared MariaDB database, and treats % and _ as plain characters.
- Fixed: Files with long names can be attached when LibrePM uses a shared MariaDB database. The full name stays visible.
- Fixed: Invalid amounts, dates, statuses or date ranges get a clear message instead of a generic error; a cost requires a description.

## [0.2.5] - 2026-12-11

- Added: Bug and Feature task types, next to Task and Milestone in the same editor. The API now rejects an unknown task type instead of turning it into a generic task.
- Added: "Relates to" and "Duplicates" links between tasks, shown on both tasks in the new Relations panel of the task editor.
- Added: The task History tab shows all activity with author and date: changed fields with old and new value, description edits, notes, relations and blockers.
- Fixed: In the task editor, tabs, the type field, the note field and icon-only buttons (send note, add checklist item or tag, remove file) now have names that screen readers can read; the subproject accent stays visible when a project is late; closing Project Detail while it saves no longer reopens it.

## [0.2.4] - 2026-12-11

- Added: Subprojects at any depth: create one from the parent project's menu, move it from Project Detail, with a check that prevents cycles; in the list each subproject follows its parent.
- Added: Project status (On track, At risk, Off track, Paused, Closed) and lifecycle stage (from Concept to Closing), shown on the card with text and icon; workspace export and import keep them.
- Fixed: "Delete" on the Projects page now really deletes the project instead of archiving it; the confirmation explains that subprojects stay and move to the top level.
- Fixed: A dialog's initial focus no longer moves the cursor away when you have already started typing in another field; the delete confirmation opens above Project Detail and Esc closes only the confirmation.
- Fixed: Members with read-only access can no longer archive or restore a project.
- Fixed: Dialog close buttons and card menus have accessible names; decorative icons are no longer read by screen readers; custom statuses in the Inbox are shown exactly as written.

## [0.2.3] - 2026-12-11

- Added: Task limits (such as title length) are defined once and apply the same way in the API and in the task editor.
- Added: Choose the initial status of tasks when creating a project from a template; an unknown status is rejected before anything is created.
- Fixed: Tasks without a priority, such as those created from templates, appear in the Planner again.
- Fixed: Estimate analytics include shared projects you can read, not only those you own.
- Fixed: A working exception day in the calendar uses the hours configured for that weekday.
- Fixed: Dialogs have accessible names, Tab stays inside the dialog and focus returns to the control that opened it; the task Title field has a label and its error is announced.
- Changed: Corner radii and animation timings aligned with the shared design of the suite.

## [0.2.2] - 2026-12-07

- Added: Choose SQLite or MariaDB from the desktop app with editable settings, a connection test that writes nothing, explicit setup of empty schemas and recovery before sign-in.
- Added: Switching database restarts the backend and tries to restore the previous connection if the new one fails; SQLite data is kept, nothing is copied automatically, and the password stays in memory or is encrypted by the system keyring.
- Added: Atomic merge of task title and description from project branches, with proposals, preview, conflicts, Owner/Admin confirmation and an immutable decision; older unverified branches are marked as such.
- Added: Privacy acknowledgement for the profile owner before the Team, Contacts and Stakeholder registers, available again on request; a new confirmation on every MariaDB save, also before sign-in.
- Added: Shared ODT privacy notice template, downloadable locally, with SHA-256 check and reproducible generation; the acknowledgement is separate from the signatures of registered people.
- Added: Monthly reminder to support LibrePM after sign-in, per profile and device, with a permanent entry point in the interface; PayPal amounts of 5, 10 (suggested), 25 and 50 EUR or a custom amount, in a dialog that can be closed and used from the keyboard, in Italian and English.
- Changed: The support reminder appears once after updating from a known version, and older profiles stay compatible.
- Changed: More readable splash screen; "Configure database" appears only on error, while normal configuration stays in Settings.
- Changed: Interface aligned with the suite design: light and dark tokens, local font, consistent geometry and controls, button contrast and keyboard navigation by groups.
- Changed: "Support LibrePM" pinned at the top of the right panel, above content that scrolls separately; reachable from the left bar when the panel is closed.
- Changed: Italian and English user guide rewritten in a professional tone across all chapters, without emoji, with three-sheet user templates (ODS as the main format, XLSX as an alternative); bulk import and guided recovery will come in a future version.
- Fixed: Note search is limited to your own notes, also in note content, skips deleted notes and matches special characters literally.
- Fixed: Task saving keeps your draft, retries task, checklist and attachments without duplicates, lets you fix validation errors and confirms only when everything is saved; tags, empty fields and local dates are kept correctly.
- Fixed: The attachment list updates only after the upload is confirmed; a failed upload can be discarded without losing other task changes or deleting files already received.
- Fixed: Private tags stay protected: new tasks use your own tags, shared tasks keep the tags they already have, and unknown tag IDs are rejected.
- Fixed: Editing from the Gantt uses the full task data, without losing fields or saving dates inferred from the chart; write permissions also apply to quick task actions.
- Fixed: The app's content security policy allows only the configured HTTPS API address, keeps TLS verification and blocks other origins.
- Fixed: Profile selection retries up to three times only when the database is briefly busy; other errors stay visible with Retry.
- Fixed: After a successful database restore the app reloads immediately, without timers that could discard changes you had just started.
- Fixed: Password and passphrase fields in Settings keep their text while the page refreshes or visibility changes, so encrypted backups work again.
- Fixed: While a message is being sent the composer is cleared and locked; on error the draft comes back and you can retry, and unconfirmed messages are never shown.
- Fixed: The first-project hint appears with the initial screen instead of showing up late while you open Settings.
- Fixed: Page titles and the side panel are kept when you return to pages already loaded.
- Fixed: Recovery before sign-in uses the saved language; controls keep their contrast while the theme changes, and privacy notices block navigation shortcuts.
- Fixed: You can switch back to SQLite even after incomplete MariaDB settings; the local profile drops remote credentials.
- Fixed: Database recovery in the splash screen announces errors, offers "Configure database" as the main action and uses the shared theme.
- Fixed: Global preferences work on MariaDB, so the profile list and last profile work on the shared database too.
- Fixed: The user guide reader cancels stale loads, shows the selected chapter, and its controls have accessible names.

## [0.2.1] - 2026-12-07

- Changed: Linux packages are AppImage, DEB and RPM; Snap is no longer provided.
- Added: Database, backend and network status in the navigation, in Italian and English, with recovery after the backend restarts.
- Fixed: The Resources page no longer reloads in a loop, and the selected project is kept.
- Changed: Removed unused parts of the interface.

## [0.2.0] - 2026-10-28

- Added: LibrePM becomes collaborative: notes, messages and files are shared between computers on a common MariaDB database.
- Added: Portable JSON export and import of the whole workspace, also on a shared MariaDB database; on MariaDB, .db file transfer is disabled with a notice.
- Added: Files attached to tasks and projects are shared between computers through the database, with a local cache, a 50 MB limit and a "New file" notification for project members.
- Added: Attachments panel in the task editor and "Project files" card on the Dashboard; notifications open the file or the note.
- Added: Project messages with history, paging, validation and OWNER/ADMIN/EDITOR/VIEWER permissions.
- Added: Administrative MariaDB setup with `--provision-mariadb`, TLS settings and an operations guide for a shared backend.
- Added: Configurable remote HTTPS API address, session credentials and CSRF protection.
- Added: Rendering errors are recovered locally without losing navigation.
- Fixed: Export and import work in both directions in the desktop app: .db database (with validation, backup and backend restart), encrypted backup with restore, JSON and CSV from Integrations, export from the profile menu.
- Fixed: Calendar, Dashboard, Analytics and the project menu read the real status and priority of tasks, so colors, overdue and completed counts are correct.
- Fixed: "Add member" in Resources used a role that did not exist.
- Fixed: Messages show the sender's name and are translated into Italian and English.
- Fixed: Italian titles of guide chapters 14–18; removed duplicate translations.
- Fixed: Gantt and Resources stay available with a personal profile; Settings are visible in the navigation.
- Fixed: The Gantt chart is rebuilt cleanly and its popups escape user content.
- Fixed: The signed-in identity always wins over request headers; requests for a different user are refused.
- Fixed: Denied permissions return HTTP 403.
- Fixed: Automatic sign-in uses the profile chosen on this computer before the last profile shared by the backend.
- Fixed: Deleting tasks, notes and projects works with concurrent edits; projects can be deleted through the API.
- Fixed: Note backlinks, diagnostics and PDF downloads, and editing OKR result values.
- Fixed: The backend respects `LIBREPM_DATA_PATH` and the data path system property.
- Fixed: Times are saved to the microsecond, so notes and messages written in the same second keep their order (SQLite and MariaDB).
- Fixed: Note backlinks and links are visible only to project members; only the author creates or removes links of their own note.
- Fixed: Setup wizard: stray dot on the "Close" button, profile cards with long names, language and logo overlap on small screens, double focus ring.
- Changed: Shared blue/teal design consistent with the LibrePM icon, light and dark themes, keyboard focus, responsive layout and reduced motion.
- Changed: Pages load on demand with an accessible fallback.
- Changed: Lighter logo image.
- Changed: Setup wizard aligned with the design, with entrance animations and step transitions that respect reduced motion.
- Changed: Italian and English user guide updated, with new chapters on Messages, Time tracking and Shared database.

## [0.1.7] - 2026-09-10

- Fixed: Clean upgrade from the old `librepm-desktop` 0.1.2 packages: the RPM package obsoletes `librepm-desktop < 0.1.6` and the DEB package conflicts with, replaces and provides the old name, so files in `/opt/LibrePM` no longer clash.
- Added: An RPM package is published with each release.

## [0.1.6] - 2026-08-30

- Maintenance release.

## [0.1.5] - 2026-08-30

- Added: Preparation for remote connections through MariaDB, with automatic schema creation and migration from the local SQLite database; not yet available in the desktop interface.
- Changed: The package is now named `librepm`, without the `-desktop` suffix.

## [0.1.2] - 2026-08-01

- First LibrePM release built with the current packaging pipeline.
