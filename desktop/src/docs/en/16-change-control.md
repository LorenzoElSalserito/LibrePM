# Chapter 16: Change control and branches

The **Change Control** page contains change requests, scenario branches and the decision log.

It works on the **active project** (chosen with the project selector in Planner, Kanban, Gantt or Charter, or by opening a project from **Projects**). Without projects it shows *"Select a project"*.

At the top you'll find three tabs: **Change Requests**, **Branches** and **Decision Log**.

> **Warning:** Deleting editable requests and decisions is immediate. Removing proposals and deleting branches requires confirmation. Merge records are protected.

---

## Change Requests

On the left is the list of requests; on the right, the form of the selected request.

### Creating a request
1. Click **"New"**.
2. LibrePM creates a "New change request" as a **Draft**, in your name, and opens it on the right.
3. Fill in title, priority, scope, description, motivation and expected impact. Text fields are saved when you leave them; priority and scope as soon as you choose them.

### The path of a request

The **Status** menu only shows the steps you can take from there:

*   **Draft** → **Submitted**: whoever writes the request submits it. From **Submitted** they can return it to **Draft** to withdraw it.
*   **In Review**, **Approved** and **Rejected** are decided by whoever manages the project, that is the owner or an administrator. An approval is reopened by moving it back to **In Review**. Moving a request out of **In Review** or **Approved** is also only for whoever manages the project.
*   **Implemented** is never chosen by hand: it comes when a branch linked to the request is merged.

An approved, rejected or implemented request is a record: its content is read only. Only drafts and rejected requests with no linked branches or decisions can be deleted.

Below the form you find **Linked branches** and **Linked decisions**: click a branch to open its preview.

---

## Branches

A branch collects proposals without copying tasks. **New Branch** creates an active scenario. The selectable statuses are Active, Approved, Rejected and Archived: **Merged** is set only by a successful merge. The branch card shows the linked request and its status.

### Proposing changes

1. Open **Preview and merge** on the branch.
2. For a task: choose it and change its title, description, planned start and finish, deadline or estimate in hours, then press **Save proposal**. An empty description proposes removing it. The original task stays unchanged.
3. For the budget, if you can see it: in **Propose budget changes** choose a line and enter the new planned amount. Lines computed from quantity and unit cost are changed in a budget revision, not here.
4. Check the **Initial value**, **Proposed value**, **Current value** table. **Refresh preview** reads the current data again.
5. If a conflict appears, remove the proposal (with confirmation) and create it again on the updated values. No data is overwritten to resolve a conflict.
6. For lines of a budget in force with a revision in progress, the starting value is the revision's, where the amount will go. If the budget is replaced, or the line disappears or becomes computed in the revision, the proposal is flagged and the branch cannot be merged while it stays.

### Impact and baseline

The **Impact** section says what would change: the project end (the latest planned finish or deadline), the estimated hours and, for whoever can see the budget, the planned total of each budget involved. With **Compare with a baseline** you see, for each proposed task, its finish in the baseline, the proposed finish and the variance in days. The comparison writes nothing.

### Proposing the merge

**Propose the merge** creates the linked request, if the branch has none, with the schedule impact already written, and submits it. Each change request covers one branch. Budget totals stay out of that text, because every project member can read the request. From then on the proposals are locked: to change them, the request must go back to **Draft**. This way whoever approves sees exactly what will be applied.

### Merging the changes

As owner or administrator, press **Merge changes** on an active or approved branch and confirm. Save or discard any drafts first.

*   If the branch has a linked request, it must be **Approved**; after the merge it becomes **Implemented**.
*   Budget lines also need permission to change the budget. A draft budget takes the new amount at once. A budget in force does not change: the amount goes into its draft revision, which LibrePM creates if needed and which is then approved from the Finance module. A superseded budget takes no proposals.
*   If dates or estimates change, LibrePM recalculates the project plan.

The server checks every proposal again: if one fails, none is applied. Creating or deleting tasks, attachments and other fields stay outside the merge.

After success, the branch and its decisions become read only. **Verified merge** marks the merge recorded by the server; **Unverified history** marks an old status that does not prove the changes were applied. Unsupported proposals remain viewable. A branch with proposals or decisions cannot be deleted.

---

## Decision Log

Keeps track of decisions taken in the project, with their date.

1. Click **"Add"**: LibrePM creates a "New decision" in your name, dated today.
2. On each entry you can write the **title** (first line), the **Decision** and the **Rationale**.
3. Text is saved when you leave the field.

To the right of each entry you see the request and branch the decision is linked to, its date and the **bin icon** to delete it.

Decisions linked to a merged branch and the server's merge record are read only, with initial and final values preserved.

---

## Next chapter

See Chapter 17: **Portfolio and programmes**.
