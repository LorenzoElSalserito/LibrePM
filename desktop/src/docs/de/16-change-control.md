# Kapitel 16: Änderungssteuerung und Zweige

Die Seite **Änderungssteuerung** enthält Änderungsanträge, Szenario-Zweige und das Entscheidungsprotokoll.

Sie arbeitet mit dem **aktiven Projekt** (gewählt mit der Projektauswahl im Planner, im Kanban, im Gantt-Diagramm oder im Projektauftrag oder durch Öffnen eines Projekts unter **Projekte**). Ohne Projekte zeigt sie *„Projekt auswählen“*.

Oben finden Sie drei Registerkarten: **Änderungsanträge**, **Zweige** und **Entscheidungsprotokoll**.

> **Achtung:** Bearbeitbare Anträge und Entscheidungen werden sofort gelöscht. Das Entfernen von Vorschlägen und das Löschen von Zweigen erfordert eine Bestätigung. Aufzeichnungen über Zusammenführungen sind geschützt.

---

## Änderungsanträge

Links steht die Liste der Anträge, rechts das Formular des ausgewählten Antrags.

### Einen Antrag anlegen
1. Klicken Sie auf **"Neu"**.
2. LibrePM legt einen „Neuen Änderungsantrag“ als **Entwurf** in Ihrem Namen an und öffnet ihn rechts.
3. Füllen Sie Titel, Priorität, Umfang, Beschreibung, Begründung und erwartete Auswirkung aus. Textfelder werden beim Verlassen gespeichert, Priorität und Umfang sofort bei der Auswahl.

### Der Weg eines Antrags

Das Menü **Status** zeigt nur die Schritte, die Sie von dort aus gehen können:

*   **Entwurf** → **Eingereicht**: Wer den Antrag schreibt, reicht ihn ein. Aus **Eingereicht** kann er ihn auf **Entwurf** zurücksetzen, um ihn zurückzuziehen.
*   Über **In Prüfung**, **Genehmigt** und **Abgelehnt** entscheidet, wer das Projekt leitet, also der Eigentümer oder ein Administrator. Eine Genehmigung wird wieder geöffnet, indem man sie auf **In Prüfung** zurücksetzt. Auch einen Antrag aus **In Prüfung** oder **Genehmigt** herausnehmen kann nur, wer das Projekt leitet.
*   **Umgesetzt** wählt man nie von Hand: Der Status entsteht, wenn ein mit dem Antrag verknüpfter Zweig zusammengeführt wird.

Ein genehmigter, abgelehnter oder umgesetzter Antrag ist ein Nachweis: Sein Inhalt ist schreibgeschützt. Löschen lassen sich nur Entwürfe und abgelehnte Anträge ohne verknüpfte Zweige oder Entscheidungen.

Unter dem Formular finden Sie **Verknüpfte Zweige** und **Verknüpfte Entscheidungen**: Klicken Sie auf einen Zweig, um seine Vorschau zu öffnen.

---

## Zweige

Ein Zweig sammelt Vorschläge, ohne Aufgaben zu kopieren. **Neuer Zweig** legt ein aktives Szenario an. Wählbar sind Aktiv, Genehmigt, Abgelehnt und Archiviert: **Zusammengeführt** setzt nur eine erfolgreiche Zusammenführung. Die Karte des Zweigs zeigt den verknüpften Antrag und seinen Status.

### Änderungen vorschlagen

1. Öffnen Sie **Vorschau und zusammenführen** am Zweig.
2. Für eine Aufgabe: Wählen Sie sie aus und ändern Sie Titel, Beschreibung, geplanten Beginn und geplantes Ende, Frist oder Schätzung in Stunden, dann drücken Sie **Vorschlag speichern**. Eine leere Beschreibung schlägt vor, sie zu entfernen. Die ursprüngliche Aufgabe bleibt unverändert.
3. Für das Budget, sofern Sie es sehen dürfen: Wählen Sie unter **Budgetänderungen vorschlagen** eine Position und geben Sie den neuen geplanten Betrag ein. Aus Menge und Stückkosten berechnete Positionen ändern Sie in einer Budgetrevision, nicht hier.
4. Prüfen Sie die Tabelle **Ursprünglicher Wert**, **Vorgeschlagener Wert**, **Aktueller Wert**. **Vorschau aktualisieren** liest die aktuellen Daten neu.
5. Bei einem Konflikt entfernen Sie den Vorschlag mit Bestätigung und legen ihn auf den aktuellen Werten neu an. Um einen Konflikt zu lösen, werden keine Daten überschrieben.
6. Bei Positionen eines geltenden Budgets mit laufender Revision ist der Ausgangswert der Wert der Revision, in die der Betrag geschrieben wird. Wird das Budget ersetzt oder verschwindet die Position in der Revision oder wird dort berechnet, wird der Vorschlag markiert, und der Zweig lässt sich nicht zusammenführen, solange er bleibt.

### Auswirkung und Baseline

Der Bereich **Auswirkung** zeigt, was sich ändern würde: das Projektende (das späteste geplante Ende oder die späteste Frist), die geschätzten Stunden und, für alle mit Budgeteinsicht, die geplante Summe jedes betroffenen Budgets. Mit **Mit einer Baseline vergleichen** sehen Sie für jede vorgeschlagene Aufgabe das Ende laut Baseline, das vorgeschlagene Ende und die Abweichung in Tagen. Der Vergleich schreibt nichts.

### Die Zusammenführung vorschlagen

**Zusammenführung vorschlagen** legt den verknüpften Antrag an, falls der Zweig noch keinen hat, schreibt die Auswirkung auf die Planung hinein und reicht ihn ein. Ein Antrag deckt genau einen Zweig ab. Budgetsummen bleiben aus diesem Text heraus, weil alle Projektmitglieder den Antrag lesen können. Danach sind die Vorschläge gesperrt: Um sie zu ändern, muss der Antrag zurück auf **Entwurf**. So sieht, wer genehmigt, genau das, was angewendet wird.

### Änderungen zusammenführen

Als Eigentümer oder Administrator drücken Sie **Änderungen zusammenführen** an einem aktiven oder genehmigten Zweig und bestätigen. Speichern oder verwerfen Sie vorher offene Entwürfe.

*   Hat der Zweig einen verknüpften Antrag, muss er **Genehmigt** sein; nach der Zusammenführung wird er **Umgesetzt**.
*   Für Budgetpositionen brauchen Sie zusätzlich die Berechtigung, das Budget zu ändern. Ein Budget im Entwurf übernimmt den neuen Betrag sofort. Ein gültiges Budget bleibt unverändert: Der Betrag kommt in seine Revision im Entwurf, die LibrePM bei Bedarf anlegt und die anschließend im Modul Finanzen genehmigt wird. Ein ersetztes Budget nimmt keine Vorschläge an.
*   Ändern sich Termine oder Schätzungen, berechnet LibrePM den Projektplan neu.

Der Server prüft alle Vorschläge erneut: Scheitert einer, wird keiner angewendet. Anlegen oder Löschen von Aufgaben, Anhänge und andere Felder bleiben außerhalb der Zusammenführung.

Nach dem Erfolg werden der Zweig und seine Entscheidungen schreibgeschützt. **Geprüfte Zusammenführung** kennzeichnet die vom Server erfasste Zusammenführung; **Ungeprüfter Verlauf** kennzeichnet einen alten Status, der die Anwendung der Änderungen nicht belegt. Nicht unterstützte Vorschläge bleiben einsehbar. Ein Zweig mit Vorschlägen oder Entscheidungen kann nicht gelöscht werden.

---

## Entscheidungsprotokoll

Hält die im Projekt getroffenen Entscheidungen mit Datum fest.

1. Klicken Sie auf **"Hinzufügen"**: LibrePM legt eine „Neue Entscheidung“ in Ihrem Namen mit dem heutigen Datum an.
2. In jedem Eintrag schreiben Sie den **Titel** (erste Zeile), die **Entscheidung** und die **Begründung**.
3. Texte werden beim Verlassen des Feldes gespeichert.

Rechts neben jedem Eintrag sehen Sie den Antrag und den Zweig, mit denen die Entscheidung verknüpft ist, das Datum und das **Papierkorbsymbol** zum Löschen.

Entscheidungen zu einem zusammengeführten Zweig und der Zusammenführungsnachweis des Servers sind schreibgeschützt; Anfangs- und Endwerte bleiben erhalten.

---

## Nächstes Kapitel

Siehe Kapitel 17: **Portfolio und Programme**.
