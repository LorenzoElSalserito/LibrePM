# Kapitel 3: Aufgaben, Planner und Kanban

**Aufgaben** beschreiben zu erledigende Arbeit. Planner und Kanban bieten unterschiedliche Möglichkeiten, sie anzuzeigen und zu aktualisieren.

Jede Aufgabe kann Folgendes enthalten:
*   **Status**: Wie weit sind wir? (Zu erledigen, In Bearbeitung, Prüfung, Erledigt, Blockiert, Abgesagt)
*   **Priorität**: Wie dringend ist sie? (Auf einen Blick sichtbar.)
*   **Zeit**: Fristen, Planung und Zeiterfassung in Echtzeit (Fokus-Timer).
*   **Unteraufgaben**: Ausführliche Checklisten.
*   **Kontext**: Notizen, Anhänge und Diskussionen.

LibrePM bietet Ihnen drei Haupteinstiege zu Ihren Aufgaben:
1.  **Eingang**: Um eine Idee spontan festzuhalten, ohne schon zu entscheiden, zu welchem Projekt sie gehört.
2.  **Planner (Liste)**: Für eine strukturierte und sortierbare Übersicht.
3.  **Kanban (Board)**: Für einen visuellen und dynamischen Arbeitsablauf.

Planner, Kanban, Gantt und Kalender arbeiten immer mit dem **aktuellen Projekt**, das Sie über die Auswahl oben auf jeder Seite wechseln können.

---

## Eingang: Schnellerfassung

Die Seite **„Eingang“** in der Seitenleiste erfasst Aufgaben, bevor sie einem Projekt zugeordnet werden: *„Aufgaben schnell erfassen – verschieben Sie sie in ein Projekt, sobald Sie so weit sind.“*

### Aufgabe hinzufügen
1. Geben Sie den Titel oben in das Feld **„Aufgabe schnell hinzufügen...“** ein.
2. Drücken Sie Enter oder klicken Sie auf **„Hinzufügen“**.

Die Aufgabe landet in Ihrem persönlichen Eingang, ohne dass Sie ein Projekt wählen müssen. Ein Abzeichen in der oberen rechten Ecke zeigt, wie viele Aufgaben sich im Eingang befinden.

### Was Sie zu jeder Aufgabe sehen
*   Titel und, falls vorhanden, Beschreibung.
*   Farbige Abzeichen für **Status** und **Priorität**.
*   Die **Frist**, falls festgelegt.

### Aufgabe in ein Projekt verschieben
1. Klicken Sie neben der Aufgabe auf **„Verschieben“**.
2. Wählen Sie das Projekt im Menü **„Projekt auswählen“**.
3. Bestätigen Sie mit der grünen Häkchen-Schaltfläche oder brechen Sie mit der Schaltfläche **X** ab.

Die Aufgabe verlässt den Eingang und erscheint im gewählten Projekt (Planner, Kanban usw.).

Ist der Eingang leer, sehen Sie: *„Ihr Eingang ist leer. Fügen Sie eine Aufgabe hinzu, um zu beginnen.“*

---

## Aufgaben ausführlich anlegen

Im Planner und auf dem Kanban-Board öffnet die Schaltfläche **„+ Aufgabe“** oben den vollständigen Editor (das Gantt-Diagramm bietet außerdem **„Aufgabe hinzufügen“**; im Kalender klicken Sie einfach auf einen Tag).

### Der Aufgaben-Editor
Der Editor enthält die Details und Aktionen der Aufgabe. Bei einer neuen Aufgabe lautet der Titel **„Neue Aufgabe“**; bei einer vorhandenen Aufgabe lautet er **„Aufgabe bearbeiten“**, und es erscheinen **drei Registerkarten**: **Details**, **Notizen und Diskussion** und **Verlauf**.

#### Registerkarte 1: Details
1.  **Titel** (erforderlich): Was ist zu tun? (z. B. „E-Mail schreiben“). Höchstens 500 Zeichen.
2.  **Kurzbeschreibung**: Eine Erläuterung der Aufgabe mit bis zu 5000 Zeichen.
3.  **Status**: Wählen Sie aus einer Dropdown-Liste mit den vom System geladenen Workflow-Status (Zu erledigen, In Bearbeitung, Prüfung, Erledigt, Blockiert, Abgesagt). Neue Aufgaben haben standardmäßig den Status Zu erledigen.
4.  **Priorität**: Wie dringend ist die Aufgabe? Wählen Sie aus den Systemprioritäten; jede hat zur schnellen Erkennung ihre eigene Farbe:
    *    **Niedrig**: Kann warten (grau).
    *    **Mittel**: Normal (blau, Standard).
    *    **Hoch**: Wichtig (orange).
    *    **Kritisch**: Kritische Priorität (rot).
5.  **Frist**: Bis wann? Wählen Sie mit der Datumsauswahl ein Datum. Hat die Aufgabe keine Frist, können Sie das Feld leeren.
6.  **Eigentümer**: Wer ist verantwortlich? Wählen Sie aus den Mitgliedern des Projektteams.
7.  **Planung und Gantt** (eigener Kasten):
    *   **Typ**: Wählen Sie den Aufgabentyp: Aufgabe, Meilenstein, Besprechung, Anruf, Termin, Frist, Erinnerung, Aufgabenblock, Sammelaufgabe, Liefergegenstand-Aufgabe, Prüfaufgabe, Finanzaufgabe, Fehler, Funktion. Bei **Meilenstein** wird das Ende gleich dem Beginn gesetzt, und der Aufwand beträgt „0 min“.
    *   **Geplanter Beginn**: Wann soll die Aufgabe beginnen? Wählen Sie Datum und Uhrzeit.
    *   **Geplantes Ende**: Wann soll sie enden? Ist das Feld leer, wenn Sie den Beginn wählen, wird es automatisch auf Beginn + 1 Tag gesetzt. Es darf nicht vor dem Beginn liegen.
    *   **Geschätzter Aufwand**: Die benötigte Zeit in Minuten. Ein Taschenrechnersymbol erscheint, wenn der Aufwand **automatisch aus den Daten berechnet** wird: LibrePM zählt die Arbeitstage (Mo–Fr) zwischen Beginn und Ende (mindestens 1) und multipliziert sie mit 8 Stunden (480 min/Tag). Sie können den Wert jederzeit manuell überschreiben. Ab 480 Minuten zeigt eine Kennzeichnung den Gegenwert in Tagen (z. B. „≈ 5.0 Tage“).
    *   **Iteration** und **Version**: die Iteration (siehe Backlog und Iterationen, weiter unten) und die Version (Kapitel 7), zu der die Aufgabe gehört. Archivierte Versionen werden nicht angeboten.
    *   **Erinnerung**: Wählen Sie Datum und Uhrzeit; leer bedeutet keine Erinnerung. Zu diesem Zeitpunkt zeigt LibrePM einmal eine Systembenachrichtigung und eine Meldung im Fenster und bewahrt sie unter den Benachrichtigungen der Glocke auf; nach der Zustellung ist das Feld wieder leer. Die Erinnerung geht an die zugewiesene Person oder, wenn niemand zugewiesen ist, an die Projektinhaberin oder den Projektinhaber; ist LibrePM zu diesem Zeitpunkt geschlossen, kommt sie beim nächsten Öffnen.
8.  **Erweiterte Planung** (einklappbarer Abschnitt, klicken Sie auf den Titel, um ihn zu öffnen): **Tatsächlicher Beginn**, **Tatsächliches Ende**, **Geschätzte Std.**, **Tatsächliche Stunden** sowie die Felder **Liefergegenstand** und **Stakeholder**, in die Sie die ID eines verknüpften Liefergegenstands oder Stakeholders eintragen. Sobald für die Aufgabe Zeit erfasst wurde (Kapitel 20), sind die **Tatsächlichen Stunden** deren Summe und können nicht mehr eingegeben werden. **Fortschritt (%)** gibt an, wie weit die Aufgabe ist, von 0 bis 100; mit einer Schätzung zeigt das Feld die verbleibenden Stunden. Der Gantt-Balken zeigt ihn an (Kapitel 4); eine Aufgabe in einem abgeschlossenen Status zählt als 100 %.
9.  **Finanzkontext** (einklappbarer Abschnitt): das Feld **Finanzierungskontext**, um festzuhalten, woher das Geld kommt (z. B. „Förderung XYZ, Budgetposition 42“).
10. **Checkliste**: Zerlegen Sie eine komplexe Aufgabe in kleinere Schritte mit bis zu 1000 Zeichen pro Eintrag.
    *   *Beispiel*: Aufgabe „Release vorbereiten“ → Checkliste: „Version aktualisieren“, „Changelog schreiben“, „Build hochladen“.
    *   Geben Sie einen Eintrag ein und drücken Sie Enter (oder klicken Sie auf die Schaltfläche **+**), um ihn hinzuzufügen.
    *   Haken Sie Einträge nach und nach ab. Eine Prozentanzeige zeigt den Fortschritt (z. B. „67% abgeschlossen“).
    *   Klicken Sie auf die Schaltfläche **X**, um einen Eintrag zu entfernen.
11. **Schlagwörter**: Fügen Sie Kennzeichnungen hinzu, um Ihre Aufgaben zu kategorisieren.
    *   Geben Sie einen Schlagwortnamen ein und drücken Sie Enter (oder klicken Sie auf **+**), um es hinzuzufügen.
    *   Schlagwörter erscheinen als Abzeichen. Klicken Sie auf das **X** an einem Schlagwort, um es zu entfernen.
    *   Nützlich, um Aufgaben nach Thema zu gruppieren (z. B. „frontend“, „dringend“, „design“).
Bei einer gemeinsamen Aufgabe können Sie vorhandene Schlagwörter behalten oder entfernen; dadurch werden die Schlagwörter nicht aus dem Profil ihrer Urheberin oder ihres Urhebers gelöscht. Neue Schlagwörter gehören zu Ihrem Profil.

12. **Markdown-Notizen (persönlich)**: Ein Texteditor für formatierte Notizen mit Formatvorlagen, Links und Code. Aktivieren Sie den Schalter **Vorschau**, um die Darstellung zu sehen.
13. **Beziehungen** (nur vorhandene Aufgaben): Verknüpfen Sie die Aufgabe mit einer anderen Aufgabe desselben Projekts.
    *   **Bezieht sich auf**: Beide Aufgaben behandeln dasselbe Thema; die Beziehung erscheint bei beiden.
    *   **Dupliziert**: Diese Aufgabe wiederholt eine andere; die andere Aufgabe zeigt sie als **Dupliziert durch** an.
    *   Wählen Sie den Typ und die Aufgabe und klicken Sie dann auf **Beziehung hinzufügen**. Das **X** neben einer Beziehung entfernt sie. Dieselbe Beziehung kann nicht zweimal hinzugefügt werden.
    *   Unteraufgaben und Blockierungen haben eigene Felder: Beziehungen verändern den Zeitplan nicht.
14. **Anhänge**: Ziehen Sie Dateien (Drag & Drop) direkt auf den Upload-Bereich oder klicken Sie, um sie auszuwählen.
    *   **Neue Aufgabe**: Die Dateien werden beim Speichern der Aufgabe hochgeladen.
    *   **Vorhandene Aufgabe**: Der Kasten **Anhänge** listet die bereits vorhandenen Dateien mit Größe, hochladender Person und Datum auf. Klicken Sie auf **Datei hochladen** (oder legen Sie Dateien auf dem Kasten ab), um sie sofort hochzuladen, ohne die Aufgabe zu speichern.
    *   Klicken Sie auf das Symbol **Herunterladen**, um eine Datei zu öffnen oder zu speichern. Das funktioniert auch für Dateien, die eine Kollegin oder ein Kollege von einem anderen PC hochgeladen hat: Der Inhalt wird mit der Datenbank übertragen (Kapitel 21).
    *   Nur **die hochladende Person** sieht das Papierkorbsymbol: Nach der Bestätigung von **„Für alle löschen?“** verschwindet die Datei für alle Projektmitglieder.
    *   Höchstens **50 MB** pro Datei. Zulässige Formate: Bilder (png, jpg, jpeg, webp, gif), pdf, Text (txt, md, json, csv), Office- und OpenDocument-Dokumente (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) und zip.
    *   Projektanhänge (die nicht an eine Aufgabe gebunden sind) verwalten Sie im Kasten **Projektdateien** auf dem Dashboard.

Im Bereich Anhänge einer vorhandenen Aufgabe bleibt eine fehlgeschlagene Datei mit **Erneut versuchen** in der Warteschlange. Wird die Datei endgültig abgelehnt, verwirft **Hochladen verwerfen** den lokalen Versuch, sodass Sie andere Änderungen an der Aufgabe speichern können. Eine Datei, die der Server bereits empfangen hat, wird dadurch nicht gelöscht; die Liste wird neu geladen und zeigt sie an.

#### Registerkarte 2: Notizen und Diskussion (nur vorhandene Aufgaben)
Eine in die Aufgabe integrierte **Chat-Oberfläche** für die Kommunikation mit dem Team. Jede Nachricht ist eine **an die Aufgabe angehängte Notiz**, die Sie daher auch auf der Seite Notizen finden (Kapitel 5):
*   Oben listet der Kasten **Verknüpfte Notizen** die Notizen auf, die auf diese Aufgabe verweisen; ein Klick öffnet die Notiz auf der Seite Notizen.
*   Ihre Nachrichten erscheinen rechts (blau), die der anderen Mitglieder links (grau) mit deren Initialen.
*   Jede Nachricht zeigt Verfasser, Datum/Uhrzeit und Inhalt.
*   Schreiben Sie in das Feld **„Notiz schreiben...“** und drücken Sie Enter oder die Senden-Schaltfläche.
*   Bei **Ihren** Nachrichten finden Sie den Stift (öffnet die Notiz zum Bearbeiten auf der Seite Notizen) und den Papierkorb (Löschen mit Bestätigung). Nachrichten anderer Personen sind schreibgeschützt.
*   Die anderen Projektmitglieder erhalten eine Benachrichtigung über die neue Notiz.

> **Hinweis:** Diese Diskussion gehört zu einer einzelnen Aufgabe. Für einen allgemeinen Projekt-Chat verwenden Sie die Seite **Nachrichten** (Kapitel 19).

#### Registerkarte 3: Verlauf (nur vorhandene Aufgaben)
Zeigt die **Aktivität** der Aufgabe, die neueste zuerst: Erstellung, Änderungen an Titel, Typ, Status, Priorität, zuständiger Person, Daten, geschätztem Aufwand und übergeordneter Aufgabe (mit altem und neuem Wert), Bearbeitungen der Beschreibung, hinzugefügte Notizen sowie hinzugefügte oder entfernte Beziehungen und Blockierungen. Jeder Eintrag nennt, wer ihn wann vorgenommen hat. Gibt es noch keine Aktivität, sehen Sie *„Noch kein Verlauf“*.

### Aufgabe speichern

Klicken Sie auf **Aufgabe erstellen** oder **Aktualisieren**. Während des Speicherns bleiben die Bedienelemente deaktiviert. Der Editor schließt sich, sobald Aufgabe, Checkliste und angeforderte Dateien bestätigt sind.

Schlägt ein Schritt fehl, bleibt der Editor mit der Fehlermeldung und Ihrem Entwurf geöffnet. Beheben Sie das Problem und versuchen Sie es im selben Editor erneut: Bereits bestätigte Ergebnisse bleiben erhalten, ohne doppelte Aufgaben, Checklisteneinträge oder Anhänge zu erzeugen. Diese Schritte sind getrennte Vorgänge: Eine Aufgabe kann bereits existieren, während eine Datei noch hochgeladen werden muss. Wenn Sie den Editor bewusst schließen, werden nicht gespeicherte Änderungen und ausstehende Dateien verworfen; bestätigte Elemente bleiben gespeichert.

Schlagwörter und Checklisteneinträge bleiben beim erneuten Öffnen erhalten. Daten behalten den gewählten lokalen Tag und die gewählte Uhrzeit. Optionale Felder lassen sich leeren; verhindern Einschränkungen der Terminplanung dies, können Sie die betroffenen Felder anhand einer Fehlermeldung korrigieren. Wenn Sie eine Aufgabe aus dem Gantt-Diagramm öffnen, wird der vollständige Datensatz geladen: Daten, die nur zum Zeichnen eines Balkens abgeleitet wurden, werden nicht zu geplanten Daten.

**Schließen** verwirft nicht gespeicherte Änderungen. **Prüfung anfordern** ist bei vorhandenen Aufgaben verfügbar und benachrichtigt das ausgewählte Mitglied.

---

## Der Planner: Ordnung und Präzision

Öffnen Sie die Seite **„Planner“** (oder klicken Sie in den Projektdetails auf **„Zum Planner“**).

Die Ansicht **Planner** eignet sich ideal zum Planen und Organisieren.

### Bedienelemente in der Kopfzeile
*   **Projektauswahl**: Eine Dropdown-Liste zum Wechseln zwischen Ihren Projekten. Der Eintrag **„Projekt auswählen...“** führt Sie zur Seite Projekte.
*   **Suche** (**„Suchen...“**): Filtert die Aufgaben nach dem Text in Titel oder Beschreibung.
*   **+ Aufgabe**: Die blaue Schaltfläche zum Anlegen einer neuen Aufgabe (deaktiviert, wenn kein Projekt ausgewählt ist).

### Die Aufgabenliste
Hier sehen Sie Ihre Aufgaben untereinander, jeweils mit:

*   **Ziehgriff** (⋮⋮): Fassen Sie die Zeile an, um **Aufgaben neu anzuordnen**, indem Sie sie nach oben oder unten ziehen. LibrePM speichert die neue Reihenfolge automatisch.
*   **Kontrollkästchen**: Klicken Sie in das Kästchen, um eine Aufgabe zwischen Erledigt und Zu erledigen umzuschalten. Erledigte Aufgaben erscheinen durchgestrichen und grau.
*   **Titel**: Ein Klick darauf öffnet den vollständigen Aufgaben-Editor.
*   **Visuelle Hinweise**:
    *    **Abzeichen Überfällig**: Ist die Frist abgelaufen und die Aufgabe nicht erledigt, erscheint ein rotes Abzeichen „Überfällig“, und die Zeile erhält einen roten Rand.
    *    **Prioritätsabzeichen**: Ein farbiges Abzeichen mit dem Namen der Priorität.
    *    **Frist**: Das Fälligkeitsdatum mit einem Kalendersymbol.
    *    **Eigentümer** und  **Zuständig**: Wer für die Aufgabe verantwortlich ist.
    *    **Checklistenfortschritt**: Wie viele Untereinträge erledigt sind (z. B. „3/5“).

### Schnellaktionen
*   **Notizen-Schaltfläche**: Eine Schaltfläche an jeder Aufgabe, die Sie direkt zur Seite Notizen führt, gefiltert auf diese Aufgabe, ohne den vollständigen Editor zu öffnen.
*   **Drei-Punkte-Menü** (⋮):
    *   **Als erledigt markieren** / **Wieder öffnen**: Ändert den Status der Aufgabe.
    *   **Aufgabe löschen**: Entfernt die Aufgabe (mit Bestätigung).

### Leerer Zustand
Gibt es keine Aufgaben, sehen Sie die Meldung: *„Keine Aufgaben gefunden. Klicken Sie auf „+ Aufgabe“, um eine zu erstellen.“*

### Tabellenansicht
Die Schaltfläche **Tabelle** neben **Liste** oben zeigt die Aufgaben des Projekts in einer Tabelle. LibrePM merkt sich die Wahl auf diesem Computer für Ihr Profil.

*   **Spalten und Sortierung**: Klicken Sie auf eine Spaltenüberschrift, um aufsteigend zu sortieren, und erneut für die absteigende Reihenfolge. Prioritäten folgen ihrer Stufe, leere Werte bleiben unten. Mit **Spalten** wählen Sie, welche angezeigt werden; der Titel bleibt immer sichtbar.
*   **Filter**: **Text** durchsucht Titel und Beschreibung; **Typ**, **Status**, **Priorität** und **Zuständig** zeigen nur den gewählten Wert (**Alle** schaltet sie aus); **Nur überfällige** zeigt Aufgaben, deren Frist abgelaufen ist und die nicht erledigt sind. Über der Tabelle sehen Sie die Anzahl der angezeigten Aufgaben und die aktiven Filter: Klicken Sie auf einen Filter, um ihn zu entfernen, oder auf **Filter zurücksetzen**.
*   **Gruppieren nach**: fasst die Aufgaben nach Status, Typ, Priorität oder Zuständigkeit zusammen, mit der Anzahl der Aufgaben pro Gruppe.
*   **Gespeicherte Ansichten**: **Als Ansicht speichern** bewahrt Filter, Sortierung, Gruppierung und Spalten unter einem Namen auf. Ansichten sind privat, gehören zu dem Projekt, in dem Sie sie speichern, und lassen sich über das Ansichtsmenü wieder öffnen; **Ansicht löschen** entfernt eine Ansicht nach einer Bestätigung.
*   **Details**: Klicken Sie auf den Titel einer Aufgabe, um sie rechts neben der Tabelle zu öffnen. Dort ändern Sie Status und Priorität, ohne die Tabelle zu verlassen, oder öffnen mit **Editor öffnen** den vollständigen Editor.
*   **Breite**: Ziehen Sie die Linie zwischen Tabelle und Details, um die Aufteilung zu ändern. Mit der Tastatur setzen Sie den Fokus auf die Linie und verwenden die Pfeiltasten links und rechts, Pos1 oder Ende. LibrePM merkt sich die Breite. In schmalen Fenstern erscheinen die Details unter der Tabelle.

Beispiel: Um überfällige Meilensteine zu verfolgen, wählen Sie **Typ** → **Meilenstein**, aktivieren **Nur überfällige** und speichern das Ergebnis als Ansicht mit dem Namen „Überfällige Meilensteine“.

---

## Das Kanban-Board: der Arbeitsablauf

Öffnen Sie **Kanban**, um die Aufgaben nach Status gruppiert zu sehen.

### 1. Dynamische Spalten
Die Spalten werden aus den Systemstatus geladen: **Zu erledigen**, **In Bearbeitung**, **Prüfung**, **Erledigt**, **Blockiert** und **Abgesagt**. Jeder Spaltenkopf zeigt:
*   Das **Statussymbol** und den **Namen** auf farbigem Hintergrund.
*   Ein **Zählabzeichen** mit der Anzahl der Aufgaben in dieser Spalte.

### 2. Intelligentes Drag & Drop
*   **Greifen und verschieben**: Klicken Sie auf eine Karte, halten Sie die Maustaste gedrückt und ziehen Sie sie in eine andere Spalte.
*   Lassen Sie die Maustaste los. Der Status der Aufgabe ändert sich **automatisch und sofort** (eine Meldung bestätigt „Aufgabe verschoben nach“).
*   Die gezogene Karte neigt sich leicht und erhält einen Schatteneffekt.
*   Ein gestrichelter blauer Rand hebt die Zielspalte hervor.

Der Status ändert sich direkt auf dem Board, ohne dass der Editor geöffnet wird.

### 3. Die erweiterte Karte
Jede Karte bietet diese Aktionen und Details:
*   **Farbiger Rand**: Die linke Seite der Karte trägt die Farbe der **Priorität** (rot Kritisch, orange Hoch, blau Mittel, grau Niedrig).
*   **Titel**: Der Name der Aufgabe, hervorgehoben.
*   **Beschreibung**: Eine gekürzte Vorschau (2 Zeilen) der Aufgabenbeschreibung.
*   **Prioritätsabzeichen**: Eine farbige Kennzeichnung mit dem Namen der Priorität.
*   **Checklistenabzeichen**: Zeigt den Fortschritt der Unteraufgaben auf einen Blick (z. B. `2/4`).
*   **Frist**: Tag und Monat der Frist. Ist sie überschritten, wird sie **rot** und erhält ein Warnsymbol.
*   **Timer**:
    *   Jede Karte hat eine Schaltfläche **Play (▶)** („Timer starten“). Klicken Sie darauf, um den Timer für diese Aufgabe zu starten: Es ist derselbe einzige Timer wie auf der Seite **Zeiterfassung** (Kapitel 20), und er läuft beim Seitenwechsel weiter. Die Schaltfläche sehen Personen, die im Projekt Zeit erfassen dürfen.
    *   **Automatik**: Wenn Sie den Timer starten, wechselt eine Aufgabe, die noch nicht „In Bearbeitung“ ist, von selbst dorthin, sofern Sie Aufgaben bearbeiten dürfen und ihr Workflow den Wechsel erlaubt.
    *   Der rechte Rand der Karte der laufenden Aufgabe wird **grün**, und ihre Schaltfläche wird zu **Stopp (■)** („Timer stoppen“). Die obere Leiste zeigt den laufenden Timer auf jeder Seite. Es läuft immer nur ein Timer: Läuft er für eine andere Aufgabe, bittet LibrePM Sie, ihn zuerst anzuhalten.
    *   Ein Klick auf **Stopp (■)** öffnet das Fenster, in dem Sie entscheiden, ob Sie die Zeit mit Minuten, Tag und Art der Arbeit speichern oder verwerfen. Ohne Ihre Entscheidung wird nichts erfasst.
    *   Gespeicherte Zeit fließt in die Tatsächlichen Stunden der Aufgabe und in die Zeit-Heatmap unter Analysen ein (Kapitel 11).
*   **Schnellmenü** (⋮): Die drei Punkte oben rechts bieten **Bearbeiten** (öffnet den Editor) und **Löschen** (mit Bestätigung).

### 4. Filter und Bedienelemente
*   **Projektauswahl**: Wechselt das auf dem Board angezeigte Projekt.
*   **„Aufgaben suchen...“**: Filtert das Board sofort nach Titel.
*   **+ Aufgabe**: Legt eine neue Aufgabe an.
*   **Aktualisieren**: Lädt Aufgaben und laufende Timer neu vom Server.

### 5. Spalten, Zeilen und Iteration
Über dem Board finden Sie die Board-Optionen:
*   **Spalten**: gruppiert die Karten nach **Status** (Standard), **Zuständige Person**, **Priorität**, **Iteration** oder **Typ**. Wenn Sie eine Karte in eine andere Spalte ziehen, ändert sich dieses Feld der Aufgabe: Bei Spalten nach zuständiger Person geht die Karte zum Beispiel an die Person der Zielspalte. Auch **Version** steht zur Wahl: Jede Spalte ist eine Version des Projekts, dazu **Keine Version**; archivierte Versionen werden nicht mehr angeboten. Im Kanban zeigt die Spalte einer archivierten Version weiterhin ihre Aufgaben, nimmt aber keine neuen an.
*   **Zeilen**: teilt das Board in Zeilen nach zuständiger Person, Priorität oder Typ. Wird eine Karte in einer anderen Zeile abgelegt, ändert sich auch dieses Feld.
*   **Iteration**: zeigt alle Aufgaben, nur die der aktiven Iteration, nur das Backlog oder eine einzelne Iteration.

Das Board liest die Aufgaben des Projekts und legt keine Kopien an: Was Sie hier verschieben, ist dieselbe Aufgabe wie im Planner und im Gantt. Statt zu ziehen können Sie das Menü **⋮ → Verschieben nach** verwenden.

Ist für den Typ der Aufgabe ein Arbeitsablauf festgelegt (Kapitel 13), bietet das Board nur die erlaubten Status an; ein Ziehen in einen nicht erlaubten Status wird mit einem Hinweis abgelehnt.

### 6. WIP-Limits
Bei Spalten nach Status öffnet die Schaltfläche **WIP-Limits** die Felder für die höchste Zahl von Aufgaben, die Sie gleichzeitig in jedem Status haben wollen (leer = kein Limit), dann **Limits speichern**.
*   Die Kopfzeile zeigt Anzahl und Limit, zum Beispiel `3 / 2`.
*   Eine Spalte am Limit hat einen gelben Rand; über dem Limit einen roten Rand und den Text **Über dem WIP-Limit**.
*   Das Limit ist ein Hinweis: Keine Verschiebung wird blockiert.

## Backlog und Iterationen

Die Schaltfläche **Backlog und Iterationen** neben **Board** öffnet die Planung in kurzen Arbeitsabschnitten.

### Das Backlog
Rechts steht das **Backlog**: die offenen Aufgaben, die in keiner Iteration sind. Über das Menü **Zu einer Iteration hinzufügen…** jeder Zeile kommt die Aufgabe in eine offene Iteration.

### Eine Iteration anlegen
**Neue Iteration** fragt nach **Name**, **Ziel**, **Beginn**, **Ende** und **Kapazität in Stunden** (die Zeit, die das Team insgesamt einbringen kann). Nach **Iteration erstellen** zeigt die Karte:
*   die geschätzten zugesagten Stunden im Verhältnis zur Kapazität, mit einem Balken; übersteigt die Arbeit die Kapazität, erscheint **Mehr Arbeit als Kapazität**;
*   wie viele Aufgaben von allen erledigt sind;
*   die Liste der Aufgaben, jede mit einer Schaltfläche, um sie ins Backlog zurückzuschicken.

Auch der Aufgabeneditor hat die Felder **Iteration** und **Version**, im Planungsbereich.

### Starten und abschließen
*   **Iteration starten** macht sie aktiv. Ein Projekt hat jeweils nur eine aktive Iteration.
*   **Iteration abschließen** fragt nach einer Bestätigung, schickt unerledigte Aufgaben ins Backlog zurück und bewahrt eine Zusammenfassung: zugesagte, erledigte, ins Backlog zurückgegangene Aufgaben und erledigte Stunden. Die Zusammenfassung enthält nur Summen, nie Angaben pro Person.
*   Abgeschlossene Iterationen bleiben unter **Abgeschlossene Iterationen** mit ihrer Zusammenfassung; sie nehmen keine neuen Aufgaben auf.
*   Im Feld **Retrospektive** notieren Sie, was gut lief und was sich ändern soll, dann **Retrospektive speichern**.

Wer das Projekt nur lesen darf, sieht Backlog, Iterationen und Limits ohne die Befehle zum Ändern.

---

## Checkliste

Mit einer Checkliste zerlegen Sie eine Aufgabe wie „Release vorbereiten“ in überprüfbare Schritte.

1. Öffnen Sie die Aufgabe im Planner oder wählen Sie auf ihrer Kanban-Karte **Bearbeiten**.
2. Fügen Sie in der Checkliste mit Enter „Changelog aktualisieren“ und „Artefakte prüfen“ hinzu.
3. Wählen Sie **Aktualisieren**, um zu speichern.
4. Haken Sie bei der nächsten Bearbeitung die erledigten Schritte ab und speichern Sie. Verschieben Sie die Aufgabe nach Erledigt, sobald die gesamte Arbeit abgeschlossen ist.

---

## Arbeitsablauf

1.  **Eingehende Aufgaben erfassen**: Legen Sie im Laufe des Tages jede Idee im **Eingang** ab; verschieben Sie sie in ein Projekt, wenn Sie Zeit haben.
2.  **Den Tag beginnen**: Öffnen Sie das Kanban und sehen Sie sich die Spalte „In Bearbeitung“ an.
3.  **Fokus**: Klicken Sie bei der wichtigsten Aufgabe auf „Play“. Der Timer startet, der Status wird aktualisiert.
4.  **Durchführung**: Arbeiten Sie. Wenn Sie Informationen brauchen, öffnen Sie die Aufgabe und sehen Sie in den Anhängen oder der Checkliste nach.
5.  **Fertigstellung**: Wenn Sie fertig sind, ziehen Sie die Karte nach „Erledigt“. Stoppen Sie den Timer, falls noch nicht geschehen.
6.  **Rückblick**: Sehen Sie sich am Ende des Tages die Spalte „Erledigt“ an, um die abgeschlossene Arbeit zu überprüfen.

---

## Nächstes Kapitel

Siehe Kapitel 4: **Planung und Gantt**.
