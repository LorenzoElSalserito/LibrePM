# Kapitel 18: Datenschutz und Datenkontrolle

LibrePM speichert Daten in einer lokalen Datenbank oder in einer gemeinsamen Datenbank, die von der Administration konfiguriert wird. Dieses Kapitel beschreibt die verfügbaren Funktionen zur Kontrolle personenbezogener Daten und ihre Grenzen.

---

## Ihre Daten (Einstellungen)

Öffnen Sie die **Einstellungen** und scrollen Sie zur Karte **„Ihre Daten“** unten auf der Seite. Dort finden Sie zwei Schaltflächen:

*   **„Meine Daten exportieren“**: erfasst einen Antrag auf Export Ihrer personenbezogenen Daten. Sie sehen die Meldung *„Datenexport angefordert“*.
*   **„Datenlöschung beantragen“**: erfasst nach einer Bestätigung (*„Möchten Sie die Löschung Ihrer Daten wirklich beantragen? Diese Aktion kann nicht rückgängig gemacht werden.“*) einen Löschantrag. Sie sehen die Meldung *„Löschantrag übermittelt“*.

> **Wichtig:** Diese Schaltflächen **erfassen einen Antrag** (im Status „ausstehend“), den anschließend die für die Installation verantwortliche Administration bearbeiten muss: Sie erzeugen keine Datei und löschen nichts sofort. Um sofort eine Kopie Ihrer Daten zu erhalten, verwenden Sie stattdessen den in den Kapiteln 5, 12 und 13 beschriebenen Datenbankexport.

---

## Datenkategorien und Aufbewahrung

Die Datenbank von LibrePM enthält bereits fünf vordefinierte Datenkategorien, jeweils mit einer Vertraulichkeitsstufe und einer empfohlenen Aufbewahrungsdauer:

| Kategorie | Vertraulichkeit | Empfohlene Aufbewahrung |
|----------|-------------|---------------------|
| Personenbezogene Daten | Sensibel | 3 Jahre |
| Finanzdaten | Eingeschränkt | 10 Jahre |
| Projektdaten | Normal | unbefristet |
| Nachweise | Sensibel | 10 Jahre |
| Prüfprotokolle | Normal | 2 Jahre |

> **Hinweis:** Kategorien und Aufbewahrungsrichtlinien sind Teil der Backend-Konfiguration: Sie sind derzeit in der Oberfläche weder sichtbar noch bearbeitbar, und LibrePM löscht Daten nach Ablauf dieser Fristen nicht automatisch.

---

## Barrierefreiheit

Einige bereits in der Oberfläche vorhandene Maßnahmen:
*   **Reduzierte Bewegung**: Haben Sie in Ihrem Betriebssystem reduzierte Bewegung aktiviert (`prefers-reduced-motion`), hält LibrePM Animationen und Übergänge auf ein Minimum.
*   **Barrierefreie Seitennavigation**: Die Einträge der Seitenleiste sind beschriftete Schaltflächen, die mit der Tab-Taste erreichbar sind; die aktive Seite wird außerdem Screenreadern angesagt. Bei eingeklappter Seitenleiste erscheint der Seitenname als Tooltip, wenn Sie mit der Maus darüberfahren.
*   **Tastenkombinationen**: Mit der Befehlspalette (**Ctrl+K**) und den übrigen in Kapitel 1 beschriebenen Tastenkombinationen bewegen Sie sich ohne Maus.
*   **Helles und dunkles Thema**: Wählen Sie unter **Einstellungen** das Thema, das für Sie am besten lesbar ist (Kapitel 13).

---

## Nächstes Kapitel

Siehe Kapitel 19: **Projektnachrichten**.
