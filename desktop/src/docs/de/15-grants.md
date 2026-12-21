# Kapitel 15: Förderaufrufe und Stakeholder

Die Seiten **Förderaufrufe** und **Stakeholder** decken Finanzierung, Anforderungen, Verpflichtungen und die an einem Projekt beteiligten Personen ab.

Wie die Seite Finanzen arbeiten beide mit dem **aktiven Projekt** (gewählt über die Projektauswahl in Planner, Kanban, Gantt oder Charter oder durch Öffnen eines Projekts unter **Projekte**). Ohne Projekte zeigen sie *"Projekt auswählen"*.

Wer was ändern darf, hängt von der Rolle im Projekt ab: Wer nur liest, sieht alles, während Felder, Formulare zum Hinzufügen und Löschknöpfe nur Personen erscheinen, die Förderaufrufe oder Stakeholder ändern dürfen. Jedes Löschen fragt zuerst nach einer Bestätigung. Lehnt der Server einen Wert ab (ein falscher Datumsbereich, eine unbekannte Währung, ein negativer Betrag), kehrt das Feld zum gespeicherten Wert zurück und eine Meldung nennt den Grund.

---

## Die Seite Förderaufrufe

Oben finden Sie drei Reiter: **Förderaufrufe**, **Verpflichtungen** und **Berichterstattung**.

### Förderaufrufe

Links steht die Liste **Förderaufrufe**: Jede Ausschreibung zeigt Titel, Status, Fördergeber und Frist. Um eine hinzuzufügen, geben Sie den Titel in das Feld über der Liste ein und klicken Sie auf **Hinzufügen**. Wählen Sie eine Ausschreibung, um rechts ihre Angaben zu öffnen.

#### Angaben zur Ausschreibung

Das Formular **Angaben zur Ausschreibung** enthält:

*   **Titel** (Pflicht) und **Status**: Identifiziert, In Bewertung, In Vorbereitung, Eingereicht, Bewilligt, Abgelehnt, Geschlossen.
*   **Fördergeber** und **Kennung der Ausschreibung beim Fördergeber**.
*   **Frist** sowie **Startdatum** und **Enddatum** der geförderten Tätigkeit.
*   **Verfügbares Budget**, **Bewilligter Betrag** und **Kofinanzierung**, mit der **Währung**.
*   **Seite der Ausschreibung**, **Beschreibung** und **Notizen**.

Ändern Sie die nötigen Felder und klicken Sie dann auf **Änderungen speichern**; **Änderungen verwerfen** stellt die gespeicherten Werte wieder her. Ein geleertes Datum oder ein geleerter Betrag wird entfernt. Das Ende darf nicht vor dem Start liegen.

**Löschen** oben rechts in den Angaben entfernt die Ausschreibung samt Anforderungen und Einreichungen, nach Bestätigung.

#### Förderfähigkeit

Die Liste **Förderfähigkeit** zählt auf, was die Ausschreibung verlangt. Fügen Sie eine Anforderung mit **Neue Anforderung** hinzu; bei jeder können Sie:

*   sie abhaken, sobald sie erfüllt ist;
*   Text und Typ ändern (Förderfähigkeit, Dokument, Budget, Partner, Technisch);
*   sie als **Pflicht** oder optional markieren;
*   den **Nachweis** eintragen (ein Dokument, eine Referenz);
*   sie löschen.

Die Markierung neben dem Titel gibt das Ergebnis an: **Förderfähig**, wenn alle Pflichtanforderungen erfüllt sind, sonst wie viele Pflichtanforderungen noch fehlen. Optionale Anforderungen blockieren eine Einreichung nie.

#### Einreichungen

Eine Einreichung beginnt als **Entwurf**: Schreiben Sie eine Notiz in **Notizen für einen neuen Entwurf** und klicken Sie auf **Neuer Entwurf**. Ein Entwurf lässt sich löschen oder mit **Senden** verschicken, sobald die Ausschreibung förderfähig ist. Das Senden hält fest, wer wann gesendet hat, und setzt die Ausschreibung auf *Eingereicht*, wenn sie noch identifiziert, bewertet oder vorbereitet wurde.

Eine gesendete Einreichung bleibt erfasst: Sie kann nur nach Bestätigung **zurückgezogen** werden, und eine zurückgezogene Einreichung ändert sich nicht mehr.

#### Projekt der Ausschreibung

Ist eine Ausschreibung **Bewilligt**, erscheint der Bereich **Projekt der Ausschreibung**. Tragen Sie unter **Projektname** den Namen ein, wählen Sie bei Bedarf eine **Vorlage** und klicken Sie auf **Projekt starten**. Das neue Projekt erhält:

*   die bereits bewilligte Ausschreibung mit ihren Anforderungen;
*   den bewilligten Betrag als Zuschuss in seiner Finanzierung und, falls vorhanden, die Kofinanzierung.

Eine Ausschreibung startet nur ein Projekt: Danach zeigt der Bereich **Projekt öffnen**, das zum Dashboard dieses Projekts führt. Ein erneuter Start, auch von einem anderen Gerät, öffnet dasselbe Projekt, statt ein zweites anzulegen.

Kommt die Ausschreibung aus AssociaGo, nennt ein Hinweis unter dem Titel den Antrag, aus dem sie stammt.

### Verpflichtungen

Hier erfassen Sie, was das Projekt seinen Geldgebern schuldet: Berichte, Öffentlichkeitsarbeit, Prüfungen. Geben Sie einen Titel in **Neue Verpflichtung** ein, wählen Sie gegebenenfalls eine **Frist** und klicken Sie auf **Hinzufügen**. In der Tabelle können Sie ändern:

*   **Titel** und **Typ**: Vertraglich, Förderung, Regulatorisch, Berichterstattung.
*   **Frist**: Leeren entfernt die Frist.
*   **Tage vorher erinnern**: wie viele Tage im Voraus die Erinnerung kommt (0 bis 365).
*   **Verantwortlich**: eine Person des Projekts; ist niemand gewählt, ist die **Projektverantwortliche Person** zuständig.
*   **Status**: Ausstehend, In Bearbeitung, Abgeschlossen.

Eine Verpflichtung nach Ablauf der Frist, die nicht abgeschlossen ist, zeigt von selbst die Markierung **Überfällig**: Sie setzen sie nicht von Hand.

#### Erinnerungen

Ab der angegebenen Zahl von Tagen vor der Frist erhält die verantwortliche Person (oder die projektverantwortliche Person) einmal pro Frist eine Erinnerung: eine Meldung in der App, eine Desktop-Benachrichtigung, wenn sie in den Benachrichtigungseinstellungen aktiviert ist, und einen Eintrag unter der Glocke. **Öffnen** in der Glocke führt direkt zu den Verpflichtungen des Projekts. Eine geänderte Frist oder geänderte Erinnerungstage aktivieren die Erinnerung erneut.

### Berichterstattung

Die Tabelle **Berichtszeiträume** listet die Zeiträume, über die Sie berichten. Füllen Sie **Neuer Zeitraum**, **Von**, **Bis** und, falls bekannt, **Bericht fällig** aus und klicken Sie auf **Hinzufügen**. Jedes Feld eines Zeitraums bleibt in seiner Zeile änderbar: Name, Daten, Fälligkeit des Berichts (die geleert werden kann) und **Status**: Anstehend, Offen, Eingereicht, Angenommen.

---

## Die Seite Stakeholder

Oben finden Sie vier Reiter: **Stakeholder-Karte**, **Sponsoren**, **Spender** und **Partner**. Felder werden beim Verlassen gespeichert, Auswahllisten und Kästchen sofort bei der Änderung.

### Stakeholder-Karte

#### Die Matrix

Die **Einfluss-/Interessen-Matrix** ist eine Tabelle: Die Zeilen sind Einflussstufen (Kritisch, Hoch, Mittel, Niedrig), die Spalten Interessenstufen (Niedrig, Mittel, Hoch). Jede Zelle nennt die Stakeholder, die darin stehen, beim Namen. Die Wahl eines Namens, mit der Maus oder mit Tab und Eingabe, führt zur Zeile dieser Person im Register.

Die Farben der Zellen folgen den vier üblichen Vorgehensweisen, die in der Legende unter der Matrix und in der Spalte **Vorgehen** des Registers stehen:

*   **Eng einbinden**: hoher oder kritischer Einfluss, hohes Interesse.
*   **Zufriedenstellen**: hoher oder kritischer Einfluss, geringeres Interesse.
*   **Informiert halten**: geringerer Einfluss, hohes Interesse.
*   **Beobachten**: alle anderen.

#### Das Register

Geben Sie einen Namen in **Neuer Stakeholder** ein und klicken Sie auf **Hinzufügen**. Spalten: **Name**, **Organisation**, **Rolle**, **Einfluss**, **Interesse**, **Vorgehen** und **Kanal** (E-Mail, Telefon, Besprechung, Portal). Eine Änderung von Einfluss oder Interesse verschiebt die Person in der Matrix. Der Pfeil am Ende der Zeile öffnet die **Einbindungsstrategie** und die **Notizen**.

### Sponsoren

Geben Sie einen Namen in **Neuer Sponsor** ein und klicken Sie auf **Hinzufügen**. Jeder Sponsor hat eine Karte mit **Name**, **Typ** (Unternehmen, Privatperson, Stiftung, Öffentliche Hand, Sonstige), **Organisation**, **Kontakt**, **E-Mail** und **Notizen**.

Unter **Zusagen** erfasst **Zusage hinzufügen**, was der Sponsor versprochen hat: **Beschreibung**, **Betrag**, **Währung**, **Status** (Vorgeschlagen, Vereinbart, Aktiv, Abgeschlossen, Zurückgezogen) und **Datum der Vereinbarung**. Das Löschen eines Sponsors löscht auch seine Zusagen.

### Spender

Geben Sie einen Namen in **Neuer Spender** ein und klicken Sie auf **Hinzufügen**. Jeder Spender hat eine Karte mit **Name**, **Typ**, **Organisation**, **Telefon**, **E-Mail** und **Notizen**.

Unter **Spenden** erfasst **Spende hinzufügen** eine Gabe: **Datum**, **Betrag**, **Währung**, **Zweckgebunden** für gebundene Mittel, die **Zweckbindung** selbst und **Notizen**. Das Löschen eines Spenders löscht auch seine Spenden.

#### Mit anderen Projekten geteilte Unterstützer

Ein Sponsor oder Spender, den ein anderes Projekt erfasst hat, der aber durch eine Zusage oder eine Spende mit diesem Projekt verbunden ist, erscheint mit einem Hinweis: Seine Karte ist hier nur lesbar, während seine Zusagen oder Spenden für dieses Projekt änderbar bleiben. Löschen lässt er sich nur in dem Projekt, das ihn erfasst hat, und nur, wenn er in anderen Projekten nichts mehr hat.

### Partner

Die Tabelle **Partnerorganisationen** dient Verbundprojekten. Geben Sie einen Namen in **Neuer Partner** ein und klicken Sie auf **Hinzufügen**. Spalten: **Name**, **Land**, **Rolle** (Koordinator, Partner, Assoziierter Partner, Unterauftragnehmer), **Kontakt**, **E-Mail**, **Budgetanteil** und **Notizen**.

---

## Im Dashboard

Der Bereich **Finanzierungsdeckung** im Dashboard zeigt, wie viel des Budgets die aktive Finanzierung deckt, in der Währung des Budgets und mit der noch offenen Lücke. Finanzierung in anderen Währungen wird nicht umgerechnet: Der Bereich nennt, wie viele Quellen er ausgelassen hat. **Finanzierung öffnen** führt zum Reiter Finanzierung der Seite Finanzen. Der Bereich erscheint nur Personen, die das Budget lesen dürfen.

## Beim Export

Ausschreibungen mit Anforderungen und Einreichungen, Verpflichtungen, Berichtszeiträume, Stakeholder, Partner, Sponsoren mit ihren Zusagen und Spender mit ihren Spenden reisen mit dem Projekt im Export des Arbeitsbereichs und kommen mit dem Import zurück. Verpflichtungen kommen ohne verantwortliche Person und Verknüpfungen zurück, die zum ursprünglichen Arbeitsbereich gehören.

---

## Nächstes Kapitel

Siehe Kapitel 16: **Änderungssteuerung und Zweige**.
