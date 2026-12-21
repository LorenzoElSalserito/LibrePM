# Kapitel 21: Gemeinsame Datenbank und Zusammenarbeit

Die Desktop-App verwendet standardmäßig eine lokale Datenbank. Eine Administratorin oder ein Administrator kann MariaDB so konfigurieren, dass mehrere Computer an denselben Projekten arbeiten können.

In diesem Kapitel betrachten wir die beiden Arbeitsweisen von LibrePM und was sich ändert, wenn Sie eine **gemeinsame Datenbank** verwenden.

---

## Lokaler Modus (Standard)

Standardmäßig speichert LibrePM alles in einer **SQLite**-Datenbank im Datenordner Ihres Computers (den Pfad finden Sie über Profilmenü → **Datenordner öffnen**).
*   Es funktioniert ohne Internet und ohne Server.
*   Mehrere Profile auf demselben Computer teilen sich dieselbe Datenbank: Jedes meldet sich mit seinem eigenen Passwort an.
*   Andere Computer sehen Ihre Daten nicht: Um sie zu übertragen, verwenden Sie den Datenbankexport oder das verschlüsselte Backup (Kapitel 13) oder den JSON-Export/-Import (Kapitel 12).

---

## Gemeinsamer Modus (MariaDB)

Eine **Administratorin oder ein Administrator** kann LibrePM mit einer gemeinsamen **MariaDB**-Datenbank verbinden. So lesen und schreiben mehrere Desktop-Installationen dieselben Daten: Projekte, Aufgaben, Notizen, Nachrichten, Dateianhänge, Benachrichtigungen, Teammitglieder.

### Desktop-Konfiguration und Administration

Öffnen Sie **Einstellungen → Datenbankverbindung**, um MariaDB auszuwählen, alle Verbindungsfelder zu korrigieren, den Zugriff zu testen und die Verbindung mit einem Neustart des lokalen Backends zu übernehmen. Schlägt der Start fehl, erscheint im Startfenster **Configura database** zur Wiederherstellung vor der Anmeldung. Beim normalen Start wird diese Schaltfläche nicht angezeigt. **Kapitel 13** behandelt Passwörter, TLS, Initialisierung und die Rückkehr zu SQLite.

Die Administration bereitet eine leere Datenbank und einen Benutzer mit den erforderlichen Berechtigungen vor. Die Initialisierung über die Oberfläche erfordert eine Bestätigung und legt nur das Schema an, ohne lokale Daten zu kopieren. Jede Installation verbindet sich mit ihren Verbindungseinstellungen mit derselben Datenbank. TLS auf dem Server, Firewall-Regeln, Sicherungen und Wiederherstellung bleiben Aufgabe der Administration.

Die Bereitstellung und der Import einer vorhandenen SQLite-Datenbank bleiben ausdrückliche administrative CLI-Vorgänge mit `LIBREPM_DB_*`, die in der `README.md` des Projekts und in `deploy/README.md` dokumentiert sind. Ein Wechsel der Verbindung über die Oberfläche führt diesen Import nie aus.

---

## Was sich für Sie ändert

Wenn Ihr LibrePM mit der gemeinsamen Datenbank verbunden ist:

### Profile
Der Bildschirm **„Profil auswählen“** (Kapitel 1) zeigt die Profile **aller** Personen, die in der gemeinsamen Datenbank registriert sind. Jede Person meldet sich mit ihrem eigenen Passwort an. Vermeiden Sie die automatische Anmeldung auf Computern, die von mehreren Personen genutzt werden.

### Projekte und Rollen
Sie sehen die Projekte, in denen Sie **Mitglied** sind. Der Eigentümer teilt sie, indem er auf der Seite **Team** (Kapitel 6) Kolleginnen und Kollegen mit einer dieser Rollen hinzufügt:
*   **Eigentümer** und **Administrator**: dürfen im Projekt alles.
*   **Editor**: darf lesen und bearbeiten.
*   **Betrachter**: darf nur lesen.

### Was LibrePM schützt und was nicht
LibrePM prüft jede Anfrage: wer sie stellt, welche Rolle diese Person im Projekt hat und ob das Element wirklich zu diesem Projekt gehört.
*   Wer kein Mitglied ist, kann im Projekt nichts sehen oder ändern: Budgets, Kosten, Förderungen, Sponsoren, Spender, Phasen, Statusprüfungen, Nachweispakete, Berichte.
*   Ein **Betrachter** kann lesen, aber nichts ändern.
*   Ein Element eines anderen Projekts ist über ein Projekt, in dem Sie Mitglied sind, nicht erreichbar.
*   Sponsoren und Spender gehören zu dem Projekt, in dem Sie sie erfassen: Sie erscheinen nicht in anderen Projekten.

Diese Prüfungen verhindern Fehler und unbeabsichtigte Zugriffe über die Oberfläche. **Sie sind keine Barriere gegen jemanden, der die Zugangsdaten der Datenbank besitzt**: Jeder mit MariaDB verbundene Computer hat sie, und mit einem SQL-Client lassen sich die Daten direkt lesen und ändern. Deshalb gilt:
*   Verbinden Sie nur vertrauenswürdige Computer und Personen mit der gemeinsamen Datenbank, wie Sie es auch bei einem Netzwerkordner tun würden;
*   verwenden Sie einen eigens für LibrePM angelegten MariaDB-Benutzer, TLS und ein geschütztes Netzwerk (Kapitel 13);
*   wenn Sie strengere Grenzen zwischen Personen benötigen, kann die Administration LibrePM als Server veröffentlichen, der über HTTPS mit authentifiziertem Zugriff erreichbar ist (`deploy/README.md`): Die Zugangsdaten der Datenbank bleiben dann ausschließlich auf dem Server.

### Gemeinsame Notizen
Notizen, die an ein **Projekt** oder eine **Aufgabe** angehängt sind (Kapitel 5), sind für alle Projektmitglieder sichtbar:
*   Alle Mitglieder (Eigentümer, Editor, Betrachter …) können die Notizen der anderen **lesen**.
*   Jedes Mitglied, **auch Betrachter**, kann außerdem Notizen zu Aufgaben und Projekten **schreiben**: Anders als bei Nachrichten gilt für Notizen die schreibgeschützte Rolle nicht.
*   Nur **die Verfasserin oder der Verfasser** kann die eigene Notiz bearbeiten oder löschen; für alle anderen ist sie schreibgeschützt.
*   Der Kasten **Verknüpfte Notizen** einer Aufgabe zeigt nur Notizen aus Projekten, in denen Sie Mitglied sind, und nur die verfassende Person kann eine Notiz mit anderen Elementen verknüpfen.
*   Notizen zu einer Aufgabe oder einem Projekt werden chronologisch aufgelistet, auch wenn zwei Personen im selben Moment schreiben.
*   Wenn jemand eine Notiz anlegt, erhalten die anderen Mitglieder in der Glocke eine Benachrichtigung **„Neuer Kommentar“**.
*   Auf der Seite Notizen helfen Ihnen die Bereiche **Alle / Eingang / Gesendet**, empfangene von selbst geschriebenen Notizen zu unterscheiden.

### Gemeinsame Dateien und Anhänge
Anhänge von **Aufgaben** (Kapitel 3) und die **Projektdateien** des Dashboards werden **in der Datenbank** gespeichert, nicht nur auf dem Datenträger der hochladenden Person. Deshalb sieht eine Kollegin oder ein Kollege an einem anderen PC sie in der Liste und öffnet sie mit einem Klick.
*   Alle Projektmitglieder (auch Betrachter) können die Dateien **sehen und herunterladen**.
*   Zum **Hochladen** von Dateien ist eine Bearbeitungsberechtigung erforderlich (Eigentümer, Administrator, Editor); Betrachter können nichts hochladen.
*   Nur **die hochladende Person** kann eine Datei löschen, und das Löschen gilt für alle.
*   Wer kein Projektmitglied ist, sieht die Dateien nicht und kann sie weder herunterladen noch hochladen.
*   Wenn jemand eine Datei hinzufügt, erhalten die anderen Mitglieder in der Glocke eine Benachrichtigung **„Neue Datei“**: Die Schaltfläche **Dateien öffnen** führt Sie zur Aufgabe (im Planner) oder zum Dashboard des Projekts.
*   Höchstens **50 MB** pro Datei. Auf Ihrem PC bewahrt LibrePM im Datenordner (`assets`) eine Kopie der bereits geöffneten Dateien auf, damit spätere Öffnungen sofort erfolgen.
*   Dateien, die vor dieser Version hochgeladen wurden, lagen nur auf dem PC der hochladenden Person: Sie werden beim nächsten Start von LibrePM **auf diesem PC** automatisch in die Datenbank kopiert. Bis dahin sehen andere die Datei zwar in der Liste, der Download meldet aber, dass ihr Inhalt noch nicht verfügbar ist.

> **Hinweis:** Auch im lokalen Modus werden Dateien in der SQLite-Datenbank gespeichert: Geht der Ordner `assets` verloren, legt LibrePM ihn beim ersten Öffnen der Dateien neu an.

### Nachrichten
Die Seite **Nachrichten** (Kapitel 19) zeigt auf jedem Computer dieselbe Projektunterhaltung.

### Wie „Echtzeit“ ist das?
LibrePM verwendet keine Live-Verbindung: Die Seiten werden aktualisiert, indem sie die Datenbank lesen.
*   **Nachrichten** werden alle 10 Sekunden selbstständig aktualisiert.
*   Der Zähler der **Glocke** wird alle 30 Sekunden aktualisiert.
*   Andere Seiten zeigen die Änderungen Ihrer Kolleginnen und Kollegen, wenn Sie sie erneut öffnen oder ihre Schaltfläche zum Aktualisieren verwenden.

---
Schlägt ein Upload fehl, bleibt die Datei mit dem Grund unter **Hochzuladende Dateien** stehen. **Erneut versuchen** setzt denselben Versuch fort, ohne eine weitere Kopie anzulegen. **Hochladen verwerfen** entfernt nur den Versuch aus der lokalen Warteschlange: Bereits empfangene Dateien bleiben auf dem Server und in der aktualisierten Liste. So können Sie andere Änderungen speichern, auch wenn eine Datei endgültig abgelehnt wird. Die Warteschlange besteht, bis die Aufgabe geschlossen oder die Seite neu geladen wird. **Anhänge neu laden** aktualisiert die gespeicherten Dateien.


## Synchronisierungskonflikte

Die Seite **Synchronisierungskonflikte** (Titel **„Konfliktprüfung“**) dient dazu, Fälle von Hand zu lösen, in denen dieselbe Information in zwei verschiedenen Versionen vorliegt, einer **lokalen** und einer **entfernten**, die LibrePM nicht selbst zusammenführen kann.

*   Ist alles in Ordnung, sehen Sie *„Keine offenen Konflikte“*: Das ist der Normalfall.
*   Gibt es Konflikte, zeigt ein gelbes Abzeichen neben dem Titel ihre Anzahl. Links befindet sich die Liste: Elementtyp, Zeitpunkt der Erkennung und bei Aufgaben der Titel.
*   Klicken Sie auf einen Konflikt, um die beiden Versionen Feld für Feld zu sehen, mit **„Lokale Version“** und **„Entfernte Version“** nebeneinander; abweichende Zeilen sind hervorgehoben.
*   Wählen Sie:
    *   **„Lokale behalten“**: schreibt die lokale Version zurück. Das geht nur bei Aufgaben und nur für die Felder, die ein Zweig vorschlagen kann: Titel, Beschreibung, geplante Termine, Frist und Schätzung. Ändern sich Termine oder Schätzungen, berechnet LibrePM den Plan neu.
    *   **„Entfernte übernehmen“**: behält die aktuelle Version und ändert nichts. Bei anderen Elementarten ist das die einzige Wahl.
*   Ein Hinweis bestätigt die Lösung, und der Konflikt verschwindet aus der Liste. Sie brauchen die Berechtigung, das Element zu ändern.

> **Hinweis:** Bei der gemeinsamen Datenbank schreiben alle direkt in dieselben Daten, daher bleibt diese Seite normalerweise leer.

---
