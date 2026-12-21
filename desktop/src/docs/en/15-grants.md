# Chapter 15: Grants and stakeholders

The **Grants** and **Stakeholders** pages cover funding, requirements, obligations and the people involved in a project.

Like the Finance page, both work on the **active project** (chosen with the project selector in Planner, Kanban, Gantt or Charter, or by opening a project from **Projects**). Without projects they show *"Select a project"*.

Who may change what depends on the role in the project: a viewer reads everything, while fields, add forms and delete buttons appear only to people allowed to change grants or stakeholders. Every deletion asks for confirmation first, and when the server refuses a value (a wrong date range, an unknown currency, a negative amount) the field goes back to the saved value and a message says why.

---

## The Grants page

At the top you'll find three tabs: **Calls**, **Obligations** and **Reporting**.

### Calls

On the left is the **Grant Calls** list: each call shows its title, a status chip, the funder and the deadline. To add one, type its title in the field above the list and press **Add**. Choose a call to open its details on the right.

#### Call details

The **Call details** form holds:

*   **Title** (required) and **Status**: Identified, Evaluating, Preparing, Submitted, Awarded, Rejected, Closed.
*   **Funder** and **Funder's call code**.
*   **Deadline**, and the **Start Date** and **End Date** of the funded activity.
*   **Budget available**, **Awarded amount** and **Co-financing**, with the **Currency**.
*   **Call page**, **Description** and **Notes**.

Change the fields you need, then press **Save Changes**; **Undo changes** brings back the saved values. Emptying a date or an amount removes it. The end cannot come before the start.

**Delete**, at the top right of the details, removes the call together with its requirements and submissions, after confirmation.

#### Eligibility

The **Eligibility** checklist lists what the call asks for. Add a requirement with **New requirement**; for each one you can:

*   tick it when it is met;
*   change its text and its type (Eligibility, Document, Budget, Partner, Technical);
*   mark it **Mandatory** or optional;
*   write the **Evidence** that proves it (a document, a reference);
*   delete it.

The chip next to the title gives the verdict: **Eligible** when every mandatory requirement is met, otherwise how many mandatory requirements are still missing. Optional requirements never block a submission.

#### Submissions

A submission starts as a **draft**: write a note in **Notes for a new draft** and press **New draft**. A draft can be deleted, or sent with **Send** once the call is eligible. Sending records who sent it and when, and moves the call to *Submitted* if it was still being identified, evaluated or prepared.

A sent submission stays on record: it can only be **withdrawn**, after confirmation, and a withdrawn submission no longer changes.

#### Project of the call

When a call is **Awarded**, the **Project of the call** panel appears. Choose the **Project name** and, if you like, a **Template**, then press **Start project**. The new project receives:

*   the call, already awarded, with its requirements;
*   the awarded amount as a grant in its funding, and the co-financing when there is one.

A call starts one project only: afterwards the panel shows **Open project**, which takes you to the dashboard of that project. Starting it again, even from another device, opens the same project instead of making a second one.

When the call comes from AssociaGo, a note under the title names the application it comes from.

### Obligations

Here you record what the project owes its funders: reports, publicity, audits. Type a title in **New obligation**, pick a **Deadline** if there is one and press **Add**. In the table you can change:

*   **Title** and **Type**: Contractual, Grant, Regulatory, Reporting.
*   **Deadline**: emptying it removes the deadline.
*   **Remind days before**: how many days ahead the reminder arrives (from 0 to 365).
*   **Responsible**: a person of the project; when nobody is chosen, the **Project owner** answers for it.
*   **Status**: Pending, In Progress, Completed.

An obligation past its deadline and not completed shows the **Overdue** chip on its own: you don't set it by hand.

#### Reminders

From the given number of days before the deadline, the person responsible (or the project owner) receives a reminder once for each deadline: a message in the app, a desktop notification if enabled in the notification preferences, and an entry under the bell. **Open** in the bell takes you straight to the obligations of the project. Changing the deadline or the reminder days arms the reminder again.

### Reporting

The **Reporting Periods** table lists the periods you report on. Fill in **New period**, **From**, **To** and, if you know it, **Report due**, then press **Add**. Every field of a period stays editable in its row: name, dates, report due date (which can be emptied) and **Status**: Upcoming, Open, Submitted, Accepted.

---

## The Stakeholders page

At the top you'll find four tabs: **Stakeholder Map**, **Sponsors**, **Donors** and **Partners**. Fields are saved when you leave them, lists and boxes as soon as you change them.

### Stakeholder Map

#### The matrix

The **Influence / Interest Matrix** is a table: rows are influence levels (Critical, High, Medium, Low), columns are interest levels (Low, Medium, High). Each cell lists by name the stakeholders who sit in it. Choosing a name, with the mouse or with Tab and Enter, moves to that person's row in the register.

The cell colours follow the four usual approaches, named in the legend below the matrix and in the **Approach** column of the register:

*   **Manage Closely**: high or critical influence, high interest.
*   **Keep Satisfied**: high or critical influence, lower interest.
*   **Keep Informed**: lower influence, high interest.
*   **Monitor**: everyone else.

#### The register

Type a name in **New stakeholder** and press **Add**. Columns: **Name**, **Organization**, **Role**, **Influence**, **Interest**, **Approach** and **Channel** (Email, Phone, Meeting, Portal). Changing influence or interest moves the person in the matrix. The arrow at the end of the row opens the **Engagement strategy** and the **Notes**.

### Sponsors

Type a name in **New sponsor** and press **Add**. Each sponsor has a card with **Name**, **Type** (Corporate, Individual, Foundation, Government, Other), **Organization**, **Contact**, **Email** and **Notes**.

Under **Commitments**, **Add commitment** records what the sponsor promised: **Description**, **Amount**, **Currency**, **Status** (Proposed, Agreed, Active, Completed, Withdrawn) and **Agreement Date**. Deleting a sponsor also deletes its commitments.

### Donors

Type a name in **New donor** and press **Add**. Each donor has a card with **Name**, **Type**, **Organization**, **Phone**, **Email** and **Notes**.

Under **Donations**, **Add donation** records a gift: **Date**, **Amount**, **Currency**, **Restricted** for earmarked funds, the **Restriction** itself and **Notes**. Deleting a donor also deletes its donations.

#### Supporters shared with other projects

A sponsor or donor registered by another project, but linked to this one by a commitment or a donation, appears with a note: its card only reads here, while its commitments or donations to this project still change. Such a supporter can be deleted only from the project that registered it, and only when it has nothing left in other projects.

### Partners

The **Partner Organisations** table is for consortium projects. Type a name in **New partner** and press **Add**. Columns: **Name**, **Country**, **Role** (Coordinator, Partner, Associate, Subcontractor), **Contact**, **Email**, **Budget Share** and **Notes**.

---

## On the dashboard

The **Funding Coverage** panel of the dashboard shows how much of the budget the active funding covers, in the budget's currency, with the gap still open. Funding in other currencies is not converted: the panel says how many sources it left out. **Open funding** takes you to the Funding tab of the Finance page. The panel appears only to people who may read the budget.

## In exports

Calls with their requirements and submissions, obligations, reporting periods, stakeholders, partners, sponsors with their commitments and donors with their donations travel with the project in the workspace export and come back with the import. Obligations come back without their responsible person and links, which belong to the original workspace.

---

## Next chapter

See Chapter 16: **Change control and branches**.
