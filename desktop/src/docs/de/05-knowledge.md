# Kapitel 5: Notizen, Kennzahlen und Datenverwaltung

**Notizen** enthalten Dokumente und Informationen, die mit Projekten oder Aufgaben verknüpft sind. Dieses Kapitel behandelt außerdem Kennzahlen, Markdown und die Exportwerkzeuge.


---

## Notizen

**Notizen** sind Seiten, auf denen Sie in Markdown alles schreiben können, was Sie möchten.
Beispiel: „Ideen für das neue Logo“, „Besprechungsprotokoll“, „Warum wir diesen Lieferanten gewählt haben“.

Öffnen Sie in der Seitenleiste die Seite **„Notizen“**: Der Seitentitel lautet **„Notizen und Feed“**.

> **Ein Projekt ist erforderlich:** Die Seite Notizen arbeitet immer im Kontext des **aktuellen Projekts**. Haben Sie noch kein Projekt, sehen Sie die Meldung *„Wählen Sie ein Projekt aus oder erstellen Sie eines, um Notizen zu verwalten.“*
Die Suche auf der Seite Notizen umfasst gemeinsame Projektnotizen entsprechend den Zugriffsrechten. Die persönliche Suche liefert nur Ihre eigenen, nicht gelöschten Notizen nach Titel oder Inhalt; `%`, `_` und `!` gelten als gewöhnliche Zeichen und erweitern die Ergebnisse nicht.


### So legen Sie eine Notiz an
1. Klicken Sie oben rechts auf **„Neue Notiz“**.
2. Ein Dialog fragt ab:
    *   **Titel** (erforderlich): Geben Sie der Notiz einen Namen (z. B. „Logo-Ideen“).
    *   **Notiztyp**: Um welche Art von Notiz handelt es sich? Wählen Sie zwischen *Memo* (Standard), *Begründung*, *Besprechungsnotiz*, *Risikonotiz*, *Fördernotiz*, *Sponsorennotiz*, *Prüfnotiz*, *Entscheidung* und *Briefing*.
    *   **Zuordnen zu**: Verknüpfen Sie die Notiz mit dem **Aktuellen Projekt** oder mit einer **Bestimmten Aufgabe**.
    *   Wenn Sie „Bestimmte Aufgabe“ wählen, erscheint eine Dropdown-Liste mit den Aufgaben des Projekts.
3. Klicken Sie auf **„Notiz erstellen“**.

> **Tipp:** Haben Sie die Seitenleiste bereits nach einer Aufgabe gefiltert, ist diese Aufgabe im Dialog vorausgewählt.

Sie können Notizen auch an anderen Stellen der App anlegen: auf der Notizen-Registerkarte des **Aufgaben-Editors** (Kapitel 3) und im Kasten **„Projektnotizen“** auf dem Dashboard (siehe unten).

### Notizen verknüpfen
Notizen stehen nicht für sich allein: Sie sind immer mit einem **Projekt** oder einer **Aufgabe** verknüpft.
Beispiel: Die Notiz „Logo-Ideen“ gehört zum Projekt „Website“.

### Mit dem Team geteilte Notizen
Notizen werden mit allen **Projektmitgliedern** geteilt (Kapitel 6):
*   Jedes Mitglied (Eigentümer, Editor oder Betrachter) kann die Notizen des Projekts und seiner Aufgaben **lesen**.
*   Nur die **Verfasserin oder der Verfasser** einer Notiz kann sie bearbeiten oder löschen.
*   Wenn jemand eine Notiz anlegt, erhalten die anderen Projektmitglieder eine **Benachrichtigung** in der Glocke.

> **Notizen ≠ Nachrichten:** Notizen sind Dokumente, die an ein Projekt oder eine Aufgabe angehängt sind. Für eine freie Unterhaltung mit dem Team verwenden Sie die Seite **Nachrichten** (Kapitel 19).

### Notizbereiche (Feed)
Die Seite Notizen hat links eine Seitenleiste mit drei **Bereichsschaltflächen**:
*   **Alle**: Alle Notizen in den Projekten, in denen Sie Mitglied sind.
*   **Eingang**: Notizen, die **andere** Mitglieder in Ihren Projekten geschrieben haben.
*   **Gesendet**: Notizen, die **Sie** geschrieben haben.

> **Hinweis:** Der Feed enthält Notizen aus **allen** Projekten, denen Sie angehören, nicht nur aus dem aktuellen. Wenn Sie den Bereich wechseln, wird der Kontextfilter zurückgesetzt.

### Filter
Unter den Bereichsschaltflächen können Sie die Liste weiter eingrenzen:
*   **Alle Kontexte**: Der Feed des ausgewählten Bereichs.
*   **Projekt**: Nur Notizen, die direkt an das aktuelle Projekt angehängt sind.
*   **Aufgabe**: Nur die Notizen einer Aufgabe (zur Auswahl erscheint eine Dropdown-Liste **„Aufgabe auswählen...“**).
*   **Alle Typen**: Ein Menü, um nur einen Notiztyp anzuzeigen (z. B. nur *Entscheidungen*).
*   **Nur Nachweise** (Schildsymbol): Zeigt nur Notizen, die als Nachweis markiert sind.

Oben rechts gibt es außerdem das Feld **„Notizen suchen...“**, das Notizen nach Titel und Inhalt filtert.

### Die Notizliste
Jede Notiz in der Liste zeigt ihren Titel, eine Vorschau des Inhalts und das Datum der letzten Änderung. Außerdem:
*   Ein **grüner linker Rand** kennzeichnet Ihre Notizen, ein **grauer** die Notizen anderer Personen (bei diesen wird auch der Name der verfassenden Person angezeigt).
*   Ein Schildsymbol kennzeichnet eine Notiz als **Nachweis**, ein Vorhängeschloss eine **Eingefrorene** Notiz.

### Der Editor
Wenn Sie eine Notiz auswählen, zeigt der Hauptbereich einen Markdown-Editor. Es gibt **drei Modi** (Schaltflächen oben rechts):
*   **Editor**: Schreiben und Bearbeiten des Markdown-Quelltexts.
*   **Editor + Vorschau**: Editor und Live-Vorschau nebeneinander.
*   **Vorschau**: Nur das dargestellte Ergebnis.

Neben dem Titel können Sie den **Typ** der Notiz ändern. Die Schaltfläche **„Speichern“** wird **grün**, wenn es nicht gespeicherte Änderungen gibt, und zeigt **„Gespeichert“**, wenn alles auf dem neuesten Stand ist.

> **Schreibgeschützt**: Hat jemand anders eine Notiz geschrieben, können Sie sie lesen, aber nicht bearbeiten. Neben dem Titel erscheint das Abzeichen **„Schreibgeschützt“**, und der Editor zeigt nur die Vorschau.

### Nachweis, Einfrieren und Revisionen
Bei Ihren eigenen Notizen stehen Ihnen einige Governance-Werkzeuge zur Verfügung:
*   **Als Nachweis markieren** (Schildsymbol): Kennzeichnet die Notiz als dokumentarischen Nachweis (z. B. ein Protokoll, das Sie aufbewahren müssen). Ein erneuter Klick bewirkt **„Nachweis entfernen“**.
*   **Notiz einfrieren** (Vorhängeschloss-Symbol): Sperrt die Notiz. Eine **Eingefrorene** Notiz kann nicht bearbeitet werden, bis Sie sie mit **„Notiz freigeben“** entsperren.
*   **Revisionen** (Uhrsymbol, für alle verfügbar): Öffnet den Verlaufsbereich. Jedes Mal, wenn Sie eine Änderung am Inhalt speichern, legt LibrePM eine nummerierte Revision an. Klicken Sie auf eine Revision, um sie wieder in den Editor zu laden, und dann auf **„Speichern“**, um sie wiederherzustellen.

### Notizen löschen
Notizen, die Sie verfasst haben, löschen Sie über das **Papierkorbsymbol** an der Notiz in der Liste. Sie werden um Bestätigung gebeten.

### Wer eine Notiz liest
Die Schaltfläche neben dem Notiztyp zeigt, wer sie lesen darf; der Autor ändert das jederzeit:
*   **Alle im Projekt**: alle, die das Projekt lesen, wie bisher.
*   **Projektteam**: nur Mitglieder, die Notizen schreiben dürfen.
*   **Ausgewählte Rollen**: nur die angehakten Rollen (Eigentümer, Administrator, Bearbeiter, Leser und die Rollen des Katalogs).

Der Autor liest seine eigenen Notizen immer. Wer eine Notiz nicht lesen darf, sieht sie weder in Listen noch in der Suche, im Feed oder in Benachrichtigungen.

---

## Wiki, Dokumente und Dateiarchiv

Oben auf der Seite Notizen wechseln bei geöffnetem Projekt vier Schaltflächen die Ansicht: **Notizen**, **Wiki**, **Dokumente** und **Dateien**. Die Ansichten folgen der Rolle im Projekt: Wer keinen Zugang zu Wiki und Dokumenten hat, sieht einen Hinweis.

### Projekt-Wiki
Die Seiten bilden einen Baum: **Neue Seite** legt eine Seite oben an, **Neue Unterseite** eine Seite unter der geöffneten. Der Text ist Markdown, mit Vorschau.
*   `[[Titel]]` verlinkt eine andere Seite des Projekts; fehlt die Seite, sagt die Vorschau das.
*   `{{tasks}}` fügt die Tabelle der Projektaufgaben ein. Filter: `status`, `type`, `priority`, `tag`, `assignee` (ein Name oder `me`), `due=overdue`, `limit`. Beispiel: `{{tasks status="In Bearbeitung" assignee=me}}`. Die Tabelle aktualisiert sich selbst und führt keinen Code aus.
*   Jedes Speichern ist eine neue **Version**. Unter **Verlauf** vergleichen Sie zwei Versionen zeilenweise und **stellen** eine frühere Version **wieder her**, die zur neuesten wird: Nichts geht verloren.
*   Speichert jemand die Seite, während Sie schreiben, wird Ihr Speichern abgelehnt und Ihr Text bleibt sichtbar: Kopieren Sie, was Sie brauchen, und laden Sie die Seite neu.

### Dokumentenregister
Das Register führt die Arbeitsdokumente des Projekts: Typ (Plan, Bericht, Vertrag, Ergebnis, Richtlinie, Protokoll, Sonstiges), Status (Entwurf, in Prüfung, freigegeben, ersetzt), Version, Verantwortliche Person, Fälligkeit und angehängte Datei.
Ein Dokument kann eine **Förderanforderung** erfüllen (Kapitel 15): Sobald es **Freigegeben** ist, wird die Anforderung abgehakt. Eine Anforderung verknüpfen darf, wer Förderungen ändern darf.

### Dateiarchiv
Die Ansicht **Dateien** listet alle Dateien des Projekts und seiner Aufgaben mit Größe, Person und Datum.
*   **Alle Dateien prüfen** liest jede Datei neu und vergleicht sie mit dem beim Hochladen erfassten Fingerabdruck: *Unverändert*, *Seit dem Hochladen verändert* oder *Nicht auf diesem Computer*.
*   **Neue Version** ersetzt den Inhalt, den alle herunterladen; frühere Versionen bleiben im Verlauf, auf dem Computer, der sie erhalten hat.
*   Die Dateien bleiben auf diesem Computer und in der Datenbank des Projekts.

---

## Mit Stil schreiben (Markdown)

LibrePM unterstützt die **Markdown**-Formatierung.

Statt für Fettdruck oder Listen auf Schaltflächen zu klicken, verwenden Sie Zeichen auf Ihrer Tastatur.

Hier die wichtigsten Kniffe:

*   **Überschriften**: Setzen Sie ein `#` vor den Text.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Fett**: Setzen Sie zwei Sternchen `**` um das Wort.
    *   `**Important**` -> **Important**
*   **Kursiv**: Setzen Sie ein Sternchen `*` um das Wort.
    *   `*Italic*` -> *Italic*
*   **Aufzählungen**: Setzen Sie einen Bindestrich `-` und ein Leerzeichen.
    *   `- Bread`
    *   `- Milk`
*   **Nummerierte Listen**: Setzen Sie eine Zahl und einen Punkt.
    *   `1. First`
    *   `2. Second`
*   **Links**: Setzen Sie den Text in eckige Klammern `[]` und die Adresse in runde Klammern `()`.
    *   `[Google](https://google.com)`

Mit der **Vorschau** prüfen Sie, wie die Notiz dargestellt wird.

---

## Kennzahlen im Dashboard

Das **Dashboard** ist die Zusammenfassung Ihrer gesamten Arbeit. Beim ersten Start beginnt LibrePM hier; danach öffnet es die zuletzt verwendete Seite. Seine Zahlen berechnet LibrePM überall nach denselben Regeln, sodass Dashboard, Analytics-Berichte und Benachrichtigungen immer übereinstimmen.

*   **Projekt im Fokus**: Das Menü oben wählt das Projekt der Kennzahlkacheln und der Felder Budget, Finanzierungsdeckung, Pflichten, Aufwandsabweichung und Notizen.
*   **Kennzahlkacheln**: Fertigstellung, überfällige Aufgaben, verspätete Meilensteine und ihr Verzug in Tagen, hohe Risiken, genutztes Budget, Finanzierungsdeckung, erfasste Stunden, fällige und überfällige Pflichten, überfällige Berichte. Jede Kachel zeigt den Wert und einen Status (**Im Plan**, **Beobachten**, **Kritisch**) in Worten und mit Symbol, nie nur durch Farbe. Budget- und Förderzahlen erscheinen nur, wenn Ihre Rolle sie lesen darf und die Module eingeschaltet sind; eine Kachel ohne Daten sagt, warum.
*   **Projektzustand**: Jedes aktive Projekt, das Sie lesen dürfen, nach Namen, mit dem schlechtesten Status aus überfälligen Aufgaben, verspäteten Meilensteinen und hohen Risiken. Es gibt keine Rangliste. Wählen Sie einen Namen, um es in den Fokus zu nehmen.
*   **Überfällige Aufgaben** und **Verspätete Meilensteine**: jeweils die zehn ältesten, mit der Gesamtzahl.
*   **Budget**, **Finanzierungsdeckung**, **Förderpflichten**: die Zahlen des Projekts im Fokus, mit dem Grund, wenn sie nicht gezeigt werden können.
*   **Ausstehende Genehmigungen**, **Projektnotizen**, **Fokuszeit**, **Schätzungen** und **Aufwandsabweichung** wie bisher.
*   **Projektdateien** und **Abgeschlossene / archivierte Projekte** bleiben unter den Feldern.

### Dashboard anpassen
**Dashboard anpassen** oben öffnet das Bearbeitungsfeld: **Widget hinzufügen** bietet Kennzahlkacheln und Felder, **Standardlayout wiederherstellen** kehrt zur ursprünglichen Auswahl zurück und **Fertig** schließt das Feld. Jedes Widget zeigt dann **Nach vorne verschieben**, **Nach hinten verschieben** und **Entfernen**. Alles funktioniert mit der Tastatur, jede Änderung wird angesagt und sofort in Ihrem Profil gespeichert, nur für Sie. Mit einer gemeinsamen Datenbank ist die Anordnung auf jedem Computer gleich, der sie nutzt.

Die Schaltfläche **Aktualisieren** oben lädt alle Daten neu. Wenn Sie noch kein Projekt haben, lädt Sie ein Fenster **„Noch keine Projekte“** mit **„Zu den Projekten“** ein, eines anzulegen.

> **Verwandte Seite:** Für ein erweitertes Dashboard mit OKR, Baselines, Risiken, Liefergegenständen und Projektauftrag öffnen Sie die Seite **Charter** (Kapitel 8).

---

## Speichern und exportieren (Datensicherung)

LibrePM speichert alles automatisch in seiner Datenbank: Für Ihre Projekte müssen Sie nie auf „Speichern“ drücken.
Wenn Sie eine Sicherungskopie möchten, finden Sie die Werkzeuge an zwei Stellen:

*   **Einstellungen → Backup und Synchronisierung**: Export/Import der Datenbankdatei (.db) und **verschlüsseltes Backup** mit Wiederherstellung (Kapitel 13).
*   **Integrationen → Daten importieren / exportieren**: JSON-Export/-Import von Projekten und CSV-Export/-Import der Aufgaben eines Projekts (Kapitel 12).

Im Profilmenü (oben rechts) gibt es außerdem den Eintrag **„Daten exportieren (JSON)“**.

> **Tipp:** Für eine vollständige Sicherungskopie verwenden Sie die **vollständige Sicherung** (Datenbank und Anhänge, jede Datei wird beim Wiederherstellen geprüft); der Export der Datenbank (.db) und das verschlüsselte Backup sichern nur die Datenbank; der JSON-Export eignet sich, um Projekte zwischen Profilen oder Computern zu übertragen. Bei einer **gemeinsamen Datenbank** (MariaDB) sind vollständige Sicherungen Aufgabe der Serveradministration (Kapitel 21), der JSON-Export/-Import steht aber weiterhin zur Verfügung.

Zum **Kalender-Feed (iCal)** siehe Kapitel 13.

---

## Nächstes Kapitel

Siehe Kapitel 6: **Team und Zusammenarbeit**.
