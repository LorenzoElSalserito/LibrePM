# Kapitel 8: Projektauftrag und Management-Dashboard

Die Seite **Projektauftrag** mit dem Titel **Management-Dashboard** fasst Ziele, Risiken, Liefergegenstände und Kennzahlen des **aktuellen Projekts** zusammen.

---

## Projekt wählen

In der oberen Leiste finden Sie:
*   Eine **Projektauswahl**: Wählen Sie das zu analysierende Projekt. Der Eintrag **„Projekt auswählen...“** führt Sie zur Seite Projekte.
*   Eine Schaltfläche  **Aktualisieren**, um die Daten neu zu laden.

Ist kein Projekt ausgewählt, zeigt die Seite nur die Meldung **„Projekt auswählen“**.

Oben auf der Seite sehen Sie den **Projektnamen**, die Unterzeile „Management-Dashboard und Projektauftrag“, das **Statusabzeichen** und eine Schaltfläche **„Aktualisieren“**.

---

## Die Kennzahlenzeile

Vier Übersichtskarten verschaffen Ihnen sofort einen Überblick:

| Karte | Inhalt |
|------|---------------|
| **Fertigstellung** | Anteil der erledigten Aufgaben im Projekt in Prozent |
| **Überfällig** | Anzahl der Aufgaben, deren Frist überschritten ist |
| **Liefergegenstände** | Abgeschlossene Liefergegenstände (Fortschritt 100%) im Verhältnis zur Gesamtzahl (z. B. „3/7“) |
| **Hohe Risiken** | Anzahl der Risiken mit der **Auswirkung** Hoch oder Kritisch |

### Das Statusabzeichen
Neben dem Projektnamen sehen Sie den Gesamtstatus:
*    **Im Plan** (grün): Alles verläuft nach Plan.
*    **Gefährdet** (gelb): Die letzte Baseline zeigt eine geringe Abweichung.
*    **Verzögert** (rot): Die letzte Baseline zeigt eine deutliche Abweichung.
*    **Blockiert**: Mindestens ein Risiko hat die Auswirkung **Kritisch**.

So wird er berechnet: Hat irgendein Risiko die Auswirkung Kritisch, ist der Status immer **Blockiert**; andernfalls ergibt er sich aus dem Vergleich mit der neuesten Baseline (siehe „Baselines und Abweichung“). Ohne Baselines ist das Projekt **Im Plan**.

---

## Projektauftrag

Der Projektauftrag ist das Gründungsdokument Ihres Projekts.

### Die Karte „Projektauftrag“
*   **Sponsor**: wer das Projekt fördert oder finanziert (Textfeld).
*   **Projektleitung**: wer das Projekt leitet (Textfeld).
*   **Ziele**: was das Projekt erreichen will (Textbereich).
*   Klicken Sie im Kartenkopf auf **„Bearbeiten“**, um die Felder zu ändern, und dann auf **„Speichern“**, um sie zu speichern.

### Markdown-Abschnitte
Unter der Karte finden Sie zwei Abschnitte mit einem Markdown-Editor:
*   **Ziele / Problemstellung**: Welches Problem löst dieses Projekt?
*   **Business Case**: Warum lohnt sich dieses Projekt?

Jeder Abschnitt hat eine Schaltfläche **„Bearbeiten“** / **„Speichern“**. Im Bearbeitungsmodus erscheint der Markdown-Editor; nach dem Speichern wird der formatierte Inhalt angezeigt. Ein leerer Abschnitt zeigt „Kein Inhalt vorhanden. Klicken Sie auf „Bearbeiten“, um Inhalt hinzuzufügen.“

---

## OKRs (Objectives and Key Results)

Mit OKRs verfolgen Sie strategische Ziele und messbare Ergebnisse.

### OKR anlegen
1. Klicken Sie im Kopf des Abschnitts **OKRs** auf die Schaltfläche **„+“**.
2. Geben Sie das Ziel in das Feld **„Ziel...“** ein (z. B. „Nutzerbindung steigern“).
3. Klicken Sie auf **„Hinzufügen“** (oder drücken Sie Enter).

### Schlüsselergebnisse hinzufügen
Jedes OKR kann mehrere Schlüsselergebnisse haben:
1. Klicken Sie neben dem OKR auf das Symbol **⊕** („Schlüsselergebnis hinzufügen“).
2. Füllen Sie aus:
    *   **Name des Schlüsselergebnisses** (z. B. „1000 täglich aktive Nutzer erreichen“).
    *   **Zielwert**: der angestrebte Wert (z. B. 1000).
    *   **Einheit** (z. B. „Nutzer“, „%“, „€“).
3. Klicken Sie auf **„Hinzufügen“**.

### Fortschritt verfolgen
*   Klicken Sie auf ein OKR, um seine Schlüsselergebnisse **aufzuklappen**.
*   Jedes Schlüsselergebnis zeigt ein Feld mit dem **aktuellen Wert** (bearbeiten Sie es: Der Wert wird gespeichert, wenn Sie das Feld verlassen), den Zielwert mit seiner Einheit („/ 1000 Nutzer“) und einen kleinen Fortschrittsbalken.
*   Der **Gesamtfortschritt** des OKR ist der Durchschnitt seiner Schlüsselergebnisse. Sein Balken ist grün (≥100%), blau (≥50%) oder gelb (<50%).

### Löschen
*   Klicken Sie auf das **Papierkorbsymbol** neben einem OKR, um es zu löschen (mit Bestätigung).
*   Klicken Sie auf das Symbol **ⓧ** neben einem Schlüsselergebnis, um es nach einer Rückfrage zu entfernen.

---

## Risikoregister

Erfassen und steuern Sie Projektrisiken mit einer Bewertung von Wahrscheinlichkeit und Auswirkung. Das rote Abzeichen im Kopf zeigt die Gesamtzahl der Risiken.

### Risiko hinzufügen
1. Klicken Sie im Kopf des Abschnitts **Risiken** auf die Schaltfläche **„+“**.
2. Füllen Sie aus:
    *   **„Risikobeschreibung...“** (z. B. „Ein Schlüsselentwickler könnte das Projekt mittendrin verlassen“).
    *   **Wahrscheinlichkeit**: Niedrig, Mittel, Hoch oder Kritisch (Standard: Mittel).
    *   **Auswirkung**: Niedrig, Mittel, Hoch oder Kritisch (Standard: Mittel).
    *   **„Strategie zur Risikominderung...“** (z. B. „Team gegenseitig einarbeiten, alles dokumentieren“).
3. Klicken Sie auf **„Hinzufügen“**.

### Risiken ansehen
*   Jedes Risiko zeigt seine Beschreibung und zwei Abzeichen: **W:** (Wahrscheinlichkeit) und **A:** (Auswirkung).
*   Klicken Sie auf ein Risiko, um es **aufzuklappen** und die **Gegenmaßnahme** zu lesen.
*   Klicken Sie auf das **Papierkorbsymbol**, um es zu löschen (mit Bestätigung).

> **Zur Erinnerung:** Ein Risiko mit der Auswirkung **Kritisch** setzt den Projektstatus auf **Blockiert**, und Risiken mit der Auswirkung Hoch oder Kritisch werden unter **Hohe Risiken** gezählt.

---

## Wichtige Liefergegenstände

Verfolgen Sie, was Ihr Projekt liefern muss, mit Fortschritt und Risikostatus.

### Liefergegenstand hinzufügen
1. Klicken Sie im Kopf des Abschnitts **Wichtige Liefergegenstände** auf die Schaltfläche **„+“**.
2. Füllen Sie aus:
    *   **„Name des Liefergegenstands...“** (z. B. „Mockups der Benutzeroberfläche“).
    *   Das **Fälligkeitsdatum** (optional).
3. Klicken Sie auf **„Hinzufügen“**. Der Liefergegenstand beginnt bei 0% mit dem Status OK.

### Liefergegenstände verfolgen
Jeder Liefergegenstand zeigt:
*   **Name** (durchgestrichen, sobald der Fortschritt 100% erreicht) und Fälligkeitsdatum.
*   **Dropdown-Liste Risikostatus**: OK, Gefährdet oder Blockiert.
*   **Fortschrittsbalken** und ein Zahlenfeld (0–100), um den Prozentsatz zu aktualisieren.
*   **Schaltfläche**: löscht den Liefergegenstand (mit Bestätigung).

---

## Baselines und Abweichung

Baselines sind eine „Momentaufnahme“ des Projektplans zu einem bestimmten Zeitpunkt: Mit ihnen messen Sie, wie weit die Wirklichkeit vom Plan abweicht.

### Baseline anlegen
1. Klicken Sie im Kopf des Abschnitts **Baselines** auf die Schaltfläche **„+“**.
2. Geben Sie im Feld **„Name der Baseline...“** einen Namen ein (z. B. „Ursprünglicher Plan“, „Ursprünglicher Zeitplan“).
3. Klicken Sie auf **„Erstellen“**.

LibrePM speichert für jede Aufgabe **geplanten Beginn und geplantes Ende** sowie den **geschätzten Aufwand**.

### Abweichung ansehen
Oben im Abschnitt vergleicht der Kasten **„Letzte Abweichung“** den aktuellen Plan mit der neuesten Baseline:
*   **Name der Baseline** und **Statusabzeichen** (Im Plan, Gefährdet, Verzögert).
*   **Terminabweichung**: um wie viele Tage sich das geplante Projektende gegenüber der Baseline verschoben hat.  Rot (positiv) = verspätet,  grün (negativ) = verfrüht.
*   **Aufwandsabweichung**: Differenz in Stunden zwischen dem aktuell geschätzten Aufwand und dem der Baseline.

Der Status ist **Im Plan**, wenn weder Termine noch Aufwand gewachsen sind, **Gefährdet**, wenn die Verschiebung höchstens 3 Tage beträgt oder der Aufwand um höchstens 10% gewachsen ist, andernfalls **Verzögert**.

### Die Liste der Baselines
*   Jede Baseline zeigt ihren Namen, ihr Datum und die Anzahl der erfassten Aufgaben.
*   Klicken Sie auf eine Baseline, um ihre Abweichung zu sehen (**Termine** und **Aufwand**); ein erneuter Klick schließt sie.
*   Klicken Sie auf das **Papierkorbsymbol**, um sie zu löschen (mit Bestätigung).

---

## Teamkarte

Eine kompakte Karte mit:
*   **Sponsor** und **Projektleitung** (aus dem Projektauftrag).
*   Sind Mitglieder von heute bis Monatsende überbucht, einem Abzeichen **„N überbucht“**.
*   Sind Sponsor und Projektleitung nicht festgelegt: „Vollständige Besetzung auf der Seite „Team“ ansehen“.
*   Schaltfläche **„Verwalten“**: öffnet die Seite Team.

---

## Schnelllinks

Unten in der rechten Spalte:
*   **„Zum Gantt-Diagramm“**: öffnet die Gantt-Ansicht.
*   **„Ressourcen und Auslastung“**: öffnet die Seite Ressourcen.

---

## Nächstes Kapitel

Siehe Kapitel 9: **Ressourcen und Arbeitslast**.
