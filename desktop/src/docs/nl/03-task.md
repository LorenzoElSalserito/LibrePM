# Hoofdstuk 3: Taken, planner en Kanban

**Taken** beschrijven werk dat gedaan moet worden. Planner en Kanban bieden verschillende manieren om ze te bekijken en bij te werken.

Elke taak kan het volgende bevatten:
*   **Status**: hoe ver zijn we? (Te doen, Bezig, Beoordeling, Gereed, Geblokkeerd, Geannuleerd)
*   **Prioriteit**: hoe dringend is het? (In één oogopslag zichtbaar.)
*   **Tijd**: deadlines, planning en realtime registratie (focustimer).
*   **Subtaken**: gedetailleerde checklists.
*   **Context**: notities, bijlagen en discussies.

LibrePM biedt je drie hoofdingangen naar je taken:
1.  **Inbox**: om een idee direct vast te leggen zonder al te beslissen bij welk project het hoort.
2.  **Planner (lijst)**: voor een gestructureerd en sorteerbaar overzicht.
3.  **Kanban (bord)**: voor een visuele en dynamische workflow.

Planner, Kanban, Gantt en Agenda werken altijd op het **huidig project**, dat je kunt wijzigen met de keuzelijst bovenaan elke pagina.

---

## Inbox: snel vastleggen

De pagina **"Inbox"** in de zijbalk legt taken vast voordat ze aan een project worden toegewezen: *"Leg snel taken vast en verplaats ze naar een project zodra je zover bent."*

### Een taak toevoegen
1. Typ de titel in het veld **"Snel een taak toevoegen..."** bovenaan.
2. Druk op Enter of klik op **"Toevoegen"**.

De taak komt in je persoonlijke Inbox terecht, zonder dat je een project hoeft te kiezen. Een label rechtsboven toont hoeveel taken er in de Inbox staan.

### Wat je bij elke taak ziet
*   Titel en eventuele beschrijving.
*   Gekleurde labels voor **status** en **prioriteit**.
*   De **deadline**, als die is ingesteld.

### Een taak naar een project verplaatsen
1. Klik op **"Verplaatsen"** naast de taak.
2. Kies het project in het menu **"Project selecteren"**.
3. Bevestig met de groene knop met het vinkje, of annuleer met de knop **X**.

De taak verdwijnt uit de Inbox en verschijnt in het gekozen project (Planner, Kanban enzovoort).

Als de Inbox leeg is, zie je: *"Je inbox is leeg. Voeg een taak toe om te beginnen."*

---

## Uitgebreid taken maken

Vanuit de Planner en het Kanban-bord opent de knop **"+ Taak"** bovenaan de volledige editor (de Gantt heeft ook **"Taak toevoegen"**; in de Agenda klik je gewoon op een dag).

### De taakeditor
De editor bevat de details en acties van de taak. Voor een nieuwe taak is de titel **"Nieuwe taak"**; voor een bestaande taak is het **"Taak bewerken"** en verschijnen er **drie tabbladen**: **Details**, **Notities en discussie** en **Geschiedenis**.

#### Tabblad 1: Details
1.  **Titel** (verplicht): wat moet je doen? (bijv. "E-mail schrijven"). Maximaal 500 tekens.
2.  **Korte beschrijving**: een toelichting op de taak, tot 5000 tekens.
3.  **Status**: kies uit een keuzelijst met de workflowstatussen die uit het systeem worden geladen (Te doen, Bezig, Beoordeling, Gereed, Geblokkeerd, Geannuleerd). Nieuwe taken krijgen standaard Te doen.
4.  **Prioriteit**: hoe dringend is het? Kies uit de prioriteiten van het systeem; elke prioriteit heeft een eigen kleur zodat je haar snel herkent:
    *    **Laag**: kan wachten (grijs).
    *    **Gemiddeld**: normaal (blauw, standaard).
    *    **Hoog**: belangrijk (oranje).
    *    **Kritiek**: kritieke prioriteit (rood).
5.  **Deadline**: wanneer moet het klaar zijn? Kies een datum met de datumkiezer. Je kunt hem leegmaken als de taak geen deadline heeft.
6.  **Eigenaar**: wie is verantwoordelijk? Kies uit de leden van het projectteam.
7.  **Planning en Gantt** (eigen vak):
    *   **Type**: kies het type taak: Taak, Mijlpaal, Vergadering, Gesprek, Afspraak, Deadline, Herinnering, Taakblok, Verzameltaak, Deliverable-taak, Beoordelingstaak, Financiële taak, Bug, Functie. Als je **Mijlpaal** kiest, wordt het einde gelijk aan de start en wordt de inspanning "0 min".
    *   **Geplande start**: wanneer moet de taak beginnen? Kies datum en tijd.
    *   **Gepland einde**: wanneer moet de taak klaar zijn? Als dit veld leeg is wanneer je de start kiest, wordt het automatisch ingesteld op start + 1 dag. Het kan niet vóór de start liggen.
    *   **Geschatte inspanning**: de benodigde tijd, in minuten. Er verschijnt een rekenmachinepictogram wanneer de inspanning **automatisch berekend uit de datums** is: LibrePM telt de werkdagen (ma–vr) tussen start en einde (minstens 1) en vermenigvuldigt die met 8 uur (480 min/dag). Je kunt de waarde altijd handmatig overschrijven. Vanaf 480 minuten toont een label het equivalent in dagen (bijv. "≈ 5.0 dagen").
    *   **Iteratie** en **Versie**: de iteratie (zie Backlog en iteraties, verderop) en de versie (Hoofdstuk 7) waartoe de taak hoort. Gearchiveerde versies worden niet aangeboden.
    *   **Herinnering**: kies datum en tijd; leeg betekent geen herinnering. Op dat moment toont LibrePM één keer een systeemmelding en een bericht in het venster, en bewaart het bij de meldingen van de bel; na de levering is het veld weer leeg. De herinnering gaat naar de toegewezen persoon of, als de taak niet is toegewezen, naar de eigenaar van het project; is LibrePM op dat moment gesloten, dan komt ze de volgende keer dat je het opent.
8.  **Geavanceerde planning** (inklapbare sectie, klik op de titel om haar te openen): **Werkelijke start**, **Werkelijk einde**, **Geschatte uren**, **Werkelijke uren**, en de velden **Deliverable** en **Belanghebbende** waarin je de ID van een gekoppelde deliverable of belanghebbende invult. Zodra er tijd op de taak is geregistreerd (hoofdstuk 20), zijn de **Werkelijke uren** de som daarvan en kun je ze niet meer invullen. **Voortgang (%)** zegt hoe ver de taak is, van 0 tot 100; met een schatting toont het veld de resterende uren. De Gantt-balk toont het (hoofdstuk 4); een taak met een afgeronde status telt als 100%.
9.  **Financiële context** (inklapbare sectie): het veld **Financieringscontext** om te noteren waar het geld vandaan komt (bijv. "Subsidie XYZ, begrotingspost 42").
10. **Checklist**: splits een complexe taak op in kleinere stappen, tot 1000 tekens per item.
    *   *Voorbeeld*: taak "Release voorbereiden" → checklist: "Versie bijwerken", "Changelog schrijven", "Build uploaden".
    *   Typ een item en druk op Enter (of klik op de knop **+**) om het toe te voegen.
    *   Vink items af naarmate je vordert. Een percentage toont de voortgang (bijv. "67% voltooid").
    *   Klik op de knop **X** om een item te verwijderen.
11. **Tags**: voeg labels toe om je taken in te delen.
    *   Typ een tagnaam en druk op Enter (of klik op **+**) om hem toe te voegen.
    *   Tags verschijnen als labels. Klik op de **X** van een tag om hem te verwijderen.
    *   Handig om taken per onderwerp te groeperen (bijv. "frontend", "dringend", "design").
Bij een gedeelde taak kun je bestaande tags behouden of verwijderen; dat verwijdert de tags niet uit het profiel van de maker. Nieuwe tags horen bij jouw profiel.

12. **Markdown-notities (persoonlijk)**: een teksteditor voor opgemaakte notities met stijlen, links en code. Zet de schakelaar **Voorbeeld** aan om te zien hoe het eruitziet.
13. **Relaties** (alleen bestaande taken): koppel de taak aan een andere taak van hetzelfde project.
    *   **Heeft betrekking op**: de twee taken gaan over hetzelfde onderwerp; de relatie is bij allebei zichtbaar.
    *   **Dupliceert**: deze taak herhaalt een andere; de andere taak toont haar als **Gedupliceerd door**.
    *   Kies het type en de taak en klik op **Relatie toevoegen**. De **X** naast een relatie verwijdert haar. Dezelfde relatie kan niet twee keer worden toegevoegd.
    *   Subtaken en blokkerende taken hebben eigen velden: relaties veranderen de planning niet.
14. **Bijlagen**: sleep bestanden (slepen en neerzetten) direct naar het uploadgebied of klik om te bladeren.
    *   **Nieuwe taak**: de bestanden worden geüpload wanneer je de taak opslaat.
    *   **Bestaande taak**: het vak **Bijlagen** toont de bestanden die er al zijn, met grootte, uploader en datum. Klik op **Bestand uploaden** (of zet bestanden neer op het vak) om ze meteen te uploaden, zonder de taak op te slaan.
    *   Klik op het pictogram **downloaden** om een bestand te openen of op te slaan. Dit werkt ook voor bestanden die een collega vanaf een andere pc heeft geüpload: de inhoud reist mee met de database (hoofdstuk 21).
    *   Alleen **de uploader** ziet het prullenbakpictogram: na bevestiging van **"Voor iedereen verwijderen?"** verdwijnt het bestand voor alle projectleden.
    *   Maximaal **50 MB** per bestand. Toegestane formaten: afbeeldingen (png, jpg, jpeg, webp, gif), pdf, tekst (txt, md, json, csv), Office- en OpenDocument-documenten (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) en zip.
    *   Projectbijlagen (niet aan een taak gekoppeld) beheer je vanuit het vak **Projectbestanden** op het Dashboard.

In het paneel Bijlagen van een bestaande taak blijft een mislukt bestand in de wachtrij staan met **Opnieuw proberen**. Als het bestand definitief wordt geweigerd, wist **Upload annuleren** de lokale poging, zodat je de andere wijzigingen aan de taak kunt opslaan. Een bestand dat de server al heeft ontvangen, wordt daarmee niet verwijderd; de lijst wordt opnieuw geladen om het te tonen.

#### Tabblad 2: Notities en discussie (alleen bestaande taken)
Een **chatinterface** in de taak om met het team te communiceren. Elk bericht is een **notitie die aan de taak is gekoppeld**, dus je vindt het ook terug op de pagina Notities (hoofdstuk 5):
*   Bovenaan toont het vak **Gekoppelde notities** de notities die naar deze taak verwijzen; een klik op een notitie opent die op de pagina Notities.
*   Jouw berichten verschijnen rechts (blauw), die van andere leden links (grijs) met hun initialen.
*   Elk bericht toont auteur, datum/tijd en inhoud.
*   Typ in het veld **"Schrijf een notitie..."** en druk op Enter of op de verzendknop.
*   Bij **jouw** berichten vind je het potlood (opent de notitie op de pagina Notities om haar te bewerken) en de prullenbak (verwijderen, met bevestiging). Berichten van anderen zijn alleen-lezen.
*   De andere projectleden krijgen een melding over de nieuwe notitie.

> **Opmerking:** deze discussie hoort bij één taak. Gebruik voor een algemene projectchat de pagina **Berichten** (hoofdstuk 19).

#### Tabblad 3: Geschiedenis (alleen bestaande taken)
Toont de **activiteit** van de taak, nieuwste eerst: het maken, wijzigingen van titel, type, status, prioriteit, toegewezen persoon, datums, geschatte inspanning en bovenliggende taak (met de oude en de nieuwe waarde), bewerkingen van de beschrijving, toegevoegde notities, en toegevoegde of verwijderde relaties en blokkerende taken. Bij elk item staat wie het deed en wanneer. Als er nog geen activiteit is, zie je *"Nog geen geschiedenis"*.

### De taak opslaan

Klik op **Taak maken** of **Bijwerken**. Tijdens het opslaan blijven de bedieningselementen uitgeschakeld. De editor sluit nadat de taak, de checklist en de gevraagde bestanden zijn bevestigd.

Als een stap mislukt, blijft de editor open met de fout en je concept. Los het probleem op en probeer het opnieuw in dezelfde editor: bevestigde resultaten blijven behouden zonder dubbele taken, checklistitems of bijlagen te maken. Deze stappen zijn afzonderlijke bewerkingen: een taak kan al bestaan terwijl een bestand nog moet worden geüpload. Als je de editor bewust sluit, worden niet-opgeslagen wijzigingen en wachtende bestanden verworpen; bevestigde items blijven opgeslagen.

Tags en checklistitems blijven behouden wanneer je de taak opnieuw opent. Datums behouden de gekozen lokale dag en tijd. Optionele velden kunnen worden leeggemaakt; als planningsbeperkingen dat verhinderen, kun je via een foutmelding de betreffende velden corrigeren. Als je een taak vanuit de Gantt opent, wordt het volledige record geladen: datums die alleen zijn afgeleid om een balk te tekenen, worden geen geplande datums.

**Sluiten** verwerpt niet-opgeslagen wijzigingen. **Beoordeling aanvragen**, beschikbaar voor bestaande taken, stuurt een melding naar het geselecteerde lid.

---

## De Planner: orde en precisie

Ga naar de pagina **"Planner"** (of klik in Projectdetails op **"Naar planner"**).

De weergave **Planner** is ideaal om te plannen en te organiseren.

### Bedieningselementen in de kop
*   **Projectkeuze**: een keuzelijst om tussen je projecten te wisselen. Als je het item **"Project selecteren..."** kiest, ga je naar de pagina Projecten.
*   **Zoeken** (**"Zoeken..."**): filtert de taken op tekst in de titel of de beschrijving.
*   **+ Taak**: de blauwe knop om een nieuwe taak te maken (uitgeschakeld als er geen project is geselecteerd).

### De takenlijst
Hier zie je je taken onder elkaar, elk met:

*   **Sleepgreep** (⋮⋮): pak de rij vast om **taken opnieuw te ordenen** door ze omhoog of omlaag te slepen. LibrePM slaat de nieuwe volgorde automatisch op.
*   **Selectievakje**: klik op het vakje om een taak tussen Gereed en Te doen te wisselen. Voltooide taken worden doorgestreept en grijs weergegeven.
*   **Titel**: klik erop om de volledige taakeditor te openen.
*   **Visuele indicatoren**:
    *    **Label te laat**: als de deadline is verstreken en de taak niet Gereed is, verschijnt een rood label "TE LAAT" en krijgt de rij een rode rand.
    *    **Prioriteitslabel**: een gekleurd label met de naam van de prioriteit.
    *    **Deadline**: de vervaldatum met een agendapictogram.
    *    **Eigenaar** en  **Toegewezen aan**: wie verantwoordelijk is voor de taak.
    *    **Voortgang van de checklist**: hoeveel subitems zijn voltooid (bijv. "3/5").

### Snelle acties
*   **Notitieknop**: een knop bij elke taak die je direct naar de pagina Notities brengt, gefilterd op die taak, zonder de volledige editor te openen.
*   **Menu met drie puntjes** (⋮):
    *   **Markeren als voltooid** / **Heropenen**: wijzigt de status van de taak.
    *   **Taak verwijderen**: verwijdert de taak (met bevestiging).

### Lege toestand
Als er geen taken zijn, zie je de melding: *"Geen taken gevonden. Klik op '+ Taak' om er een te maken."*

### Tabelweergave
De knop **Tabel**, naast **Lijst** bovenaan, toont de taken van het project in een tabel. LibrePM onthoudt de keuze op deze computer voor je profiel.

*   **Kolommen en sorteren**: klik op een kolomkop om oplopend te sorteren en klik nogmaals voor aflopende volgorde. Prioriteiten volgen hun niveau en lege waarden blijven onderaan. Met **Kolommen** kies je welke je ziet; de titel blijft altijd zichtbaar.
*   **Filters**: **Tekst** zoekt in titel en beschrijving; **Type**, **Status**, **Prioriteit** en **Toegewezen aan** tonen alleen de gekozen waarde (**Alle** zet ze uit); **Alleen te laat** toont taken waarvan de deadline voorbij is en die niet voltooid zijn. Boven de tabel zie je hoeveel taken getoond worden en de actieve filters: klik op een filter om het te verwijderen, of gebruik **Filters wissen**.
*   **Groeperen op**: verzamelt de taken per status, type, prioriteit of toegewezen persoon, met het aantal taken per groep.
*   **Opgeslagen weergaven**: **Opslaan als weergave** bewaart filters, sortering, groepering en kolommen onder een naam. Weergaven zijn privé, horen bij het project waarin je ze opslaat en open je opnieuw via het weergavemenu; **Weergave verwijderen** wist er een na bevestiging.
*   **Details**: klik op de titel van een taak om haar rechts van de tabel te openen. Daar wijzig je status en prioriteit zonder de tabel te verlaten, of open je de volledige editor met **Editor openen**.
*   **Breedte**: sleep de lijn tussen tabel en details om de verhouding te wijzigen. Met het toetsenbord zet je de focus op de lijn en gebruik je de pijltoetsen links en rechts, Home of End. LibrePM onthoudt de breedte. In smalle vensters verschijnen de details onder de tabel.

Voorbeeld: om achterstallige mijlpalen te volgen, kies je **Type** → **Mijlpaal**, zet je **Alleen te laat** aan en sla je het op als weergave met de naam ‘Achterstallige mijlpalen’.

---

## Het Kanban-bord: de workflow

Open **Kanban** om de taken per status gegroepeerd te zien.

### 1. Dynamische kolommen
De kolommen worden geladen uit de statussen van het systeem: **Te doen**, **Bezig**, **Beoordeling**, **Gereed**, **Geblokkeerd** en **Geannuleerd**. De kop van elke kolom toont:
*   Het **statuspictogram** en de **naam** op een gekleurde achtergrond.
*   Een **tellabel** dat aangeeft hoeveel taken in die kolom staan.

### 2. Slim slepen en neerzetten
*   **Pakken en verplaatsen**: klik op een kaart, houd de muisknop ingedrukt en sleep de kaart naar een andere kolom.
*   Laat de muisknop los. De status van de taak verandert **automatisch en direct** (een melding bevestigt "Taak verplaatst naar...").
*   De gesleepte kaart kantelt licht met een schaduweffect.
*   Een blauwe stippellijn markeert de doelkolom.

De status verandert direct vanaf het bord, zonder de editor te openen.

### 3. De uitgebreide kaart
Elke kaart biedt deze acties en details:
*   **Gekleurde rand**: de linkerkant van de kaart heeft de kleur van de **Prioriteit** (rood Kritiek, oranje Hoog, blauw Gemiddeld, grijs Laag).
*   **Titel**: de naam van de taak, uitgelicht.
*   **Beschrijving**: een ingekorte voorvertoning (2 regels) van de beschrijving van de taak.
*   **Prioriteitslabel**: een gekleurd label met de naam van de prioriteit.
*   **Checklistlabel**: zie de voortgang van de subtaken in één oogopslag (bijv. `2/4`).
*   **Deadline**: dag en maand van de deadline. Als de taak te laat is, wordt die **rood** met een waarschuwingspictogram.
*   **Timer**:
    *   Elke kaart heeft een knop **Play (▶)** ("Timer starten"). Klik erop om de timer op die taak te starten: het is dezelfde enkele timer als op de pagina **Tijdregistratie** (hoofdstuk 20), en hij blijft lopen als je van pagina wisselt. De knop verschijnt voor wie tijd mag registreren in het project.
    *   **Automatisering**: als je de timer start, gaat een taak die nog niet "Bezig" is daar vanzelf naartoe, als je taken mag bewerken en de workflow van de taak die stap toestaat.
    *   De rechterrand van de kaart van de lopende taak wordt **groen** en de knop wordt **Stop (■)** ("Timer stoppen"). De bovenste balk toont de lopende timer op elke pagina. Er loopt maar één timer tegelijk: loopt hij op een andere taak, dan vraagt LibrePM je die eerst te stoppen.
    *   Een klik op **Stop (■)** opent het venster waarin je kiest of je de tijd opslaat, met minuten, dag en soort werk, of weggooit. Zonder jouw keuze wordt niets geregistreerd.
    *   Opgeslagen tijd telt op bij de Werkelijke uren van de taak en voedt de tijdheatmap in Analyses (hoofdstuk 11).
*   **Snelmenu** (⋮): de drie puntjes rechtsboven bieden **Bewerken** (opent de editor) en **Verwijderen** (met bevestiging).

### 4. Filters en bedieningselementen
*   **Projectkeuze**: wijzigt het project dat op het bord wordt getoond.
*   **"Taken zoeken..."**: filtert het bord direct op titel.
*   **+ Taak**: maakt een nieuwe taak.
*   **Vernieuwen**: laadt de taken en de lopende timers opnieuw van de server.

### 5. Kolommen, rijen en iteratie
Boven het bord staan de bordopties:
*   **Kolommen**: groepeert de kaarten op **Status** (standaard), **Toegewezen aan**, **Prioriteit**, **Iteratie** of **Type**. Een kaart naar een andere kolom slepen verandert dat veld van de taak: met kolommen per toegewezen persoon gaat de kaart bijvoorbeeld naar de persoon van de doelkolom. Ook **Versie** is een keuze: elke kolom is een versie van het project, plus **Geen versie**; gearchiveerde versies worden niet meer aangeboden. In de Kanban toont de kolom van een gearchiveerde versie nog haar taken, maar neemt ze geen nieuwe aan.
*   **Rijen**: verdeelt het bord in rijen per toegewezen persoon, prioriteit of type. Een kaart in een andere rij neerzetten verandert ook dat veld.
*   **Iteratie**: toont alle taken, alleen die van de actieve iteratie, alleen de backlog of één iteratie.

Het bord leest de taken van het project en bewaart geen kopieën: wat je hier verplaatst, is dezelfde taak als in de Planner en de Gantt. In plaats van slepen kun je het menu **⋮ → Verplaatsen naar** gebruiken.

Als voor het type van de taak een werkstroom is ingesteld (Hoofdstuk 13), biedt het bord alleen de toegestane statussen aan; slepen naar een niet toegestane status wordt met een melding geweigerd.

### 6. WIP-limieten
Met kolommen per status opent de knop **WIP-limieten** de velden voor het hoogste aantal taken dat je tegelijk in elke status wilt (leeg = geen limiet), daarna **Limieten opslaan**.
*   De kop toont het aantal en de limiet, bijvoorbeeld `3 / 2`.
*   Een kolom op de limiet heeft een gele rand; boven de limiet een rode rand en de tekst **Boven de WIP-limiet**.
*   De limiet is een waarschuwing: geen enkele verplaatsing wordt geblokkeerd.

## Backlog en iteraties

De knop **Backlog en iteraties**, naast **Bord**, opent de planning in korte werkperiodes.

### De backlog
Rechts staat de **backlog**: de open taken die in geen enkele iteratie zitten. Met het menu **Aan een iteratie toevoegen…** van elke rij zet je de taak in een open iteratie.

### Een iteratie aanmaken
**Nieuwe iteratie** vraagt om **Naam**, **Doel**, **Begin**, **Einde** en **Capaciteit in uren** (de tijd die het team in totaal kan geven). Na **Iteratie aanmaken** toont de kaart:
*   de geschatte toegezegde uren ten opzichte van de capaciteit, met een balk; als het werk de capaciteit overschrijdt, verschijnt **Meer werk dan capaciteit**;
*   hoeveel taken van het totaal voltooid zijn;
*   de lijst van taken, elk met een knop om haar terug naar de backlog te sturen.

Ook de taakeditor heeft de velden **Iteratie** en **Versie**, in het planningsgedeelte.

### Starten en afsluiten
*   **Iteratie starten** maakt haar actief. Een project heeft telkens één actieve iteratie.
*   **Iteratie afsluiten** vraagt om bevestiging, stuurt onafgemaakte taken terug naar de backlog en bewaart een samenvatting: toegezegde, voltooide en naar de backlog teruggestuurde taken en voltooide uren. De samenvatting bevat alleen totalen, nooit gegevens per persoon.
*   Afgesloten iteraties blijven onder **Afgesloten iteraties**, met hun samenvatting; ze nemen geen nieuwe taken meer aan.
*   In het veld **Retrospectief** noteer je wat goed ging en wat anders moet, daarna **Retrospectief opslaan**.

Wie het project alleen mag lezen, ziet backlog, iteraties en limieten zonder de knoppen om ze te wijzigen.

---

## Checklist

Gebruik een checklist om een taak, zoals "Release voorbereiden", op te splitsen in controleerbare stappen.

1. Open de taak in de Planner of kies **Bewerken** op de Kanban-kaart.
2. Voeg in Checklist met Enter "Changelog bijwerken" en "Artefacten controleren" toe.
3. Kies **Bijwerken** om op te slaan.
4. Vink bij een volgende bewerking de voltooide stappen af en sla op. Verplaats de taak naar Gereed zodra al het werk klaar is.

---

## Werkvolgorde

1.  **Binnenkomende taken vastleggen**: zet in de loop van de dag elk idee in de **Inbox**; verplaats het naar een project wanneer je tijd hebt.
2.  **De dag beginnen**: open de Kanban en kijk naar de kolom "Bezig".
3.  **Focus**: klik op "Play" bij de belangrijkste taak. De timer start en de status wordt bijgewerkt.
4.  **Uitvoering**: werk. Als je informatie nodig hebt, open je de taak en bekijk je de bijlagen of de checklist.
5.  **Voltooiing**: als je klaar bent, sleep je de kaart naar "Gereed". Stop de timer als je dat nog niet hebt gedaan.
6.  **Terugblik**: kijk aan het eind van de dag naar de kolom "Gereed" om het voltooide werk te bekijken.

---

## Volgend hoofdstuk

Zie hoofdstuk 4: **Planning en Gantt**.
