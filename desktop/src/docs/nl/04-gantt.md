# Hoofdstuk 4: Planning en Gantt

De **Gantt** toont de taken, datums en afhankelijkheden van een project op een tijdlijn.

---

## Wat is een Gantt?

Het diagram toont de datums bovenaan en de taken op de verticale as.
Elke taak is een gekleurde balk die loopt van een startdatum tot een einddatum.

Hoe langer de balk, hoe meer tijd de taak kost.

Ga in de zijbalk naar de pagina **"Gantt"**: het diagram toont de taken van het **huidig project**, dat je met de keuzelijst bovenaan kunt wijzigen.

### Waar komen de datums vandaan?
De balken gebruiken de **Geplande start** en het **Gepland einde** van de taak (de sectie "Planning en Gantt" van de taakeditor, hoofdstuk 3). Als een taak die niet heeft, schat LibrePM ze zodat de taak toch kan worden getekend:
*   **Start**: de deadline min de geschatte duur (inspanning), of de dag vóór de deadline, of de aanmaakdatum.
*   **Einde**: de deadline, of start + inspanning, of start + 1 dag.

Deze schattingen worden alleen voor de weergave gebruikt: stel voor een nauwkeurige planning de datums in de editor in.

---

## Afhankelijkheden

In een complex project kun je niet alles tegelijk doen.
Voorbeeld: "Eerst moet ik de verf kopen (taak A), daarna kan ik de muur schilderen (taak B)".


Een afhankelijkheid zegt: **"Taak B hangt af van taak A"**.
In de Gantt verschijnt die als een **pijl** die A met B verbindt.

De planningsengine ondersteunt vier soorten afhankelijkheden:
*   **FS (Finish-to-Start)**: de meest voorkomende. B begint nadat A is afgerond.
*   **SS (Start-to-Start)**: B begint wanneer A begint.
*   **FF (Finish-to-Finish)**: B eindigt wanneer A eindigt.
*   **SF (Start-to-Finish)**: B eindigt wanneer A begint.

### Waar komen ze vandaan?
De afhankelijkheden van een taak beheer je in de taakeditor, in het vak **Voorgangers** van de sectie ‘Planning en Gantt’ (zichtbaar voor taken die al zijn opgeslagen):
1.  Kies de **Voorganger**, de taak die eerst moet komen.
2.  Kies het **Type koppeling**: Einde-begin, Begin-begin, Einde-einde of Begin-einde.
3.  Vul zo nodig een **Vertraging in werkdagen** in (een negatief getal laat de twee taken overlappen).
4.  Klik op **Voorganger toevoegen**. Het kruisje naast een voorganger verwijdert hem.

Een koppeling waarmee twee taken op elkaar zouden wachten (A na B en B na A, ook via andere taken) wordt met een melding geweigerd. Afhankelijkheden ontstaan ook als je een project start vanuit een **sjabloon uit de galerie** (hoofdstuk 10) dat ze bevat.

### Wat gebeurt er als een taak verandert?
Elke taak heeft een **Planningsmodus**, in de sectie ‘Planning en Gantt’ van de taakeditor:
*   **Automatisch** (standaard): schuift een voorganger voorbij het begin van de taak, dan wordt de taak naar de **eerste toegestane werkdag** geduwd, met overslaan van weekends en feestdagen van de werkkalender, en behoudt ze haar duur in werkdagen. Een taak wordt nooit naar voren gehaald: als de voorganger vroeger komt, blijft ze waar ze is.
*   **Handmatig**: de taak houdt de datums die je instelt, ook als een voorganger verschuift.

Heeft een taak een begin en een geschatte inspanning maar geen einde, dan wordt het geplande einde uit de inspanning berekend, waarbij alleen werktijd telt. Mijlpalen blijven zonder duur (einde = begin).

---

## Mijlpalen

**Mijlpalen** zijn controlepunten in het project.
Het zijn geen dingen om te doen (ze duren nul minuten), maar wel **belangrijke doelen**.
Voorbeeld: "Projectoplevering", "Goedkeuring van de klant", "Lancering van de website".

In de Gantt zijn mijlpalen **oranje** gemarkeerd (in de legenda als ruiten weergegeven).
Zo zie je cruciale datums meteen.

### Hoe maak je ze?
Kies in de taakeditor in het veld **"Type"** de optie **"Mijlpaal"**.
Het geplande einde wordt automatisch gelijk aan de start en de inspanning wordt "0 min".

---

## Bewegen in de tijd

### Weergavemodi
Rechtsboven vind je drie **weergaveknoppen** om de tijdschaal te wijzigen:
*   **Dag**: zie elke afzonderlijke dag, ideaal voor planning op korte termijn.
*   **Week**: zie het project per week, de standaardweergave.
*   **Maand**: zie het grote geheel, ideaal voor langlopende projecten.

De geselecteerde modus wordt vet weergegeven.

De zwevende knop **"Vandaag"** in de hoek van het diagram brengt de weergave terug naar de datum van vandaag (de Gantt centreert zich bij het openen ook op vandaag).

### Interactieve functies
*   **Een balk slepen** verplaatst de taak in de tijd; de grepen aan de uiteinden van de balk (zichtbaar als je eroverheen beweegt) veranderen het begin of het einde. Bij het loslaten slaat LibrePM de nieuwe datums op, met het tijdstip dat de taak al had, en leest het diagram opnieuw: de automatische taken die erop volgen schuiven mee. Lukt het opslaan niet, dan verschijnt een melding en gaat de balk terug naar zijn plek. Verzameltaken kun je niet slepen: hun datums volgen hun subtaken.
*   **Klikken** toont een samenvatting (titel, badge van het kritieke pad indien van toepassing, type, begin, einde, voortgang, status en, als je een basislijn kiest, de goedgekeurde datums en de afwijking).
*   **Dubbelklikken** opent de taakeditor om details, datums, inspanning, planningsmodus en voorgangers te wijzigen. Bij het sluiten wordt het diagram bijgewerkt.
*   **Voortgang**: het percentage dat je in de taakeditor instelt (**Voortgang (%)**, hoofdstuk 3) of door het kleine handvat aan het eind van het gekleurde deel van de balk te slepen; de wijziging wordt meteen opgeslagen. Zolang een taak geen ingestelde voortgang heeft, schat het diagram die uit de checklist, anders uit de verhouding tussen werkelijke en geschatte inspanning. Taken met een afgeronde status tellen altijd als 100%.

Wie het project alleen mag lezen, ziet het diagram met de melding dat het alleen-lezen is: de balken bewegen niet en de knoppen om taken toe te voegen ontbreken.

### Knoppen in de werkbalk
*   **Projectkeuze** en **+ Taak** in de kop van de pagina.
*   **Vergelijken met basislijn**: kiest een basislijn van het project om onder de balken te tonen (zie hieronder).
*   **Dag**, **Week**, **Maand**: de tijdschaal.
*   **PNG** en **PDF**: exporteren het diagram (zie hieronder).
*   **Vernieuwen**: laadt alle Gantt-gegevens opnieuw van de server.
*   **+ Taak toevoegen**: maak direct vanuit de Gantt-weergave een nieuwe taak (opent de taakeditor).

Als het project geen taken heeft, zie je een melding die je uitnodigt taken met start- en einddatums toe te voegen.

---

## De legenda

Als het project taken heeft, verschijnt naast de titel ‘| Timeline’ een **legenda**:
*    **Kritiek** (rood): taken op het kritieke pad.
*    **Mijlpaal** (oranje): controlepunten zonder duur.
*    **Taak** (blauw): gewone taken.
*    **Niet-werkdag** (gearceerde kolommen, in de weergaven Dag en Week): weekends en feestdagen van de werkkalender.
*    **Basislijn** (dunne lijn onder de balk): de goedgekeurde datums, als je een basislijn kiest.

**Verzameltaken** (type ‘Verzameltaak’) worden in **donkergrijs** getekend.

---

## Vergelijken met een basislijn

Een **basislijn** is een momentopname van het goedgekeurde plan, gemaakt op de pagina **Projectopdracht** (hoofdstuk 8, ‘Basislijnen en afwijking’). In de Gantt kies je er een met het menu **Vergelijken met basislijn**: onder elke balk verschijnt een dunne lijn met de goedgekeurde datums, en de samenvatting van elke taak toont de datums van de basislijn en de **afwijking in dagen** van het einde (positief als de taak later eindigt dan gepland). Kies **Geen basislijn** om haar weg te halen.

---

## Het diagram exporteren

De knoppen **PNG** en **PDF** slaan het diagram op zoals je het ziet, met de gekozen weergave en basislijn: PNG als afbeelding, PDF als één A4-pagina in liggend formaat. De bestandsnaam bevat de projectnaam en de datum van vandaag. Het exporteren gebeurt op je eigen computer: er wordt niets verstuurd.

---

## WBS-codes

Als een taak deel uitmaakt van een WBS (Work Breakdown Structure), verschijnt de **WBS-code** (bijv. "1.1", "1.2.3") vóór de titel op de balk en in de samenvatting. Zo zie je waar elke taak in de projectstructuur staat.

> **Opmerking:** in de huidige versie heeft de interface geen editor voor de WBS-structuur: codes verschijnen alleen bij taken waaraan al een WBS-knooppunt is toegewezen. Als geen enkele taak er een heeft, tonen de balken gewoon de titel.

---

## Het kritieke pad

Sommige taken zijn belangrijker dan andere om op tijd af te ronden.
Als je "Stoelen kopen" uitstelt, gebeurt er misschien niets.
Maar als je "Het dak bouwen" uitstelt, vertraag je het hele huis!

Taken die niet kunnen uitlopen zonder het hele project te vertragen, vormen het **Kritiek pad**.
LibrePM kleurt ze **rood** in de Gantt en toont het label **Kritiek pad** in de samenvatting.

Het kritieke pad wordt automatisch berekend door de **planningsengine** van LibrePM met het CPM-algoritme (Critical Path Method), op basis van de geplande datums en de afhankelijkheden tussen taken.

---

## Volgend hoofdstuk

Zie hoofdstuk 5: **Notities, indicatoren en gegevensbeheer**.
