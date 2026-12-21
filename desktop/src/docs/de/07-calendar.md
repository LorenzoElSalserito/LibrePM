# Kapitel 7: Kalender

Die Seite **Kalender** zeigt Aufgaben, Meilensteine und Versionsveröffentlichungen in den Ansichten Tag, Woche, Monat und Agenda. Mit der Schaltfläche **Roadmap** listet dieselbe Seite Versionen, Meilensteine und Iterationen Monat für Monat auf.

Über dem Kalender wählen Sie, welche Projekte Sie sehen:
*   **Dieses Projekt**: nur das aktuelle Projekt (Standard). Zum Wechseln nutzen Sie die Auswahl in Planner, Kanban oder Gantt oder öffnen ein Projekt auf der Seite Projekte.
*   **Alle Projekte**: alle Projekte, die Sie lesen dürfen. Jeder Eintrag beginnt mit dem Namen seines Projekts.

---

## Was im Kalender erscheint

Der Kalender liest die Aufgaben dort, wo sie liegen, und legt keine Kopien an (archivierte Aufgaben sind ausgeschlossen).
*   Hat die Aufgabe einen **geplanten Start** und ein **geplantes Ende**, erscheint sie als Balken über alle Tage vom Start bis zum Ende.
*   Hat sie nur eine **Frist**, erscheint sie als eintägiger Eintrag an diesem Datum.
*   Ein **Meilenstein** (Aufgabe vom Typ Meilenstein) erscheint an seinem Tag mit dem Zeichen **◆** vor dem Titel und durchgehendem Rahmen.
*   Eine **Version** erscheint am geplanten Veröffentlichungstag oder am Tag ihrer Veröffentlichung als **Version** mit ihrem Namen, mit gestricheltem Rahmen.
*   Aufgaben ohne geplante Daten und ohne Frist erscheinen nicht.

Hat ein Tag zu viele Einträge, erscheint ein Link „+ N weitere“: Klicken Sie darauf, um alle zu sehen.

---

## Kalenderansichten

Der Kalender bietet vier verschiedene Ansichten:
*   **Monat**: Zeigt den ganzen Monat auf einen Blick.
*   **Woche**: Konzentriert sich auf eine Woche mit mehr Details pro Tag.
*   **Tag**: Zeigt einen einzelnen Tag im Detail.
*   **Agenda**: Eine einfache, chronologisch sortierte Liste der Einträge.

Zwischen den Ansichten wechseln Sie mit den Schaltflächen in der Symbolleiste des Kalenders. In derselben Symbolleiste finden Sie **Zurück**, **Heute** und **Weiter**, um sich durch den angezeigten Zeitraum zu bewegen.

---

## Navigation

Die Kopfzeile oben gibt Ihnen genaue Kontrolle über die Navigation:

*   **Monatsauswahl**: Eine Dropdown-Liste mit allen Monaten (in Ihrer Sprache). Wählen Sie einen beliebigen Monat, um direkt dorthin zu springen.
*   **Jahresauswahl**: Eine Dropdown-Liste mit Jahren (aktuelles Jahr ± 10). Wechseln Sie sofort zwischen den Jahren.
*   **Schaltfläche Heute**: Ein Klick bringt Sie sofort zum heutigen Datum zurück.
*   **Schaltfläche Aktualisieren**: Lädt die Aufgaben neu vom Server.

---

## Einträge unterscheiden

Jeder Eintrag hat einen hellen Hintergrund und links einen farbigen Balken; die **Legende** im rechten Bereich fasst die Zeichen zusammen.
*   **Roter Balken**: Aufgaben mit überschrittener Frist, die noch offen sind. Eine heute fällige Aufgabe ist noch nicht überfällig; **erledigte** oder **abgebrochene** Aufgaben sind es nie.
*   **Grüner Balken**: **erledigte** Aufgaben.
*   **Blauer Balken**: Aufgaben **in Bearbeitung**.
*   **Grauer Balken**: alle anderen Aufgaben.
*   **◆ und durchgehender Rahmen**: Meilenstein. **Gestrichelter Rahmen**: Veröffentlichung einer Version.

Die Farbe ist nie das einzige Zeichen: Symbol, Rahmen und Text sagen bereits, worum es sich handelt. Ein Klick auf eine Aufgabe zeigt im Seitenbereich **Status** und **Priorität**.

---

## Aufgabe aus dem Kalender anlegen

Klicken Sie im Kalender auf einen Tag (oder markieren Sie einen Zeitraum), um eine neue Aufgabe anzulegen:

1. Der **Aufgaben-Editor** öffnet sich („Neue Aufgabe“, siehe Kapitel 3), und die Daten sind bereits ausgefüllt: **Geplanter Beginn** am angeklickten Tag, **Geplantes Ende** und **Frist** am folgenden Tag.
2. Geben Sie mindestens den **Titel** ein. Wählen Sie bei Bedarf im Feld **Typ** zum Beispiel **Besprechung**, **Anruf**, **Termin** oder **Aufgabenblock**.
3. Klicken Sie auf **„Aufgabe erstellen“**.

Die Aufgabe erscheint im Kalender (und ebenso im Planner, im Kanban und im Gantt-Diagramm).

Mit **Alle Projekte** legt ein Klick auf einen Tag keine Aufgabe an: Zeigen Sie nur das aktuelle Projekt, um eine hinzuzufügen.

---

## Details anzeigen

Klicken Sie im Kalender auf einen Eintrag, um im **rechten Bereich** seinen **Titel** und sein **Datum** zu sehen.

Um die Aufgabe zu bearbeiten, öffnen Sie sie im Planner oder auf dem Kanban-Board.

---

## Kalenderstatistiken

Der rechte Bereich (**Aufgabenkalender**) zeigt außerdem einen Kasten **Statistiken**:
*   **Termine im Kalender**: Wie viele Aufgaben des Projekts im Kalender erscheinen.
*   **Aufgaben mit Frist**: Gesamtzahl der Aufgaben, für die eine Frist festgelegt ist.
*   **Dieser Monat**: Wie viele Aufgaben in den angezeigten Monat fallen (nach dem geplanten Beginn oder, falls dieser fehlt, nach der Frist).
*   **Überfällig**: Wie viele Aufgaben ihre Frist überschritten haben.

---

## Roadmap und Versionen

Die Schaltfläche **Roadmap** neben **Kalender** listet Monat für Monat auf:
*   **Versionen** mit geplantem Veröffentlichungsdatum (oder Veröffentlichungsdatum) und der Zahl ihrer erledigten Aufgaben;
*   **Meilensteine** mit dem Zustand **Offen** oder **Erreicht**;
*   **Iterationen** mit ihrem Zeitraum (Kapitel 3).

Einträge ohne Datum stehen am Ende unter **Ohne Datum**. Mit **Alle Projekte** zeigt die Roadmap auch das Projekt jedes Eintrags.

### Die Versionen des Projekts
Mit **Dieses Projekt** erscheint rechts der Bereich **Versionen**. Eine Version fasst die Aufgaben zusammen, die gemeinsam erscheinen, etwa die Neueröffnung einer Beratungsstelle oder eine Veröffentlichung der Website.
*   **Neue Version** fragt nach **Name**, **Geplante Veröffentlichung** und **Beschreibung**; **Version erstellen** legt sie als **Geplant** an.
*   **Bearbeiten** ändert Name, geplante Veröffentlichung und Beschreibung, auch nach der Veröffentlichung; ein leer gelassenes Feld wird gelöscht. Eine archivierte Version lässt sich nicht mehr ändern.
*   Aufgaben ordnen Sie über das Feld **Version** im Aufgabeneditor zu oder im Kanban mit Spalten nach Version (Kapitel 3).
*   **Veröffentlichen** setzt die Version mit dem heutigen Datum auf **Veröffentlicht**; **Archivieren** nimmt sie aus der Auswahl von Editor und Kanban, in der Roadmap und in den Aufgaben, die sie nennen, bleibt sie erhalten.
*   **Löschen** ist nur bei einer noch geplanten Version möglich: Ihre Aufgaben bleiben, ohne Version.

Wer das Projekt nur lesen darf, sieht Roadmap und Versionen ohne die Bedienelemente zum Ändern.

---

## Besprechungen

Die Schaltfläche **Besprechungen** neben **Roadmap** sammelt die Arbeitsbesprechungen des aktuellen Projekts: links die Besprechungen unter **Anstehend** und **Vergangen**, rechts die ausgewählte Besprechung. Besprechungen erscheinen auch im Kalender zu ihrer Uhrzeit, mit durchgehendem Rahmen; eine abgesagte Besprechung bleibt durchgestrichen sichtbar. Ein Klick darauf zeigt im rechten Bereich Zeit und Ort sowie die Schaltfläche **Besprechung öffnen**.

### Eine Besprechung oder eine Serie anlegen
**Neue Besprechung** fragt nach **Titel**, **Datum**, **Beginn**, **Ende** und **Ort oder Link**. Unter **Wiederholen** wählen Sie **Jede Woche**, **Alle zwei Wochen** oder **Jeden Monat**; unter **Endet** geben Sie an, nach wie vielen Besprechungen (2 bis 104) oder an welchem Tag sie endet, höchstens zwei Jahre später. Jede Besprechung der Serie ist eigenständig, mit eigener Tagesordnung und eigenen Notizen. Eine monatliche Serie, die am 31. beginnt, kehrt in Monaten mit 31 Tagen zum 31. zurück.

In den **Details** einer Besprechung aus einer Serie wählen Sie, ob Änderungen und Löschen für **Nur diese Besprechung** oder für **Diese und die folgenden der Serie** gelten: Titel, Ort, Zweck und eine zeitliche Verschiebung erreichen auch die späteren Besprechungen, Status und Notizen bleiben immer bei dieser Besprechung.

### Tagesordnung, Teilnehmende und Notizen
*   Die **Agenda** besteht aus Abschnitten (etwa „Neuigkeiten“) mit ihren Punkten in Reihenfolge; die Pfeile verschieben Abschnitte und Punkte. **Bearbeiten** öffnet die Felder eines Punkts: **Geplante Minuten**, **Vorgestellt von**, **Abschnitt**, **Verknüpfte Aufgabe**, **Vorbereitungsnotizen** und **Was besprochen wurde**. Oben rechts sehen Sie die geplanten Minuten im Vergleich zur Dauer der Besprechung, mit einem Hinweis, wenn sie überschritten wird.
*   **Teilnehmende** führt Personen des Projekts (jede einmal) und Gäste mit ihrer Anwesenheit auf: **Eingeladen**, **Anwesend**, **Abwesend** oder **Entschuldigt**. Niemand erhält Einladungen oder Nachrichten.
*   **Allgemeine Notizen** hält fest, was außerhalb der Tagesordnungspunkte besprochen wurde; gespeichert wird mit **Notizen speichern**.

### Entscheidungen und Aktionen
*   **Entscheidung erfassen** trägt die Entscheidung in das Entscheidungsprotokoll der **Änderungssteuerung** ein (Kapitel 16), verknüpft mit der Besprechung und auf Wunsch mit einem Tagesordnungspunkt. **Änderungsantrag eröffnen** eröffnet einen Änderungsantrag im Entwurf mit demselben Titel, der Entscheidung als Beschreibung und der Begründung.
*   Jede **Aktion** ist eine Aufgabe des Projekts: **Aufgabe anlegen** legt sie mit zuständiger Person und Fälligkeit an, verfolgt wird sie im Planner wie jede andere. Wird eine Aktion aus der Besprechung entfernt, bleibt die Aufgabe bestehen.

Wird eine Besprechung gelöscht, gehen Tagesordnung und Notizen verloren; Entscheidungen bleiben im Protokoll, Aufgaben im Projekt.

### Die Notizen als PDF
**Besprechungsnotizen (PDF)** lädt die Besprechungsnotizen in der Sprache der Oberfläche herunter: Zeit und Ort, Teilnehmende, Tagesordnung mit dem Besprochenen, Entscheidungen und Aktionen. Es sind Arbeitsnotizen des Projekts; für die Protokolle der Organe eines Vereins verwenden Sie das dafür vorgesehene Werkzeug.

Wer das Projekt nur lesen darf, sieht Besprechungen, Tagesordnungen und Notizen und lädt das PDF herunter, ohne die Befehle zum Ändern.

---

## Nächstes Kapitel

Siehe Kapitel 8: **Projektauftrag und Management-Dashboard**.
