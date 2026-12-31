# Hoofdstuk 14: Projectfinanciën

De pagina **Financiën** plant wat een project gaat uitgeven, registreert wat het uitgeeft en laat zien hoe het ervoor staat: budgetten met hun versies, financiering, kosten, uurtarieven en analyses.

---

## Aan welk project werk je?

De pagina **Financiën** heeft geen eigen keuzelijst: ze toont altijd het **actief project**, dat wil zeggen het project dat is gekozen met de projectkeuze in Planner, Kanban, Gantt of Projectopdracht, of door een project te openen vanaf de pagina **Projecten**. Bij het starten is het actieve project het eerste in de lijst.

Als er geen project is, toont de pagina de melding *"Selecteer een project"*.

Bovenaan vind je vijf tabbladen: **Budget**, **Financiering**, **Kosten**, **Tarieven** en **Analyses**.

Wie het project ziet, leest alle tabbladen. Om budgetten, financiering en tarieven te wijzigen heb je de machtiging nodig om budgetten te bewerken; om kosten te registreren die om kosten te beheren (rollen en machtigingen in hoofdstuk 6). Zonder die machtigingen kun je niets wijzigen en verschijnen de knoppen niet.

---

## Tabblad Budget

### Statussen van een budget
Een budget doorloopt drie statussen, die naast de naam en in de lijst **Budget** staan:

| Status | Betekenis |
|--------|-----------|
| **Concept** | Alles kan veranderen: naam, posten, aantallen en bedragen. Een concept kan worden verwijderd. |
| **Goedgekeurd** | Het geldende budget. De geplande bedragen zijn vergrendeld; vastgelegd en prognose veranderen nog en kosten worden op de posten ervan geregistreerd. Een project heeft één goedgekeurd budget tegelijk. |
| **Vervangen** | Een eerdere versie, vervangen door een revisie. Ze blijft leesbaar en verandert niet meer. |

Een korte opmerking onder de naam zegt wat het geselecteerde budget toestaat.

### Een budget maken
1. Klik op **"Nieuw budget"**.
2. LibrePM maakt een concept met de naam "Budget" en selecteert het. Klik op de naam om die te wijzigen.

De lijst **Budget** toont alle budgetten van het project als *naam · versie · status*. Kies er een om de bedragen en posten te zien.

### Het overzicht
Boven de posten vatten vier bedragen het geselecteerde budget samen:

*   **Gepland**: de som van de geplande bedragen.
*   **Vastgelegd**: wat al is vastgelegd (bestellingen, contracten).
*   **Uitgegeven**: de kosten die op de posten zijn geregistreerd.
*   **Beschikbaar**: gepland min uitgegeven min vastgelegd. Onder nul wordt het rood.

### Waarschuwingsdrempel
Onder de samenvatting bepaalt **Waarschuwingsdrempel (%)** wanneer de verantwoordelijke van het project gewaarschuwd wordt: 80% tenzij je een ander geheel getal van 1 tot 100 kiest. Wanneer de op het budget geboekte kosten dat deel van het plan bereiken, en opnieuw bij 100%, krijgt de projecteigenaar een melding met de reden **Je bent verantwoordelijk**, één keer per drempel; dalen de uitgaven weer, dan staat de waarschuwing opnieuw klaar. De drempel kan worden gewijzigd op elk budget dat niet is vervangen, blijft behouden bij revisies en gaat mee met de export. Alleen rollen die het budget mogen wijzigen kunnen hem bewaren; de melding kan worden uitgezet in de meldingsvoorkeuren.

### Begrotingsposten
Klik in een concept op **"Post toevoegen"** om een rij "Nieuwe begrotingspost" in de categorie **Overig** toe te voegen. Je bewerkt de cellen rechtstreeks:

| Kolom | Inhoud |
|-------|--------|
| **Naam** | De naam van de post |
| **Categorie** | Personeel, Leveranciers, Software, Reizen, Evenementen, Apparatuur, Overheadkosten, Overig |
| **Aantal** en **Kosten per eenheid** | Optioneel: bijvoorbeeld 12 dagen à 50,00. Als beide zijn ingevuld, is het geplande bedrag hun product en typ je het niet zelf. |
| **Gepland** | Het begrote bedrag |
| **Vastgelegd** | Het al vastgelegde bedrag |
| **Werkelijk** | De som van de kosten die op het tabblad **Kosten** zijn geregistreerd, alleen-lezen |
| **Prognose** | Je schatting bij afronding |

Tekst en bedragen worden opgeslagen zodra je de cel verlaat; de categorie zodra je die kiest. Het **prullenbakpictogram** aan het eind van de rij vraagt om bevestiging (*"Deze post verwijderen?"*): de post verdwijnt met de kosten die erop staan. De rij **Totaal** telt de bedragkolommen op.

### Een budget goedkeuren
Klik in een concept op **"Goedkeuren"** en bevestig. Het budget gaat gelden en de geplande bedragen worden vergrendeld. Geldt er al een ander budget, dan weigert LibrePM: wijzig dan het geldende budget met een revisie.

### Het geldende budget herzien
Zo wijzig je het plan van een goedgekeurd budget:

1. Selecteer het en klik op **"Nieuwe revisie"**. LibrePM maakt een concept met het volgende versienummer en een kopie van elke post, zonder kosten.
2. Wijzig het plan van de revisie: bedragen, aantallen, nieuwe posten. Posten die uit het geldende budget zijn gekopieerd, kun je niet verwijderen als er kosten of financiering op staan: zet hun geplande bedrag op nul.
3. Klik op **"Goedkeuren"**. De revisie gaat gelden, de vorige versie wordt **Vervangen** en de kosten die erop staan gaan naar de overeenkomstige posten van de revisie.

Per geldend budget kan er maar één revisie tegelijk open zijn. Worden er, terwijl de revisie open is, kosten geregistreerd op een post van het geldende budget die de revisie niet meer heeft, dan wordt de goedkeuring geweigerd: verplaats die kosten eerst naar een andere post.

### Geschiedenis
**"Geschiedenis"** opent het overzicht van wat er is veranderd in het geselecteerde budget en in de versies die het herziet, nieuwste eerst: toegevoegde en verwijderde posten, elke gewijzigde waarde (van wat naar wat), goedkeuringen en vervangingen, met datum, versie en wie het deed.

### Een budget verwijderen
**"Budget verwijderen"** verschijnt alleen bij concepten. Het vraagt om bevestiging en verwijdert het concept met zijn posten.

---

## Tabblad Financiering

Klik op **"Financieringsbron toevoegen"** om een rij "Nieuwe financieringsbron" van het type **Intern** te maken. Ook hier bewerk je elke cel ter plekke:

| Kolom | Wat ze bevat |
|--------|---------------|
| **Naam** | De naam van de bron |
| **Type** | Intern, Subsidie, Sponsor, Donatie, Cofinanciering |
| **Totaalbedrag** | Het beschikbaar gestelde bedrag |
| **Valuta** | Valutacode (standaard EUR) |
| **Status** | Actief, In behandeling, Uitgeput, Geannuleerd |
| **Naam contactpersoon** / **E-mail contactpersoon** | Je contactpersoon bij de financier |
| **Geoormerkt** | Vink dit aan als de middelen aan een bestedingsbeperking zijn gebonden |

Als je **Geoormerkt** aanvinkt, verschijnt onder de rij een veld *"Beschrijving van de bestemming..."* (met een slotpictogram) om de beperking te beschrijven.

Het **prullenbakpictogram** vraagt om bevestiging (*"Deze financieringsbron verwijderen?"*). Zonder bronnen zie je *"Geen financieringsbronnen"*. Geannuleerde bronnen tellen niet mee voor de dekking.

---

## Tabblad Kosten

Het tabblad **Kosten** is het register van de afzonderlijke uitgaven.

1. Kies bij **Kosten registreren** de **Begrotingspost**, de **Datum** (standaard vandaag), het **Bedrag** en een **Beschrijving**.
2. Klik op **"Registreren"**: de kosten verschijnen in de lijst en tellen op bij het werkelijke bedrag van de post.

Alleen de posten van concepten en van het geldende budget worden aangeboden: vervangen versies krijgen geen nieuwe kosten. De kosten nemen de valuta van hun post over.

*   Het **potlood** opent de kosten ter plekke: corrigeer bedrag, datum, beschrijving of verplaats ze naar een andere post; de werkelijke bedragen van beide posten volgen. Klik op **"Wijzigingen opslaan"** (of **"Annuleren"**).
*   De **prullenbak** vraagt om bevestiging (*"Deze kosten verwijderen?"*) en haalt het bedrag van het werkelijke bedrag van de post af.

Kosten hebben een begrotingspost nodig: heeft het project er geen, dan nodigt het tabblad je uit er eerst een toe te voegen op het tabblad **Budget**.

---

## Tabblad Tarieven

Uurtarieven maken van de tijd die op het project is geregistreerd (hoofdstuk 3 en de pagina **Tijdregistratie**) kosten.

1. Kies bij **Tarief toevoegen** onder **Geldt voor**: **Hele project**, of een persoon onder de eigenaar en de leden.
2. Vul het **Uurtarief**, **Geldig vanaf** en, als het tarief afloopt, **Geldig tot** in. Laat de laatste dag leeg voor een tarief dat nog geldt.
3. Klik op **"Toevoegen"**.

Elk geregistreerd uur wordt gewaardeerd tegen het tarief van de persoon op die dag; heeft de persoon er geen, tegen dat van het project. Perioden van hetzelfde tarief mogen elkaar niet overlappen: sluit het oude af (met de laatste dag) voordat je het volgende toevoegt. Het **potlood** wijzigt een tarief, de **prullenbak** verwijdert het na bevestiging.

---

## Tabblad Analyses

Heeft het project nog geen budget, dan toont het tabblad *"Maak een budget om analyses te zien"* en alleen het rapport per periode.

Anders gaan de analyses uit van het geldende budget; is er geen, van het concept met de hoogste versie. Je vindt:

*   **De bedragen van het budget**: gepland, vastgelegd, uitgegeven, beschikbaar en prognose, met de balk **Verbruikstempo** (uitgegeven ten opzichte van gepland: groen onder de waarschuwingsdrempel, geel vanaf de drempel, rood vanaf 100%).
*   **Kosten van geregistreerde tijd**: de geregistreerde uren, hun kosten tegen de projecttarieven en wat het budget voor personeel plant. Uren zonder tarief worden apart geteld, met de herinnering er een toe te voegen bij **Tarieven**.
*   **Financieringsdekking**: de financiering van het project, welk deel van het geplande totaal die dekt en het **Tekort** in rood als er iets ontbreekt.
*   **Werkelijk per categorie**: de kosten gegroepeerd per categorie.
*   **Kosten per periode**: kies **Van** en **Tot** (standaard het lopende jaar; hoogstens vijf jaar) en klik op **"Tonen"**. De tabel geeft maand voor maand de kosten per categorie, de kosten van geregistreerde tijd en het totaal, met onderaan de totalen van de periode.

---

## Exporteren en importeren

Het bestand van **"JSON exporteren"** (hoofdstuk 12) bevat de budgetten met hun versies en posten, de kosten, de financiering en de uurtarieven van het project. Tarieven van afzonderlijke personen worden niet geëxporteerd, omdat die personen er misschien niet zijn waar het bestand wordt geïmporteerd.

---

## Aan de slag

1. Kies het actieve project (bijvoorbeeld met de keuzelijst in de Planner).
2. Ga naar de pagina **Financiën** → tabblad **Budget** → **"Nieuw budget"**.
3. Voeg posten toe met **"Post toevoegen"** en vul de geplande bedragen in, of aantal en kosten per eenheid.
4. Klik op **"Goedkeuren"** als het plan is afgesproken.
5. Registreer op het tabblad **Financiering** wie het project financiert; stel op het tabblad **Tarieven** het uurtarief in.
6. Registreer elke uitgave op het tabblad **Kosten** en werk de kolommen **Vastgelegd** en **Prognose** bij.
7. Moet het plan veranderen, maak dan een **revisie** en keur die goed.
8. Bekijk het tabblad **Analyses** voor verbruikstempo, kosten van geregistreerde tijd, dekking en de kosten van een periode.

---

## Volgend hoofdstuk

Zie hoofdstuk 15: **Subsidies en belanghebbenden**.
