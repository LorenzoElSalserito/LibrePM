# Kapitel 13: Einstellungen und Präferenzen

Die Seite **Einstellungen** enthält Präferenzen, Profilfunktionen, Sicherungen, Kalender-Feeds, Benachrichtigungen und die Fehlermeldung. Sie öffnen sie über die Seitenleiste oder das Profilmenü.

---

## Einstellungen speichern

Oben rechts auf der Seite befinden sich zwei Schaltflächen:
*   **„Änderungen speichern“**: wird **grün**, wenn es nicht gespeicherte Änderungen gibt (Thema, Sprache, automatisches Backup), und ist deaktiviert, wenn alles gespeichert ist.
*   **„Standardwerte wiederherstellen“**: setzt die Einstellungen (nach Bestätigung) auf ihre ursprünglichen Werte zurück.

Die übrigen Abschnitte (Arbeitsbereichsprofil, Passwort, Benachrichtigungen, Exporte) wirken **sofort**, ohne „Änderungen speichern“.

---

## Erscheinungsbild

### Thema
Wählen Sie zwischen zwei visuellen Themen:
*   **Hell**: Klare, helle Oberfläche.
*   **Dunkel**: Dunklere Oberfläche, die bei wenig Licht die Augen schont.

Die Änderung wird **sofort** als Vorschau angezeigt; klicken Sie auf **„Änderungen speichern“**, um sie dauerhaft zu übernehmen.

### Oberflächenzoom
Vergrößert oder verkleinert die gesamte Oberfläche von 25% bis 200%. Die Einstellung wirkt sofort und gilt für diesen Computer. Per Tastatur: **Ctrl +** und **Ctrl −** (**Cmd** unter macOS) wechseln zur nächsten Stufe, **Ctrl 0** kehrt zu 100% zurück.

### Dichte
**Kompakt** (Standard) zeigt mehr Zeilen in Tabellen und im Gantt-Diagramm; **Großzügig** lässt mehr Abstand zwischen den Elementen. Die Einstellung wirkt sofort und gilt für diesen Computer.

### Sprache
Wählen Sie eine der verfügbaren Sprachen, jeweils mit ihrem eigenen Namen angezeigt (zum Beispiel **Deutsch** oder **Français**). Oberfläche, Datumsangaben und Beträge werden sofort aktualisiert, und die Leitfäden öffnen sich in derselben Sprache; speichern Sie, damit Ihre Wahl beim nächsten Start erhalten bleibt.

> **Hinweis:** Die Sprache dieses **Leitfadens** wählen Sie gesondert mit der Auswahl oben auf der Seite Leitfäden.

---

## Arbeitsbereichsprofil

Eine Reihe von Karten mit den verfügbaren Profilen (z. B. **Persönlich**, **Teamarbeit**, **PM / PMO kompakt**, **Gemeinnützig und Spenden**, **Förderaufrufe und Fördermittel**, **Agentur / Beratung**, **F&E-Konsortium**). Jede Karte zeigt eine Beschreibung und die zugehörigen Module; die aktive Karte hat einen blauen Rand und ein Häkchen. Klicken Sie auf eine Karte, um sie zu aktivieren: Die Auswahl wird sofort gespeichert.

### Module
Unter den Profilen schalten die Schalter **Module** die Bereiche **Planung** (Seiten Gantt und Ressourcen), **Finanzen**, **Förderaufrufe** und **Portfolio** ein oder aus. Ein ausgeschaltetes Modul verschwindet aus dem Menü; Finanzen und Förderaufrufe sperren zudem ihre Daten, bis Sie sie wieder einschalten. Es wird nichts gelöscht: Schalten Sie das Modul wieder ein, ist alles wie zuvor. Die Wahl eines Profils setzt dessen Module; solange Sie kein Profil wählen und keinen Schalter betätigen, bleiben alle Module eingeschaltet. Sie können das Profil auch beim Anlegen Ihres Benutzerprofils wählen (Kapitel 1).

---

## Arbeitsablauf

Die Karte **Arbeitsablauf** legt für den ganzen Arbeitsbereich fest, welche Statuswechsel jeder Aufgabentyp erlaubt.
*   Wählen Sie den **Aufgabentyp**: Die Tabelle hat eine Zeile für den Ausgangsstatus und eine Spalte für den Zielstatus.
*   Haken Sie die erlaubten Wechsel an und klicken Sie auf **Arbeitsablauf speichern**. Für Fehler können Sie zum Beispiel nur „Zu erledigen → In Bearbeitung“ und „In Bearbeitung → Erledigt“ erlauben.
*   Ein Typ ohne Häkchen bleibt **frei**: Er kann in jeden Status wechseln. **Jeden Wechsel erlauben** stellt diesen Zustand wieder her.

Mit einem festgelegten Ablauf bieten Kanban und Editor nur die erlaubten Status an, und LibrePM lehnt andere Wechsel überall ab.

## Sicherheit

### Passwort ändern
Füllen Sie **Aktuelles Passwort**, **Neues Passwort** und **Passwort bestätigen** aus (jedes Feld hat eine Augen-Schaltfläche zum Ein- und Ausblenden des Textes) und klicken Sie dann auf **„Passwort ändern“**.
*   Das neue Passwort muss mindestens **4 Zeichen** lang sein, und beide Felder müssen übereinstimmen.
*   Hat Ihr Profil noch kein Passwort, lassen Sie „Aktuelles Passwort“ leer.

### Passwort entfernen
Die Schaltfläche **„Passwort entfernen“** entfernt das Passwort aus Ihrem Profil; dazu ist Ihr **Aktuelles Passwort** erforderlich. Ohne Passwort kann jede Person, die den Computer benutzt, Ihr Profil öffnen.

> **Passwort vergessen?** Sie können es auf dem Anmeldebildschirm zurücksetzen, indem Sie Ihren Benutzernamen bestätigen (Kapitel 1).

---

## Externer Kalender (iCal)

LibrePM stellt einen persönlichen **iCal-Feed** bereit mit:
*   den (nicht archivierten) Aufgaben, die **Ihnen zugewiesen** sind und eine Frist oder einen geplanten Start haben;
*   den **Meilensteinen** der Projekte, die Sie lesen dürfen, mit dem Zeichen ◆ vor dem Titel.

Auf der Karte finden Sie:
*   **Link**: Ihre persönliche Adresse, schreibgeschützt, mit der Schaltfläche **Kopieren**. Darunter steht, wann ein Kalender sie zuletzt gelesen hat.
*   **Token neu erzeugen**: erstellt nach Bestätigung einen neuen Link; der bisherige funktioniert nicht mehr.
*   **Feed ausschalten**: Nach Bestätigung funktioniert der Link sofort nicht mehr, und die Karte zeigt das an. **Mit neuem Link einschalten** schaltet den Feed mit einer neuen Adresse wieder ein.

> **Erreichbarkeit:** Der Link verweist auf das Backend, das auf Ihrem Computer läuft (`localhost`). Er funktioniert mit Kalender-Apps, die auf demselben Computer installiert sind, solange LibrePM geöffnet ist; Online-Dienste wie Google Kalender können ihn nicht erreichen.

Die Seite Integrationen zeigt dieselbe Karte (Kapitel 12).

---

## Datenbankverbindung

Wählen Sie in der Desktop-App die lokale Datenbank **SQLite** oder die gemeinsame Datenbank **MariaDB**. **Aktive Datenbank** nennt das tatsächlich verwendete Datenbanksystem; das Formular beschreibt die anzuwendende Konfiguration.

1. Wählen Sie den **Datenbanktyp**. Für MariaDB geben Sie **Host**, **Port**, **Datenbankname**, **Datenbankbenutzer** und **Datenbankpasswort** ein. Alle Felder bleiben bearbeitbar, damit Sie Fehler korrigieren können.
2. Lassen Sie **TLS mit Prüfung von Zertifikat und Hostname** für eine geschützte Verbindung aktiviert. Deaktivieren Sie die Option nur in einem kontrollierten Testnetz.
3. Klicken Sie auf **Verbindung testen**: Damit werden Zugriff und Kompatibilität geprüft, ohne das entfernte Schema zu ändern. Fremde oder inkompatible Datenbanken werden abgelehnt.
4. Bei einer leeren Datenbank wird **Leeres Schema initialisieren** angeboten. Nach der Bestätigung durch das System wird nur das LibrePM-Schema angelegt: Es werden keine SQLite-Daten kopiert. Die Initialisierung bleibt bestehen, auch wenn der anschließende Wechsel der Verbindung fehlschlägt.
5. Klicken Sie auf **Anwenden und neu starten** und bestätigen Sie. Die App startet ihr lokales Backend neu und verlangt eine erneute Anmeldung bei der ausgewählten Datenbank. Die Konfiguration wird nach der Prüfung durch das Backend gespeichert. Bei einem Fehler versucht die App, die vorherige Verbindung wiederherzustellen; korrigieren Sie die Einstellungen und versuchen Sie es erneut.

**Passwort im Schlüsselbund des Systems speichern** ist nur mit einem geschützten Speicher des Betriebssystems verfügbar. Andernfalls bleibt das Passwort für die Dauer der Sitzung im Arbeitsspeicher: Öffnen Sie im Startfenster erneut **Configura database** und geben Sie es noch einmal ein. Passwörter werden nie im Klartext gespeichert; bleibt das Feld leer, wird ein vorhandenes Passwort nur für dasselbe Ziel beibehalten. Wenn Sie Host, Port, Datenbank, Benutzername oder TLS ändern, müssen Sie es erneut eingeben.

**Wiederherstellung:** Ist der Server nicht erreichbar oder sind die Einstellungen falsch, bleibt **Configura database** vor der Anmeldung zugänglich. Korrigieren Sie die Felder oder wählen Sie SQLite und übernehmen Sie die Auswahl. Bei der Rückkehr zu SQLite wird die erhaltene lokale Datenbank geöffnet; die entfernten Daten bleiben auf dem Server. Ein Wechsel führt Datenbanken weder zusammen noch überträgt er sie.

Im Browser oder bei einem extern verwalteten Backend bleibt die Konfiguration Aufgabe der Administration. Zur gemeinsamen Arbeit und zu Sicherungen siehe **Kapitel 21**.

---

## Backup und Synchronisierung

### Automatisches Backup
Ein Schalter, der Ihre Präferenz speichert (standardmäßig aktiviert). Er wird mit **„Änderungen speichern“** gespeichert.

> **Aktueller Stand:** In dieser Version führt kein Prozess anhand dieses Schalters geplante Sicherungen aus: Betrachten Sie ihn nicht als Sicherungskopie.

### Vollständige Sicherung (Datenbank und Anhänge)
*   **„Vollständige Sicherung speichern (.zip)“** (blauer Rand): speichert in einer einzigen Datei `LibrePM-backup-….zip` die lokale Datenbank (alle Profile), **alle Anhänge** und eine Liste mit Größe und SHA-256-Fingerabdruck jeder Datei.
*   **„Vollständige Sicherung wiederherstellen“** (roter Rand): Nach der Bestätigung **prüft LibrePM jede Datei** der Sicherung anhand ihres Fingerabdrucks, bevor Daten geändert werden. Wurde eine Datei verändert, fehlt sie oder ist sie zusätzlich vorhanden, bricht die Wiederherstellung mit einer Meldung ab, die nennt, was nicht passt, und **es wird nichts wiederhergestellt**. Ist die Prüfung erfolgreich, startet LibrePM das Backend neu: Die aktuelle Datenbank und die Anhänge werden in `config/backup` (neben der `.db`-Datei im Datenordner) beiseitegelegt und Datei für Datei durch die der Sicherung ersetzt.
*   Auf dem Datenträger muss mindestens so viel Platz frei sein, wie die Sicherung groß ist, plus eine Reserve: Sonst beginnt die Prüfung nicht und Ihre Daten bleiben unverändert.

### Datenbankdatei (.db)
*   **„Datenbank exportieren (.db)“** (blauer Rahmen): speichert eine vollständige, konsistente Kopie der lokalen Datenbank (alle Profile) in einer Datei `LibrePM-db-….db`, die Sie im Systemdialog auswählen.
*   **„Datenbank importieren (.db)“** (roter Rahmen): stellt eine zuvor exportierte `.db`-Datei wieder her und **ersetzt dabei alle aktuellen Daten**. Nach Ihrer Bestätigung führt LibrePM Folgendes aus:
    1.  Es prüft, ob die Datei wirklich eine intakte LibrePM-Datenbank ist, die nicht mit einer neueren Version erstellt wurde (andernfalls wird sie abgelehnt, und nichts ändert sich);
    2.  es speichert eine **Sicherungskopie** der aktuellen Datenbank unter `config/backup/librepm-before-import-….db` im Datenordner (Sie finden ihn mit **„Datenordner öffnen“** im Profilmenü);
    3.  es startet das Backend neu, übernimmt die Datei und lädt die App neu.

Während der Wiederherstellung wird eine Fortschrittsanzeige eingeblendet; schließen Sie die App nicht, bevor sie neu geladen ist.

> **Gemeinsame Datenbank (MariaDB):** Hat die Administration eine gemeinsame Datenbank konfiguriert, sind die Schaltflächen für `.db` und das verschlüsselte Backup mit einem Hinweis **deaktiviert**: Auf einem gemeinsamen Server sind Sicherungen Aufgabe der Administration (Kapitel 21). Der **JSON**-Export/-Import unter Integrationen (Kapitel 12) funktioniert weiterhin.

### Verschlüsseltes Backup

Die Passphrase bleibt in ihrem Feld erhalten, wenn Sie die Sichtbarkeit umschalten oder andere Einstellungen ändern. Nachdem Sie die Seite verlassen oder die App neu geladen haben, geben Sie sie erneut ein.
Geben Sie eine **Passphrase** ein (mindestens 4 Zeichen) und klicken Sie auf **„Verschlüsselt exportieren“**: LibrePM speichert eine Datei `LibrePM-encrypted-….enc.json`, die die mit **AES-256-GCM** verschlüsselte Datenbank enthält. Bewahren Sie die Passphrase sicher auf: Ohne sie lässt sich die Datei nicht entschlüsseln.

Zum Wiederherstellen geben Sie **dieselbe Passphrase** ein, klicken auf **„Verschlüsseltes Backup importieren“** und wählen die Datei. Die Wiederherstellung funktioniert wie der `.db`-Import (Prüfung, Sicherungskopie, Neustart). Bei einer falschen Passphrase wird ein Fehler angezeigt, und Ihre aktuellen Daten bleiben unverändert.

---

## Aktualisierungen und automatische Kopie

Wenn Sie eine neue Version installieren, muss LibrePM möglicherweise die Struktur Ihrer Daten aktualisieren. Vorher speichert es selbstständig eine **Sicherungskopie** unter `backups/pre-migration_v…_….db` im Datenordner (öffnen Sie ihn mit **„Datenordner öffnen“** im Profilmenü). Bei einer gemeinsamen MariaDB-Datenbank ist die Kopie eine `.zip`-Datei mit allen Tabellen. Die letzten fünf Kopien werden aufbewahrt, und solange eine Aktualisierung nicht erfolgreich war, bleibt außerdem die vor dem ersten Versuch erstellte Kopie erhalten. Nur Ihr Benutzerkonto kann die Kopien lesen. Schlägt die Kopie fehl, startet die Aktualisierung nicht, und Ihre Daten bleiben unverändert.

### Wenn die Aktualisierung fehlschlägt

LibrePM zeigt ein Fenster mit bis zu vier Möglichkeiten:

*   **„Restore the copy“** (nur bei einer lokalen Datenbank mit Kopie): stellt Ihre Daten so wieder her, wie sie vor der Aktualisierung waren. Die Daten, deren Aktualisierung fehlgeschlagen ist, werden nicht gelöscht: Sie bleiben unter `backups/failed-upgrade_….db` erhalten. Anschließend wird LibrePM beendet: Öffnen Sie es wieder mit der zuvor verwendeten Version oder warten Sie auf eine Korrektur.
*   **„Open the log folder“**: zeigt die Protokolldateien an.
*   **„Export diagnostics“**: speichert eine Textdatei mit nur den Zeilen, die zur Erklärung des Problems beitragen. LibrePM entfernt die erkennbaren Daten, die es findet (E-Mail-Adressen, Steuernummern, IBANs, Telefonnummern, lange Zahlen, Text in Anführungszeichen, die Adresse der gemeinsamen Datenbank, Ihren Benutzernamen in Dateipfaden): Prüfen Sie die Datei trotzdem, bevor Sie sie versenden.
*   **„Quit“**.

### Daten vervollständigen

Eine Aktualisierung löscht nie Daten. Ist sich LibrePM nicht sicher, wohin bestimmte Daten gehören, legt es sie an der wahrscheinlichsten Stelle ab und bittet Sie auf der Seite **„Daten vervollständigen“** um Bestätigung. Die Seite erscheint unter Werkzeuge nur, solange Fälle offen sind, und zeigt deren Anzahl daneben an.

1.  Ein Banner zeigt, wie viele Fälle auf Sie warten; klicken Sie auf **„Prüfung beginnen“**.
2.  Sie sehen jeweils einen Fall: links die Daten im ursprünglichen Zustand, rechts ihr Zielort. Übernehmen Sie den Vorschlag mit **„Bestätigen“** oder wählen Sie ein anderes Projekt und klicken Sie auf **„Hierher verschieben“**.
3.  **„Später“** wechselt ohne Entscheidung zum nächsten Fall.

Erledigte Fälle bleiben mit der getroffenen Wahl und dem Datum aufgelistet. Nur Personen, die ein Projekt bearbeiten dürfen, können dessen Fälle erledigen; für Sponsoren und Spender ist zusätzlich die Berechtigung zum Bearbeiten von Stakeholdern erforderlich.

Aus der Übernahme mit AssociaGo kommen auch Verknüpfungsvorschläge: links der Verweis von AssociaGo, rechts das Projekt oder die Person in LibrePM, bereits ausgewählt, wenn der Name übereinstimmt. **Verknüpfen** verknüpft ihn, **Als Verweis behalten** lässt ihn, wie er ist. Diese Vorschläge sieht und entscheidet nur das Profil, das gekoppelt hat.

---

## Benachrichtigungseinstellungen

Eine Tabelle mit einem Ereignistyp pro Zeile (z. B. *Neue Notiz*, *Aufgabe zugewiesen*, *Erwähnung*, *Verbindungsanfrage*, *Frist rückt näher*, *Budgetschwelle*, *Genehmigung angefordert*) und zwei Kanalspalten: **In der App** (die Glocke) und **Desktop** (Systembenachrichtigung). Aktivieren oder deaktivieren Sie ein Kästchen: Jede Änderung wird sofort gespeichert.

Drei Schaltflächen wenden eine Voreinstellung auf die ganze Tabelle an:
*   **Alle**: alle Ereignisse aktiviert.
*   **Wesentliche**: Aufgabenzuweisungen, Erwähnungen, näher rückende Fristen und Genehmigungsanfragen.
*   **Nur kritische**: nur näher rückende Fristen und Budgetschwellen.

---

## Diagnose

Die Schaltfläche **„Diagnosepaket erstellen“** lädt eine ZIP-Datei herunter, die bei der Fehlersuche hilft. Das Paket enthält **keine** personenbezogenen Daten oder Projektinhalte.

---

## Fehlermeldung

So reichen Sie eine Fehlermeldung ein:
*   Klicken Sie auf **„Fehler melden“** (gelbe Schaltfläche mit Briefumschlagsymbol).
*   In der Desktop-App öffnet sich Ihr E-Mail-Programm mit einer vorausgefüllten Nachricht an den Entwickler.
*   Beschreiben Sie das Problem und senden Sie die E-Mail.

---

## Informationen

Eine Karte mit:
*   **Version**: die aktuelle LibrePM-Version.
*   **Copyright**: © Lorenzo DM 2026.
*   **Lizenz**: AGPLv3.
*   **Website**: Link zu https://www.lorenzodm.it
*   **Unterstützung**: eine Einladung, die Entwicklung zu unterstützen, mit der Schaltfläche **„Spenden“**.
*   **Plattform**: Desktop (Electron) oder Web.

Dieselben Informationen finden Sie im Profilmenü → **Über LibrePM**.

---

## Ihre Daten

Unten auf der Seite bietet die Karte **„Ihre Daten“** die Optionen **„Meine Daten exportieren“** und **„Datenlöschung beantragen“**. Sie werden in **Kapitel 18** (Datenschutz und Datenkontrolle) beschrieben.

---

## Entfernter Speicher für Dokumente

Unter **Einstellungen → Entfernter Speicher** senden Sie eine Kopie freigegebener Dokumente auf einen eigenen Server oder in eine eigene Cloud. Die Dokumente bleiben auch auf diesem Computer.
*   **WebDAV-Server** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): Adresse, Benutzer und ein **App-Passwort** aus den Sicherheitseinstellungen des Servers. Für eine Nextcloud schlägt LibrePM die richtige Adresse vor.
*   **Synchronisierter Cloud-Ordner**: ein Ordner der Desktop-App Ihrer Cloud. LibrePM schreibt nur in den Ordner; die Cloud-App überträgt die Dateien.

**Verbindung testen** prüft, ob der Speicher antwortet und Schreiben erlaubt. Ohne https sind nur Server im eigenen Netz erlaubt. Ein Server mit eigenem Zertifikat wird nach Prüfung des Fingerabdrucks mit **Diesem Zertifikat vertrauen** bestätigt; ändert sich das Zertifikat, stoppt das Kopieren mit einem Hinweis.
Das Passwort bleibt im Schlüsselbund des Systems und erreicht nie den Rest der App. Kopien landen in `Suite/LibrePM/<Projekt>/documents/<Jahr>/`, jeweils mit einer `.sha256`-Datei zur Prüfung. Mit **Jedes Dokument bei der Freigabe kopieren** startet die Kopie von selbst; sonst nutzen Sie die Wolken-Schaltfläche im Dokumentenregister. Eine fehlgeschlagene Kopie hält die Arbeit nie auf: Das letzte Ergebnis bleibt hier sichtbar.

## Suite mit AssociaGo

Unter **Einstellungen → Suite mit AssociaGo** koppeln Sie LibrePM mit AssociaGo auf diesem Computer. Nach der Kopplung kann jede App die Einträge der anderen finden und verknüpfen: Projekte, Aufgaben, Meilensteine und Liefergegenstände werden nur als Verweis übertragen, also mit Registercode, Name und Status. Personen, Beträge, Beschreibungen und personenbezogene Daten werden nie übertragen.
*   **Von AssociaGo aus koppeln**: Klicken Sie auf **Kopplungscode anzeigen** und geben Sie den achtstelligen Code in AssociaGo unter Einstellungen › Suite ein. Der Code gilt fünf Minuten und nur einmal; nach fünf falschen Codes ist die Kopplung fünf Minuten gesperrt.
*   **Mit dem Code koppeln, den AssociaGo anzeigt**: Ist AssociaGo geöffnet, wird die Adresse automatisch ausgefüllt; andernfalls geben Sie die Adresse ein, die AssociaGo anzeigt. Nur Adressen auf diesem Computer sind zulässig.

AssociaGo sieht nur die Projekte, die das koppelnde Profil lesen kann. Wenn Sie ein Projekt anlegen, einen Liefergegenstand abschließen oder einen Förderbericht einreichen, meldet LibrePM das an AssociaGo; ist AssociaGo geschlossen, wartet die Meldung und wird automatisch erneut gesendet. Unter **Ereignisse für AssociaGo** sehen Sie den Status und können **Jetzt erneut versuchen** wählen. Nur das koppelnde Profil kann die Kopplung aufheben; bereits empfangene Verweise bleiben lesbar.

**Übernahme**: Wenn Sie AssociaGo vor LibrePM genutzt haben oder umgekehrt, findet das Profil, das gekoppelt hat, den Abschnitt **Übernahme**. **Verweise von AssociaGo lesen** zeigt, wie viele Verweise es je Art gibt; wählen Sie für jede Art, ob sie als Projekte oder als Personen vorgeschlagen oder als Verweise behalten werden, und drücken Sie dann **Vorschläge erstellen**. LibrePM sucht das Projekt oder die Person mit demselben Namen, ohne auf Akzente, Groß- und Kleinschreibung oder Satzzeichen zu achten, und schlägt die Verknüpfung nur vor, wenn es genau eine findet. Nichts wird von selbst verknüpft: Jeder Vorschlag wartet in **Daten vervollständigen**. Ein verknüpftes Projekt zeigt den Verweis von AssociaGo in **Projektdetails → Info**.

**Lokales Netzwerk**: Wenn AssociaGo auf einem anderen Computer desselben Netzwerks läuft, schalten Sie unten im Reiter **Lokales Netzwerk** ein: Wählen Sie die Adresse dieses Computers und den Port (47812, wenn Sie ihn nicht ändern), lesen Sie den Hinweis und haken Sie ihn an. LibrePM antwortet dann nur der Suite, über eine verschlüsselte Verbindung mit eigenem Zertifikat, und nur Adressen des lokalen Netzwerks, nie öffentlichen. Zum Koppeln zeigt die App, die den Code anzeigt, auch den **Fingerabdruck ihres Zertifikats**; in der App, in die Sie den Code eingeben, drücken Sie **Fingerabdruck lesen**, prüfen Gruppe für Gruppe, dass er derselbe ist, und bestätigen ihn. Ab dann akzeptiert jede App nur dieses Zertifikat: Ändert es sich, werden Aufrufe abgelehnt und die Apps müssen sich neu koppeln. Das Zertifikat gilt fünf Jahre; einen Monat vor Ablauf erscheint ein Hinweis. **Neu erzeugen** erstellt ein neues Zertifikat und beendet die Kopplungen im lokalen Netzwerk. **Lokales Netzwerk ausschalten** schließt den Port sofort.

## Lokale API

Unter **Einstellungen → Lokale API** erlauben Sie anderen Programmen auf diesem Computer, etwa einem Skript oder einem Assistenten, Ihre Daten mit einem persönlichen Token zu lesen und zu ändern. Die lokale API bleibt ausgeschaltet, bis ein Profil sie einschaltet: Zuerst erscheint ein Hinweis, den Sie lesen und mit **Ich habe verstanden** bestätigen. LibrePM antwortet nur Programmen auf diesem Computer; Programme auf anderen Computern werden immer abgewiesen.
*   **Persönliche Token**: Unter **Neues Token** wählen Sie einen Namen, die Berechtigungen, Bereich für Bereich (Projekte, Aufgaben, Kennzahlen und Berichte, Besprechungen, Wiki, Dokumentenregister, Iterationen und Versionen, erfasste Zeit, Fristen der Förderaufrufe) und den Ablauf, von 7 bis 365 Tagen. Das Token wird nur einmal angezeigt: Kopieren Sie es sofort, denn LibrePM bewahrt nur einen Fingerabdruck davon auf.
*   **Berechtigungen**: Ein Token handelt als Ihr Profil, in den Projekten, die Sie öffnen können, und mit den Berechtigungen, die Sie dort haben. Ein Token nur zum Lesen ändert nichts, und kein Token geht über die Berechtigungen des Profils hinaus.
*   **Grenzen**: Jedes Token stellt höchstens 120 Anfragen pro Minute, danach muss das Programm warten; jedes Profil hat bis zu 20 Token.
*   **Adresse**: Der Port ändert sich bei jedem Start von LibrePM. Ein Programm liest den aktuellen in der Datei `config/backend.port` im Datenordner von LibrePM (`.librepm` in Ihrem persönlichen Ordner); die Konfiguration für KI-Assistenten erledigt das selbst.
*   **Widerrufen**: **Widerrufen** fragt nach und stoppt das Token dann sofort; ein abgelaufenes Token funktioniert von selbst nicht mehr. Wenn Sie ein Profil entfernen, werden auch seine Token entfernt.

Solange die API eingeschaltet ist, zeigt die Karte ihre Adresse und die der Beschreibung der Routen im OpenAPI-Format (`openapi.json`, und `openapi-areas.json` für Besprechungen, Wiki, Dokumente, Iterationen, Zeit und Förderungen), die ein Programm mit seinem Token liest. Wenn Sie sie ausschalten, wird kein Token angenommen, bis Sie sie wieder einschalten.

**KI-Assistenten (MCP)**: Solange die API eingeschaltet ist, zeigt die Karte die Konfiguration, die Sie in einen KI-Assistenten auf diesem Computer kopieren, der MCP unterstützt. Der Assistent startet LibrePM als MCP-Server mit einem Ihrer Token und sieht nur die Werkzeuge, die die Berechtigungen des Tokens erlauben: Mit einem Token nur zum Lesen kann er zum Beispiel keine Aufgaben anlegen oder ändern. LibrePM startet weder den Assistenten noch den Server von selbst; wird das Token widerrufen, verliert der Assistent sofort den Zugriff. Was ein Assistent liest, wird an das Unternehmen gesendet, das ihn betreibt. Geben Sie ihm nur die Berechtigungen, die er braucht.

Um einen Assistenten zu verbinden, erstellen Sie ein Token, wählen Sie den Assistenten in der Karte, klicken Sie auf **Kopieren** und fügen Sie die Konfiguration dort ein, wo die Karte es angibt. Öffnen Sie LibrePM vor dem Assistenten und lassen Sie es geöffnet, solange Sie ihn verwenden: Wurde der Assistent zuerst gestartet, starten Sie ihn neu. Beim AppImage enthält die Konfiguration den Pfad der Datei: Geben Sie der neuen Datei nach einer Aktualisierung den Namen und den Speicherort der alten, oder ersetzen Sie den Pfad in der Konfiguration des Assistenten. Um eine bereits eingefügte Konfiguration zu ändern, zum Beispiel mit einem neuen Token, ersetzen Sie die alte, statt eine weitere hinzuzufügen; führen Sie bei Claude Code zuerst `claude mcp remove --scope user librepm` aus. Um ein Projekt zu finden, braucht der Assistent auch die Berechtigung **Projekte lesen**. Ein Beispiel für jeden:

*   **Claude Desktop**: Fügen Sie die Konfiguration in die Datei ein, die sich über **Settings → Developer → Edit Config** öffnet, starten Sie Claude Desktop neu und fragen Sie: „Welche Fristen der Förderaufrufe fallen in die nächsten zwei Monate?“ Berechtigung: **Fristen der Förderaufrufe lesen**.
*   **Claude Code**: Führen Sie den Befehl in einem Terminal aus und bitten Sie dann: „Lies die Wiki-Seite mit den Installationsschritten und ergänze, was sich heute geändert hat.“ Berechtigungen: **Wiki lesen** und **Neue Versionen von Wiki-Seiten schreiben**; die früheren Versionen der Seite bleiben erhalten.
*   **Codex**: Fügen Sie die Zeilen am Ende von `~/.codex/config.toml` ein und fragen Sie dann: „Wie weit ist die aktive Iteration, und wie viele Stunden habe ich diese Woche erfasst?“ Berechtigungen: **Iterationen und Versionen lesen** und **Erfasste Zeit lesen**.
*   **Gemini CLI**: Fügen Sie die Konfiguration in `~/.gemini/settings.json` ein und bitten Sie dann: „Fasse das Protokoll der letzten Besprechung zusammen und füge für jeden offenen Punkt eine Aktion hinzu.“ Berechtigungen: **Besprechungen lesen** und **Aktionen zu Besprechungen hinzufügen**; jede Aktion wird zu einer Aufgabe des Projekts, die niemandem zugewiesen ist.
*   **Andere Assistenten**: Fügen Sie die Konfiguration in ihre MCP-Datei ein und fragen Sie dann: „Welche Dokumente sind noch in Prüfung?“ Berechtigung: **Dokumentenregister lesen**.

LibrePM teilt dem Assistenten nicht mit, wer an einer Besprechung teilnimmt, wer für ein Dokument verantwortlich ist oder wer Zeit erfasst hat: Bei der Zeit sieht der Assistent die Summen und Ihre eigenen Einträge. Namen, die in Texten stehen, etwa in einem Protokoll, liest er jedoch.

## Plugins

Unter **Einstellungen → Plugins** installieren Sie ein Plugin: eine JSON-Datei, das *Manifest*, die Aufgaben eigene Felder, Aufgabentypen auf Grundlage der vorhandenen (zum Beispiel eine „Freiwilligenschicht“ auf Grundlage einer Besprechung) und gespeicherte Aufgabenlisten hinzufügt. Ein Plugin ist nur eine Beschreibung: Es führt keinen Code aus und kann Ihre Daten weder lesen noch senden.

*   **Vor der Installation**: Wählen Sie die Datei unter **Plugin-Manifest (JSON)**. Stimmt etwas nicht, listet die Karte jedes Problem mit seiner Stelle in der Datei auf. Sonst zeigt sie Name, Version, Autor und was das Plugin tun kann, mit seinen Feldern, Typen und Listen; **Plugin installieren** wird erst verfügbar, wenn Sie **Ich habe gelesen, was das Plugin hinzufügt** ankreuzen.
*   **In Projekten**: Ein installiertes Plugin ändert nichts, bis ein Projekt es einschaltet. Wer das Projekt verwaltet, schaltet es unter **Projektdetails → Module → Plugins** ein; beim Ausschalten bleiben die Werte für später erhalten.
*   **In Aufgaben**: Mit einem eingeschalteten Plugin hat der Aufgabeneditor den Reiter **Plugins** mit den Feldern, die das Plugin hinzufügt. Ist die Aufgabe von dem Typ, auf dem ein Plugin-Typ aufbaut (zum Beispiel eine Besprechung), macht **Plugin-Typ** sie zu diesem Typ und zeigt seine Felder. Jeder Wert wird vor dem Speichern an den Grenzen des Plugins geprüft; gespeichert wird mit **Plugin-Werte speichern**, getrennt von den Feldern der Aufgabe.
*   **Listen**: Die gespeicherten Listen der im Projekt eingeschalteten Plugins erscheinen in **Projektdetails → Listen** als Tabelle der passenden Aufgaben, mit den Spalten und der Reihenfolge, die das Plugin festlegt.
*   **Aktualisieren**: Ein Manifest mit derselben Kennung und einer neueren Version ersetzt das installierte; Werte entfernter Felder oder Werte, die die neuen Grenzen nicht mehr einhalten, werden gelöscht, und die Karte sagt es vorher.
*   **Entfernen**: **Entfernen** nimmt das Plugin aus allen Projekten und löscht jeden Wert, den es aufbewahrt hat.

## Projektunterstützung

**LibrePM unterstützen** öffnet ein internes Fenster mit den unten aufgeführten Beträgen. Der Hinweis erscheint nach der Anmeldung einmal pro lokalem Kalendermonat für jedes Profil auf diesem Gerät; wenn Sie ihn schließen, werden künftige monatliche Hinweise nicht deaktiviert. Er wird nicht über einem anderen Dialog der Anwendung angezeigt.

| Betrag | Empfohlene Unterstützung |
| --- | --- |
| 5 € | ein Abend voller Fehlerbehebungen |
| 10 € – Empfohlen | eine neue Funktion rückt näher |
| 25 € | ein Monat Wartung für drei Systeme |
| 50 € | eine ganze Woche Entwicklung |
| Anderer Betrag | ein frei gewählter Betrag auf PayPal |

Jeder feste Betrag öffnet den bestehenden PayPal-Empfänger von LibrePM mit vorausgefülltem Betrag und der Währung EUR. **Anderer Betrag** öffnet dieselbe Seite ohne Betrag. Wählen und bestätigen Sie auf PayPal; der Hinweis bestätigt nicht, dass eine Zahlung erfolgt ist. PayPal erfordert einen Internetzugang; das Unterstützungsfenster und die lokalen Funktionen bleiben offline verfügbar.

Die Schaltfläche **LibrePM unterstützen** bleibt oben im rechten Bereich, über den Kontextinformationen, die separat scrollen. Wenn Sie den Bereich schließen, erscheint die Schaltfläche unten in der linken Seitenleiste. Kehren Sie mit **Weiterarbeiten**, der Schaltfläche zum Schließen, **Esc** oder einem Klick außerhalb des Fensters zur Arbeit zurück. Beim Schließen eines Hinweises, der über einen der beiden Bereiche geöffnet wurde, kehrt der Fokus zu dessen Schaltfläche zurück.

## Nächstes Kapitel

Siehe Kapitel 14: **Projektfinanzen**.


## Datenschutzhinweis

Jedes Speichern einer MariaDB-Verbindung öffnet zuerst einen Datenschutzhinweis: Lesen Sie die Pflichten der für die Daten verantwortlichen Person, laden Sie die ODT-Vorlage herunter und aktivieren Sie das Kontrollkästchen zur Kenntnisnahme, um fortzufahren. Dies wiederholt sich bei jedem Speichern einer entfernten Verbindung, auch bei der Wiederherstellung vor der Anmeldung. Der Hinweis behandelt den Serveranbieter, seinen Standort und die Verantwortlichkeiten für die Datenverarbeitung.

Die Kenntnisnahme beweist nicht, dass die erfassten Personen ihren Hinweis erhalten oder unterschrieben haben. Die Bereitstellung des angepassten Dokuments und die Aufbewahrung der unterschriebenen Exemplare bleiben Aufgabe der für die Daten verantwortlichen Person. Die gemeinsame Vorlage der Suite ist ein italienischer Ausgangspunkt, der vor der Verwendung zu ergänzen und zu prüfen ist.
