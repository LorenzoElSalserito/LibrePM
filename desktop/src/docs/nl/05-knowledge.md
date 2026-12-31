# Hoofdstuk 5: Notities, indicatoren en gegevensbeheer

**Notities** bevatten documenten en informatie die aan projecten of taken zijn gekoppeld. Dit hoofdstuk behandelt ook de indicatoren, Markdown en de exporthulpmiddelen.


---

## Notities

**Notities** zijn pagina's waarop je alles kunt schrijven wat je wilt, in Markdown.
Voorbeeld: "Ideeën voor het nieuwe logo", "Notulen van de vergadering", "Waarom we deze leverancier hebben gekozen".

Ga in de zijbalk naar de pagina **"Notities"**: de titel van de pagina is **"Notities en feed"**.

> **Een project is vereist:** de pagina Notities werkt altijd in de context van het **huidig project**. Als je nog geen project hebt, zie je de melding *"Selecteer of maak een project om notities te beheren."*
Zoeken op de pagina Notities omvat de gedeelde projectnotities volgens de toegangsrechten. Persoonlijk zoeken geeft alleen je eigen niet-verwijderde notities terug, op titel of inhoud; `%`, `_` en `!` zijn letterlijke tekens en verruimen de resultaten niet.


### Een notitie maken
1. Klik rechtsboven op **"Nieuwe notitie"**.
2. Een venster vraagt om:
    *   **Titel** (verplicht): geef de notitie een naam (bijv. "Logo-ideeën").
    *   **Notitietype**: wat voor notitie is het? Kies uit *Memo* (standaard), *Onderbouwing*, *Vergadernotitie*, *Risiconotitie*, *Subsidienotitie*, *Sponsornotitie*, *Auditnotitie*, *Besluit* en *Briefing*.
    *   **Koppelen aan**: koppel de notitie aan het **Huidig project** of aan een **Specifieke taak**.
    *   Als je "Specifieke taak" kiest, verschijnt een keuzelijst met de taken van het project.
3. Klik op **"Notitie maken"**.

> **Tip:** als je de zijbalk al op een taak hebt gefilterd, selecteert het venster die taak vooraf.

Je kunt ook elders in de app notities maken: vanaf het notitietabblad van de **taakeditor** (hoofdstuk 3) en vanuit het vak **"Projectnotities"** op het Dashboard (zie hieronder).

### Notities koppelen
Notities staan niet op zichzelf: ze zijn altijd gekoppeld aan een **project** of een **taak**.
Voorbeeld: de notitie "Logo-ideeën" hoort bij het project "Website".

### Notities die met het team worden gedeeld
Notities worden gedeeld met alle **projectleden** (hoofdstuk 6):
*   Elk lid (Eigenaar, Editor of Lezer) kan de notities van het project en zijn taken **lezen**.
*   Alleen de **auteur** van een notitie kan haar bewerken of verwijderen.
*   Wanneer iemand een notitie maakt, krijgen de andere projectleden een **melding** in de bel.

> **Notities ≠ Berichten:** notities zijn documenten die aan een project of een taak zijn gekoppeld. Gebruik voor een vrij gesprek met het team de pagina **Berichten** (hoofdstuk 19).

### Bereik van notities (feed)
De pagina Notities heeft links een zijbalk met drie **bereikknoppen**:
*   **Alle**: alle notities in de projecten waarvan je lid bent.
*   **Inbox**: notities die door **andere** leden in je projecten zijn geschreven.
*   **Verzonden**: notities die door **jou** zijn geschreven.

> **Opmerking:** de feed bevat notities uit **alle** projecten waartoe je behoort, niet alleen uit het huidige. Als je het bereik wijzigt, wordt het contextfilter teruggezet.

### Filters
Onder de bereikknoppen kun je de lijst verder verfijnen:
*   **Alle contexten**: de feed van het geselecteerde bereik.
*   **Project**: alleen notities die direct aan het huidige project zijn gekoppeld.
*   **Taak**: alleen de notities van één taak (er verschijnt een keuzelijst **"Taak selecteren..."** om die te kiezen).
*   **Alle typen**: een menu om slechts één notitietype te tonen (bijv. alleen *Besluiten*).
*   **Alleen bewijsstukken** (schildpictogram): toon alleen notities die als bewijsstuk zijn gemarkeerd.

Rechtsboven staat ook een veld **"Notities zoeken..."** dat de notities filtert op titel en inhoud.

### De lijst met notities
Elke notitie in de lijst toont de titel, een voorvertoning van de inhoud en de datum van de laatste wijziging. Daarnaast:
*   Een **groene linkerrand** markeert jouw notities, een **grijze** de notities van anderen (bij die notities wordt ook de naam van de auteur getoond).
*   Een schildpictogram markeert een notitie als **Bewijsstuk**, een hangslot een **Bevroren** notitie.

### De editor
Als je een notitie selecteert, toont het hoofdgebied een Markdown-editor. Je hebt **drie modi** (knoppen rechtsboven):
*   **Editor**: schrijf en bewerk de Markdown-bron.
*   **Editor + voorbeeld**: editor en live voorbeeld naast elkaar.
*   **Voorbeeld**: alleen het weergegeven resultaat.

Naast de titel kun je het **type** van de notitie wijzigen. De knop **"Opslaan"** wordt **groen** als er niet-opgeslagen wijzigingen zijn en toont **"Opgeslagen"** als alles bijgewerkt is.

> **Alleen-lezen**: als een notitie door iemand anders is geschreven, kun je haar lezen maar niet bewerken. Naast de titel verschijnt een label **"Alleen-lezen"** en de editor toont alleen het voorbeeld.

### Bewijsstukken, bevriezen en revisies
Bij je eigen notities krijg je een aantal governance-hulpmiddelen:
*   **Markeren als bewijsstuk** (schildpictogram): markeert de notitie als documentair bewijs (bijv. notulen die je moet bewaren). Klik nogmaals voor **"Bewijsstuk verwijderen"**.
*   **Notitie bevriezen** (hangslotpictogram): vergrendelt de notitie. Een **Bevroren** notitie kan niet worden bewerkt totdat je haar ontgrendelt met **"Notitie ontdooien"**.
*   **Revisies** (klokpictogram, voor iedereen beschikbaar): opent het geschiedenispaneel. Telkens wanneer je een wijziging in de inhoud opslaat, legt LibrePM een genummerde revisie vast. Klik op een revisie om haar terug in de editor te laden en klik daarna op **"Opslaan"** om haar te herstellen.

### Notities verwijderen
Je kunt notities waarvan je de auteur bent verwijderen door in de lijst op het **prullenbakpictogram** van de notitie te klikken. Je wordt om bevestiging gevraagd.

### Wie een notitie leest
De knop naast het type van de notitie toont wie haar mag lezen; de auteur wijzigt dat op elk moment:
*   **Iedereen in het project**: wie het project leest, zoals voorheen.
*   **Projectteam**: alleen leden die notities mogen schrijven.
*   **Gekozen rollen**: alleen de aangevinkte rollen (eigenaar, beheerder, bewerker, lezer en de rollen uit de catalogus).

De auteur leest altijd de eigen notities. Wie een notitie niet mag lezen, ziet haar niet in lijsten, zoekresultaten, de feed of meldingen.

---

## Wiki, documenten en bestandenarchief

Boven aan de pagina Notities wisselen vier knoppen van weergave als er een project open is: **Notities**, **Wiki**, **Documenten** en **Bestanden**. De weergaven volgen de rol in het project: wie geen toegang heeft tot wiki en documenten, krijgt een melding.

### Projectwiki
De pagina's vormen een boom: **Nieuwe pagina** maakt een pagina bovenaan, **Nieuwe subpagina** een pagina onder de geopende. De tekst is Markdown, met voorbeeld.
*   `[[Titel]]` koppelt een andere pagina van het project; bestaat de pagina niet, dan zegt het voorbeeld dat.
*   `{{tasks}}` voegt de takentabel van het project in. Filters: `status`, `type`, `priority`, `tag`, `assignee` (een naam of `me`), `due=overdue`, `limit`. Voorbeeld: `{{tasks status="Bezig" assignee=me}}`. De tabel werkt zichzelf bij en voert geen code uit.
*   Elke keer opslaan is een nieuwe **versie**. Onder **Geschiedenis** vergelijk je twee versies regel voor regel en **zet** je een eerdere versie **terug**, die de nieuwste wordt: er gaat niets verloren.
*   Slaat iemand de pagina op terwijl je schrijft, dan wordt je opslag geweigerd en blijft je tekst staan: kopieer wat je nodig hebt en laad de pagina opnieuw.

### Documentenregister
Het register bevat de werkdocumenten van het project: type (plan, rapport, contract, oplevering, beleid, notulen, overig), status (concept, in beoordeling, goedgekeurd, vervangen), versie, verantwoordelijke, vervaldatum en bijgevoegd bestand.
Een document kan aan een **subsidievereiste** voldoen (hoofdstuk 15): zodra het **Goedgekeurd** is, wordt de vereiste afgevinkt. Een vereiste koppelen is voorbehouden aan wie subsidies mag wijzigen.

### Bestandenarchief
De weergave **Bestanden** toont alle bestanden van het project en zijn taken, met grootte, uploader en datum.
*   **Alle bestanden controleren** leest elk bestand opnieuw en vergelijkt het met de vingerafdruk van het uploaden: *Intact*, *Gewijzigd sinds het uploaden* of *Niet op deze computer*.
*   **Nieuwe versie** vervangt de inhoud die iedereen downloadt; eerdere versies blijven in de geschiedenis, op de computer die ze ontving.
*   De bestanden blijven op deze computer en in de database van het project.

---

## Schrijven met stijl (Markdown)

LibrePM ondersteunt **Markdown**-opmaak.

In plaats van op knoppen voor vet of lijsten te klikken, gebruik je tekens op je toetsenbord.

Dit zijn de belangrijkste trucs:

*   **Koppen**: zet een `#` vóór de tekst.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Vet**: zet twee sterretjes `**` rond het woord.
    *   `**Important**` -> **Important**
*   **Cursief**: zet één sterretje `*` rond het woord.
    *   `*Italic*` -> *Italic*
*   **Opsommingstekens**: zet een streepje `-` en een spatie.
    *   `- Bread`
    *   `- Milk`
*   **Genummerde lijsten**: zet een getal en een punt.
    *   `1. First`
    *   `2. Second`
*   **Links**: zet de tekst tussen vierkante haken `[]` en het adres tussen ronde haken `()`.
    *   `[Google](https://google.com)`

Gebruik **Voorbeeld** om te controleren hoe de notitie wordt weergegeven.

---

## Indicatoren op het dashboard

Het **Dashboard** is de samenvatting van al je werk. Bij de eerste keer start LibrePM hier; daarna opent het de laatst gebruikte pagina. De cijfers berekent LibrePM overal met dezelfde regels, zodat dashboard, Analytics-rapporten en meldingen altijd overeenkomen.

*   **Project in beeld**: het menu bovenaan kiest het project van de indicatortegels en van de panelen budget, financieringsdekking, verplichtingen, afwijking in inspanning en notities.
*   **Indicatortegels**: voltooiing, achterstallige taken, te late mijlpalen en hun vertraging in dagen, hoge risico's, gebruikt budget, financieringsdekking, geboekte uren, verplichtingen die verlopen en achterstallig zijn, achterstallige rapportages. Elke tegel toont de waarde en een status (**Op schema**, **Aandacht nodig**, **Kritiek**) in woorden en met een pictogram, nooit alleen met kleur. Budget- en subsidiecijfers verschijnen alleen als je rol ze mag lezen en de modules aan staan; een tegel zonder gegevens zegt waarom.
*   **Projectgezondheid**: elk actief project dat je mag lezen, op naam, met de slechtste status van achterstallige taken, te late mijlpalen en hoge risico's. Er is geen ranglijst. Kies een naam om het project in beeld te brengen.
*   **Achterstallige taken** en **Te late mijlpalen**: de tien oudste van elke lijst, met het totaal.
*   **Budget**, **Financieringsdekking**, **Subsidieverplichtingen**: de cijfers van het project in beeld, met de reden als ze niet getoond kunnen worden.
*   **Openstaande goedkeuringen**, **Projectnotities**, **Focustijd**, **Schattingen** en **Afwijking in inspanning**, zoals voorheen.
*   **Projectbestanden** en **Voltooide / gearchiveerde projecten** blijven onder de panelen.

### Dashboard aanpassen
**Dashboard aanpassen** bovenaan opent het bewerkingspaneel: **Widget toevoegen** biedt tegels en panelen, **Standaardindeling herstellen** gaat terug naar de oorspronkelijke keuze en **Klaar** sluit het paneel. Elke widget toont dan **Naar voren**, **Naar achteren** en **Verwijderen**. Alles werkt met het toetsenbord, elke wijziging wordt aangekondigd en meteen in je profiel bewaard, alleen voor jou. Met een gedeelde database is de indeling gelijk op elke computer die hem gebruikt.

De knop **Vernieuwen** bovenaan laadt alle gegevens opnieuw. Als je nog geen project hebt, nodigt een venster **"Nog geen projecten"** je uit er een te maken met **"Naar projecten"**.

> **Verwante pagina:** voor een uitgebreider dashboard met OKR's, baselines, risico's, opleveringen en het projecthandvest ga je naar de pagina **Charter** (Hoofdstuk 8).

---

## Opslaan en exporteren (back-up)

LibrePM slaat alles automatisch op in zijn database: je hoeft voor je projecten nooit op "opslaan" te drukken.
Als je een reservekopie wilt, vind je de hulpmiddelen op twee plaatsen:

*   **Instellingen → Back-up en synchronisatie**: export/import van het databasebestand (.db) en **versleutelde back-up** met herstel (hoofdstuk 13).
*   **Integraties → Gegevens importeren / exporteren**: JSON-export/-import van projecten en CSV-export/-import van de taken van een project (hoofdstuk 12).

In het profielmenu (rechtsboven) staat ook het item **"Gegevens exporteren (JSON)"**.

> **Tip:** gebruik voor een volledige reservekopie de **volledige back-up** (database en bijlagen, elk bestand gecontroleerd bij het terugzetten); de export van de database (.db) en de versleutelde back-up bewaren alleen de database; de JSON-export is handig om projecten tussen profielen of computers te verplaatsen. Op een **gedeelde database** (MariaDB) zijn volledige back-ups de taak van de serverbeheerder (hoofdstuk 21), maar JSON-export/-import blijft beschikbaar.

Zie hoofdstuk 13 voor de **agendafeed (iCal)**.

---

## Volgend hoofdstuk

Zie hoofdstuk 6: **Team en samenwerking**.
