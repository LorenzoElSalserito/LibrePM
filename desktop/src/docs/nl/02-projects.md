# Hoofdstuk 2: Projecten

Een **project** bundelt taken, notities en bijbehorende gegevens rond een doel, zoals een verbouwing of een marketingcampagne.

Taken en notities zijn aan hun project gekoppeld.

---

## Je eerste project maken

### 1. Waar ga je heen?
Klik in het menu links op **"Projecten"**.

### 2. Hoe doe je het?
1. Rechtsboven staat een blauwe knop: **"+ Nieuw project"**. Klik op de knop.
   *   Als je nog geen project hebt, vind je in het midden van de pagina ook een knop **"Project maken"**.
2. Er verschijnt een klein venster (een "pop-up") dat je om twee dingen vraagt:
    *   **Titel**: schrijf een duidelijke naam (bijv. "Bedrijfswebsite"). Dit veld is verplicht: zolang het leeg is, blijft de knop "Maken" uitgeschakeld.
    *   **Beschrijving**: leg uit wat er moet gebeuren (bijv. "De bedrijfswebsite vernieuwen"). Dit is optioneel, maar helpt je het te onthouden.
    *   **Bovenliggend project**: laat **"Geen (hoogste niveau)"** staan voor een zelfstandig project, of kies een actief project om een subproject te maken.
3. Klik op **"Maken"** (of druk op Enter; **"Annuleren"** om af te zien).

Het nieuwe project wordt automatisch het **huidig project** (het project dat Planner, Kanban, Gantt en Agenda tonen).

> **Tip:** je kunt ook een project maken vanuit het **Opdrachtenpalet**: druk op **Ctrl+K** en kies, zonder iets in het zoekvak te typen, **"Nieuw project"** in de beginlijst.

> **Wie mag wat:** wie het project maakt, is de **Eigenaar**. Andere leden kunnen **Editor** zijn (zij mogen wijzigingen aanbrengen) of **Lezer** (alleen lezen). Zie hoofdstuk 6.

---

## Subprojecten, status en fase

Een project kan **subprojecten** bevatten, op elk niveau: bijvoorbeeld een programma met zijn werkpakketten.

*   **Een subproject maken**: kies in het menu met de drie puntjes (⋮) van de projectkaart **"Nieuw subproject"**: het bovenliggende project is dan al geselecteerd. Je kunt het **Bovenliggend project** ook kiezen in het venster "Nieuw project".
*   **Een project verplaatsen**: wijzig op het tabblad **Info** van Projectdetails het **Bovenliggend project**, of kies **"Geen (hoogste niveau)"**. De lijst biedt nooit het project zelf of zijn eigen subprojecten aan, zodat er geen kringverwijzing kan ontstaan.
*   **In de lijst** volgt elk subproject op zijn bovenliggende project, heeft het een blauwe linkerrand en de regel **"Subproject van …"**; het bovenliggende project toont hoeveel subprojecten het heeft.
*   **Wie mag het**: maken of verplaatsen vereist de rol Eigenaar, Beheerder of Editor in het nieuwe bovenliggende project. Wie alleen het subproject bewerkt, slaat het op zonder rechten op het bovenliggende project; als die persoon het bovenliggende project niet kan zien, toont het veld "Huidig bovenliggend project (niet met jou gedeeld)".

Op het tabblad **Info** kun je ook instellen:

*   **Status**: Op schema, Risico, Uit koers, Gepauzeerd, Gesloten. Dit is je eigen beoordeling, los van de gezondheidskleur die uit de te late taken wordt berekend.
*   **Levenscyclusfase**: Concept, Initiatie, Planning, Uitvoering, Bewaking, Afsluiting.

Beide verschijnen op de kaart als labels met tekst en een pictogram. **"Niet ingesteld"** verwijdert ze. Archiveren blijft een aparte actie (zie hieronder).

---

## De gezondheidskleur

De rand en de voortgangsbalk van de kaart tonen de gezondheid van het project, berekend uit de te late taken volgens de onderstaande drempels. Deze staat los van de **Status** die je zelf kiest.

*   **Geen gekleurde rand (OK)**: er zijn geen te late taken.
*   **Gele rand (WARNING)**: er zijn 1 tot 3 te late taken.
*   **Rode rand (CRITICAL)**: er zijn meer dan 3 te late taken. Ook de voortgangsbalk wordt rood.

Een taak is "te laat" wanneer de deadline is verstreken en de taak niet de status Gereed heeft.

### Wat toont de projectkaart?
Elke projectkaart toont in één oogopslag nuttige informatie:
*   **Beschrijving**: de tekst die je bij het maken hebt ingevuld.
*   **Voortgang van taken**: een teller met de voltooide taken ten opzichte van het totaal (bijv. "3/10 Taak").
*   **Aantal te late taken**: als er te late taken zijn, verschijnt een rode waarschuwing (bijv. "2 Achter op schema").
*   **Voortgangsbalk**: een dunne balk die laat zien hoeveel taken zijn voltooid.
*   **Archiefpictogram**: als het project is gearchiveerd, is de titel doorgestreept met een archiefpictogram en is de kaart grijs.

---

## Openen, sluiten en archiveren

### 1. Het project openen
Klik op de knop **"Project openen"** onderaan de kaart om de details van het project te bekijken (de knop is uitgeschakeld voor gearchiveerde projecten). Daarmee open je het venster **Projectdetails**.

#### Het venster Projectdetails
Het venster bevat **vier tabbladen**:

*   **Info**: hier bewerk je **Projectnaam**, **Beschrijving**, **Bovenliggend project**, **Status** en **Levenscyclusfase**. Klik op **"Wijzigingen opslaan"** als je klaar bent.
*   **Notities**: toont de nieuwste notities die aan het project zijn gekoppeld. De knop **+** maakt direct een nieuwe projectnotitie (die opent op de pagina Notities); een klik op een notitie opent die op de pagina Notities. Als er meer dan vijf notities zijn, verschijnt een link **"Alles bekijken"**.
*   **Team**: de knop **"Teambeheer openen"** opent een venster waarin je de **Leden** van het project met hun rol ziet (en iedereen behalve de Eigenaar kunt verwijderen met het prullenbakpictogram). Op het tabblad **Toevoegen** kun je een LibrePM-gebruiker toevoegen (**"LibrePM-gebruiker koppelen"**) of een lokale gebruiker maken (**"Lokale gebruiker maken"**), en daarbij de **Rol** kiezen (Editor of Lezer). Alleen de Eigenaar kan leden toevoegen.
*   **Modules**: schakelaars om de functiemodules van het project in of uit te schakelen: **Tijdregistratie**, **Planning**, **Financiën** en **Subsidies en belanghebbenden**. Klik op **"Wijzigingen opslaan"** om je keuze te bewaren.
*   **Aangeboden taaktypes**: Op hetzelfde tabblad kies je welke taaktypes het project aanbiedt. Taken en samenvattende taken zijn altijd beschikbaar; bestaande taken houden hun type, ook als je het uitschakelt.
*   **Plug-ins**: Onderaan het tabblad zet wie het project beheert de plug-ins aan die in **Instellingen → Plug-ins** zijn geïnstalleerd. De schakelaar werkt meteen, zonder **‘Wijzigingen opslaan’** (Hoofdstuk 13).

> **Opmerking:** in de huidige versie worden de instellingen van Modules in het project opgeslagen, maar alle pagina's blijven hoe dan ook bereikbaar via de zijbalk.

Onderaan het venster vind je:
*   **Verwijderen** (rode knop, links): verwijdert het project definitief (met bevestiging).
*   **Archiveren / Heropenen** (grijze knop, links): archiveer een afgerond project of heropen een gearchiveerd project.
*   **Naar planner** (groene knop, rechts): maakt het project het huidige project en springt direct naar de weergave Planner, zodat je met de taken aan de slag kunt.

### 2. Het project bewerken
Verkeerde naam? Klik op **"Project openen"**, blijf op het tabblad **Info**, wijzig de naam of de beschrijving en klik op **"Wijzigingen opslaan"**.

Lezers kunnen het project niet bewerken, archiveren of heropenen.

### 3. Snelle acties vanaf de kaart
Elke projectkaart heeft rechtsboven een **menu met drie puntjes** (⋮) met snelle acties:
*   **Archiveren** (of **Heropenen** als het al gearchiveerd is): zet het project op zolder zonder het te verwijderen.
*   **Verwijderen**: verwijdert het project definitief (met bevestiging).

### 4. Het project archiveren
Klaar met het werk? Gooi het niet weg! Je kunt het project op zolder zetten (**Archiveren**).
1. Klik op de drie puntjes (⋮).
2. Kies **"Archiveren"**.
Het project verdwijnt uit de hoofdlijst, maar is niet kwijt! De subprojecten blijven waar ze zijn en noemen nog steeds hun gearchiveerde bovenliggende project.

### 5. Oud werk terugzien
Wil je afgeronde projecten zien?
1. Zet bovenaan de pagina Projecten de schakelaar **"Gearchiveerde tonen"** aan.
2. De lijst toont nu **alleen** gearchiveerde projecten: ze zijn grijs met een doorgestreepte titel, zodat je weet dat ze zijn afgesloten. Zet de schakelaar uit om terug te gaan naar de actieve projecten.
3. Wil je er een heropenen, klik dan op de drie puntjes en kies **"Heropenen"**.

---

## Definitief verwijderen (let op!)
Als je per ongeluk een project hebt gemaakt en het definitief wilt verwijderen:
1. Klik op de drie puntjes (⋮).
2. Kies **"Verwijderen"**.
3. Er wordt om bevestiging gevraagd (**"Project verwijderen?"**) met de knop **"Project verwijderen"**. Als je bevestigt, **verdwijnt** het project samen met al zijn taken en notities. De **subprojecten blijven** bestaan en worden naar het hoogste niveau verplaatst. Wees voorzichtig!

Je kunt ook verwijderen vanuit het venster **Projectdetails** met de rode knop **"Verwijderen"** linksonder.

> **Opmerking:** alleen de **Eigenaar** van het project kan het verwijderen. Als je Editor of Lezer bent, wordt het verwijderen geweigerd.

---

## Beginnen vanuit een sjabloon
Wil je niet bij nul beginnen? LibrePM biedt een **Galerij** met vooraf ingerichte projectsjablonen! Ga in de zijbalk naar de pagina **Galerij** om sjablonen te bekijken en te gebruiken. Meer details in hoofdstuk 10.

---

## Volgend hoofdstuk

Zie hoofdstuk 3: **Taken, planner en Kanban**.
