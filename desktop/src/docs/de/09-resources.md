# Kapitel 9: Ressourcen und Arbeitslast

Die Seite **Ressourcen** mit dem Titel **Ressourcen und Auslastung** zeigt die Arbeitslast im Projekt und vergleicht Schätzungen mit den erfassten Stunden.

---

## Das Ressourcenraster

Die Hauptansicht ist eine **Rastertabelle** mit:
*   **Zeilen**: eine Zeile je Projektmitglied, mit Avatar (Kreis mit Initialen) und Namen, links fixiert. Gibt es im Zeitraum Aufgaben ohne zuständige Person, erscheint außerdem eine Zeile **„Non assegnato“** (nicht zugewiesen).
*   **Spalten**: eine Spalte je Tag im gewählten Zeitraum mit der Abkürzung des Wochentags und der Tageszahl.
*   **Zellen**: die geschätzten Arbeitsstunden des Mitglieds an diesem Tag (z. B. „2.5h“). Zellen ohne Last bleiben leer.
*   **Letzte Spalte (Gesch. / Tats.)**: für jedes Mitglied die Summe der **geschätzten** Stunden und darunter die **tatsächlichen** Stunden der Aufgaben im Zeitraum. Der tatsächliche Wert ist rot, wenn er die Schätzung übersteigt, sonst  grün.

### Woher die Stunden stammen
Die Last beruht auf dem **geschätzten Aufwand** der dem Mitglied zugewiesenen Aufgaben (Kapitel 3):
*   Hat die Aufgabe einen **geplanten Beginn und ein geplantes Ende**, wird der Aufwand gleichmäßig auf jeden Tag dieses Zeitraums verteilt.
*   Hat sie nur eine **Frist**, wird der gesamte Aufwand am Tag der Frist gezählt.
*   Aufgaben ohne Daten, ohne geschätzten Aufwand oder archivierte Aufgaben werden nicht gezählt.

### Farbcodierung
Die Zellen sind eingefärbt, damit Sie die Auslastung auf einen Blick erkennen:
*    **Optimal (≤ 4h)** (grün): gesunde Auslastung.
*    **Voll (4h - 8h)** (gelb): an der Kapazitätsgrenze.
*    **Überlastung (> 8h)** (rot): Arbeitslast über der verfügbaren Kapazität.

Eine **Legende** unter der Tabelle erläutert die Farben. Wenn Sie mit der Maus über eine Zelle fahren, zeigt ein Tooltip die „geschätzte Stunden“ an.

Farben und Legende sehen nur Personen, die das Team des Projekts verwalten. Alle anderen sehen die geplanten Stunden ohne Bewertung der Auslastung.

---

## Bedienelemente

*   **Projektauswahl** (in der oberen Leiste und in der Symbolleiste der Seite): Wählen Sie, für welches Projekt die Ressourcen angezeigt werden. Aufgeführt sind die nicht archivierten Projekte; beim Öffnen der Seite ist das erste ausgewählt.
*    **Aktualisieren** (obere Leiste): lädt die Daten neu.
*   **Startdatum**: Wählen Sie den ersten Tag des anzuzeigenden Zeitraums.
*   **Zeitraumlänge**: Wählen Sie, wie viele Tage angezeigt werden:
    *   **7 Tage**: Fokus auf die Woche.
    *   **14 Tage**: Zweiwochenansicht.
    *   **21 Tage**: Ausblick über drei Wochen.
    *   **30 Tage**: Monatsüberblick.

---

## Aufgabendetails je Zelle

Klicken Sie auf eine beliebige Zelle im Raster, um zu sehen, welche Aufgaben das Mitglied an diesem Tag belasten.

Ein Fenster **„Aufgabe: Name des Mitglieds“** öffnet sich und zeigt:
*   Den ausgewählten Tag (**„Tag:“**).
*   Die Liste der Aufgaben, jeweils mit:
    *   Titel der Aufgabe.
    *   Geschätztem Aufwand in Minuten (oder **„Nicht festgelegt“**).
    *   Schaltfläche **„Zuweisung entfernen“** (Personensymbol mit X): entfernt die zuständige Person von der Aufgabe.
*   Gibt es keine Aufgaben: „An diesem Datum sind keine Aufgaben zugewiesen.“

---

## Mitgliederverwaltung

Klicken Sie in der linken Spalte auf den **Namen eines Mitglieds**, um das Fenster **„Mitgliederverwaltung: Name“** zu öffnen:
*   **Details**: die ID des Mitglieds.
*   Schaltfläche **„Aus Projekt entfernen“**: entfernt das Mitglied aus dem Projekt (mit Bestätigung). Wie auf der Seite Team kann dies nur der **Eigentümer** des Projekts.

> **Tipp:** Um dem Projekt Mitglieder hinzuzufügen oder ihre Rolle zu ändern, verwenden Sie die Seite **Team** (Kapitel 6).

---

## Nächstes Kapitel

Siehe Kapitel 10: **Vorlagen und Galerie**.
