# Chapter 1: Introduction and sign-in

LibrePM manages projects, tasks, documents and planning data. This chapter covers sign-in, profiles and navigation.

The desktop profile uses local SQLite by default. Local features do not require Internet access; a shared database requires access to the configured network.

## Installing and updating

Download LibrePM only from the [official releases page](https://github.com/LorenzoElSalserito/LibrePM/releases). The Windows and macOS packages are not digitally signed yet, so the first time you open them the system warns that the publisher is unknown. This warning is expected.

**Windows**
1. Open the `librepm_v<version>.exe` file.
2. In **Windows protected your PC**, select **More info**.
3. Select **Run anyway** and complete the installation.

**macOS**
1. Open the `.dmg` file, drag LibrePM into **Applications**, then open the app.
2. When macOS says it cannot verify the developer, close the message and open **System Settings › Privacy & Security**.
3. Next to the message about LibrePM, select **Open Anyway** and confirm with your password.

Once is enough; after an update the warning may appear one more time. On macOS 15 and later, right-click › Open no longer works: use **Open Anyway**. The `.dmg` file is for Macs with Apple silicon (M1 or later); Intel Macs are not supported. If macOS says the app "is damaged and can't be opened", open **Terminal**, run `xattr -cr /Applications/LibrePM.app` and open the app again.

**Linux**
- AppImage: make the file executable (`chmod +x librepm_v<version>.AppImage`) and open it.
- Debian and Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora up to 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (the package is not signed, so without the option zypper stops to ask). From Fedora 45 the system refuses an unsigned package: install LibrePM from the [signed repository](https://lorenzoelsalserito.github.io/AppRelease/), which also brings the updates.

**Updating.** Install the new version over the existing one: your data and settings are kept.

## Starting the application

Open LibrePM from its installed shortcut. The application starts its Java backend and waits until it is available before showing the interface. A separate server does not need to be started for the desktop configuration. Closing the application stops the backend it started.

If startup fails, read the message on the startup screen. **Configura database** opens recovery before sign-in: correct MariaDB host, port and credentials, or select SQLite. Test the connection and apply the choice after confirmation to restart the backend. The native startup screen uses Italian labels; **Riprova** retries startup. Chapter 21 describes administrative configuration for a shared database.

> **Working in a team?** An administrator can connect several computers to the same shared database (MariaDB), so you and your colleagues see the same projects, notes and messages. Everything is explained in Chapter 21.

---

## Step 1: Who are you? (The Profile)

Everyone who uses LibrePM has a **Profile**, protected by a password.
The profile identifies the user in recorded activities and stores their preferences.

### Pick your language right away
In the top-right corner of the start screen there is the language button, with a globe and the code of the current language (for example **IT**). Click it to open the list of languages, each under its own name, and pick one before you even sign in. With the keyboard: Enter opens the list, the arrow keys move, a letter jumps to the language that starts with it, Esc closes.

### Creating your profile
On first launch there are no profiles yet, so LibrePM shows the **"Create your profile"** form straight away. (If other profiles already exist, click **"Create new profile"** below the list.)

1. **Username** *(required)*: a unique identifier of at least 3 characters (e.g. "mario.rossi").
2. **Display Name** *(required)*: how you want to be called (e.g. "Mario Rossi").
3. **Email** *(optional)*: if you enter one, it must be a valid address.
4. **Password** *(required)*: at least 8 characters, with at least one uppercase letter, one lowercase letter, one number and one special character (e.g. `!@#`). The eye button shows or hides what you type.
5. Optionally tick **"Automatically login on next startup"**.
6. Click **"Create profile and start"**.

If the username is already taken, LibrePM tells you below the field.

#### Choose your workspace (optional)
Right after creation, if more than one workspace profile is available, the **"Choose your workspace"** screen appears: click the profile that best matches how you work, or **"Skip for now"**. You can change it later in **Settings** → **Workspace Profile** (Chapter 13).

 **Done!** You're in.

### Signing in with an existing profile
If profiles already exist, you'll see the **"Select a profile"** screen:
1. Click your profile card (the last one used has the **"Last used"** badge).
2. Type your **Password** and click **"Login"** (or press Enter). **"Cancel"** closes the box.

### Forgot your password?
1. Select your profile and click **"Forgot password?"**.
2. In **"Confirm username"** type the profile's username again (it must match).
3. Enter **"New password"** and **"Confirm new password"** (same rules as when creating a profile).
4. Click **"Reset password"**: the password is changed and you are signed in directly.

### Automatic login
Below the profile list there is the **"Automatically login with last used profile"** checkbox. If it is ticked when you sign in, on the next startup LibrePM signs in with that profile on its own, **without asking for the password**: only use it on a personal computer. Automatic login is turned off when you use **Change Profile** or **Exit**.

### Deleting a profile
Every card has a **trash icon** (**"Delete profile"**). After you confirm, the profile is deleted: this cannot be undone.

> **Separate profiles:** create multiple profiles on the same computer to distinguish work and personal activities.

---

## Interface layout

The interface is organized into four areas.

### 1. The Sidebar (On the Left)
Use the sidebar to open application pages, organized into Overview, Projects, Planning, Collaboration, Governance, Tools and Help groups. Pages appear in this order:
*   **Dashboard**: The overview of your work (Chapter 5).
*   **Inbox**: Quick capture of tasks to sort into projects later (Chapter 3).
*   **Projects**: Project list and access to related data (Chapter 2).
*   **Charter**: Executive dashboard with project charter, OKRs, risks, deliverables and baselines (Chapter 8).
*   **Gallery**: Ready-made templates to start new projects quickly (Chapter 10).
*   **Planner**: Project task list (Chapter 3).
*   **Gantt**: A timeline with dependencies and milestones (Chapter 4).
*   **Kanban**: Cards to move between columns (Chapter 3).
*   **Calendar**: A calendar view of your tasks and events (Chapter 7).
*   **Resources**: Workloads and people allocation (Chapter 9).
*   **Time Tracking**: Timer and manual logging of worked time (Chapter 20).
*   **Messages**: The project's shared conversations (Chapter 19).
*   **Notes**: Markdown documents shared with project members (Chapter 5).
*   **Team**: Your projects' members and their roles (Chapter 6).
*   **Contacts**: Your network of other LibrePM users (Chapter 6).
*   **Finance**: Budgets, funding and costs (Chapter 14).
*   **Grants**: Funding calls and their obligations (Chapter 15).
*   **Stakeholders**: Stakeholder register and map (Chapter 15).
*   **Change Control**: Change requests, branches and decisions (Chapter 16).
*   **Portfolio**: Programs grouping several projects (Chapter 17).
*   **Analytics**: Charts and statistics about your productivity (Chapter 11).
*   **Integrations**: Calendar feed, data import/export (Chapter 12).
*   **Sync Conflicts**: Review of any synchronization conflicts (Chapter 21).
*   **Settings**: Appearance, security, backup and preferences (Chapter 13).
*   **Guides**: User manual in the interface language.

All items are always visible, whichever workspace profile you chose. The sidebar can be **collapsed** by clicking the arrow button at the bottom: only the icons remain (hover over one to read its name).

> **Last page:** LibrePM remembers the last page you opened and shows it again the next time you sign in.

### 2. The Top Bar (At the Top)
On the left you see the title of the current page. On the right:

*   **Page Actions**: Buttons that change depending on the page (e.g. "+ New Project", searches, filters).
*   **Notification Bell**: a red badge shows how many unread notifications you have (the count refreshes every 30 seconds). Click the bell to see your **unread** notifications, each with its reason, a sentence saying who did what, and the date and time:
    *   **Mention**: someone named you with **@** and your username in a note, a task comment or a wiki page.
    *   **Assignment**, **Reminder**, **New file**, **New comment**, **Reviews and approvals**, **Contacts**: the other notices of teamwork.
    *   **Followed item**: someone else changed a task, wiki page, document, budget or grant call you follow.
    *   **You are responsible**: the spending of a project you are responsible for reached the budget's alert threshold, or the whole plan.
    *   **Open** takes you to what the notification is about, in its project (for files: **Open files**). **Mark as read** and **Mark all as read** remove it from the list; **All notifications** opens the notification center.
*   **Notification center**: gathers all your notifications, read ones included, newest first. You can filter them by **reason**, by **project** and to **unread only**, mark them as unread again or delete them (after a confirmation). Notifications of projects you can no longer read do not appear.
*   **Follow**: the eye button on tasks, wiki pages, documents, budgets and grant calls. Whoever follows an item gets a notification when other people change it, as long as they can read it; the number next to it says how many people follow it.
*   **Mention**: in the note and wiki editors it opens the list of the project's people and adds **@username** to the text. On saving, only people named for the first time who can read that text get the notification.
*   **Panel ▸ / Panel ◂**: Shows or hides the information panel on the right.
*   **Profile Menu**: Your initials in a circle. Click it to open a menu with:
    *   Your name and username at the top.
    *   **Settings**: Opens the Settings page.
    *   **Info LibrePM**: A popup with version, website, copyright, license and the **"Donations"** button.
    *   **Open Data Folder**: Shows, in a notice, the path of the folder where LibrePM stores your data.
    *   **Export data (JSON)**: Quickly exports all projects of the profile to a JSON file, like **"Export JSON"** in Integrations (Chapter 12). For a full database backup use Settings (Chapter 13).
    *   **Change Profile**: Returns to the profile selection screen (with confirmation).
    *   **Exit**: Ends the session (with confirmation) and turns off automatic login.

### 3. The Workspace (In the Center)
The main area displays the selected page, such as project cards or the Planner list.

### 4. The Right Panel (Right Side)
**Support LibrePM** stays at the top of the right panel and opens the internal support window. Context information scrolls below the button without covering it. When the panel is hidden, the command remains available at the bottom of the left sidebar.

On the right side of the screen there's an **information panel** that adapts to the page you're on. It can show details about the selected item, statistics and tips. At the bottom it says whether the database, the service and the network are available. In a narrow window it starts closed and opens over the page.

You can show or hide it at any time with the **"Panel"** button in the top bar, or close it with **Esc**.

---

## Command Palette

LibrePM has a **Command Palette** — a quick search bar to move around and find things instantly.

### How to open it:
Press **Ctrl+K** (or **Cmd+K** on Mac). Press **Ctrl+K** again or **Esc** to close it.

### What you can do:
*   **With an empty field** you see the **Actions** (**New Project**, **New meeting** in the active project, **Log time**, **Export data**), the **Recent** items opened from the palette and **Go to…** for every page you have, **Notifications** included (pages of switched-off modules are not listed).
*   **Typing** filters actions and pages; the first action becomes **Create the task “text”**: press **Enter** and the task is created in the active project and opens in the Planner. From 2 characters on LibrePM also searches **tasks, notes, wiki pages, documents, meetings, grant calls and stakeholders**, only where your role can read them; choose a result to open it in its project.
*   When the search finds tasks, the first three also appear among the actions as **Assign to me: …**: choose it to take the task (if your role can change it).
*   Use the **arrows** to move through the list and **Enter** to choose; **Tab** moves between the field and the list of results, **Esc** closes and puts the focus back where it was.

---

## Keyboard Shortcuts

| Shortcut | What it does |
|----------|--------------|
| **Ctrl+K** | Opens/closes the Command Palette |
| **Ctrl+N** | Goes to the **Planner** |
| **Ctrl+Shift+N** | Goes to **Notes** |
| **Ctrl+L** | Locks the session: goes straight back to profile selection (no confirmation) and turns off automatic login |
| **Esc** | Closes the right panel, the Command Palette or the open dialog |

On Mac use **Cmd** instead of **Ctrl**.

---

## Step 4: Light and Dark (Themes)

LibrePM supports two visual themes:
*   **Light**: Clean and bright, ideal for daytime work.
*   **Dark**: Easy on the eyes, perfect for late-night sessions (it's the default theme).

You can switch themes in **Settings** → **Appearance** → **Theme**. The preview is immediate; remember to save (Chapter 13).

---

## Step 5: Your Language

LibrePM is available in Italian, English, German, Spanish, French, Dutch, Polish and Portuguese. Choose the language in **Settings** → **Appearance** → **Language**; on the start screen, use the language button in the top-right corner.

> **Note:** In the **Guides** page you can choose the manual's language with a dedicated selector, independently of the interface language.

---

## Supporting LibrePM

On the first opening after sign-in each calendar month, the app displays a project support prompt. This also applies to automatic sign-in and is separate for each profile on this device. Dismiss the prompt with **Continue working**, the close button, **Esc**, or a click outside the window. There is no setting to disable future monthly prompts.

The **Support LibrePM** button in the sidebar opens the window at any time, including when navigation is collapsed. Chapter 13 describes the amounts and payment method. Contributions are voluntary and confirmed on PayPal; the app does not initiate automatic payments.

## Next chapter

See Chapter 2: **Projects**.
