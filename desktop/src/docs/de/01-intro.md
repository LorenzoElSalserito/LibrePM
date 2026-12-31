# Kapitel 1: Einführung und Anmeldung

LibrePM verwaltet Projekte, Aufgaben, Dokumente und Planungsdaten. Dieses Kapitel behandelt die Anmeldung, die Profile und die Navigation.

Das Desktop-Profil verwendet standardmäßig eine lokale SQLite-Datenbank. Lokale Funktionen benötigen keinen Internetzugang; eine gemeinsame Datenbank erfordert Zugriff auf das konfigurierte Netzwerk.

## Installation und Aktualisierung

Laden Sie LibrePM ausschließlich von der [offiziellen Release-Seite](https://github.com/LorenzoElSalserito/LibrePM/releases) herunter. Die Pakete für Windows und macOS sind noch nicht digital signiert. Beim ersten Öffnen warnt das System deshalb, dass der Herausgeber unbekannt ist. Diese Warnung ist zu erwarten.

**Windows**
1. Öffnen Sie die Datei `librepm_v<version>.exe`.
2. Wählen Sie im Fenster **Der Computer wurde durch Windows geschützt** die Option **Weitere Informationen**.
3. Wählen Sie **Trotzdem ausführen** und schließen Sie die Installation ab.

**macOS**
1. Öffnen Sie die `.dmg`-Datei, ziehen Sie LibrePM in den Ordner **Programme** und öffnen Sie dann die App.
2. Wenn macOS meldet, dass der Entwickler nicht überprüft werden kann, schließen Sie die Meldung und öffnen Sie **Systemeinstellungen › Datenschutz & Sicherheit**.
3. Wählen Sie neben der Meldung zu LibrePM **Dennoch öffnen** und bestätigen Sie mit Ihrem Passwort.

Ein einziges Mal genügt; nach einer Aktualisierung kann die Warnung noch einmal erscheinen. Ab macOS 15 funktioniert Rechtsklick › Öffnen nicht mehr: Verwenden Sie **Dennoch öffnen**. Die `.dmg`-Datei ist für Macs mit Apple Silicon (M1 oder neuer) bestimmt; Macs mit Intel-Prozessor werden nicht unterstützt. Meldet macOS, die App „ist beschädigt und kann nicht geöffnet werden“, öffnen Sie das **Terminal**, führen Sie `xattr -cr /Applications/LibrePM.app` aus und öffnen Sie die App erneut.

**Linux**
- AppImage: Machen Sie die Datei ausführbar (`chmod +x librepm_v<version>.AppImage`) und öffnen Sie sie.
- Debian und Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora bis 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (das Paket ist nicht signiert, daher hält zypper ohne diese Option an und fragt nach). Ab Fedora 45 lehnt das System ein nicht signiertes Paket ab: Installieren Sie LibrePM aus dem [signierten Repository](https://lorenzoelsalserito.github.io/AppRelease/), das auch die Aktualisierungen liefert.

**Aktualisierung.** Installieren Sie die neue Version über die vorhandene: Ihre Daten und Einstellungen bleiben erhalten.

## Anwendung starten

Öffnen Sie LibrePM über die installierte Verknüpfung. Die Anwendung startet ihr Java-Backend und wartet, bis es verfügbar ist, bevor sie die Oberfläche anzeigt. Für die Desktop-Konfiguration muss kein separater Server gestartet werden. Beim Schließen der Anwendung wird das von ihr gestartete Backend beendet.

Schlägt der Start fehl, lesen Sie die Meldung auf dem Startbildschirm. **Configura database** öffnet die Wiederherstellung vor der Anmeldung: Korrigieren Sie Host, Port und Zugangsdaten von MariaDB oder wählen Sie SQLite. Testen Sie die Verbindung und übernehmen Sie die Auswahl nach der Bestätigung, um das Backend neu zu starten. Der native Startbildschirm verwendet italienische Beschriftungen; **Riprova** wiederholt den Start. Kapitel 21 beschreibt die administrative Konfiguration einer gemeinsamen Datenbank.

> **Arbeiten Sie im Team?** Ein Administrator kann mehrere Computer mit derselben gemeinsamen Datenbank (MariaDB) verbinden, sodass Sie und Ihre Kolleginnen und Kollegen dieselben Projekte, Notizen und Nachrichten sehen. Alles Weitere erklärt Kapitel 21.

---

## Schritt 1: Wer sind Sie? (Das Profil)

Jede Person, die LibrePM verwendet, hat ein durch ein Passwort geschütztes **Profil**.
Das Profil identifiziert die Person in den erfassten Aktivitäten und speichert ihre Einstellungen.

### Sprache gleich zu Beginn wählen
In der oberen rechten Ecke des Startbildschirms befindet sich die Sprachschaltfläche mit einem Globus und dem Code der aktuellen Sprache (zum Beispiel **IT**). Klicken Sie darauf, um die Liste der Sprachen zu öffnen, jede unter ihrem eigenen Namen, und wählen Sie noch vor der Anmeldung eine aus. Mit der Tastatur: Eingabe öffnet die Liste, die Pfeiltasten bewegen die Auswahl, ein Buchstabe springt zur Sprache mit diesem Anfangsbuchstaben, Esc schließt.

### Profil erstellen
Beim ersten Start gibt es noch keine Profile, daher zeigt LibrePM sofort das Formular **„Erstellen Sie Ihr Profil“** an. (Wenn bereits andere Profile vorhanden sind, klicken Sie unter der Liste auf **„Neues Profil erstellen“**.)

1. **Benutzername** *(erforderlich)*: eine eindeutige Kennung mit mindestens 3 Zeichen (z. B. „mario.rossi“).
2. **Anzeigename** *(erforderlich)*: wie Sie genannt werden möchten (z. B. „Mario Rossi“).
3. **E-Mail** *(optional)*: Wenn Sie eine Adresse eingeben, muss sie gültig sein.
4. **Passwort** *(erforderlich)*: mindestens 8 Zeichen, davon mindestens ein Großbuchstabe, ein Kleinbuchstabe, eine Ziffer und ein Sonderzeichen (z. B. `!@#`). Die Augen-Schaltfläche zeigt die Eingabe an oder verbirgt sie.
5. Aktivieren Sie bei Bedarf **„Beim nächsten Start automatisch anmelden“**.
6. Klicken Sie auf **„Profil erstellen und loslegen“**.

Ist der Benutzername bereits vergeben, weist LibrePM Sie unter dem Feld darauf hin.

#### Arbeitsbereich wählen (optional)
Direkt nach dem Erstellen erscheint, sofern mehrere Arbeitsbereichsprofile verfügbar sind, der Bildschirm **„Wählen Sie Ihren Arbeitsbereich“**: Klicken Sie auf das Profil, das am besten zu Ihrer Arbeitsweise passt, oder auf **„Vorerst überspringen“**. Sie können es später unter **Einstellungen** → **Arbeitsbereichsprofil** ändern (Kapitel 13).

 **Fertig!** Sie sind angemeldet.

### Mit einem vorhandenen Profil anmelden
Wenn bereits Profile vorhanden sind, sehen Sie den Bildschirm **„Profil auswählen“**:
1. Klicken Sie auf Ihre Profilkarte (die zuletzt verwendete trägt das Abzeichen **„Zuletzt verwendet“**).
2. Geben Sie Ihr **Passwort** ein und klicken Sie auf **„Anmelden“** (oder drücken Sie Enter). **„Abbrechen“** schließt das Feld.

### Passwort vergessen?
1. Wählen Sie Ihr Profil aus und klicken Sie auf **„Passwort vergessen?“**.
2. Geben Sie unter **„Benutzername bestätigen“** den Benutzernamen des Profils erneut ein (er muss übereinstimmen).
3. Geben Sie **„Neues Passwort“** und **„Neues Passwort bestätigen“** ein (es gelten dieselben Regeln wie beim Erstellen eines Profils).
4. Klicken Sie auf **„Passwort zurücksetzen“**: Das Passwort wird geändert und Sie werden direkt angemeldet.

### Automatische Anmeldung
Unter der Profilliste befindet sich das Kontrollkästchen **„Automatisch mit dem zuletzt verwendeten Profil anmelden“**. Ist es bei der Anmeldung aktiviert, meldet LibrePM Sie beim nächsten Start selbstständig mit diesem Profil an, **ohne nach dem Passwort zu fragen**: Verwenden Sie diese Option nur auf einem persönlichen Computer. Die automatische Anmeldung wird deaktiviert, wenn Sie **Profil wechseln** oder **Beenden** verwenden.

### Profil löschen
Jede Karte hat ein **Papierkorbsymbol** (**„Profil löschen“**). Nach Ihrer Bestätigung wird das Profil gelöscht: Dieser Vorgang kann nicht rückgängig gemacht werden.

> **Getrennte Profile:** Legen Sie auf demselben Computer mehrere Profile an, um berufliche und private Aktivitäten zu trennen.

---

## Aufbau der Oberfläche

Die Oberfläche ist in vier Bereiche gegliedert.

### 1. Die Seitenleiste (links)
Über die Seitenleiste öffnen Sie die Seiten der Anwendung, gegliedert in die Gruppen Übersicht, Projekte, Planung, Zusammenarbeit, Governance, Werkzeuge und Hilfe. Die Seiten erscheinen in dieser Reihenfolge:
*   **Dashboard**: Der Überblick über Ihre Arbeit (Kapitel 5).
*   **Eingang**: Schnelles Erfassen von Aufgaben, die Sie später Projekten zuordnen (Kapitel 3).
*   **Projekte**: Projektliste und Zugriff auf die zugehörigen Daten (Kapitel 2).
*   **Projektauftrag**: Management-Dashboard mit Projektauftrag, OKRs, Risiken, Liefergegenständen und Baselines (Kapitel 8).
*   **Galerie**: Fertige Vorlagen, um neue Projekte schnell zu starten (Kapitel 10).
*   **Planner**: Aufgabenliste des Projekts (Kapitel 3).
*   **Gantt**: Eine Zeitleiste mit Abhängigkeiten und Meilensteinen (Kapitel 4).
*   **Kanban**: Karten, die zwischen Spalten verschoben werden (Kapitel 3).
*   **Kalender**: Eine Kalenderansicht Ihrer Aufgaben und Termine (Kapitel 7).
*   **Ressourcen**: Arbeitslast und Personalzuordnung (Kapitel 9).
*   **Zeiterfassung**: Timer und manuelle Erfassung der Arbeitszeit (Kapitel 20).
*   **Nachrichten**: Die gemeinsamen Unterhaltungen des Projekts (Kapitel 19).
*   **Notizen**: Markdown-Dokumente, die mit den Projektmitgliedern geteilt werden (Kapitel 5).
*   **Team**: Die Mitglieder Ihrer Projekte und ihre Rollen (Kapitel 6).
*   **Kontakte**: Ihr Netzwerk aus anderen LibrePM-Nutzern (Kapitel 6).
*   **Finanzen**: Budgets, Finanzierung und Kosten (Kapitel 14).
*   **Förderaufrufe**: Förderaufrufe und ihre Verpflichtungen (Kapitel 15).
*   **Stakeholder**: Stakeholder-Register und -Karte (Kapitel 15).
*   **Änderungssteuerung**: Änderungsanträge, Zweige und Entscheidungen (Kapitel 16).
*   **Portfolio**: Programme, die mehrere Projekte zusammenfassen (Kapitel 17).
*   **Analysen**: Diagramme und Statistiken zu Ihrer Produktivität (Kapitel 11).
*   **Integrationen**: Kalender-Feed, Datenimport und -export (Kapitel 12).
*   **Synchronisierungskonflikte**: Prüfung etwaiger Synchronisierungskonflikte (Kapitel 21).
*   **Einstellungen**: Erscheinungsbild, Sicherheit, Datensicherung und Einstellungen (Kapitel 13).
*   **Leitfäden**: Benutzerhandbuch in der Sprache der Oberfläche.

Alle Einträge sind immer sichtbar, unabhängig vom gewählten Arbeitsbereichsprofil. Die Seitenleiste lässt sich über die Pfeilschaltfläche unten **einklappen**: Dann bleiben nur die Symbole sichtbar (fahren Sie mit der Maus über ein Symbol, um seinen Namen zu lesen).

> **Letzte Seite:** LibrePM merkt sich die zuletzt geöffnete Seite und zeigt sie bei der nächsten Anmeldung wieder an.

### 2. Die obere Leiste (oben)
Links sehen Sie den Titel der aktuellen Seite. Rechts befinden sich:

*   **Seitenaktionen**: Schaltflächen, die sich je nach Seite ändern (z. B. „+ Neues Projekt“, Suchen, Filter).
*   **Benachrichtigungsglocke**: Ein rotes Abzeichen zeigt die Anzahl Ihrer ungelesenen Benachrichtigungen (die Zahl wird alle 30 Sekunden aktualisiert). Klicken Sie auf die Glocke, um die **ungelesenen** Benachrichtigungen zu sehen, jeweils mit Grund, einem Satz darüber, wer was getan hat, sowie Datum und Uhrzeit:
    *   **Erwähnung**: Jemand hat Sie mit **@** und Ihrem Benutzernamen in einer Notiz, einem Aufgabenkommentar oder einer Wiki-Seite genannt.
    *   **Zuweisung**, **Erinnerung**, **Neue Datei**, **Neuer Kommentar**, **Prüfungen und Freigaben**, **Kontakte**: die übrigen Hinweise der Teamarbeit.
    *   **Gefolgtes Element**: Jemand anderes hat eine Aufgabe, Wiki-Seite, ein Dokument, Budget oder eine Ausschreibung geändert, der Sie folgen.
    *   **Sie sind verantwortlich**: Die Ausgaben eines Projekts, für das Sie verantwortlich sind, haben die Warnschwelle des Budgets oder den gesamten Plan erreicht.
    *   **Öffnen** führt zu dem, worum es in der Benachrichtigung geht, in ihrem Projekt (bei Dateien: **Dateien öffnen**). **Als gelesen markieren** und **Alle als gelesen markieren** entfernen sie aus der Liste; **Alle Benachrichtigungen** öffnet die Benachrichtigungszentrale.
*   **Benachrichtigungszentrale**: sammelt alle Ihre Benachrichtigungen, auch gelesene, die neueste zuerst. Sie können nach **Grund**, nach **Projekt** und auf **nur ungelesene** filtern, Benachrichtigungen wieder als ungelesen markieren oder (nach Bestätigung) löschen. Benachrichtigungen aus Projekten, die Sie nicht mehr lesen dürfen, erscheinen nicht.
*   **Folgen**: die Schaltfläche mit dem Auge bei Aufgaben, Wiki-Seiten, Dokumenten, Budgets und Ausschreibungen. Wer einem Element folgt, erhält eine Benachrichtigung, wenn andere es ändern, solange er es lesen darf; die Zahl daneben nennt, wie viele Personen folgen.
*   **Erwähnen**: Öffnet in den Editoren für Notizen und Wiki die Liste der Projektpersonen und fügt **@Benutzername** in den Text ein. Beim Speichern erhalten nur die erstmals genannten Personen, die den Text lesen dürfen, eine Benachrichtigung.
*   **Bereich ▸ / Bereich ◂**: Blendet den Informationsbereich rechts ein oder aus.
*   **Profilmenü**: Ihre Initialen in einem Kreis. Ein Klick darauf öffnet ein Menü mit:
    *   Ihrem Namen und Benutzernamen oben.
    *   **Einstellungen**: Öffnet die Seite Einstellungen.
    *   **Über LibrePM**: Ein Fenster mit Version, Website, Copyright, Lizenz und der Schaltfläche **„Spenden“**.
    *   **Datenordner öffnen**: Zeigt in einem Hinweis den Pfad des Ordners an, in dem LibrePM Ihre Daten speichert.
    *   **Daten exportieren (JSON)**: Exportiert schnell alle Projekte des Profils in eine JSON-Datei, wie **„JSON exportieren“** unter Integrationen (Kapitel 12). Für eine vollständige Datensicherung der Datenbank verwenden Sie die Einstellungen (Kapitel 13).
    *   **Profil wechseln**: Kehrt zur Profilauswahl zurück (mit Bestätigung).
    *   **Beenden**: Beendet die Sitzung (mit Bestätigung) und deaktiviert die automatische Anmeldung.

### 3. Der Arbeitsbereich (Mitte)
Der Hauptbereich zeigt die ausgewählte Seite an, etwa die Projektkarten oder die Liste im Planner.

### 4. Der rechte Bereich (rechte Seite)
**LibrePM unterstützen** steht oben im rechten Bereich und öffnet das interne Unterstützungsfenster. Die Kontextinformationen laufen unterhalb der Schaltfläche durch, ohne sie zu verdecken. Ist der Bereich ausgeblendet, bleibt der Befehl unten in der linken Seitenleiste verfügbar.

Auf der rechten Seite des Bildschirms befindet sich ein **Informationsbereich**, der sich an die jeweils geöffnete Seite anpasst. Er kann Details zum ausgewählten Element, Statistiken und Tipps anzeigen. Unten steht, ob Datenbank, Dienst und Netzwerk verfügbar sind. In einem schmalen Fenster ist er zunächst geschlossen und öffnet sich über der Seite.

Sie können ihn jederzeit mit der Schaltfläche **„Bereich“** in der oberen Leiste ein- oder ausblenden oder mit **Esc** schließen.

---

## Befehlspalette

LibrePM verfügt über eine **Befehlspalette**: eine Schnellsuchleiste, mit der Sie sich sofort bewegen und Inhalte finden.

### So öffnen Sie sie:
Drücken Sie **Ctrl+K** (oder **Cmd+K** auf dem Mac). Drücken Sie erneut **Ctrl+K** oder **Esc**, um sie zu schließen.

### Was Sie tun können:
*   **Bei leerem Feld** sehen Sie die **Aktionen** (**Neues Projekt**, **Neue Besprechung** im aktiven Projekt, **Zeit erfassen**, **Daten exportieren**), die **zuletzt geöffneten** Elemente aus der Palette und **Zu …** für jede Seite, die Sie haben, einschließlich **Benachrichtigungen** (Seiten ausgeschalteter Module erscheinen nicht).
*   **Beim Tippen** filtern Sie Aktionen und Seiten; die erste Aktion wird zu **Aufgabe „Text“ anlegen**: Mit **Enter** entsteht die Aufgabe im aktiven Projekt und öffnet sich im Planner. Ab 2 Zeichen durchsucht LibrePM auch **Aufgaben, Notizen, Wiki-Seiten, Dokumente, Besprechungen, Ausschreibungen und Stakeholder**, nur wo Ihre Rolle sie lesen darf; wählen Sie ein Ergebnis, um es in seinem Projekt zu öffnen.
*   Findet die Suche Aufgaben, erscheinen die ersten drei auch unter den Aktionen als **Mir zuweisen: …**: Wählen Sie es, um die Aufgabe zu übernehmen (wenn Ihre Rolle sie ändern darf).
*   Mit den **Pfeiltasten** bewegen Sie sich durch die Liste, mit **Enter** wählen Sie aus; **Tab** wechselt zwischen Feld und Ergebnisliste, **Esc** schließt und setzt den Fokus dorthin zurück, wo er war.

---

## Tastenkombinationen

| Tastenkombination | Funktion |
|----------|--------------|
| **Ctrl+K** | Öffnet/schließt die Befehlspalette |
| **Ctrl+N** | Wechselt zum **Planner** |
| **Ctrl+Shift+N** | Wechselt zu den **Notizen** |
| **Ctrl+L** | Sperrt die Sitzung: kehrt sofort zur Profilauswahl zurück (ohne Bestätigung) und deaktiviert die automatische Anmeldung |
| **Esc** | Schließt den rechten Bereich, die Befehlspalette oder den geöffneten Dialog |

Auf dem Mac verwenden Sie **Cmd** statt **Ctrl**.

---

## Schritt 4: Hell und Dunkel (Themen)

LibrePM bietet zwei visuelle Themen:
*   **Hell**: Klar und freundlich, ideal für die Arbeit tagsüber.
*   **Dunkel**: Schont die Augen, ideal für späte Arbeitssitzungen (dies ist das Standardthema).

Sie wechseln das Thema unter **Einstellungen** → **Erscheinungsbild** → **Thema**. Die Vorschau erfolgt sofort; denken Sie daran zu speichern (Kapitel 13).

---

## Schritt 5: Ihre Sprache

LibrePM ist auf Italienisch, Englisch, Deutsch, Spanisch, Französisch, Niederländisch, Polnisch und Portugiesisch verfügbar. Sie wählen die Sprache unter **Einstellungen** → **Erscheinungsbild** → **Sprache**; auf dem Startbildschirm verwenden Sie die Sprachschaltfläche oben rechts.

> **Hinweis:** Auf der Seite **Leitfäden** können Sie die Sprache des Handbuchs mit einer eigenen Auswahl unabhängig von der Sprache der Oberfläche festlegen.

---

## LibrePM unterstützen

Beim ersten Öffnen nach der Anmeldung in jedem Kalendermonat zeigt die App einen Hinweis zur Unterstützung des Projekts an. Das gilt auch bei automatischer Anmeldung und für jedes Profil auf diesem Gerät getrennt. Schließen Sie den Hinweis mit **Weiterarbeiten**, der Schaltfläche zum Schließen, **Esc** oder einem Klick außerhalb des Fensters. Es gibt keine Einstellung, mit der sich künftige monatliche Hinweise abschalten lassen.

Die Schaltfläche **LibrePM unterstützen** in der Seitenleiste öffnet das Fenster jederzeit, auch bei eingeklappter Navigation. Kapitel 13 beschreibt die Beträge und die Zahlungsart. Beiträge sind freiwillig und werden auf PayPal bestätigt; die App löst keine automatischen Zahlungen aus.

## Nächstes Kapitel

Siehe Kapitel 2: **Projekte**.
