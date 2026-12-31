# Kapitel 6: Team und Zusammenarbeit

Ein **Team** verbindet Personen und Rollen mit Projekten. Virtuelle Mitglieder stehen für Ressourcen ohne Konto; Berechtigungen legen fest, welche Aktionen jedem Mitglied zur Verfügung stehen.

> **Wirklich zusammenarbeiten:** Die anderen LibrePM-Nutzer, die Sie finden und hinzufügen können, sind die in **derselben Datenbank**: andere auf diesem Computer angelegte Profile oder, wenn Ihre Administration eine gemeinsame MariaDB-Datenbank eingerichtet hat, Kolleginnen und Kollegen, die denselben Server verwenden. Siehe Kapitel 21.

---

## Die Seite Team

Klicken Sie in der Seitenleiste auf **„Team“** (der Seitentitel lautet **„Teamverwaltung“**). Hier verwalten Sie, wer mit welcher Rolle Zugriff auf Ihre Projekte hat.

### Die Teamtabelle
Die Hauptansicht ist eine Tabelle mit den Mitgliedern aller Ihrer aktiven Projekte (eine Zeile je Kombination aus Mitglied und Projekt):

| Spalte | Inhalt |
|--------|---------------|
| **Mitglied** | Avatar (Kreis mit Initialen), Anzeigename und @Benutzername |
| **Kontotyp** | Abzeichen **„LibrePM“** (echter Benutzer) oder **„Lokal“** (virtueller Benutzer) |
| **Projekt** | Zu welchem Projekt diese Mitgliedschaft gehört |
| **Rolle** | Ein Abzeichen **„Eigentümer“** für den Eigentümer; für alle anderen eine Dropdown-Liste mit **Administrator**, **Editor**, **Betrachter** |
| **Systemrolle** | Eine optionale Dropdown-Liste (**„Keine“** oder eine Systemrolle), nicht verfügbar für den Eigentümer |
| **Aktionen** |  **„Mitglied bearbeiten“** (nur lokale Benutzer) und  **„Aus Projekt entfernen“** (nicht verfügbar für den Eigentümer) |

### Nach Projekt filtern
Mit der **Projektauswahl** oben links zeigen Sie nur die Mitglieder eines Projekts an; mit **„Alle Projekte“** sehen Sie alle.

---

## Rollen und Berechtigungen

Jedes Projektmitglied hat eine **Projektrolle**:

| Rolle | Was die Rolle erlaubt |
|------|------------------|
| **Eigentümer** (OWNER) | Alles. Die Person, die das Projekt angelegt hat; ihre Rolle kann nicht geändert und sie selbst nicht entfernt werden. Nur der Eigentümer kann Mitglieder **hinzufügen** oder **entfernen**. |
| **Administrator** (ADMIN) | Alle Berechtigungen für die Inhalte des Projekts; kann außerdem **die Rollen** anderer Mitglieder **ändern**. |
| **Editor** (EDITOR) | Kann die Inhalte des Projekts lesen und ändern (Aufgaben, Notizen, Nachrichten ...). Dies ist die Standardrolle für neue Mitglieder. |
| **Betrachter** (VIEWER) | Nur Lesezugriff: sieht die Inhalte, kann sie aber weder ändern noch schreiben. |

### Rolle ändern
Wählen Sie in der Spalte **Rolle** den neuen Wert aus der Dropdown-Liste. Die Änderung wirkt sofort (die Meldung „Rolle aktualisiert“ erscheint). Nur der **Eigentümer** des Projekts oder ein **Administrator** kann Rollen ändern: Bei allen anderen wird der Vorgang mit einer Fehlermeldung abgelehnt.

### Systemrolle (optional)
Über die Spalte **Systemrolle** verknüpfen Sie ein Mitglied mit einer Katalogrolle (zum Beispiel **Finanzverantwortliche:r** oder **Planner**). Ist sie gesetzt, erhalten Mitglieder, die nicht Eigentümer oder Administrator sind, ihre Berechtigungen aus dieser Rolle statt aus der Projektrolle. Lassen Sie **„Keine“** stehen, um einfach die Projektrolle zu verwenden. Mit LibrePM gelieferte Rollen können weder geändert noch gelöscht werden.

### Der Berechtigungsbericht
Unter der Teamtabelle zeigt der Abschnitt **Rollen und Berechtigungen**, was eine Projektrolle, eine Katalogrolle oder ein einzelnes Mitglied des gewählten Projekts tun kann: Für jeden Bereich (Aufgaben, Notizen, Budgets, Gantt...) steht dort, ob Lesen und Bearbeiten erlaubt sind. Aufgaben, Notizen und Zeiteinträge haben keine eigene Leseberechtigung: Wer das Projekt lesen kann, liest auch sie. Für ein Mitglied zeigt er die tatsächlichen Berechtigungen, dieselben, die LibrePM beim Speichern anwendet. **CSV exportieren** lädt die vollständige Tabelle aller Rollen für eine Tabellenkalkulation herunter; **Drucken** druckt nur den Bericht.

Wer die Rolle **Betrachter** hat, sieht die Aufgaben, aber nicht die Befehle, die sie ändern: Im Planer und auf dem Kanban-Board fehlen die Schaltfläche für eine neue Aufgabe, das Ziehen und das Aktionsmenü, und ein Hinweis erinnert daran, dass der Zugriff nur lesend ist.

Wenn Ihre Rolle einen Bereich des Projekts nicht umfasst (zum Beispiel Finanzen oder Förderaufrufe), sagt Ihnen das die Seite. Wenn Sie ein Projekt mit Ihrer Rolle nicht öffnen können, steht das auf seiner Karte auf der Seite **Projekte**.

---

## Teammitglieder hinzufügen

Klicken Sie oben rechts auf die Schaltfläche **„+ Neues Mitglied“**. Der Dialog **„Mitglied zum Team hinzufügen“** öffnet sich:

### 1. Projekt auswählen
Wählen Sie zuerst unter **„Projekt \*“**, zu welchem Projekt Sie das Mitglied hinzufügen möchten (erforderlich).

### 2. Mitgliedstyp wählen
Mit einem Umschalter wählen Sie zwischen zwei Modi:

#### LibrePM-Benutzer verbinden (Freund)
In diesem Modus fügen Sie eine bereits vorhandene Person hinzu:
*   Die Dropdown-Liste **„Kontakt auswählen \*“** zeigt zwei Gruppen: **„Kontakte“** (Ihre verbundenen LibrePM-Kontakte) und **„Virtuelle Mitglieder“** (lokale Benutzer, die Sie bereits angelegt haben).
*   Personen, die bereits Mitglied des ausgewählten Projekts sind, erscheinen deaktiviert.
*   Klicken Sie auf **„Zum Team hinzufügen“**. Das Mitglied wird mit der Rolle **Editor** hinzugefügt; Sie können sie sofort in der Tabelle ändern.

> **Hinweis:** Ein echter LibrePM-Benutzer muss zuerst zu Ihren **Kontakten** gehören (siehe unten). Haben Sie noch keine Verbindungen, weist der Dialog Sie darauf hin.

#### Lokalen Benutzer erstellen (virtuell)
Verwenden Sie diesen Modus für ein **Platzhaltermitglied**: eine Person, die LibrePM nicht verwendet, aber im Projekt erscheinen soll:
*   Geben Sie einen **„Anzeigename \*“** ein (z. B. „Max Mustermann (extern)“).
*   Geben Sie eine **„Benutzerkennung \*“** ein (z. B. „max.mustermann.ext“); sie muss im System eindeutig sein.
*   Klicken Sie auf **„Lokal erstellen“**. Der Benutzer wird angelegt und dem Projekt als **Editor** hinzugefügt.

Lokale Benutzer haben keine Anmeldung. Sie sind nützlich für:
*   Externe Stakeholder oder Lieferanten, die die App nicht verwenden.
*   Die Zuweisung von Aufgaben an Personen, die noch nicht mit LibrePM arbeiten.
*   Die Planung und Zuordnung von Ressourcen, bevor das Team vollständig aufgestellt ist.

> **Berechtigungen:** Nur der **Eigentümer** des Projekts kann Mitglieder hinzufügen.

### Die Typen verstehen
Der **rechte Bereich** der Seite („Mitgliederverwaltung“) erklärt den Unterschied:
*   **LibrePM – Echter Benutzer**: einer Ihrer LibrePM-Kontakte mit eigenem Konto.
*   **Lokal – Virtueller Benutzer**: ein Platzhalter ohne Anmeldung, um externen Ressourcen Aufgaben zuzuweisen.

---

## Lokalen Benutzer bearbeiten

Bei lokalen Benutzern öffnet die Schaltfläche  **„Mitglied bearbeiten“** einen Dialog, in dem Sie:
*   **„Anzeigename \*“** und **„Benutzerkennung \*“** ändern können.
*   Die **Projekte**, denen der Benutzer angehört, an- oder abhaken können (neu angehakte Projekte fügen ihn als Editor hinzu, abgehakte entfernen ihn).

Klicken Sie zur Bestätigung auf **„Änderungen speichern“**.

---

## Mitglieder entfernen
So entfernen Sie ein Mitglied aus einem Projekt:
1. Suchen Sie es in der Tabelle.
2. Klicken Sie in der Spalte Aktionen auf das **Papierkorbsymbol**.
3. Bestätigen Sie das Entfernen.

> **Hinweis:** Nur der **Eigentümer** kann Mitglieder entfernen, und der Eigentümer selbst kann nicht entfernt werden.

---

## Externe Mitwirkende

Unter der Mitgliedertabelle befindet sich der Abschnitt **„Externe Mitwirkende“**: ein Register externer Personen (Beratung, Gutachter, Partner), die an der Arbeit mitwirken, ohne Projektmitglieder zu sein.

1. Klicken Sie auf **„+ Extern hinzufügen“**.
2. Füllen Sie **„Anzeigename \*“**, **E-Mail** und **Organisation** aus.
3. Wählen Sie optional eine **Systemrolle**.
4. Wählen Sie den **Geltungsbereich**: **Projekt**, **Liefergegenstand** oder **Prüfung**, und die **Verknüpfte Entität** (beim Geltungsbereich Projekt ein Projekt oder **„Alle“**; bei den anderen die ID des Elements).
5. Klicken Sie auf **„Extern hinzufügen“**.

Die Tabelle zeigt Name, E-Mail, Organisation, Systemrolle und Geltungsbereich. Die Schaltfläche **„Zugriff entziehen“** entfernt die mitwirkende Person aus dem Register (mit Bestätigung).

> **Hinweis:** Externe Mitwirkende sind ein reines Informationsregister: Sie erhalten weder ein Konto noch Zugriff auf die App.

---

## Kontakte: Ihr berufliches Netzwerk

Öffnen Sie in der Seitenleiste die Seite **„Kontakte“**. Hier verwalten Sie Ihr Netzwerk aus LibrePM-Nutzern und Ihre virtuellen Mitglieder.

### Linke Spalte: Ihr Netzwerk

#### Eingehende Anfragen
Hat Ihnen jemand eine Verbindungsanfrage gesendet, sehen Sie die Karte **„Eingehende Anfragen“** mit:
*   Name und Benutzername der Person.
*   Schaltfläche **„Annehmen“**: fügt die Person Ihrem Netzwerk hinzu.
*   Schaltfläche **„Ablehnen“**: lehnt die Anfrage ab.

Neue Anfragen und angenommene Verbindungen kommen außerdem als Benachrichtigungen in der Glocke an (Kapitel 1).

#### Ihre Kontakte
Eine Liste Ihrer verbundenen Kontakte, jeweils mit Avatar, Anzeigename und Benutzername sowie der Schaltfläche **„Entfernen“** (rotes Personensymbol), um die Verbindung zu trennen.

#### Virtuelle Mitglieder
Die Karte **„Virtuelle Mitglieder“** listet die lokalen Benutzer auf, die Sie angelegt haben (Abzeichen **„Virtuell“**):
*    **Bearbeiten**: Anzeigename und Benutzername ändern.
*    **Entfernen**: das virtuelle Mitglied löschen (mit Bestätigung).
*   Unten auf der Karte legen Sie ein neues an, indem Sie **Anzeigename** und **Benutzername** eingeben und auf **„Erstellen“** klicken. Haben Sie aktive Projekte, öffnet sich sofort der Dialog **„Projekten zuweisen“**: Haken Sie die Projekte an und klicken Sie auf **„Zuweisen“** (das Mitglied wird als Editor hinzugefügt) oder auf **„Überspringen“**.

### Rechte Spalte: Suchen und verbinden

#### Kontakte suchen
*   Geben Sie mindestens 2 Zeichen eines **Benutzernamens, Namens oder einer E-Mail-Adresse** in das Feld **„Benutzername oder E-Mail...“** ein.
*   Klicken Sie auf **„Suchen...“** (oder drücken Sie Enter).
*   Klicken Sie in den Ergebnissen (ohne Sie selbst, bestehende Kontakte und ausstehende Anfragen) auf **„Verbinden“**, um eine Anfrage zu senden.

#### Gesendete Anfragen
Unter den Ergebnissen sehen Sie Ihre ausstehenden **„Gesendeten Anfragen“** („An: Name“) mit dem Abzeichen **„Ausstehend“**.

---

## Nächstes Kapitel

Siehe Kapitel 7: **Kalender**.


## Datenschutzhinweis

Bevor Sie unter Team, Kontakte oder Stakeholder Personendaten öffnen, wählen Sie **Personendaten öffnen**, lesen den Hinweis und aktivieren das erforderliche Kontrollkästchen zur Kenntnisnahme. Vorher werden keine Datensätze angezeigt. Esc, Klicks außerhalb und Navigations-Tastenkombinationen schließen den Hinweis nicht; zum Fortfahren ist die Kenntnisnahme erforderlich.

Die Kenntnisnahme gilt für das Profil der Person, der die Daten gehören, auf diesem Gerät und wird mit einem ISO-Datum festgehalten. Ein anderes Profil bestätigt gesondert. **Datenschutzhinweis** öffnet den Hinweis in jedem Register erneut und bietet die ODT-Vorlage an. Die App stellt den betroffenen Personen keine Hinweise zu und holt keine Unterschriften für Sie ein.
