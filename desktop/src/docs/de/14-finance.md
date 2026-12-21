# Kapitel 14: Projektfinanzen

Die Seite **Finanzen** plant, was ein Projekt ausgeben wird, erfasst, was es ausgibt, und zeigt, wo es steht: Budgets mit ihren Versionen, Finanzierung, Kosten, Stundensätze und Analysen.

---

## An welchem Projekt arbeiten Sie?

Die Seite **Finanzen** hat keine eigene Auswahl: Sie zeigt immer das **aktive Projekt**, also das Projekt, das Sie mit der Projektauswahl im Planner, im Kanban, im Gantt-Diagramm oder im Projektauftrag gewählt oder über die Seite **Projekte** geöffnet haben. Beim Start ist das aktive Projekt das erste der Liste.

Gibt es kein Projekt, zeigt die Seite die Meldung *„Projekt auswählen“*.

Oben finden Sie fünf Registerkarten: **Budget**, **Finanzierung**, **Kosten**, **Sätze** und **Analysen**.

Wer das Projekt sieht, liest alle Registerkarten. Um Budgets, Finanzierung und Sätze zu ändern, brauchen Sie die Berechtigung zum Bearbeiten von Budgets; um Kosten zu erfassen, die Berechtigung zum Verwalten von Kosten (Rollen und Berechtigungen in Kapitel 6). Ohne sie lässt sich nichts ändern, und die Schaltflächen werden nicht angezeigt.

---

## Registerkarte Budget

### Zustände eines Budgets
Ein Budget durchläuft drei Zustände, die neben seinem Namen und in der Liste **Budget** angezeigt werden:

| Zustand | Bedeutung |
|---------|-----------|
| **Entwurf** | Alles kann sich ändern: Name, Positionen, Mengen und Beträge. Ein Entwurf kann gelöscht werden. |
| **Genehmigt** | Das geltende Budget. Die geplanten Beträge sind gesperrt; gebundene Beträge und Prognose ändern sich weiterhin, und Kosten werden auf seinen Positionen erfasst. Ein Projekt hat jeweils nur ein genehmigtes Budget. |
| **Ersetzt** | Eine frühere Version, die durch eine Revision ersetzt wurde. Sie bleibt lesbar und ändert sich nicht mehr. |

Ein kurzer Hinweis unter dem Namen sagt, was das ausgewählte Budget erlaubt.

### Budget anlegen
1. Klicken Sie auf **„Neues Budget“**.
2. LibrePM legt einen Entwurf mit dem Namen „Budget“ an und wählt ihn aus. Klicken Sie auf den Namen, um ihn umzubenennen.

Die Liste **Budget** zeigt alle Budgets des Projekts als *Name · Version · Zustand*. Wählen Sie eines aus, um seine Zahlen und Positionen zu sehen.

### Die Übersicht
Über den Positionen fassen vier Zahlen das ausgewählte Budget zusammen:

*   **Geplant**: die Summe der geplanten Beträge.
*   **Gebunden**: was bereits gebunden ist (Bestellungen, Verträge).
*   **Ausgegeben**: die auf seinen Positionen erfassten Kosten.
*   **Verfügbar**: geplant minus ausgegeben minus gebunden. Unter null wird der Wert rot.

### Warnschwelle
Unter der Zusammenfassung legt **Warnschwelle (%)** fest, wann die verantwortliche Person des Projekts gewarnt wird: 80 %, wenn Sie keine andere ganze Zahl von 1 bis 100 wählen. Erreichen die auf dem Budget erfassten Kosten diesen Anteil des Plans, und erneut bei 100 %, erhält der Projekteigentümer eine Benachrichtigung mit dem Grund **Sie sind verantwortlich**, jeweils einmal; sinken die Ausgaben wieder darunter, ist die Warnung erneut bereit. Die Schwelle lässt sich bei jedem Budget ändern, das nicht ersetzt wurde, bleibt bei Revisionen erhalten und wird mit exportiert. Nur Rollen, die das Budget ändern dürfen, speichern sie; die Benachrichtigung lässt sich in den Benachrichtigungseinstellungen abschalten.

### Budgetpositionen
Klicken Sie in einem Entwurf auf **„Position hinzufügen“**, um eine Zeile „Neue Budgetposition“ in der Kategorie **Sonstiges** einzufügen. Die Zellen werden direkt bearbeitet:

| Spalte | Inhalt |
|--------|--------|
| **Name** | Der Name der Position |
| **Kategorie** | Personal, Lieferanten, Software, Reisen, Veranstaltungen, Ausstattung, Gemeinkosten, Sonstiges |
| **Menge** und **Stückkosten** | Optional: zum Beispiel 12 Tage zu 50,00. Sind beide ausgefüllt, ist der geplante Betrag ihr Produkt und kann nicht eingetippt werden. |
| **Geplant** | Der budgetierte Betrag |
| **Gebunden** | Der bereits gebundene Betrag |
| **Tatsächlich** | Die Summe der in der Registerkarte **Kosten** erfassten Kosten, schreibgeschützt |
| **Prognose** | Ihre Schätzung bis zum Abschluss |

Texte und Beträge werden gespeichert, wenn Sie die Zelle verlassen; die Kategorie sofort bei der Auswahl. Das **Papierkorbsymbol** am Zeilenende fragt nach (*„Diese Position löschen?“*): Die Position wird mit den darauf erfassten Kosten gelöscht. Die Zeile **Gesamt** summiert die Betragsspalten.

### Budget genehmigen
Klicken Sie in einem Entwurf auf **„Genehmigen“** und bestätigen Sie. Das Budget tritt in Kraft, und seine geplanten Beträge werden gesperrt. Gilt bereits ein anderes Budget, lehnt LibrePM ab: Ändern Sie in diesem Fall das geltende Budget über eine Revision.

### Das geltende Budget überarbeiten
So ändern Sie den Plan eines genehmigten Budgets:

1. Wählen Sie es aus und klicken Sie auf **„Neue Revision“**. LibrePM legt einen Entwurf mit der nächsten Versionsnummer und einer Kopie jeder Position an, ohne Kosten.
2. Ändern Sie den Plan der Revision: Beträge, Mengen, neue Positionen. Aus dem geltenden Budget kopierte Positionen mit erfassten Kosten oder Finanzierungen lassen sich nicht löschen: Setzen Sie stattdessen ihren geplanten Betrag auf null.
3. Klicken Sie auf **„Genehmigen“**. Die Revision tritt in Kraft, die vorherige Version wird **Ersetzt**, und die darauf erfassten Kosten gehen auf die entsprechenden Positionen der Revision über.

Für ein geltendes Budget kann jeweils nur eine Revision offen sein. Werden, während die Revision offen ist, Kosten auf einer Position des geltenden Budgets erfasst, die die Revision nicht mehr hat, wird die Genehmigung abgelehnt: Verschieben Sie diese Kosten zuerst auf eine andere Position.

### Verlauf
**„Verlauf“** öffnet die Aufzeichnung dessen, was sich am ausgewählten Budget und an den von ihm überarbeiteten Versionen geändert hat, die neuesten zuerst: hinzugefügte und gelöschte Positionen, jeder geänderte Wert (von was auf was), Genehmigungen und Ersetzungen, mit Datum, Version und Person.

### Budget löschen
**„Budget löschen“** erscheint nur bei Entwürfen. Nach einer Bestätigung wird der Entwurf mit seinen Positionen entfernt.

---

## Registerkarte Finanzierung

Klicken Sie auf **„Finanzierungsquelle hinzufügen“**, um eine Zeile „Neue Finanzierungsquelle“ vom Typ **Intern** anzulegen. Auch hier wird jede Zelle direkt bearbeitet:

| Spalte | Inhalt |
|--------|---------------|
| **Name** | Der Name der Quelle |
| **Typ** | Intern, Förderung, Sponsor, Spende, Kofinanzierung |
| **Gesamtbetrag** | Der zur Verfügung gestellte Betrag |
| **Währung** | Währungscode (Standard EUR) |
| **Status** | Aktiv, Ausstehend, Ausgeschöpft, Storniert |
| **Kontaktname** / **Kontakt-E-Mail** | Ihre Ansprechperson beim Geldgeber |
| **Zweckgebunden** | Aktivieren Sie das Kästchen, wenn die Mittel an eine Verwendungsauflage gebunden sind |

Wenn Sie **Zweckgebunden** aktivieren, erscheint unter der Zeile ein Feld *„Beschreibung der Zweckbindung...“* (mit Schlosssymbol), in dem Sie die Auflage beschreiben.

Das **Papierkorbsymbol** fragt nach (*„Diese Finanzierungsquelle löschen?“*). Ohne Quellen sehen Sie *„Keine Finanzierungsquellen“*. Stornierte Quellen zählen nicht zur Deckung.

---

## Registerkarte Kosten

Die Registerkarte **Kosten** ist das Verzeichnis der einzelnen Ausgaben.

1. Wählen Sie unter **Kosten erfassen** die **Budgetposition**, das **Datum** (standardmäßig heute), den **Betrag** und eine **Beschreibung**.
2. Klicken Sie auf **„Erfassen“**: Die Kosten erscheinen in der Liste und werden zum Istbetrag der Position addiert.

Angeboten werden nur die Positionen von Entwürfen und des geltenden Budgets: Ersetzte Versionen nehmen keine neuen Kosten an. Die Kosten übernehmen die Währung ihrer Position.

*   Der **Stift** öffnet die Kosten an Ort und Stelle: Korrigieren Sie Betrag, Datum, Beschreibung oder verschieben Sie sie auf eine andere Position; die Istbeträge beider Positionen folgen. Klicken Sie auf **„Änderungen speichern“** (oder **„Abbrechen“**).
*   Der **Papierkorb** fragt nach (*„Diese Kosten löschen?“*) und zieht den Betrag vom Istbetrag seiner Position ab.

Kosten brauchen eine Budgetposition: Hat das Projekt keine, lädt die Registerkarte dazu ein, zuerst eine in der Registerkarte **Budget** anzulegen.

---

## Registerkarte Sätze

Stundensätze machen aus der im Projekt erfassten Zeit (Kapitel 3 und Seite **Zeiterfassung**) Kosten.

1. Wählen Sie unter **Satz hinzufügen** bei **Gilt für**: **Gesamtes Projekt** oder eine Person unter Eigentümer und Mitgliedern.
2. Geben Sie **Stundensatz**, **Gültig ab** und, falls der Satz endet, **Gültig bis** an. Lassen Sie den letzten Tag leer, wenn der Satz noch gilt.
3. Klicken Sie auf **„Hinzufügen“**.

Jede erfasste Stunde wird mit dem Satz der Person an diesem Tag bewertet; hat die Person keinen, mit dem Satz des Projekts. Zeiträume desselben Satzes dürfen sich nicht überschneiden: Schließen Sie den alten (mit seinem letzten Tag), bevor Sie den nächsten hinzufügen. Der **Stift** ändert einen Satz, der **Papierkorb** löscht ihn nach einer Bestätigung.

---

## Registerkarte Analysen

Hat das Projekt noch kein Budget, zeigt die Registerkarte *„Erstellen Sie ein Budget, um Analysen zu sehen“* und nur den Bericht nach Zeitraum.

Andernfalls beruhen die Analysen auf dem geltenden Budget; gibt es keines, auf dem Entwurf mit der höchsten Version. Sie finden:

*   **Die Zahlen des Budgets**: geplant, gebunden, ausgegeben, verfügbar und Prognose, mit dem Balken **Verbrauchsrate** (Ausgaben im Verhältnis zum Plan: grün unter der Warnschwelle, gelb ab der Schwelle, rot ab 100 %).
*   **Kosten der erfassten Zeit**: die erfassten Stunden, ihre Kosten zu den Projektsätzen und was das Budget für Personal plant. Stunden ohne Satz werden gesondert gezählt, mit dem Hinweis, unter **Sätze** einen hinzuzufügen.
*   **Finanzierungsdeckung**: die Finanzierung des Projekts, welcher Anteil der geplanten Summe gedeckt ist, und die **Lücke** in Rot, wenn etwas fehlt.
*   **Ist-Werte nach Kategorie**: die Kosten nach Kategorie gruppiert.
*   **Kosten nach Zeitraum**: Wählen Sie **Von** und **Bis** (standardmäßig das laufende Jahr; höchstens fünf Jahre) und klicken Sie auf **„Anzeigen“**. Die Tabelle listet Monat für Monat die Kosten nach Kategorie, die Kosten der erfassten Zeit und die Summe auf, unten mit den Summen des Zeitraums.

---

## Export und Import

Die Datei von **„JSON exportieren“** (Kapitel 12) enthält die Budgets mit Versionen und Positionen, die Kosten, die Finanzierung und die Stundensätze des Projekts. Sätze einzelner Personen werden nicht exportiert, weil es diese Personen dort, wo die Datei importiert wird, vielleicht nicht gibt.

---

## Erste Schritte

1. Wählen Sie das aktive Projekt (zum Beispiel über die Auswahl im Planner).
2. Öffnen Sie die Seite **Finanzen** → Registerkarte **Budget** → **„Neues Budget“**.
3. Fügen Sie mit **„Position hinzufügen“** Positionen hinzu und tragen Sie die geplanten Beträge ein, oder Menge und Stückkosten.
4. Klicken Sie auf **„Genehmigen“**, wenn der Plan abgestimmt ist.
5. Erfassen Sie in der Registerkarte **Finanzierung**, wer das Projekt finanziert; legen Sie in der Registerkarte **Sätze** den Stundensatz fest.
6. Erfassen Sie jede Ausgabe in der Registerkarte **Kosten** und aktualisieren Sie die Spalten **Gebunden** und **Prognose**.
7. Muss sich der Plan ändern, legen Sie eine **Revision** an und genehmigen Sie sie.
8. In der Registerkarte **Analysen** sehen Sie Verbrauchsrate, Kosten der erfassten Zeit, Deckung und die Kosten eines Zeitraums.

---

## Nächstes Kapitel

Siehe Kapitel 15: **Förderaufrufe und Stakeholder**.
