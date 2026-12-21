# Chapter 20: Time tracking

The **Time Tracking** page records the time spent on the project's tasks: with a timer while you work, or by hand afterwards.

Every entry is linked to a **task**. The sum of a task's entries is its spent time: it fills the task's **Actual Hours**, which you can no longer type by hand once time has been recorded (Chapter 3), and feeds the comparison with the estimate in Analytics (Chapter 11).

---

## Opening the page

Click **"Time Tracking"** in the sidebar.

The page works on the **active project**. If no project is selected you'll see the message *"Select a project to track time"*.

At the top you'll find two panels, **Timer** and **Manual Entry**; below them, the totals and the list of entries.

---

## The timer

Each person has **one timer at a time**. It keeps running when you change page and when you close and reopen the app, because it is kept on the server.

1. In the **Timer** panel choose the **Task** you are working on.
2. Click **"Start timer"**.

While it runs, the panel shows the task and the elapsed time, and the **top bar** shows a button with the clock and the task name, visible from every page.

You can also start it from the **Kanban** board: the **Start timer** button on a card starts the timer on that task and moves it to *In Progress* (Chapter 3). If a timer is already running on another task, LibrePM asks you to stop it first.

To start the timer you need permission to record time on the project. People who can only read the project see the timer switched off.

---

## Stopping the timer

Click **"Stop the timer"** in the panel, the button in the top bar or the card's button on the board. A window opens and **nothing is recorded until you choose**:

*   **Minutes**: the measured time, rounded to the minute (at least 1). You can correct it, from 1 minute to 24 hours.
*   **Day**: the day the time counts on, today by default.
*   **Kind of work**: Work, Meeting, Review, Travel, Training, Support or Other.
*   **Description (optional)**.

Then choose:

*   **"Save time"** records the entry and confirms it with *"Time saved"*.
*   **"Discard time"** stops the timer without recording anything.
*   **"Keep running"** closes the window and the timer goes on.

If the timer has been running for **more than 12 hours** the window says so: it is often a timer someone forgot. Check the minutes before saving.

---

## Manual entry

Forgot the timer? Fill in the **Manual Entry** panel:

1. Choose the **Task**.
2. Set the **Day** (today by default).
3. Type the **Minutes** (from 1 to 1,440, that is 24 hours).
4. Choose the **Kind of work**.
5. Optionally add a **Description (optional)**.
6. Click **"Add Entry"**.

If the task is missing or the duration is not valid, a notice tells you.

---

## Totals and list

*   **Total**: the time recorded on the project, in hours and minutes, followed by the total for each kind of work.
*   **Kind of work** filter: shows only the entries of one kind; the total follows the filter. **All** shows every entry again.

The list groups the entries **by day**, most recent first, with the day's total. Each row shows the task, the kind of work, who recorded it, the description and the duration; an icon tells timer entries from manual ones.

### Changing and deleting

*   The **pencil** opens the entry in place: change the day, minutes, kind or description and click **"Save Changes"** (or **"Cancel"**).
*   The **trash can** asks for confirmation (*"Delete this time entry?"*) before deleting: the time no longer counts in the task's spent time.

You can change or delete **your own entries**. The **owner** of the project, and whoever administers it with the Admin role, can also correct the entries of others. For everyone else the buttons do not appear.

---

## Next chapter

See Chapter 21: **Shared database and collaboration**.
