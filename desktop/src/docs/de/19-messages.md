# Kapitel 19: Projektnachrichten

Die Seite **Nachrichten** bietet für jedes Projekt eine Textunterhaltung, die seinen Mitgliedern zur Verfügung steht. **Notizen** bleiben eigenständige Markdown-Dokumente.

> **Nachrichten und Notizen sind zwei verschiedene Dinge.** Eine Nachricht ist reiner Text in einem Projekt-Chat; eine Notiz ist ein Markdown-Dokument, das an ein Projekt oder eine Aufgabe angehängt ist, mit Titel und Vorschau. Nachrichten erzeugen keine Benachrichtigungen in der Glocke, Notizen schon.

---

## Nachrichten öffnen

Öffnen Sie in der Seitenleiste die Gruppe **Zusammenarbeit** und wählen Sie **Nachrichten**.

Oben finden Sie den Titel **„Nachrichten“** mit der Zeile *„Im Projekt geteilte Unterhaltungen.“* und rechts eine **Projektauswahl**.
*   Wählen Sie das Projekt, dessen Unterhaltung Sie sehen möchten.
*   Achtung: Die Auswahl ändert das **aktive Projekt** für die gesamte App, sodass auch Planner, Kanban und die übrigen Seiten zu diesem Projekt wechseln.
*   Haben Sie noch kein Projekt, sehen Sie *„Wählen Sie ein Projekt aus oder erstellen Sie eines, um zu beginnen.“*

---

## Die Unterhaltung lesen

Die mittlere Karte zeigt die Nachrichten des Projekts, von der **ältesten oben bis zur neuesten unten**. Jede Nachricht zeigt:
*   **Wer sie geschrieben hat**: **„Sie“** bei Ihren eigenen Nachrichten; bei Nachrichten anderer Personen den Anzeigenamen der verfassenden Person (oder „Ehemaliges Mitglied“, wenn dieser Benutzer nicht mehr existiert).
*   **Datum und Uhrzeit** des Versands.
*   Den **Text** mit den Zeilenumbrüchen, die Sie eingegeben haben.

Ist die Unterhaltung leer, lesen Sie *„Noch keine Nachrichten. Beginnen Sie die Unterhaltung.“*

### Automatische Aktualisierung
Die Seite prüft **alle 10 Sekunden** selbstständig auf neue Nachrichten. Wenn Sie nicht warten möchten, klicken Sie auf **„Aktualisieren“**.

### Ältere Nachrichten
Die Unterhaltung wird in Seiten zu je **50 Nachrichten** angezeigt:
*   **„Ältere“**: lädt die vorherigen 50 Nachrichten (nur aktiviert, wenn die aktuelle Seite voll ist).
*   **„Neuere“**: geht wieder in Richtung der neuesten Nachrichten.

---

## Nachricht schreiben

Unten auf der Seite befindet sich der Kasten **„Neue Nachricht“**:
1. Geben Sie den Text ein (bis zu **4000 Zeichen**; der Zähler unten links zeigt, wie viele Sie verwendet haben, z. B. „120/4000“).
2. Klicken Sie auf **„Nachricht senden“**. Während des Sendens wird das Eingabefeld geleert, Textfeld und Projektauswahl sind deaktiviert, und die Schaltfläche zeigt „Wird gesendet…“.
3. Nachdem das Backend die Anfrage bestätigt hat, erscheint die Nachricht in der Unterhaltung, und die Ansicht kehrt zu den neuesten Nachrichten zurück.
4. Schlägt das Senden fehl und Sie befinden sich noch im selben Projekt, wird der ursprüngliche Entwurf wiederhergestellt, und eine Fehlermeldung erscheint. Beheben Sie das Problem und klicken Sie erneut auf **„Nachricht senden“**.

Die Schaltfläche bleibt deaktiviert, solange der Text leer ist. Nachrichten sind **reiner Text**: kein Markdown, keine Anhänge oder Reaktionen, und nach dem Senden **können sie weder bearbeitet noch gelöscht werden**.

---

## Wer lesen und schreiben darf

Nachrichten richten sich nach Ihrer Rolle im Projekt (Kapitel 6):

| Rolle | Lesen | Schreiben |
|------|------|-------|
| **Eigentümer** | Ja | Ja |
| **Administrator** | Ja | Ja |
| **Editor** | Ja | Ja |
| **Betrachter** | Ja | Nein |
| Kein Mitglied | Nein | Nein |

Versuchen Sie etwas, das Ihre Rolle nicht erlaubt, erscheint oben auf der Seite ein roter Hinweis mit der Schaltfläche **„Erneut versuchen“**.

Mit **derselben gemeinsamen Datenbank** (Kapitel 21) sehen die Projektmitglieder dieselbe Unterhaltung auf ihren eigenen Computern.

---

## Nächstes Kapitel

Siehe Kapitel 20: **Zeiterfassung**.
