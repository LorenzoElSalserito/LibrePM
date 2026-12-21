# Hoofdstuk 21: Gedeelde database en samenwerking

De desktop-app gebruikt standaard een lokale database. Een beheerder kan MariaDB instellen, zodat meerdere computers aan dezelfde projecten kunnen werken.

In dit hoofdstuk bekijken we de twee manieren van werken van LibrePM en wat er verandert als je een **gedeelde database** gebruikt.

---

## Lokale modus (standaard)

Standaard bewaart LibrePM alles in een **SQLite**-database in de gegevensmap van je computer (het pad vind je via Profielmenu → **Gegevensmap openen**).
*   Dit werkt zonder internet en zonder server.
*   Meerdere profielen op dezelfde computer delen dezelfde database: elk profiel logt in met een eigen wachtwoord.
*   Andere computers zien je gegevens niet: gebruik om ze te verplaatsen de database-export of de versleutelde back-up (hoofdstuk 13), of de JSON-export/-import (hoofdstuk 12).

---

## Gedeelde modus (MariaDB)

Een **beheerder** kan LibrePM verbinden met een gedeelde **MariaDB**-database. Zo lezen en schrijven meerdere desktopinstallaties dezelfde gegevens: projecten, taken, notities, berichten, bijlagen, meldingen, teamleden.

### Configuratie en beheer op de desktop

Open **Instellingen → Databaseverbinding** om MariaDB te selecteren, alle verbindingsvelden te corrigeren, de toegang te testen en de verbinding toe te passen met een herstart van de lokale backend. Als het starten mislukt, verschijnt **Configura database** in het opstartvenster voor herstel vóór het inloggen. Bij een normale start wordt deze knop niet getoond. **Hoofdstuk 13** behandelt wachtwoorden, TLS, initialisatie en de terugkeer naar SQLite.

De beheerder bereidt een lege database voor en een gebruiker met de vereiste rechten. Initialisatie vanuit de interface vereist bevestiging en maakt alleen het schema aan, zonder lokale gegevens te kopiëren. Elke installatie maakt met haar verbindingsinstellingen verbinding met dezelfde database. TLS op de server, firewallregels, back-ups en herstel blijven de verantwoordelijkheid van de beheerder.

Het inrichten en het importeren van een bestaande SQLite-database blijven expliciete beheerbewerkingen via de CLI met `LIBREPM_DB_*`, beschreven in `README.md` en `deploy/README.md` van het project. Overschakelen van verbinding vanuit de interface voert die import nooit uit.

---

## Wat er voor jou verandert

Als je LibrePM met de gedeelde database is verbonden:

### Profielen
Het scherm **"Selecteer een profiel"** (hoofdstuk 1) toont de profielen van **iedereen** die in de gedeelde database is geregistreerd. Iedereen logt in met een eigen wachtwoord. Vermijd automatisch inloggen op computers die door meerdere mensen worden gebruikt.

### Projecten en rollen
Je ziet de projecten waarvan je **lid** bent. De eigenaar deelt ze door collega's toe te voegen via de pagina **Team** (hoofdstuk 6), met een van deze rollen:
*   **Eigenaar** en **Beheerder**: kunnen alles in het project.
*   **Editor**: kan lezen en bewerken.
*   **Lezer**: kan alleen lezen.

### Wat LibrePM beschermt en wat niet
LibrePM controleert elk verzoek: wie het doet, welke rol die persoon in het project heeft en of het item echt bij dat project hoort.
*   Wie geen lid is, kan in het project niets zien of wijzigen: budgetten, kosten, subsidies, sponsors, donateurs, fasen, statusbeoordelingen, bewijspakketten, rapporten.
*   Een **Lezer** kan lezen maar niet wijzigen.
*   Een item van een ander project is niet bereikbaar via een project waarvan je lid bent.
*   Sponsors en donateurs horen bij het project waarin je ze registreert: ze verschijnen niet in andere projecten.

Deze controles voorkomen vergissingen en onbedoelde toegang via de interface. **Ze vormen geen barrière tegen iemand die de inloggegevens van de database heeft**: elke computer die met MariaDB is verbonden heeft ze, en een SQL-client kan de gegevens direct lezen en wijzigen. Daarom:
*   verbind alleen vertrouwde computers en mensen met de gedeelde database, zoals je bij een netwerkmap zou doen;
*   gebruik een MariaDB-gebruiker die speciaal voor LibrePM bestemd is, TLS en een beschermd netwerk (hoofdstuk 13);
*   als je strengere grenzen tussen mensen nodig hebt, kan de beheerder LibrePM publiceren als server die via HTTPS bereikbaar is, met geauthenticeerde toegang (`deploy/README.md`): de inloggegevens van de database blijven dan alleen op de server.

### Gedeelde notities
Notities die aan een **project** of een **taak** zijn gekoppeld (hoofdstuk 5) zijn zichtbaar voor alle projectleden:
*   Alle leden (Eigenaar, Editor, Lezer…) kunnen elkaars notities **lezen**.
*   Elk lid, **Lezers inbegrepen**, kan ook notities bij taken en projecten **schrijven**: anders dan bij Berichten volgen notities de alleen-lezenrol niet.
*   Alleen **de auteur** kan de eigen notitie bewerken of verwijderen; voor alle anderen is ze alleen-lezen.
*   Het vak **Gekoppelde notities** van een taak toont alleen notities uit projecten waarvan je lid bent, en alleen de auteur van een notitie kan haar aan andere items koppelen.
*   Notities bij een taak of project worden in chronologische volgorde getoond, ook als twee collega's op hetzelfde moment schrijven.
*   Wanneer iemand een notitie maakt, krijgen de andere leden een melding **"Nieuwe opmerking"** in de bel.
*   Op de pagina Notities helpen de bereiken **Alle / Inbox / Verzonden** je om de notities die je hebt ontvangen te scheiden van de notities die je zelf hebt geschreven.

### Gedeelde bestanden en bijlagen
Bijlagen van **taken** (hoofdstuk 3) en de **Projectbestanden** op het Dashboard worden **in de database** opgeslagen, niet alleen op de schijf van de uploader. Daarom ziet een collega op een andere pc ze in de lijst en opent hij of zij ze met één klik.
*   Alle projectleden (Lezers inbegrepen) kunnen de bestanden **bekijken en downloaden**.
*   Voor het **uploaden** van bestanden is bewerkingsrecht nodig (Eigenaar, Beheerder, Editor); Lezers kunnen niet uploaden.
*   Alleen **de uploader** kan een bestand verwijderen, en het verwijderen geldt voor iedereen.
*   Wie geen projectlid is, ziet de bestanden niet en kan ze niet downloaden of uploaden.
*   Wanneer iemand een bestand toevoegt, krijgen de andere leden een melding **"Nieuw bestand"** in de bel: de knop **Bestanden openen** brengt je naar de taak (in de Planner) of naar het Dashboard van het project.
*   Maximaal **50 MB** per bestand. Op je pc bewaart LibrePM een kopie van de bestanden die je al hebt geopend in de gegevensmap (`assets`), zodat ze later direct openen.
*   Bestanden die vóór deze versie zijn geüpload, stonden alleen op de pc van de uploader: ze worden automatisch naar de database gekopieerd de volgende keer dat LibrePM **op die pc** start. Tot die tijd zien anderen het bestand in de lijst, maar meldt de download dat de inhoud nog niet beschikbaar is.

> **Opmerking:** ook in de lokale modus worden bestanden in de SQLite-database opgeslagen: als de map `assets` verloren gaat, maakt LibrePM die opnieuw aan de eerste keer dat je de bestanden opent.

### Berichten
De pagina **Berichten** (hoofdstuk 19) toont op elke computer hetzelfde projectgesprek.

### Hoe "realtime" is het?
LibrePM gebruikt geen live verbinding: pagina's worden bijgewerkt door de database te lezen.
*   **Berichten** worden elke 10 seconden vanzelf vernieuwd.
*   De teller van de **bel** wordt elke 30 seconden vernieuwd.
*   Andere pagina's tonen de wijzigingen van je collega's wanneer je ze opnieuw opent of hun knop voor vernieuwen gebruikt.

---
Als een upload mislukt, blijft het bestand in **Te uploaden bestanden** staan met de reden. **Opnieuw proberen** herstelt dezelfde poging zonder nog een kopie toe te voegen. **Upload annuleren** verwijdert alleen de poging uit de lokale wachtrij: bestanden die de server al heeft ontvangen, blijven op de server en in de vernieuwde lijst. Zo kun je andere wijzigingen opslaan, ook als een bestand definitief wordt geweigerd. De wachtrij blijft bestaan totdat de taak wordt gesloten of de pagina opnieuw wordt geladen. **Bijlagen opnieuw laden** vernieuwt de opgeslagen bestanden.


## Synchronisatieconflicten

De pagina **Synchronisatieconflicten** (met de titel **"Conflictbeoordeling"**) dient om handmatig gevallen op te lossen waarin dezelfde informatie in twee verschillende versies bestaat, een **lokale** en een **externe**, die LibrePM niet zelf kan samenvoegen.

*   Als alles in orde is, zie je *"Geen openstaande conflicten"*: dat is de normale situatie.
*   Zijn er conflicten, dan toont een geel label naast de titel hoeveel. Links staat de lijst: soort item, moment waarop het conflict is gevonden en, bij taken, de titel.
*   Klik op een conflict om de twee versies veld voor veld te zien, met **"Lokale versie"** en **"Externe versie"** naast elkaar; afwijkende rijen zijn gemarkeerd.
*   Kies:
    *   **"Lokale behouden"**: schrijft de lokale versie terug. Dat kan alleen bij taken en alleen voor de velden die een branch kan voorstellen: titel, beschrijving, geplande data, deadline en schatting. Veranderen data of schattingen, dan berekent LibrePM de planning opnieuw.
    *   **"Externe accepteren"**: houdt de huidige versie en verandert niets. Voor andere soorten items is dit de enige keuze.
*   Een melding bevestigt de oplossing en het conflict verdwijnt uit de lijst. Je hebt toestemming nodig om het item te wijzigen.

> **Opmerking:** met de gedeelde database schrijft iedereen direct naar dezelfde gegevens, dus deze pagina blijft normaal gesproken leeg.

---
