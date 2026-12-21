# Kapitel 4: Planung und Gantt

Das **Gantt**-Diagramm zeigt Aufgaben, Daten und Abhängigkeiten eines Projekts auf einer Zeitleiste.

---

## Was ist ein Gantt-Diagramm?

Das Diagramm zeigt oben die Daten und auf der senkrechten Achse die Aufgaben.
Jede Aufgabe ist ein farbiger Balken, der von einem Anfangsdatum bis zu einem Enddatum reicht.

Je länger der Balken, desto mehr Zeit nimmt die Aufgabe in Anspruch.

Öffnen Sie in der Seitenleiste die Seite **„Gantt“**: Das Diagramm zeigt die Aufgaben des **aktuellen Projekts**, das Sie mit der Auswahl oben wechseln können.

### Woher stammen die Daten?
Die Balken verwenden den **Geplanten Beginn** und das **Geplante Ende** der Aufgabe (Abschnitt „Planung und Gantt“ des Aufgaben-Editors, Kapitel 3). Fehlen diese Angaben, schätzt LibrePM sie, damit die Aufgabe trotzdem gezeichnet werden kann:
*   **Beginn**: aus der Frist abzüglich der geschätzten Dauer (Aufwand), oder dem Tag vor der Frist, oder dem Erstellungsdatum.
*   **Ende**: aus der Frist, oder Beginn + Aufwand, oder Beginn + 1 Tag.

Diese Schätzungen dienen nur der Darstellung: Für eine genaue Planung legen Sie die Daten im Editor fest.

---

## Abhängigkeiten

In einem komplexen Projekt lässt sich nicht alles gleichzeitig erledigen.
Beispiel: „Zuerst muss ich die Farbe kaufen (Aufgabe A), dann kann ich die Wand streichen (Aufgabe B)“.


Eine Abhängigkeit besagt: **„Aufgabe B hängt von Aufgabe A ab“**.
Im Gantt-Diagramm erscheint sie als **Pfeil** von A nach B.

Die Planungs-Engine unterstützt vier Abhängigkeitstypen:
*   **FS (Ende-Anfang)**: Der häufigste Typ. B beginnt, nachdem A endet.
*   **SS (Anfang-Anfang)**: B beginnt, wenn A beginnt.
*   **FF (Ende-Ende)**: B endet, wenn A endet.
*   **SF (Anfang-Ende)**: B endet, wenn A beginnt.

### Woher stammen sie?
Die Abhängigkeiten einer Aufgabe verwalten Sie im Aufgaben-Editor, im Feld **Vorgänger** des Abschnitts „Planung und Gantt“ (für bereits gespeicherte Aufgaben sichtbar):
1.  Wählen Sie den **Vorgänger**, also die Aufgabe, die zuerst kommen muss.
2.  Wählen Sie die **Verknüpfungsart**: Ende-Anfang, Anfang-Anfang, Ende-Ende oder Anfang-Ende.
3.  Tragen Sie bei Bedarf eine **Verzögerung in Arbeitstagen** ein (eine negative Zahl lässt die beiden Aufgaben überlappen).
4.  Klicken Sie auf **Vorgänger hinzufügen**. Das X neben einem Vorgänger entfernt ihn.

Eine Verknüpfung, durch die zwei Aufgaben aufeinander warten würden (A nach B und B nach A, auch über andere Aufgaben), wird mit einer Meldung abgelehnt. Abhängigkeiten entstehen außerdem, wenn Sie ein Projekt aus einer **Vorlage der Galerie** (Kapitel 10) starten, die welche enthält.

### Was passiert, wenn sich eine Aufgabe ändert?
Jede Aufgabe hat einen **Planungsmodus** im Abschnitt „Planung und Gantt“ des Aufgaben-Editors:
*   **Automatisch** (Standard): Rückt ein Vorgänger über den Anfang der Aufgabe hinaus, wird die Aufgabe auf den **ersten zulässigen Arbeitstag** verschoben, wobei Wochenenden und Feiertage des Arbeitskalenders übersprungen werden; ihre Dauer in Arbeitstagen bleibt erhalten. Eine Aufgabe wird nie nach vorne gezogen: Rückt der Vorgänger früher, bleibt sie, wo sie ist.
*   **Manuell**: Die Aufgabe behält die von Ihnen gesetzten Daten, auch wenn sich ein Vorgänger verschiebt.

Hat eine Aufgabe einen Anfang und einen geschätzten Aufwand, aber kein Ende, wird das geplante Ende aus dem Aufwand berechnet, wobei nur die Arbeitszeit zählt. Meilensteine bleiben ohne Dauer (Ende = Anfang).

---

## Meilensteine

**Meilensteine** stellen Kontrollpunkte des Projekts dar.
Sie sind keine Tätigkeiten (sie dauern null Minuten), sondern **wichtige Ziele**.
Beispiel: „Projektübergabe“, „Freigabe durch den Kunden“, „Start der Website“.

Im Gantt-Diagramm sind Meilensteine **orange** hervorgehoben (in der Legende als Rauten dargestellt).
So erkennen Sie entscheidende Termine sofort.

### Wie legen Sie sie an?
Wählen Sie im Aufgaben-Editor im Feld **„Typ“** den Eintrag **„Meilenstein“**.
Das geplante Ende entspricht dann automatisch dem Beginn, und der Aufwand beträgt „0 min“.

---

## Bewegung in der Zeit

### Ansichtsmodi
Oben rechts finden Sie drei **Ansichtsschaltflächen**, mit denen Sie den Zeitmaßstab ändern:
*   **Tag**: Zeigt jeden einzelnen Tag, ideal für die kurzfristige Planung.
*   **Woche**: Zeigt das Projekt nach Wochen, die Standardansicht.
*   **Monat**: Zeigt das Gesamtbild, ideal für langfristige Projekte.

Der ausgewählte Modus wird fett dargestellt.

Die schwebende Schaltfläche **„Heute“** in der Ecke des Diagramms bringt die Ansicht zum heutigen Datum zurück (beim Öffnen zentriert sich das Gantt-Diagramm ebenfalls auf heute).

### Interaktive Funktionen
*   **Einen Balken ziehen** verschiebt die Aufgabe zeitlich; die Griffe an den Enden des Balkens (beim Darüberfahren sichtbar) ändern Anfang oder Ende. Beim Loslassen speichert LibrePM die neuen Daten mit der bisherigen Uhrzeit der Aufgabe und lädt das Diagramm neu: Die automatischen Aufgaben, die ihr folgen, rücken nach. Schlägt das Speichern fehl, erscheint eine Meldung und der Balken kehrt an seinen Platz zurück. Sammelaufgaben lassen sich nicht ziehen: Ihre Daten folgen den Unteraufgaben.
*   **Klick** zeigt eine Zusammenfassung (Titel, gegebenenfalls Kennzeichen des kritischen Pfads, Typ, Anfang, Ende, Fortschritt, Status und, wenn Sie eine Baseline wählen, die genehmigten Daten und die Abweichung).
*   **Doppelklick** öffnet den Aufgaben-Editor, um Details, Daten, Aufwand, Planungsmodus und Vorgänger zu ändern. Beim Schließen wird das Diagramm aktualisiert.
*   **Fortschritt**: der Prozentsatz, den Sie im Aufgabeneditor festlegen (**Fortschritt (%)**, Kapitel 3) oder durch Ziehen des kleinen Griffs am Ende des farbigen Teils des Balkens; die Änderung wird sofort gespeichert. Solange für eine Aufgabe kein Fortschritt festgelegt ist, schätzt das Diagramm ihn aus der Checkliste, sonst aus dem Verhältnis von tatsächlichem zu geschätztem Aufwand. Aufgaben in einem abgeschlossenen Status zählen immer als 100 %.

Wer das Projekt nur lesen darf, sieht das Diagramm mit dem Hinweis auf den Nur-Lese-Zugriff: Die Balken bewegen sich nicht, und die Schaltflächen zum Hinzufügen von Aufgaben fehlen.

### Schaltflächen der Symbolleiste
*   **Projektauswahl** und **+ Aufgabe** in der Kopfzeile der Seite.
*   **Mit Baseline vergleichen**: wählt eine Baseline des Projekts, die unter den Balken erscheint (siehe unten).
*   **Tag**, **Woche**, **Monat**: der Zeitmaßstab.
*   **PNG** und **PDF**: exportieren das Diagramm (siehe unten).
*   **Aktualisieren**: Lädt alle Gantt-Daten neu vom Server.
*   **+ Aufgabe hinzufügen**: Legt direkt aus der Gantt-Ansicht eine neue Aufgabe an (öffnet den Aufgaben-Editor).

Hat das Projekt keine Aufgaben, sehen Sie eine Meldung, die Sie auffordert, Aufgaben mit Anfangs- und Enddatum hinzuzufügen.

---

## Die Legende

Hat das Projekt Aufgaben, erscheint neben dem Titel „| Timeline“ eine **Legende**:
*    **Kritisch** (rot): Aufgaben auf dem kritischen Pfad.
*    **Meilenstein** (orange): Prüfpunkte ohne Dauer.
*    **Aufgabe** (blau): normale Aufgaben.
*    **Arbeitsfreier Tag** (schattierte Spalten in den Ansichten Tag und Woche): Wochenenden und Feiertage des Arbeitskalenders.
*    **Baseline** (dünne Linie unter dem Balken): die genehmigten Daten, wenn Sie eine Baseline wählen.

**Sammelaufgaben** (Typ „Sammelaufgabe“) werden **dunkelgrau** gezeichnet.

---

## Vergleich mit einer Baseline

Eine **Baseline** ist eine Momentaufnahme des genehmigten Plans, angelegt auf der Seite **Projektauftrag** (Kapitel 8, „Baselines und Abweichung“). Im Gantt wählt das Menü **Mit Baseline vergleichen** eine aus: Unter jedem Balken erscheint eine dünne Linie mit den genehmigten Daten, und die Zusammenfassung jeder Aufgabe zeigt die Daten der Baseline und die **Abweichung in Tagen** ihres Endes (positiv, wenn die Aufgabe später endet als geplant). Mit **Keine Baseline** blenden Sie sie wieder aus.

---

## Das Diagramm exportieren

Die Schaltflächen **PNG** und **PDF** speichern das Diagramm so, wie Sie es sehen, mit der gewählten Ansicht und Baseline: PNG als Bild, PDF als eine A4-Seite im Querformat. Der Dateiname enthält den Projektnamen und das heutige Datum. Der Export geschieht auf Ihrem Computer: Nichts wird irgendwohin gesendet.

---

## PSP-Codes

Gehört eine Aufgabe zu einem PSP (Projektstrukturplan), erscheint ihr **PSP-Code** (z. B. „1.1“, „1.2.3“) vor dem Titel auf dem Balken und in der Zusammenfassung. Er hilft, die Position jeder Aufgabe in der Projektstruktur zu erkennen.

> **Hinweis:** In der aktuellen Version bietet die Oberfläche keinen Editor für die PSP-Struktur: Codes erscheinen nur bei Aufgaben, denen bereits ein PSP-Knoten zugewiesen ist. Hat keine Aufgabe einen, zeigen die Balken einfach den Titel.

---

## Der kritische Pfad

Manche Aufgaben müssen dringender pünktlich fertig werden als andere.
Wenn Sie „Stühle kaufen“ verschieben, passiert vielleicht nichts.
Wenn Sie aber „Dach bauen“ verschieben, verzögert sich das ganze Haus!

Aufgaben, die sich nicht verzögern lassen, ohne das gesamte Projekt zu verzögern, bilden den **Kritischen Pfad**.
LibrePM färbt sie im Gantt-Diagramm **rot** und zeigt in der Zusammenfassung das Abzeichen **Kritisch**.

Der kritische Pfad wird von der **Planungs-Engine** von LibrePM automatisch mit dem Algorithmus CPM (Critical Path Method) berechnet, ausgehend von den geplanten Daten und den Abhängigkeiten zwischen den Aufgaben.

---

## Nächstes Kapitel

Siehe Kapitel 5: **Notizen, Kennzahlen und Datenverwaltung**.
