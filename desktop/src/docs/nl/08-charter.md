# Hoofdstuk 8: Projectopdracht en managementdashboard

De pagina **Projectopdracht**, met de titel **Managementdashboard**, brengt doelstellingen, risico's, deliverables en indicatoren voor het **huidig project** samen.

---

## Het project kiezen

In de bovenbalk vind je:
*   Een **projectkeuze**: kies het project dat je wilt analyseren. Het item **"Project selecteren..."** brengt je naar de pagina Projecten.
*   Een knop  **Vernieuwen** om de gegevens opnieuw te laden.

Als er geen project is geselecteerd, toont de pagina alleen de melding **"Selecteer een project"**.

Bovenaan de pagina zie je de **projectnaam**, het onderschrift "Managementdashboard en projectopdracht", het **statuslabel** en een knop **"Vernieuwen"**.

---

## De rij met statistieken

Vier overzichtskaarten geven direct een overzicht:

| Kaart | Wat ze toont |
|------|---------------|
| **Voltooiing** | Percentage voltooide taken in het project |
| **Te laat** | Aantal taken waarvan de deadline is verstreken |
| **Deliverables** | Voltooide deliverables (voortgang 100%) ten opzichte van het totaal (bijv. "3/7") |
| **Hoge risico's** | Aantal risico's met een **impact** Hoog of Kritiek |

### Het statuslabel
Naast de projectnaam zie je de algemene status:
*    **Op schema** (groen): alles verloopt volgens plan.
*    **Risico** (geel): de laatste basislijn toont een kleine afwijking.
*    **Vertraagd** (rood): de laatste basislijn toont een aanzienlijke afwijking.
*    **Geblokkeerd**: minstens één risico heeft impact **Kritiek**.

Zo wordt de status berekend: als een risico impact Kritiek heeft, is de status altijd **Geblokkeerd**; anders volgt ze uit de vergelijking met de meest recente basislijn (zie "Basislijnen en afwijking"). Zonder basislijnen is het project **Op schema**.

---

## Projectopdracht

De projectopdracht is het oprichtingsdocument van je project.

### De kaart "Projectopdracht"
*   **Sponsor**: wie het project sponsort of financiert (tekstveld).
*   **Projectmanager**: wie het project leidt (tekstveld).
*   **Doelstellingen**: wat het project wil bereiken (tekstvak).
*   Klik in de kop van de kaart op **"Bewerken"** om de velden te wijzigen en daarna op **"Opslaan"** om ze te bewaren.

### Markdown-secties
Onder de kaart vind je twee secties met een Markdown-editor:
*   **Doelen / probleemstelling**: welk probleem lost dit project op?
*   **Businesscase**: waarom is dit project de moeite waard?

Elke sectie heeft een knop **"Bewerken"** / **"Opslaan"**. In de bewerkmodus verschijnt de Markdown-editor; na het opslaan wordt de opgemaakte inhoud getoond. Een lege sectie toont "Geen inhoud. Klik op Bewerken om inhoud toe te voegen."

---

## OKR's (doelstellingen en kernresultaten)

Met OKR's volg je strategische doelstellingen en meetbare resultaten.

### Een OKR maken
1. Klik op de knop **"+"** in de kop van de sectie **OKR's**.
2. Typ de doelstelling in het veld **"Doelstelling..."** (bijv. "Betrokkenheid van gebruikers vergroten").
3. Klik op **"Toevoegen"** (of druk op Enter).

### Kernresultaten toevoegen
Elke OKR kan meerdere kernresultaten hebben:
1. Klik op het pictogram **⊕** ("Kernresultaat toevoegen") naast de OKR.
2. Vul in:
    *   **Naam van het kernresultaat** (bijv. "1000 dagelijks actieve gebruikers bereiken").
    *   **Doel**: de doelwaarde (bijv. 1000).
    *   **Eenheid** (bijv. "gebruikers", "%", "€").
3. Klik op **"Toevoegen"**.

### Voortgang volgen
*   Klik op een OKR om de kernresultaten **uit te klappen**.
*   Elk kernresultaat toont een veld met de **huidige waarde** (bewerk die: ze wordt opgeslagen wanneer je het veld verlaat), het doel met de eenheid ("/ 1000 gebruikers") en een kleine voortgangsbalk.
*   De **totale voortgang** van de OKR is het gemiddelde van de kernresultaten. De balk is groen (≥100%),  blauw (≥50%) of geel (<50%).

### Verwijderen
*   Klik op het **prullenbakpictogram** naast een OKR om die te verwijderen (met bevestiging).
*   Klik op het pictogram **ⓧ** naast een kernresultaat om het te verwijderen (zonder bevestiging).

---

## Risicoregister

Volg en beheer projectrisico's met een beoordeling van kans en impact. Het rode label in de kop toont het totale aantal risico's.

### Een risico toevoegen
1. Klik op de knop **"+"** in de kop van de sectie **Risico's**.
2. Vul in:
    *   **"Risicobeschrijving..."** (bijv. "Een belangrijke ontwikkelaar kan halverwege het project vertrekken").
    *   **Kans**: Laag, Gemiddeld, Hoog of Kritiek (standaard: Gemiddeld).
    *   **Impact**: Laag, Gemiddeld, Hoog of Kritiek (standaard: Gemiddeld).
    *   **"Strategie voor risicobeperking..."** (bijv. "Het team breed opleiden, alles documenteren").
3. Klik op **"Toevoegen"**.

### Risico's bekijken
*   Elk risico toont de beschrijving en twee labels: **K:** (kans) en **I:** (impact).
*   Klik op een risico om het **uit te klappen** en de **Beheersmaatregel** te lezen.
*   Klik op het **prullenbakpictogram** om het te verwijderen (met bevestiging).

> **Onthoud:** een risico met impact **Kritiek** zet de projectstatus op **Geblokkeerd**, en risico's met impact Hoog of Kritiek worden meegeteld in **Hoge risico's**.

---

## Belangrijkste deliverables

Volg wat je project moet opleveren, met voortgang en risicostatus.

### Een deliverable toevoegen
1. Klik op de knop **"+"** in de kop van de sectie **Belangrijkste deliverables**.
2. Vul in:
    *   **"Naam van de deliverable..."** (bijv. "Mock-ups van de gebruikersinterface").
    *   De **vervaldatum** (optioneel).
3. Klik op **"Toevoegen"**. De deliverable begint op 0% met status OK.

### Deliverables volgen
Elke deliverable toont:
*   **Naam** (doorgestreept zodra de voortgang 100% bereikt) en vervaldatum.
*   **Keuzelijst voor de risicostatus**: OK, Risico of Geblokkeerd.
*   **Voortgangsbalk** en een getalveld (0–100) om het percentage bij te werken.
*   **knop**: verwijdert de deliverable (met bevestiging).

---

## Basislijnen en afwijking

Basislijnen zijn een "momentopname" van het projectplan op een bepaald moment: ze laten je meten hoever de werkelijkheid van het plan afwijkt.

### Een basislijn maken
1. Klik op de knop **"+"** in de kop van de sectie **Basislijnen**.
2. Vul een naam in het veld **"Naam van de basislijn..."** in (bijv. "Oorspronkelijk plan", "Oorspronkelijke tijdlijn").
3. Klik op **"Maken"**.

LibrePM slaat van elke taak de **geplande start- en einddatum** en de **geschatte inspanning** op.

### De afwijking bekijken
Bovenaan de sectie vergelijkt het vak **"Laatste afwijking"** het huidige plan met de meest recente basislijn:
*   **Naam van de basislijn** en **statuslabel** (Op schema, Risico, Vertraagd).
*   **Planningsafwijking**: hoeveel dagen het geplande einde van het project is verschoven ten opzichte van de basislijn.  Rood (positief) = te laat,  groen (negatief) = vroeg.
*   **Afwijking in inspanning**: verschil in uren tussen de huidige geschatte inspanning en die van de basislijn.

De status is **Op schema** als planning noch inspanning is gegroeid, **Risico** als de vertraging hooguit 3 dagen is of de inspanning met hooguit 10% is gegroeid, en anders **Vertraagd**.

### De lijst met basislijnen
*   Elke basislijn toont de naam, de datum en het aantal vastgelegde taken.
*   Klik op een basislijn om de afwijking te zien (**Planning** en **Inspanning**); klik nogmaals om haar te sluiten.
*   Klik op het **prullenbakpictogram** om haar te verwijderen (met bevestiging).

---

## Teamkaart

Een snelle kaart met:
*   De **Sponsor** en de **Projectmanager** (uit de projectopdracht).
*   Als er leden zijn die van vandaag tot het einde van de maand overboekt zijn, een label **"N overboekt"**.
*   Als Sponsor en Projectmanager niet zijn ingesteld: "Bekijk de pagina Team voor de volledige bezetting".
*   De knop **"Beheren"**: opent de pagina Team.

---

## Snelkoppelingen

Onderaan de rechterkolom:
*   **"Naar Gantt-diagram"**: opent de Gantt-weergave.
*   **"Resources en werklast"**: opent de pagina Resources.

---

## Volgend hoofdstuk

Zie hoofdstuk 9: **Resources en werklast**.
