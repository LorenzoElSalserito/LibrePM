# Kapitel 2: Projekte

Ein **Projekt** fasst Aufgaben, Notizen und zugehörige Daten rund um ein Ziel zusammen, etwa eine Renovierung oder eine Marketingkampagne.

Aufgaben und Notizen sind mit ihrem Projekt verknüpft.

---

## Das erste Projekt anlegen

### 1. Wohin?
Klicken Sie im Menü links auf **„Projekte“**.

### 2. Wie?
1. Oben rechts befindet sich eine blaue Schaltfläche: **„+ Neues Projekt“**. Klicken Sie darauf.
   *   Wenn Sie noch kein Projekt haben, finden Sie in der Mitte der Seite außerdem die Schaltfläche **„Projekt erstellen“**.
2. Ein kleines Fenster (ein „Popup“) erscheint und fragt zwei Dinge ab:
    *   **Titel**: Geben Sie einen eindeutigen Namen ein (z. B. „Unternehmenswebsite“). Das Feld ist erforderlich: Solange es leer ist, bleibt die Schaltfläche „Erstellen“ deaktiviert.
    *   **Beschreibung**: Erläutern Sie, was zu tun ist (z. B. „Unternehmenswebsite neu gestalten“). Die Angabe ist optional, hilft aber als Erinnerung.
    *   **Übergeordnetes Projekt**: Belassen Sie **„Keines (oberste Ebene)“** für ein eigenständiges Projekt oder wählen Sie ein aktives Projekt, um ein Unterprojekt anzulegen.
3. Klicken Sie auf **„Erstellen“** (oder drücken Sie Enter; mit **„Abbrechen“** verwerfen Sie den Vorgang).

Das neue Projekt wird automatisch zum **aktuellen Projekt** (dem Projekt, das Planner, Kanban, Gantt und Kalender anzeigen).

> **Tipp:** Sie können ein Projekt auch über die **Befehlspalette** anlegen: Drücken Sie **Ctrl+K** und wählen Sie, ohne etwas in das Suchfeld einzugeben, **„Neues Projekt“** aus der Anfangsliste.

> **Wer darf was:** Wer das Projekt anlegt, ist sein **Eigentümer**. Weitere Mitglieder können **Editor** (sie dürfen Änderungen vornehmen) oder **Betrachter** (nur Lesezugriff) sein. Siehe Kapitel 6.

---

## Unterprojekte, Status und Phase

Ein Projekt kann **Unterprojekte** in beliebiger Tiefe enthalten: zum Beispiel ein Programm mit seinen Arbeitspaketen.

*   **Unterprojekt anlegen**: Wählen Sie im Drei-Punkte-Menü (⋮) der Projektkarte **„Neues Unterprojekt“**: Das übergeordnete Projekt ist bereits ausgewählt. Sie können das **Übergeordnete Projekt** auch im Fenster „Neues Projekt“ auswählen.
*   **Projekt verschieben**: Ändern Sie auf der Registerkarte **Info** der Projektdetails das **Übergeordnete Projekt** oder wählen Sie **„Keines (oberste Ebene)“**. Die Liste bietet weder das Projekt selbst noch seine eigenen Unterprojekte an, sodass kein Zyklus entstehen kann.
*   **In der Liste** folgt jedes Unterprojekt auf sein übergeordnetes Projekt, hat einen blauen linken Rand und die Zeile **„Unterprojekt von …“**; das übergeordnete Projekt zeigt an, wie viele Unterprojekte es hat.
*   **Wer darf das**: Anlegen oder Verschieben erfordert die Rolle Eigentümer, Administrator oder Editor im neuen übergeordneten Projekt. Wer nur das Unterprojekt bearbeitet, speichert es ohne Rechte am übergeordneten Projekt; ist das übergeordnete Projekt für diese Person nicht sichtbar, zeigt das Feld „Aktuelles übergeordnetes Projekt (nicht mit Ihnen geteilt)“.

Auf der Registerkarte **Info** können Sie außerdem festlegen:

*   **Status**: Im Plan, Gefährdet, Außer Kontrolle, Pausiert, Geschlossen. Dies ist Ihre eigene Einschätzung, unabhängig von der Zustandsfarbe, die aus den überfälligen Aufgaben berechnet wird.
*   **Lebenszyklusphase**: Konzept, Initiierung, Planung, Durchführung, Überwachung, Abschluss.

Beide erscheinen auf der Karte als Kennzeichnungen mit Text und Symbol. **„Nicht festgelegt“** entfernt sie. Das Archivieren bleibt eine eigene Aktion (siehe unten).

---

## Die Zustandsfarbe

Rand und Fortschrittsbalken der Karte zeigen den Zustand des Projekts, berechnet aus den überfälligen Aufgaben anhand der folgenden Schwellenwerte. Er ist unabhängig vom **Status**, den Sie selbst wählen.

*   **Kein farbiger Rand (OK)**: Es gibt keine überfälligen Aufgaben.
*   **Gelber Rand (WARNING)**: Es gibt 1 bis 3 überfällige Aufgaben.
*   **Roter Rand (CRITICAL)**: Es gibt mehr als 3 überfällige Aufgaben. Auch der Fortschrittsbalken wird rot.

Eine Aufgabe ist „überfällig“, wenn ihre Frist abgelaufen ist und sie nicht den Status Erledigt hat.

### Was zeigt die Projektkarte?
Jede Projektkarte zeigt nützliche Informationen auf einen Blick:
*   **Beschreibung**: Der Text, den Sie beim Anlegen eingegeben haben.
*   **Aufgabenfortschritt**: Ein Zähler mit den erledigten Aufgaben im Verhältnis zur Gesamtzahl (z. B. „3/10 Aufgabe“).
*   **Anzahl überfälliger Aufgaben**: Gibt es überfällige Aufgaben, erscheint ein roter Hinweis (z. B. „2 Verspätet“).
*   **Fortschrittsbalken**: Ein schmaler Balken, der anzeigt, wie viele Aufgaben erledigt sind.
*   **Archivsymbol**: Ist das Projekt archiviert, erscheint der Titel durchgestrichen mit einem Archivsymbol, und die Karte ist grau.

---

## Öffnen, schließen und archivieren

### 1. Projekt öffnen
Um die Projektdetails anzuzeigen, klicken Sie unten auf der Karte auf die Schaltfläche **„Projekt öffnen“** (bei archivierten Projekten ist die Schaltfläche deaktiviert). Dadurch öffnet sich das Fenster **Projektdetails**.

#### Das Fenster Projektdetails
Das Fenster enthält **vier Registerkarten**:

*   **Info**: Hier bearbeiten Sie **Projektname**, **Beschreibung**, **Übergeordnetes Projekt**, **Status** und **Lebenszyklusphase**. Klicken Sie abschließend auf **„Änderungen speichern“**.
*   **Notizen**: Zeigt die neuesten Notizen des Projekts. Die Schaltfläche **+** legt sofort eine neue Projektnotiz an (sie wird auf der Seite Notizen geöffnet); ein Klick auf eine Notiz öffnet sie auf der Seite Notizen. Bei mehr als fünf Notizen erscheint der Link **„Alle anzeigen“**.
*   **Team**: Die Schaltfläche **„Teamverwaltung öffnen“** öffnet ein Fenster, in dem Sie die **Mitglieder** des Projekts mit ihrer Rolle sehen (und alle außer dem Eigentümer mit dem Papierkorbsymbol entfernen können). Auf der Registerkarte **Hinzufügen** können Sie einen LibrePM-Benutzer hinzufügen (**„LibrePM-Benutzer verbinden“**) oder einen lokalen Benutzer anlegen (**„Lokalen Benutzer erstellen“**) und dabei die **Rolle** wählen (Editor oder Betrachter). Nur der Eigentümer kann Mitglieder hinzufügen.
*   **Module**: Schalter, mit denen Sie die Funktionsmodule des Projekts aktivieren oder deaktivieren: **Zeiterfassung**, **Planung**, **Finanzen** und **Förderaufrufe und Stakeholder**. Klicken Sie auf **„Änderungen speichern“**, um Ihre Auswahl zu speichern.
*   **Angebotene Aufgabentypen**: Auf derselben Registerkarte wählen Sie, welche Aufgabentypen das Projekt anbietet. Aufgaben und Sammelaufgaben sind immer verfügbar; bestehende Aufgaben behalten ihren Typ, auch wenn Sie ihn ausschalten.
*   **Plugins**: Unten auf der Registerkarte schaltet, wer das Projekt verwaltet, die unter **Einstellungen → Plugins** installierten Plugins ein. Der Schalter wirkt sofort, ohne **„Änderungen speichern“** (Kapitel 13).

> **Hinweis:** In der aktuellen Version werden die Moduleinstellungen am Projekt gespeichert, alle Seiten bleiben aber trotzdem über die Seitenleiste erreichbar.

Unten im Fenster finden Sie:
*   **Löschen** (rote Schaltfläche, links): Löscht das Projekt endgültig (mit Bestätigung).
*   **Archivieren / Wieder öffnen** (graue Schaltfläche, links): Archiviert ein abgeschlossenes Projekt oder öffnet ein archiviertes Projekt wieder.
*   **Zum Planner** (grüne Schaltfläche, rechts): Macht das Projekt zum aktuellen Projekt und wechselt direkt in die Ansicht Planner, damit Sie mit den Aufgaben beginnen können.

### 2. Projekt bearbeiten
Falscher Name? Klicken Sie auf **„Projekt öffnen“**, bleiben Sie auf der Registerkarte **Info**, ändern Sie Name oder Beschreibung und klicken Sie auf **„Änderungen speichern“**.

Betrachter können das Projekt weder bearbeiten noch archivieren oder wieder öffnen.

### 3. Schnellaktionen auf der Karte
Jede Projektkarte hat oben rechts ein **Drei-Punkte-Menü** (⋮) mit Schnellaktionen:
*   **Archivieren** (oder **Wieder öffnen**, wenn bereits archiviert): Legt das Projekt ab, ohne es zu löschen.
*   **Löschen**: Entfernt das Projekt endgültig (mit Bestätigung).

### 4. Projekt archivieren
Arbeit abgeschlossen? Werfen Sie sie nicht weg! Sie können das Projekt ablegen (**Archivieren**).
1. Klicken Sie auf die drei Punkte (⋮).
2. Wählen Sie **„Archivieren“**.
Das Projekt verschwindet aus der Hauptliste, geht aber nicht verloren! Seine Unterprojekte bleiben, wo sie sind, und nennen weiterhin ihr archiviertes übergeordnetes Projekt.

### 5. Frühere Arbeiten ansehen
Möchten Sie abgeschlossene Projekte sehen?
1. Aktivieren Sie oben auf der Seite Projekte den Schalter **„Archivierte anzeigen“**.
2. Jetzt zeigt die Liste **nur** archivierte Projekte: Sie sind grau und haben einen durchgestrichenen Titel, damit Sie erkennen, dass sie abgeschlossen sind. Schalten Sie den Schalter aus, um zu den aktiven Projekten zurückzukehren.
3. Wenn Sie ein Projekt wieder öffnen möchten, klicken Sie auf die drei Punkte und wählen Sie **„Wieder öffnen“**.

---

## Endgültig löschen (Vorsicht!)
Wenn Sie ein Projekt versehentlich angelegt haben und es endgültig löschen möchten:
1. Klicken Sie auf die drei Punkte (⋮).
2. Wählen Sie **„Löschen“**.
3. Es folgt eine Bestätigungsabfrage (**„Projekt löschen?“**) mit der Schaltfläche **„Projekt löschen“**. Wenn Sie bestätigen, **verschwindet** das Projekt mit allen seinen Aufgaben und Notizen. Seine **Unterprojekte bleiben erhalten** und wechseln auf die oberste Ebene. Mit Vorsicht verwenden!

Sie können auch im Fenster **Projektdetails** über die rote Schaltfläche **„Löschen“** unten links löschen.

> **Hinweis:** Nur der **Eigentümer** des Projekts kann es löschen. Als Editor oder Betrachter wird das Löschen abgelehnt.

---

## Mit einer Vorlage beginnen
Sie möchten nicht bei null anfangen? LibrePM bietet eine **Galerie** mit vorkonfigurierten Projektvorlagen! Öffnen Sie in der Seitenleiste die Seite **Galerie**, um Vorlagen zu durchsuchen und zu verwenden. Mehr dazu in Kapitel 10.

---

## Nächstes Kapitel

Siehe Kapitel 3: **Aufgaben, Planner und Kanban**.
