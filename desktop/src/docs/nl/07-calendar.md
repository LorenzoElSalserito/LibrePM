# Hoofdstuk 7: Agenda

De pagina **Agenda** toont taken, mijlpalen en versiereleases in de weergaven dag, week, maand en agendalijst. Met de knop **Roadmap** toont dezelfde pagina versies, mijlpalen en iteraties per maand.

Boven de agenda kies je welke projecten je ziet:
*   **Dit project**: alleen het huidige project (standaard). Wissel het met de keuzelijst in Planner, Kanban of Gantt, of open een project vanaf de pagina Projecten.
*   **Alle projecten**: alle projecten die je mag lezen. Elk item begint met de naam van zijn project.

---

## Wat er in de Agenda verschijnt

De Agenda leest de taken waar ze staan en maakt geen kopieën (gearchiveerde taken vallen weg).
*   Heeft de taak een **geplande start** en een **gepland einde**, dan verschijnt ze als balk over alle dagen van start tot einde.
*   Heeft ze alleen een **deadline**, dan verschijnt ze als item van één dag op die datum.
*   Een **mijlpaal** (taak van het type Mijlpaal) verschijnt op zijn dag met het teken **◆** voor de titel en een doorgetrokken rand.
*   Een **versie** verschijnt op de geplande releasedag, of op de dag waarop ze is uitgebracht, als **Versie** gevolgd door haar naam, met een gestippelde rand.
*   Taken zonder geplande data en zonder deadline verschijnen niet.

Heeft een dag te veel items, dan verschijnt een link "+ N meer": klik erop om ze allemaal te zien.

---

## Agendaweergaven

De Agenda ondersteunt vier verschillende weergaven:
*   **Maand**: zie de hele maand in één oogopslag.
*   **Week**: concentreer je op één week, met meer details per dag.
*   **Dag**: duik in één enkele dag.
*   **Agendalijst**: een eenvoudige lijst van de items, chronologisch gesorteerd.

Wissel tussen de weergaven met de knoppen in de werkbalk van de agenda. Dezelfde werkbalk heeft **Terug**, **Vandaag** en **Volgende** om door de weergegeven periode te bewegen.

---

## Navigatie

De kop bovenaan geeft je precieze controle over de navigatie:

*   **Maandkeuze**: een keuzelijst met alle maanden (in jouw taal). Kies een maand om er direct naartoe te springen.
*   **Jaarkeuze**: een keuzelijst met jaren (huidig jaar ± 10). Wissel direct tussen jaren.
*   **Knop Vandaag**: klik om meteen terug te gaan naar de datum van vandaag.
*   **Knop Vernieuwen**: laadt de taken opnieuw van de server.

---

## Items uit elkaar houden

Elk item heeft een lichte achtergrond en links een gekleurde balk; de **Legenda** in het rechterpaneel vat de tekens samen.
*   **Rode balk**: taken waarvan de deadline voorbij is en die nog open zijn. Een taak die vandaag vervalt is nog niet te laat; taken **Klaar** of **Geannuleerd** zijn dat nooit.
*   **Groene balk**: taken **Klaar**.
*   **Blauwe balk**: taken **Bezig**.
*   **Grijze balk**: alle andere taken.
*   **◆ en doorgetrokken rand**: mijlpaal. **Gestippelde rand**: release van een versie.

Kleur is nooit het enige teken: symbool, rand en tekst zeggen al wat een item is. Klik je op een taak, dan toont het zijpaneel de **status** en de **prioriteit**.

---

## Een taak maken vanuit de Agenda

Klik op een dag (of selecteer een periode) in de agenda om een nieuwe taak te maken:

1. De **taakeditor** opent ("Nieuwe taak", zie hoofdstuk 3) met de datums al ingevuld: **Geplande start** op de aangeklikte dag, **Gepland einde** en **Deadline** op de dag erna.
2. Vul minstens de **Titel** in. Kies desgewenst in het veld **Type** bijvoorbeeld **Vergadering**, **Gesprek**, **Afspraak** of **Taakblok**.
3. Klik op **"Taak maken"**.

De taak verschijnt in de agenda (en ook in Planner, Kanban en Gantt).

Met **Alle projecten** maakt een klik op een dag geen taak: toon alleen het huidige project om er een toe te voegen.

---

## Details bekijken

Klik op een item in de agenda om de **titel** en de **datum** in het **rechterpaneel** te zien.

Open de taak vanuit de Planner of het Kanban-bord om haar te bewerken.

---

## Agendastatistieken

Het rechterpaneel (**Takenagenda**) toont ook een vak **Statistieken**:
*   **Gebeurtenissen in de agenda**: hoeveel taken van het project in de agenda verschijnen.
*   **Taken met deadline**: het totale aantal taken waarvoor een deadline is ingesteld.
*   **Deze maand**: hoeveel taken in de weergegeven maand vallen (op basis van de geplande start of, als die ontbreekt, de deadline).
*   **Te laat**: hoeveel taken hun deadline hebben overschreden.

---

## Roadmap en versies

De knop **Roadmap**, naast **Agenda**, toont per maand:
*   de **versies**, met hun geplande releasedatum (of releasedatum) en hoeveel van hun taken klaar zijn;
*   de **mijlpalen**, met de toestand **Open** of **Bereikt**;
*   de **iteraties**, met hun periode (Hoofdstuk 3).

Items zonder datum staan onderaan, onder **Zonder datum**. Met **Alle projecten** toont de roadmap ook het project van elk item.

### De versies van het project
Met **Dit project** verschijnt rechts het paneel **Versies**. Een versie bundelt de taken die samen uitkomen, bijvoorbeeld de heropening van een loket of een release van de website.
*   **Nieuwe versie** vraagt **Naam**, **Geplande release** en **Beschrijving**; **Versie maken** voegt haar toe als **Gepland**.
*   **Bewerken** wijzigt naam, geplande release en beschrijving, ook na de release; een veld dat je leeg laat, wordt gewist. Een gearchiveerde versie kan niet meer worden gewijzigd.
*   Taken plaats je in een versie met het veld **Versie** van de taakeditor, of in de Kanban met kolommen per versie (Hoofdstuk 3).
*   **Uitbrengen** zet de versie op **Uitgebracht** met de datum van vandaag; **Archiveren** haalt haar uit de keuzes van editor en Kanban, terwijl ze in de roadmap en in de taken die haar noemen blijft.
*   **Verwijderen** kan alleen bij een versie die nog gepland is: haar taken blijven, zonder versie.

Wie het project alleen mag lezen, ziet roadmap en versies zonder de knoppen om ze te wijzigen.

---

## Vergaderingen

De knop **Vergaderingen**, naast **Roadmap**, verzamelt de werkvergaderingen van het huidige project: links de vergaderingen die **Gepland** of **Voorbij** zijn, rechts de gekozen vergadering. Vergaderingen staan ook in de agenda op hun tijdstip, met een doorlopende rand; een geannuleerde vergadering blijft zichtbaar, doorgestreept. Klik erop en het rechterpaneel toont wanneer en waar ze plaatsvindt, met de knop **Vergadering openen**.

### Een vergadering of reeks aanmaken
**Nieuwe vergadering** vraagt om **Titel**, **Datum**, **Begin**, **Einde** en **Plaats of link**. Bij **Herhalen** kies je **Elke week**, **Om de twee weken** of **Elke maand**; bij **Eindigt** geef je aan na hoeveel vergaderingen (2 tot 104) of op welke dag, binnen twee jaar. Elke vergadering van de reeks staat op zichzelf, met een eigen agendalijst en eigen notities. Een maandelijkse reeks die op de 31e begint, komt terug op de 31e in maanden die er een hebben.

In de **Details** van een vergadering uit een reeks kies je of wijzigingen en verwijderen gelden voor **Alleen deze vergadering** of voor **Deze en de volgende van de reeks**: titel, plaats, doel en een verschuiving in tijd bereiken ook de latere vergaderingen; status en notities blijven altijd bij die ene vergadering.

### Agendalijst, deelnemers en notities
*   De **Agendalijst** bestaat uit secties (bijvoorbeeld ‘Updates’) met hun punten op volgorde; de pijlen verplaatsen secties en punten. **Bewerken** opent de velden van een punt: **Geplande minuten**, **Gepresenteerd door**, **Sectie**, **Gerelateerde taak**, **Voorbereidingsnotities** en **Wat er gezegd is**. Rechtsboven zie je hoeveel minuten de agendalijst plant tegenover de duur van de vergadering, met een waarschuwing als dat te veel is.
*   **Deelnemers** toont personen van het project (elk één keer) en gasten, met hun aanwezigheid: **Uitgenodigd**, **Aanwezig**, **Afwezig** of **Afgemeld**. Niemand krijgt een uitnodiging of bericht.
*   **Algemene notities** bevat wat buiten de agendapunten gezegd is; opslaan doe je met **Notities opslaan**.

### Besluiten en acties
*   **Besluit vastleggen** zet het besluit in het besluitenlogboek van **Wijzigingsbeheer** (hoofdstuk 16), gekoppeld aan de vergadering en desgewenst aan een agendapunt. **Wijzigingsverzoek openen** opent een wijzigingsverzoek als concept met dezelfde titel, het besluit als beschrijving en de onderbouwing.
*   Elke **actie** is een taak van het project: **Taak aanmaken** maakt haar aan met een verantwoordelijke en een vervaldatum, en je volgt haar in de Planner zoals elke andere. Een actie uit de vergadering halen verwijdert de taak niet.

Een vergadering verwijderen verwijdert haar agendalijst en notities; besluiten blijven in het logboek en taken in het project.

### De notities als pdf
**Vergadernotities (PDF)** downloadt de vergadernotities in de taal van de interface: wanneer en waar, deelnemers, de agendalijst met wat er gezegd is, besluiten en acties. Het zijn werknotities van het project; gebruik voor de notulen van de organen van een vereniging het daarvoor bedoelde hulpmiddel.

Wie het project alleen kan lezen, ziet vergaderingen, agendalijsten en notities en downloadt de pdf, zonder de knoppen om ze te wijzigen.

---

## Volgend hoofdstuk

Zie hoofdstuk 8: **Projectopdracht en managementdashboard**.
