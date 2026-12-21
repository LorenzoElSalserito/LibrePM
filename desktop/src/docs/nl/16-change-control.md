# Hoofdstuk 16: Wijzigingsbeheer en branches

De pagina **Wijzigingsbeheer** bevat wijzigingsverzoeken, scenariobranches en het besluitenlogboek.

Ze werkt op het **actief project** (gekozen met de projectkeuze in Planner, Kanban, Gantt of Projectopdracht, of door een project te openen vanaf **Projecten**). Zonder projecten toont ze *"Selecteer een project"*.

Bovenaan vind je drie tabbladen: **Wijzigingsverzoeken**, **Branches** en **Besluitenlogboek**.

> **Let op:** bewerkbare verzoeken en besluiten worden direct verwijderd. Voor het verwijderen van voorstellen en branches is bevestiging nodig. Records van samenvoegingen zijn beschermd.

---

## Wijzigingsverzoeken

Links staat de lijst met verzoeken; rechts het formulier van het geselecteerde verzoek.

### Een verzoek aanmaken
1. Klik op **"Nieuw"**.
2. LibrePM maakt een "Nieuw wijzigingsverzoek" als **Concept** op jouw naam en opent het rechts.
3. Vul titel, prioriteit, reikwijdte, beschrijving, motivatie en verwachte impact in. Tekstvelden worden opgeslagen als je ze verlaat; prioriteit en reikwijdte zodra je ze kiest.

### De weg van een verzoek

Het menu **Status** toont alleen de stappen die je van daaruit kunt zetten:

*   **Concept** → **Ingediend**: wie het verzoek schrijft, dient het in. Vanuit **Ingediend** kan diegene het terugzetten naar **Concept** om het in te trekken.
*   Over **In beoordeling**, **Goedgekeurd** en **Afgewezen** beslist wie het project beheert, dus de eigenaar of een beheerder. Een goedkeuring heropen je door haar terug te zetten naar **In beoordeling**. Ook een verzoek uit **In beoordeling** of **Goedgekeurd** halen kan alleen wie het project beheert.
*   **Doorgevoerd** kies je nooit met de hand: die status ontstaat wanneer een aan het verzoek gekoppelde branch wordt samengevoegd.

Een goedgekeurd, afgewezen of uitgevoerd verzoek is een vastlegging: de inhoud is alleen-lezen. Alleen concepten en afgewezen verzoeken zonder gekoppelde branches of besluiten kunnen worden verwijderd.

Onder het formulier vind je **Gekoppelde branches** en **Gekoppelde besluiten**: klik op een branch om het voorbeeld te openen.

---

## Branches

Een branch verzamelt voorstellen zonder taken te kopiëren. **Nieuwe branch** maakt een actief scenario. Je kunt kiezen uit Actief, Goedgekeurd, Afgewezen en Gearchiveerd: **Samengevoegd** wordt alleen door een geslaagde samenvoeging gezet. De kaart van de branch toont het gekoppelde verzoek en de status ervan.

### Wijzigingen voorstellen

1. Open **Voorbeeld bekijken en samenvoegen** bij de branch.
2. Voor een taak: kies hem en wijzig titel, beschrijving, geplande start en einde, deadline of schatting in uren, en druk dan op **Voorstel opslaan**. Een lege beschrijving stelt voor die te verwijderen. De oorspronkelijke taak blijft ongewijzigd.
3. Voor het budget, als je het mag zien: kies onder **Budgetwijzigingen voorstellen** een post en vul het nieuwe geplande bedrag in. Posten berekend uit aantal en eenheidsprijs wijzig je in een budgetrevisie, niet hier.
4. Controleer de tabel **Oorspronkelijke waarde**, **Voorgestelde waarde**, **Huidige waarde**. **Voorbeeld vernieuwen** leest de huidige gegevens opnieuw.
5. Bij een conflict verwijder je het voorstel na bevestiging en maak je het opnieuw op de bijgewerkte waarden. Er worden geen gegevens overschreven om een conflict op te lossen.
6. Bij posten van een geldend budget met een lopende revisie is de beginwaarde die van de revisie, waar het bedrag terechtkomt. Wordt het budget vervangen, of verdwijnt de post in de revisie of wordt hij daar berekend, dan wordt het voorstel gemarkeerd en kan de branch niet worden samengevoegd zolang het blijft.

### Impact en baseline

Het onderdeel **Impact** laat zien wat er zou veranderen: het einde van het project (het laatste geplande einde of de laatste deadline), de geschatte uren en, voor wie het budget mag zien, het geplande totaal van elk betrokken budget. Met **Vergelijken met een baseline** zie je per voorgestelde taak het einde in de baseline, het voorgestelde einde en de afwijking in dagen. De vergelijking schrijft niets weg.

### Samenvoegen voorstellen

**Samenvoegen voorstellen** maakt het gekoppelde verzoek aan als de branch er nog geen heeft, met de impact op de planning al ingevuld, en dient het in. Elk verzoek dekt één branch. Budgettotalen blijven buiten die tekst, omdat alle projectleden het verzoek kunnen lezen. Vanaf dat moment zijn de voorstellen vergrendeld: om ze te wijzigen moet het verzoek terug naar **Concept**. Zo ziet wie goedkeurt precies wat er wordt toegepast.

### Wijzigingen samenvoegen

Als eigenaar of beheerder druk je op **Wijzigingen samenvoegen** bij een actieve of goedgekeurde branch en bevestig je. Sla eerst openstaande concepten op of verwerp ze.

*   Heeft de branch een gekoppeld verzoek, dan moet dat **Goedgekeurd** zijn; na het samenvoegen wordt het **Doorgevoerd**.
*   Voor budgetposten is ook toestemming nodig om het budget te wijzigen. Een conceptbudget krijgt het nieuwe bedrag meteen. Een geldend budget verandert niet: het bedrag gaat naar de conceptrevisie ervan, die LibrePM zo nodig aanmaakt en die daarna in de module Financiën wordt goedgekeurd. Een vervangen budget neemt geen voorstellen aan.
*   Veranderen data of schattingen, dan berekent LibrePM de projectplanning opnieuw.

De server controleert alle voorstellen opnieuw: mislukt er één, dan wordt er geen enkele toegepast. Taken aanmaken of verwijderen, bijlagen en andere velden vallen buiten het samenvoegen.

Na succes worden de branch en de bijbehorende besluiten alleen-lezen. **Gecontroleerde samenvoeging** markeert de door de server vastgelegde samenvoeging; **Niet-gecontroleerde geschiedenis** markeert een oude status die niet bewijst dat de wijzigingen zijn toegepast. Niet-ondersteunde voorstellen blijven zichtbaar. Een branch met voorstellen of besluiten kan niet worden verwijderd.

---

## Besluitenlogboek

Houdt de besluiten in het project bij, met hun datum.

1. Klik op **"Toevoegen"**: LibrePM maakt een "Nieuw besluit" op jouw naam, met de datum van vandaag.
2. Bij elk item schrijf je de **titel** (eerste regel), het **Besluit** en de **Onderbouwing**.
3. Teksten worden opgeslagen als je het veld verlaat.

Rechts van elk item zie je het verzoek en de branch waaraan het besluit gekoppeld is, de datum en het **prullenbakpictogram** om het te verwijderen.

Besluiten bij een samengevoegde branch en de samenvoegvastlegging van de server zijn alleen-lezen; begin- en eindwaarden blijven bewaard.

---

## Volgend hoofdstuk

Zie hoofdstuk 17: **Portfolio en programma's**.
