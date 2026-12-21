# Hoofdstuk 9: Resources en werklast

De pagina **Resources**, met de titel **Resources en werklast**, toont de werklast van het project en vergelijkt schattingen met de geregistreerde uren.

---

## Het resourceraster

De hoofdweergave is een **rastertabel** met:
*   **Rijen**: één rij per projectlid, met avatar (cirkel met initialen) en naam, links vastgezet. Als er in de periode taken zonder toegewezen persoon zijn, verschijnt ook een rij **"Non assegnato"** (niet toegewezen).
*   **Kolommen**: één kolom per dag in het gekozen bereik, met de afkorting van de weekdag en het dagnummer.
*   **Cellen**: de geschatte werkuren voor dat lid op die dag (bijv. "2.5h"). Cellen zonder belasting blijven leeg.
*   **Laatste kolom (Gesch. / Werk.)**: voor elk lid het totaal aan **geschatte** uren en daaronder de **werkelijke** uren van de taken in de periode. De werkelijke waarde is rood als die de schatting overschrijdt, anders  groen.

### Waar de uren vandaan komen
De belasting is gebaseerd op de **geschatte inspanning** van de taken die aan het lid zijn toegewezen (hoofdstuk 3):
*   Als de taak een **geplande start en een gepland einde** heeft, wordt de inspanning gelijkmatig over alle dagen van dat bereik verdeeld.
*   Als ze alleen een **deadline** heeft, telt alle inspanning op de dag van de deadline.
*   Taken zonder datums, zonder geschatte inspanning of gearchiveerde taken tellen niet mee.

### Kleurcodes
De cellen zijn gekleurd zodat je het belastingsniveau in één oogopslag ziet:
*    **Optimaal (≤ 4h)** (groen): gezonde belasting.
*    **Vol (4h - 8h)** (geel): op volle capaciteit.
*    **Overbelast (> 8h)** (rood): werklast boven de beschikbare capaciteit.

Een **legenda** onder de tabel herhaalt de kleuren. Als je met de muis over een cel beweegt, verschijnt een tooltip met de "geschatte uren".

Kleuren en legenda ziet alleen wie het team van het project beheert. Alle anderen zien de geplande uren zonder oordeel over de belasting.

---

## Bedieningselementen

*   **Projectkeuze** (in de bovenbalk en in de werkbalk van de pagina): kies van welk project je de resources wilt bekijken. Niet-gearchiveerde projecten worden getoond; het eerste wordt geselecteerd wanneer de pagina opent.
*    **Vernieuwen** (bovenbalk): laadt de gegevens opnieuw.
*   **Startdatum**: kies de eerste dag van het bereik dat je wilt bekijken.
*   **Periode**: kies hoeveel dagen je wilt tonen:
    *   **7 dagen**: focus op de week.
    *   **14 dagen**: weergave van twee weken.
    *   **21 dagen**: vooruitblik van drie weken.
    *   **30 dagen**: overzicht van een maand.

---

## Taakdetails per cel

Klik op een cel in het raster om te zien welke taken op die dag op dat lid drukken.

Er opent een venster **"Taak: naam van het lid"** met:
*   De geselecteerde dag (**"Dag:"**).
*   De lijst met taken, elk met:
    *   De titel van de taak.
    *   De geschatte inspanning in minuten (of **"Niet ingesteld"**).
    *   De knop **"Toewijzing verwijderen"** (pictogram persoon met X): verwijdert de toegewezen persoon van de taak.
*   Als er geen taken zijn: "Geen taken toegewezen op deze datum."

---

## Ledenbeheer

Klik op de **naam van een lid** in de linkerkolom om het venster **"Ledenbeheer: naam"** te openen:
*   **Details**: de ID van het lid.
*   De knop **"Uit project verwijderen"**: verwijdert het lid uit het project (met bevestiging). Net als op de pagina Team kan alleen de **Eigenaar** van het project dit doen.

> **Tip:** gebruik de pagina **Team** (hoofdstuk 6) om leden aan het project toe te voegen of hun rol te wijzigen.

---

## Volgend hoofdstuk

Zie hoofdstuk 10: **Sjablonen en galerij**.
