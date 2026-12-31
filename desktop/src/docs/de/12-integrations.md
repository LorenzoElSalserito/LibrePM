# Kapitel 12: Import, Export und Integrationen

Die Seite **Integrationen** mit dem Titel **Integrationen und Daten** verwaltet Kalender-Feeds, Code-Repositorys, Importe, Exporte und Zuordnungsprofile.

Die Schaltfläche **Aktualisieren** in der Kopfzeile lädt die Zuordnungsprofile neu.

---

## Externer Kalender (iCal)

LibrePM erzeugt einen persönlichen **iCal-Feed** (ICS-Standard): einen Link, den eine Kalender-App wie Microsoft Outlook oder Apple Kalender liest, um Ihre Aufgaben und die Meilensteine Ihrer Projekte zu zeigen.

Die Karte **„Externer Kalender (iCal)“** ist dieselbe wie in den **Einstellungen** (Kapitel 13): Was Sie hier ändern, gilt auch dort.
*   Das schreibgeschützte Feld mit dem Link und die Schaltfläche **Kopieren**.
*   **Token neu erzeugen**: erstellt nach Bestätigung einen neuen Link. Der bisherige Link funktioniert sofort nicht mehr und muss in jedem Kalender, in dem Sie ihn eingetragen haben, ersetzt werden.
*   **Feed ausschalten**: schaltet den Feed nach Bestätigung ab. Kein Link funktioniert, bis Sie **Mit neuem Link einschalten** wählen.

---

## Ausgehende Webhooks

In der Karte **Ausgehende Webhooks** wählen Sie ein Programm, das erfahren soll, was in Ihren Projekten geschieht: einen Team-Chat, eine Tabelle, ein Skript. Für jedes Ziel geben Sie einen Namen, die Adresse und die Ereignisse an: Projekt angelegt, Aufgabe erstellt, Aufgabe erledigt, Liefergegenstand abgeschlossen, Förderbericht eingereicht. Gesendet werden nur Ereignisse der Projekte, die Ihr Profil lesen kann.

*   Öffentliche Adressen müssen `https://` verwenden. Eine Adresse auf diesem Computer oder im privaten Netzwerk wird nur angenommen, wenn Sie **Diesen Computer und das private Netzwerk erlauben** ankreuzen.
*   Wenn Sie das Ziel hinzufügen, zeigt LibrePM das **Signaturgeheimnis** **nur ein einziges Mal**: Kopieren Sie es in das empfangende Programm.
*   Jede Anfrage trägt den Header `X-LibrePM-Signature`: `sha256=` gefolgt vom HMAC-SHA256, berechnet mit dem Geheimnis, aus dem Wert von `X-LibrePM-Timestamp`, einem Punkt und dem Inhalt der Anfrage. Das Programm berechnet die Signatur nach und verwirft Anfragen, die nicht übereinstimmen. Der Header `X-LibrePM-Event` nennt das Ereignis.
*   Übertragen werden nur Code, Name und Status des Projekts und der Aufgabe, nie Beschreibungen, Personen oder Beträge.
*   **Test senden** prüft das Ziel sofort. Unter **Letzte Zustellungen** sehen Sie das Ergebnis jeder Zustellung: Eine fehlgeschlagene wird von selbst wiederholt, mit einer Wartezeit von einer Minute bis zu sechs Stunden, und endet nach zehn Versuchen. **Jetzt erneut versuchen** sendet sie sofort noch einmal.

---

## Code-Repositorys

Die Karte **Code-Repositorys** verknüpft das ausgewählte Projekt mit einem Git-Ordner auf diesem Computer, einem GitHub-Repository oder einem GitLab-Projekt. Dafür brauchen Sie das Recht, das Projekt zu ändern; wer das Projekt liest, sieht die Liste und den mit Aufgaben verknüpften Code.

### Ein Repository verknüpfen

1. Drücken Sie **Repository hinzufügen** und wählen Sie **Lokaler Ordner**, **GitHub** oder **GitLab**.
2. Für einen lokalen Ordner geben Sie den Pfad an oder drücken **Auswählen…**: LibrePM liest ihn nur, mit dem auf dem Computer installierten Befehl `git`, und ändert ihn nie. Bei einer Server-Installation lassen sich nur die vom Administrator erlaubten Ordner verknüpfen.
3. Für GitHub schreiben Sie `besitzer/repository`, für GitLab die Adresse der Instanz (https) und `gruppe/projekt`. Das **Zugriffstoken** ist optional und für private Repositorys nötig: Es wird verschlüsselt gespeichert und nie wieder angezeigt.

### Eine Aufgabe im Code nennen

Jede Aufgabe hat eine Registernummer. Schreiben Sie `#12`, `LP#12` oder `LP-12` in eine Commit-Nachricht, in Titel oder Beschreibung eines Merge-Requests, oder verwenden Sie den Branch, den LibrePM vorschlägt: Der Reiter **Entwicklung** der Aufgabe zeigt den **Branch-Namen** (zum Beispiel `lp-12-raum-vorbereiten`) zum Kopieren. **Analysieren** liest die neuesten Commits und Branches eines lokalen Ordners; **Aktualisieren** fragt GitHub oder GitLab nach den neuesten Merge-Requests. Jede neue Verknüpfung erscheint im **Verlauf** der Aufgabe.

### Signierte Webhooks

Bei einer Installation, die GitHub oder GitLab erreichen können, lässt sich **Webhooks empfangen** einschalten. LibrePM zeigt einmal die Adresse und das Geheimnis, die in die Webhook-Einstellungen des Repositorys gehören; jeder Aufruf muss mit diesem Geheimnis signiert sein, sonst wird er abgelehnt. Geht das Geheimnis verloren, erzeugen Sie beim Bearbeiten des Repositorys ein neues. Tokens und Geheimnisse brauchen den Systemschlüsselbund.

### Wenn eine Anfrage zusammengeführt wird

Wird ein verknüpfter Merge-Request zusammengeführt, hält der Verlauf der Aufgabe es fest, und wer die Aufgabe trägt, erhält eine Benachrichtigung **Code**: Der Reiter **Entwicklung** bietet **Als erledigt markieren** an. Der Status ändert sich nie von selbst.

## Daten exportieren

Die Karte **„Daten importieren / exportieren“** enthält zwei Gruppen von Schaltflächen. In der Desktop-App öffnet jede Schaltfläche den Systemdialog zur Dateiauswahl; während des Vorgangs wird eine Fortschrittsanzeige eingeblendet, danach eine Meldung mit dem Ergebnis und dem Dateipfad.

### Arbeitsbereich (JSON) → JSON exportieren
Die Schaltfläche **„JSON exportieren“** (blau) speichert eine Datei `LibrePM-export-….json` mit **allen Projekten des aktuellen Profils**, einschließlich Aufgaben, Unteraufgaben, Status, Priorität, Daten, Schlagwörtern und Checklisten. Sie funktioniert sowohl mit der lokalen Datenbank als auch mit einer **gemeinsamen Datenbank** (MariaDB). Derselbe Export ist im Profilmenü unter **„Daten exportieren (JSON)“** verfügbar.

### Projektaufgaben (CSV) → CSV exportieren (Projekt)
Die Schaltfläche **„CSV exportieren (Projekt)“** (grau, Tabellensymbol) exportiert die Aufgaben des **aktuellen Projekts** in eine CSV-Datei, die Sie in Excel, LibreOffice oder Google Sheets öffnen können.
*   Die Schaltfläche ist **deaktiviert**, wenn kein Projekt ausgewählt ist.
*   Mehrzeilige Beschreibungen werden in Anführungszeichen gesetzt, sodass die Datei ohne Verluste wieder importiert werden kann.

---

## Daten importieren

### JSON importieren
Die Schaltfläche **„JSON importieren“** öffnet eine mit **„JSON exportieren“** erstellte Datei und **fügt** die darin enthaltenen Projekte als **neue Projekte** dem aktuellen Profil **hinzu** (mit ihren Aufgaben, Unteraufgaben, Schlagwörtern und Checklisten). Vorhandene Daten werden **weder geändert noch gelöscht**: Wenn Sie dieselbe Datei zweimal importieren, entstehen zwei Kopien. Ist die Datei ungültig, wird nichts importiert. Nach Abschluss wird die Seite neu geladen und zeigt die neuen Projekte.
*   Schlagwörter werden wiederverwendet, wenn Sie bereits eines mit demselben Namen haben. Wird der Name bereits von **einem anderen Profil** verwendet, wird das Schlagwort nicht angewendet, und eine Warnung weist Sie darauf hin.
*   Ein **verschlüsseltes Backup** (`.enc.json`) kann hier nicht importiert werden: Verwenden Sie **„Verschlüsseltes Backup importieren“** in den Einstellungen (Kapitel 13).

### CSV importieren (Projekt)
Die Schaltfläche **„CSV importieren (Projekt)“** fügt die Aufgaben einer CSV-Datei, zum Beispiel einer mit **„CSV exportieren (Projekt)“** erstellten, dem **aktuellen Projekt** hinzu. Erkannte Spalten: `title` (erforderlich), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Zeilen ohne Titel werden übersprungen und gemeldet.

---

### Benutzer aus einer ODS- oder XLSX-Tabelle

Die Karte **Benutzer aus einer Tabelle** legt die Profile der Mitglieder eines Vereins oder einer Arbeitsgruppe in einem Schritt an. ODS ist das Hauptformat und öffnet sich in LibreOffice; XLSX ist die Alternative für andere Programme; eine CSV-Datei mit denselben Spalten wird ebenfalls angenommen. Die Schaltflächen **CSV importieren** und **JSON importieren** der Karte «Daten importieren / exportieren» laden dieses Benutzerformat nicht: Verwenden Sie diese Karte.

1. Laden Sie die **ODS-Vorlage** oder die **XLSX-Vorlage** herunter.
2. Tragen Sie im Blatt **members** ab der dritten Zeile eine Person pro Zeile ein. Zeile eins enthält die Feldnamen, Zeile zwei lesbare Bezeichnungen, die nicht importiert werden. Das Blatt **examples** enthält erfundene Beispiele und wird nie importiert; **instructions** enthält Anleitung und Feldverzeichnis (vorerst nur auf Italienisch).
3. **Ausgefüllte Datei hochladen**: LibrePM liest sie, ohne etwas zu speichern, und zeigt jede Zeile mit ihren Problemen. Sie können Werte in der Tabelle korrigieren, eine Zeile ausschließen oder nur die zu korrigierenden Zeilen anzeigen; nach einer Änderung drücken Sie **Zeilen erneut prüfen**.
4. Sind alle Zeilen korrekt, legt die Schaltfläche **Importieren** alle Profile gemeinsam an. Ist eine Zeile inzwischen ungültig, etwa weil ein Benutzername gerade vergeben wurde, wird kein Profil angelegt und die zu korrigierenden Zeilen werden angezeigt.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Beispielmitglied 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Beispielhelfer 02 | | SI | PLACEHOLDER |

Die Beispiele sind erfunden. `username` verlangt 3 bis 50 Zeichen ohne Leerzeichen; `displayName` höchstens 100; die E-Mail ist optional, höchstens 100. `active` nimmt SI oder NO an (leer bedeutet SI). `PLACEHOLDER` legt einen Platzhalter ohne Zugangsdaten an, der Teams zugeordnet werden kann; `UTENTE_DA_ATTIVARE` legt ein Profil an, das sich erst nach der Aktivierung anmelden kann. Die Aktivierung ist in der App noch nicht verfügbar. Passwörter, Token oder Wiederherstellungscodes gehören nie in die Datei. Bereits verwendete Benutzernamen und E-Mails werden gemeldet: Der Import aktualisiert oder verschmilzt keine vorhandenen Profile.

### Aufgaben aus OpenProject oder Jira

Die Karte **Aus OpenProject oder Jira** übernimmt in das ausgewählte Projekt die aus OpenProject exportierten Arbeitspakete oder die aus Jira exportierten Vorgänge, als CSV oder XLSX. Die Quelle wird an den Spaltenüberschriften erkannt. Sie benötigen die Berechtigung, die Aufgaben des Projekts zu bearbeiten.

*   Das Hochladen ist ein **Probelauf ohne Schreibzugriff**: Für jede Zeile sehen Sie Typ, Status, Priorität, Termine, geschätzte Stunden, zuständige Person und übergeordnete Aufgabe, mit den Hinweisen (unbekannter Status oder Typ, ungültiges Datum, zuständige Person ohne Projektmitgliedschaft, fehlende übergeordnete Aufgabe).
*   Zeilen ohne Titel oder mit wiederholter Kennung werden übersprungen; übergeordnete Aufgaben entstehen vor ihren Unteraufgaben, und ein Kreis zwischen übergeordneten Aufgaben wird aufgelöst.
*   **Importieren** legt die Aufgaben gemeinsam an; dieselbe Anfrage erneut zu senden legt sie nicht doppelt an.

### Wiki-Seiten aus Markdown

Die Karte **Wiki-Seiten aus Markdown** übernimmt eine `.md`-Datei oder ein `.zip`-Archiv mit Ordnern und Markdown-Dateien in das Projekt-Wiki. Sie benötigen die Berechtigung, das Wissen des Projekts zu bearbeiten.

*   Ordner werden zum Seitenbaum; `README.md` oder `index.md` eines Ordners ist die Seite des Ordners; die erste Überschrift `#` gibt der Seite ihren Namen.
*   Dateien, die kein Markdown sind, versteckte Dateien, Dateien, die nicht in UTF-8 vorliegen, Dateien über 1 MB und Pfade, die das Archiv verlassen, werden ausgeschlossen und gemeldet.
*   Auch hier schreibt das Hochladen nichts; **Importieren** legt alle Seiten gemeinsam an. Links zwischen Markdown-Dateien bleiben unverändert und werden nicht umgeschrieben.

### Arbeitsbereichspaket

Die Karte **Arbeitsbereichspaket** speichert alle Projekte des Profils in einer Datei `LibrePM-workspace-….zip`, die die Daten (`workspace.json`) und eine Prüfliste (`manifest.json`) enthält: Format, LibrePM-Version, Anzahl der Projekte und Aufgaben und den SHA-256-Fingerabdruck jeder Datei.

*   **Paket exportieren** lädt die Datei herunter.
*   **Paket importieren** prüft sie vollständig, bevor etwas geschrieben wird. Fehlt die Prüfliste, wurde eine Datei nach dem Export geändert, sind Dateien hinzugekommen oder weggefallen oder stimmen die Zahlen nicht, wird das Paket abgelehnt und nichts ändert sich. Ist es gültig, werden die Projekte wie bei **JSON importieren** als neue hinzugefügt. Dieselbe Anfrage erneut zu senden, etwa nach einer Netzunterbrechung, importiert das Paket kein zweites Mal.

Zum Schluss liest LibrePM das Gespeicherte erneut und vergleicht es mit der Datei; derselbe Vergleich läuft nach **JSON importieren**. Unterschiede erscheinen im unten beschriebenen Bereich.

### Geführte Wiederherstellung nach einem Import: nur als Rückfalllösung

Die geführte Wiederherstellung ist **nur eine Rückfalllösung** für den Fall, dass der Vergleich nach einem Import Unterschiede zwischen Datei und gespeicherten Daten findet: zum Beispiel einen Namen, der gekürzt wurde, weil er zu lang war, oder ein Schlagwort, das nicht zugewiesen wurde, weil ein anderes Profil den Namen verwendet. Die Datei bleibt unverändert. Der bloße Wechsel zwischen SQLite und MariaDB ist keine Migration und löst diese Wiederherstellung nicht aus.

Im Bereich **Nach dem Import zu prüfen** erscheinen die Unterschiede **einzeln**:

1. LibrePM zeigt den Wert **in der Datei** und den **jetzt gespeicherten** Wert; das Feld ist bereits mit dem Wert der Datei ausgefüllt.
2. Korrigieren Sie den Wert (der Zähler zeigt die Zeichengrenze) und drücken Sie **Bestätigen und erneut prüfen**. Die Korrektur gilt nur, wenn niemand den Wert inzwischen geändert hat; danach liest LibrePM ihn erneut, und der Unterschied wird nur geschlossen, wenn die neue Prüfung gelingt.
3. **Später** geht zum nächsten Unterschied und lässt den aktuellen offen: Überspringen ist keine Lösung. Offene Unterschiede bleiben im Bereich, auch beim nächsten Öffnen der Seite.

Kein anderes Feld wird überschrieben. Wird das Projekt oder die Aufgabe gelöscht, schließt sich der Unterschied von selbst. Weitere Wiederherstellungsfälle, etwa ein nach einer Datenbankmigration fehlender Benutzer, eine verlorene Projektmitgliedschaft oder eine E-Mail, die bereits ein anderes Profil verwendet, sind noch nicht verfügbar.

---

## Zuordnungsprofile für den Import

Die letzte Karte, **„Zuordnungsprofile für den Import“**, listet die gespeicherten Spaltenzuordnungsprofile für CSV-Importe mit **Name**, **Entitätstyp** und Erstellungsdatum (**Erstellt**) auf. Ein Profil löschen Sie mit dem Papierkorbsymbol (nach Bestätigung).

Gibt es keine Profile, sehen Sie *„Noch keine Zuordnungsprofile gespeichert.“* Derzeit bietet die App keine Möglichkeit, auf dieser Seite neue Profile anzulegen.

---

## Ebenfalls in den Einstellungen verfügbar

Der Kalender-Feed, der Export/Import der Datenbankdatei (.db) und das **verschlüsselte Backup** (Export und Import) befinden sich unter **Einstellungen → Backup und Synchronisierung** (Kapitel 13). Wenn Sie eine **gemeinsame Datenbank** (MariaDB) verwenden, siehe Kapitel 21.

---

## Nächstes Kapitel

Siehe Kapitel 13: **Einstellungen und Präferenzen**.
