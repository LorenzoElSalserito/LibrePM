# Chapter 14: Project finance

The **Finance** page plans what a project will spend, records what it spends and shows where it stands: budgets with their versions, funding, costs, hourly rates and analytics.

---

## Which project are you working on?

The **Finance** page has no selector of its own: it always shows the **active project**, i.e. the one chosen with the project selector in Planner, Kanban, Gantt or Charter, or by opening a project from the **Projects** page. At startup the active project is the first one in the list.

If there is no project, the page shows the message *"Select a project"*.

At the top you'll find five tabs: **Budget**, **Funding**, **Costs**, **Rates** and **Analytics**.

Who sees the project reads every tab. Changing budgets, funding and rates needs the permission to edit budgets; recording costs needs the permission to manage costs (see Chapter 6 for roles and permissions). Without them, nothing can be changed and the buttons are not shown.

---

## Budget Tab

### States of a budget
A budget goes through three states, shown next to its name and in the **Budget** list:

| State | What it means |
|-------|---------------|
| **Draft** | Everything can change: name, lines, quantities and amounts. A draft can be deleted. |
| **Approved** | The budget in force. Planned figures are locked; committed and forecast amounts still change, and costs are recorded on its lines. A project has one approved budget at a time. |
| **Superseded** | An earlier version replaced by a revision. It stays readable and changes nothing. |

A short note under the name says what the selected budget allows.

### Creating a budget
1. Click **"New Budget"**.
2. LibrePM creates a draft named "Budget" and selects it. Click the name to rename it.

The **Budget** list lists all the project's budgets as *name · version · state*. Pick one to see its figures and lines.

### The summary
Above the lines four figures sum up the selected budget:

*   **Planned**: the sum of the planned amounts.
*   **Committed**: what is already committed (orders, contracts).
*   **Spent**: the costs recorded on its lines.
*   **Available**: planned minus spent minus committed. It turns red when it goes below zero.

### Alert threshold
Below the summary, **Alert threshold (%)** sets when the person responsible for the project is warned: 80% unless you choose another whole number from 1 to 100. When the costs recorded on the budget reach that share of the planned total, and again when they reach 100%, the project owner receives a notification with the reason **You are responsible**, once for each; if spending falls back below, the warning is ready again. The threshold can be changed on every budget that has not been superseded, is kept by revisions and travels with exports. Only roles that can change the budget can save it; the notification can be switched off in the notification preferences.

### Budget lines
In a draft, click **"Add Line"** to insert a row named "New budget line" in the **Miscellaneous** category. Cells are edited in place:

| Column | What it holds |
|--------|---------------|
| **Name** | The line name |
| **Category** | Personnel, Suppliers, Software, Travel, Events, Equipment, Overhead, Miscellaneous |
| **Quantity** and **Unit cost** | Optional: for example 12 days at 50.00. When both are filled, the planned amount is their product and cannot be typed. |
| **Planned** | The budgeted amount |
| **Committed** | The amount already committed |
| **Actual** | The sum of the costs recorded in the **Costs** tab, read only |
| **Forecast** | Your estimate at completion |

Text and amounts are saved when you leave the cell; the category is saved as soon as you pick it. The **trash icon** at the end of the row asks for confirmation (*"Delete this line?"*): the line goes with the costs recorded on it. The **Total** row sums the amount columns.

### Approving a budget
In a draft click **"Approve"** and confirm. The budget comes into force and its planned figures are locked. If another budget is already in force, LibrePM refuses: change the budget in force with a revision instead.

### Revising the budget in force
To change the plan of an approved budget:

1. Select it and click **"New revision"**. LibrePM creates a draft with the next version number and a copy of every line, with no costs.
2. Change the plan of the revision: amounts, quantities, new lines. The lines copied from the budget in force cannot be deleted if costs or funding are recorded on them: set their planned amount to zero instead.
3. Click **"Approve"**. The revision comes into force, the previous version becomes **Superseded** and the costs recorded on it move to the matching lines of the revision.

Only one revision at a time can be open for a budget in force. If, while the revision is open, a cost is recorded on a line of the budget in force that the revision no longer has, approving is refused: move that cost to another line first.

### History
**"History"** opens the record of what changed in the selected budget and in the versions it revises, most recent first: lines added and deleted, each value changed (from what, to what), approvals and replacements, with date, version and who did it.

### Deleting a budget
**"Delete budget"** is shown only for drafts. It asks for confirmation and removes the draft with its lines.

---

## Funding Tab

Click **"Add Funding Source"** to create a row "New funding source" of type **Internal**. Every cell is edited in place:

| Column | What it holds |
|--------|---------------|
| **Name** | The source name |
| **Type** | Internal, Grant, Sponsor, Donation, Co-Funding |
| **Total Amount** | The amount made available |
| **Currency** | Currency code (default EUR) |
| **Status** | Active, Pending, Exhausted, Cancelled |
| **Contact Name** / **Contact Email** | Your contact at the funder |
| **Restricted** | Tick it if the funds come with a usage restriction |

When you tick **Restricted**, a *"Restriction description..."* field appears below the row to describe the restriction.

The **trash icon** asks for confirmation (*"Delete this funding source?"*). With no sources you'll see *"No funding sources"*. Cancelled sources do not count towards coverage.

---

## Costs Tab

The **Costs** tab is the log of individual expenses.

1. In **Record a cost** choose the **Budget line**, the **Date** (today by default), the **Amount** and a **Description**.
2. Click **"Record"**: the cost appears in the list and adds to the actual amount of the line.

Only the lines of drafts and of the budget in force are offered: superseded versions take no new costs. The cost takes the currency of its line.

*   The **pencil** opens the cost in place: correct the amount, the date, the description or move it to another line; the actual amounts of both lines follow. Click **"Save Changes"** (or **"Cancel"**).
*   The **trash can** asks for confirmation (*"Delete this cost?"*) and removes the amount from the actual amount of its line.

Costs need a budget line: if the project has none, the tab invites you to add one in the **Budget** tab first.

---

## Rates Tab

Hourly rates turn the time recorded on the project (Chapter 3 and the **Time tracking** page) into a cost.

1. In **Add a rate** choose who it **Applies to**: **Whole project**, or one person among the owner and the members.
2. Fill in the **Hourly rate**, **Valid from** and, if the rate ends, **Valid until**. Leave the last day empty for a rate still in use.
3. Click **"Add"**.

Each hour recorded is priced at the person's rate on that day; if the person has none, at the project's rate. Periods of the same rate cannot overlap: close the old one (set its last day) before adding the next. The **pencil** changes a rate, the **trash can** deletes it after confirmation.

---

## Analytics Tab

If the project has no budget yet, the tab shows *"Create a budget to see analytics"* and only the report by period.

Otherwise the analytics are based on the budget in force; if there is none, on the draft with the highest version. You'll find:

*   **The budget figures**: planned, committed, spent, available and forecast, with the **Burn Rate** bar (spent over planned: green below the alert threshold, yellow from the threshold, red from 100%).
*   **Cost of recorded time**: the hours recorded, their cost at the project's rates and what the budget plans for personnel. Hours without a rate are counted apart, with a reminder to add one in **Rates**.
*   **Funding Coverage**: the funding of the project, how much of the planned total it covers, and the **Gap** in red when something is missing.
*   **Actual by Category**: the costs grouped by category.
*   **Costs by period**: choose **From** and **To** (the current year by default; at most five years) and click **"Show"**. The table lists, month by month, the costs by category, the cost of recorded time and the total, with the totals of the period at the bottom.

---

## Export and import

The **"Export JSON"** file (Chapter 12) carries budgets with their versions and lines, costs, funding and the project's hourly rates. Rates of single people are not exported, since the people may not exist where the file is imported.

---

## Getting Started

1. Choose the active project (for example from the Planner selector).
2. Go to the **Finance** page → **Budget** tab → **"New Budget"**.
3. Add lines with **"Add Line"** and fill in the planned amounts, or quantity and unit cost.
4. Click **"Approve"** when the plan is agreed.
5. In the **Funding** tab, record who funds the project; in the **Rates** tab, set the hourly rate.
6. As you spend, record each expense in the **Costs** tab and update the **Committed** and **Forecast** columns.
7. When the plan has to change, create a **revision** and approve it.
8. Check the **Analytics** tab for burn rate, the cost of recorded time, coverage and the costs of a period.

---

## Next chapter

See Chapter 15: **Grants and stakeholders**.
