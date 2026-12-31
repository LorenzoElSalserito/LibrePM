# Hoofdstuk 13: Instellingen en voorkeuren

De pagina **Instellingen** bevat voorkeuren, profielinstellingen, back-ups, agendafeeds, meldingen en het melden van problemen. Open haar via de zijbalk of het profielmenu.

---

## Voorkeuren opslaan

Rechtsboven op de pagina staan twee knoppen:
*   **"Wijzigingen opslaan"**: wordt **groen** als er niet-opgeslagen wijzigingen zijn (thema, taal, automatische back-up) en is uitgeschakeld als alles is opgeslagen.
*   **"Standaardwaarden herstellen"**: zet de instellingen terug op hun oorspronkelijke waarden (na bevestiging).

De andere secties (werkruimteprofiel, wachtwoord, meldingen, exports) werken **direct**, zonder "Wijzigingen opslaan".

---

## Weergave

### Thema
Kies tussen twee visuele thema's:
*   **Licht**: een heldere, overzichtelijke interface.
*   **Donker**: een donkerdere interface, rustiger voor de ogen bij weinig licht.

De wijziging wordt **direct** als voorbeeld getoond; klik op **"Wijzigingen opslaan"** om haar blijvend te maken.

### Zoom van de interface
Maakt de hele interface groter of kleiner, van 25% tot 200%. De zoom wordt meteen toegepast en blijft op deze computer bewaard. Met het toetsenbord: **Ctrl +** en **Ctrl −** (**Cmd** op macOS) gaan naar het volgende niveau, **Ctrl 0** gaat terug naar 100%.

### Dichtheid
**Compact** (de standaard) toont meer rijen in tabellen en in het Gantt-diagram; **Ruim** laat meer ruimte tussen de onderdelen. De instelling wordt meteen toegepast en blijft op deze computer bewaard.

### Taal
Kies een van de beschikbare talen, elk weergegeven met de eigen naam (bijvoorbeeld **Deutsch** of **Français**). De interface, datums en bedragen worden meteen bijgewerkt en de Handleidingen openen in dezelfde taal; sla op om je keuze bij de volgende start te behouden.

> **Opmerking:** de taal van deze **handleiding** kies je apart, met de keuzelijst bovenaan de pagina Handleidingen.

---

## Werkruimteprofiel

Een reeks kaarten met de beschikbare profielen (bijv. **Persoonlijk**, **Teamwerk**, **PM / PMO light**, **Non-profit en donaties**, **Subsidies en oproepen**, **Bureau / adviespraktijk**, **R&D-consortium**). Elke kaart toont een beschrijving en de bijbehorende modules; het actieve profiel heeft een blauwe rand en een vinkje. Klik op een kaart om het profiel te activeren: de keuze wordt direct opgeslagen.

### Modules
Onder de profielen zetten de schakelaars **Modules** **Planning** (de pagina's Gantt en Resources), **Financiën**, **Subsidies** en **Portfolio** aan of uit. Een uitgeschakelde module verdwijnt uit het menu; Financiën en Subsidies sluiten daarnaast hun gegevens af tot je ze weer inschakelt. Er wordt niets verwijderd: zet je de module weer aan, dan is alles zoals voorheen. Een profiel kiezen stelt de modules van dat profiel in; zolang je geen profiel kiest en geen schakelaar gebruikt, blijven alle modules aan. Je kunt het profiel ook kiezen bij het aanmaken van je gebruikersprofiel (Hoofdstuk 1).

---

## Werkstroom

De kaart **Werkstroom** bepaalt voor de hele werkruimte welke statuswijzigingen elk taaktype toestaat.
*   Kies het **Taaktype**: de tabel heeft een rij voor de beginstatus en een kolom voor de doelstatus.
*   Vink de toegestane wijzigingen aan en klik op **Werkstroom opslaan**. Voor fouten kun je bijvoorbeeld alleen „Te doen → Bezig” en „Bezig → Klaar” toestaan.
*   Een type zonder vinkjes blijft **vrij**: het kan naar elke status. **Elke wijziging toestaan** zet dat terug.

Met een ingestelde werkstroom bieden Kanban en editor alleen de toegestane statussen aan en weigert LibrePM andere wijzigingen, waar ze ook vandaan komen.

## Beveiliging

### Wachtwoord wijzigen
Vul **Huidig wachtwoord**, **Nieuw wachtwoord** en **Wachtwoord bevestigen** in (elk veld heeft een oogknop om de tekst te tonen of te verbergen) en klik op **"Wachtwoord wijzigen"**.
*   Het nieuwe wachtwoord moet minstens **4 tekens** lang zijn en beide velden moeten overeenkomen.
*   Als je profiel nog geen wachtwoord heeft, laat je "Huidig wachtwoord" leeg.

### Wachtwoord verwijderen
De knop **"Wachtwoord verwijderen"** verwijdert het wachtwoord van je profiel; daarvoor is je **Huidig wachtwoord** nodig. Zonder wachtwoord kan iedereen die de computer gebruikt je profiel openen.

> **Wachtwoord vergeten?** Je kunt het opnieuw instellen vanaf het inlogscherm door je gebruikersnaam te bevestigen (hoofdstuk 1).

---

## Externe agenda (iCal)

LibrePM biedt een persoonlijke **iCal-feed** met:
*   de (niet-gearchiveerde) taken die **aan jou zijn toegewezen** en een deadline of geplande start hebben;
*   de **mijlpalen** van de projecten die je mag lezen, met het teken ◆ voor de titel.

Op de kaart vind je:
*   **Link**: je persoonlijke adres, alleen-lezen, met de knop **Kopiëren**. Eronder staat wanneer een agenda het voor het laatst heeft gelezen.
*   **Token opnieuw genereren**: maakt na bevestiging een nieuwe link; de vorige werkt niet meer.
*   **Feed uitschakelen**: na bevestiging werkt de link meteen niet meer en meldt de kaart dat. **Inschakelen met een nieuwe link** zet de feed weer aan met een nieuw adres.

> **Bereikbaarheid:** de link verwijst naar de backend die op je computer draait (`localhost`). Hij werkt met agenda-apps die op dezelfde computer zijn geïnstalleerd zolang LibrePM open is; onlinediensten zoals Google Agenda kunnen hem niet bereiken.

De pagina Integraties toont dezelfde kaart (Hoofdstuk 12).

---

## Databaseverbinding

Kies in de desktop-app een lokale **SQLite** of een gedeelde **MariaDB**. **Actieve database** geeft aan welke engine echt in gebruik is; het formulier beschrijft de configuratie die je wilt toepassen.

1. Selecteer **Databasetype**. Vul voor MariaDB **Host**, **Poort**, **Databasenaam**, **Gebruikersnaam database** en **Wachtwoord database** in. Elk veld blijft bewerkbaar, zodat je fouten kunt corrigeren.
2. Laat **TLS met verificatie van certificaat en hostnaam** ingeschakeld voor een beveiligde verbinding. Schakel deze optie alleen uit op een gecontroleerd testnetwerk.
3. Klik op **Verbinding testen**: dit controleert toegang en compatibiliteit zonder het externe schema te wijzigen. Onbekende of incompatibele databases worden geweigerd.
4. Bij een lege database verschijnt **Leeg schema initialiseren**. Na de systeembevestiging wordt alleen het LibrePM-schema gemaakt: er worden geen SQLite-gegevens gekopieerd. De initialisatie blijft bestaan, ook als het overschakelen van de verbinding daarna mislukt.
5. Klik op **Toepassen en opnieuw starten** en bevestig. De app start haar lokale backend opnieuw en je moet opnieuw inloggen bij de gekozen database. De configuratie wordt opgeslagen nadat de backend is gecontroleerd. Bij een fout probeert de app de vorige verbinding te herstellen; corrigeer de instellingen en probeer het opnieuw.

**Wachtwoord onthouden in de sleutelbos van het systeem** is alleen beschikbaar met een beveiligde opslag van het besturingssysteem. Anders blijft het wachtwoord voor de duur van de sessie in het geheugen: open **Configura database** opnieuw in het opstartvenster en voer het opnieuw in. Wachtwoorden worden nooit als platte tekst opgeslagen; als je het veld leeg laat, blijft een beschikbaar wachtwoord alleen voor dezelfde bestemming behouden. Als je host, poort, database, gebruikersnaam of TLS wijzigt, moet je het opnieuw invoeren.

**Herstel:** als de server onbereikbaar is of de instellingen onjuist zijn, blijft **Configura database** vóór het inloggen bereikbaar. Corrigeer de velden of selecteer SQLite en pas toe. Terugkeren naar SQLite opent de bewaarde lokale database; de externe gegevens blijven op de server. Overschakelen voegt databases niet samen en zet ze niet over.

In de browser of met een extern beheerde backend blijft de configuratie de verantwoordelijkheid van de beheerder. Zie **hoofdstuk 21** voor gedeeld werk en back-ups.

---

## Back-up en synchronisatie

### Automatische back-up
Een schakelaar die je voorkeur bewaart (standaard aan). De instelling wordt opgeslagen met **"Wijzigingen opslaan"**.

> **Huidige status:** in deze versie maakt geen enkel proces geplande back-ups op basis van deze schakelaar: beschouw hem niet als reservekopie.

### Volledige back-up (database en bijlagen)
*   **"Volledige back-up opslaan (.zip)"** (blauwe rand): slaat in één bestand `LibrePM-backup-….zip` de lokale database (alle profielen), **alle bijlagen** en een lijst met de grootte en de SHA-256-vingerafdruk van elk bestand op.
*   **"Volledige back-up terugzetten"** (rode rand): na je bevestiging **controleert LibrePM elk bestand** van de back-up met zijn vingerafdruk voordat er gegevens veranderen. Is een bestand gewijzigd, ontbreekt het of is er een extra, dan stopt het terugzetten met een melding die zegt wat niet klopt en **wordt er niets teruggezet**. Slaagt de controle, dan start LibrePM de backend opnieuw: de huidige database en bijlagen worden apart gezet in `config/backup` (naast het `.db`-bestand, in de gegevensmap) en bestand voor bestand vervangen door die van de back-up.
*   De schijf heeft minstens zoveel vrije ruimte nodig als de back-up groot is, plus een marge: anders begint de controle niet en blijven je gegevens zoals ze zijn.

### Databasebestand (.db)
*   **"Database exporteren (.db)"** (blauwe rand): slaat een volledige, consistente kopie van de lokale database (alle profielen) op in een bestand `LibrePM-db-….db` dat je met het systeemvenster kiest.
*   **"Database importeren (.db)"** (rode rand): herstelt een eerder geëxporteerd `.db`-bestand en **vervangt alle huidige gegevens**. Na je bevestiging doet LibrePM het volgende:
    1.  het controleert of het bestand echt een intacte LibrePM-database is die niet door een nieuwere versie is gemaakt (anders wordt het geweigerd en verandert er niets);
    2.  het slaat een **reservekopie** van de huidige database op in `config/backup/librepm-before-import-….db` in de gegevensmap (die vind je met **"Gegevensmap openen"** in het profielmenu);
    3.  het start de backend opnieuw, past het bestand toe en laadt de app opnieuw.

Tijdens het herstel wordt een voortgangsindicator getoond; sluit de app niet voordat ze opnieuw is geladen.

> **Gedeelde database (MariaDB):** als de beheerder een gedeelde database heeft ingesteld, zijn de knoppen voor `.db` en de versleutelde back-up **uitgeschakeld** met een melding: op een gedeelde server zijn back-ups de taak van de beheerder (hoofdstuk 21). De **JSON**-export/-import in Integraties (hoofdstuk 12) blijft werken.

### Versleutelde back-up

De wachtwoordzin blijft in het veld staan wanneer je de zichtbaarheid wisselt of andere instellingen wijzigt. Nadat je de pagina hebt verlaten of de app opnieuw hebt geladen, moet je hem opnieuw invoeren.
Vul een **Wachtwoordzin** in (minstens 4 tekens) en klik op **"Versleuteld exporteren"**: LibrePM slaat een bestand `LibrePM-encrypted-….enc.json` op met de database, versleuteld met **AES-256-GCM**. Bewaar de wachtwoordzin goed: zonder wachtwoordzin kan het bestand niet worden ontsleuteld.

Om de back-up te herstellen, vul je **dezelfde wachtwoordzin** in, klik je op **"Versleutelde back-up importeren"** en kies je het bestand. Het herstel werkt net als de `.db`-import (validatie, reservekopie, herstart). Met een verkeerde wachtwoordzin verschijnt een foutmelding en blijven je huidige gegevens ongewijzigd.

---

## Updates en automatische kopie

Wanneer je een nieuwe versie installeert, moet LibrePM soms de structuur van je gegevens bijwerken. Voordat dat gebeurt, slaat het zelf een **reservekopie** op in `backups/pre-migration_v…_….db`, in de gegevensmap (open die met **"Gegevensmap openen"** in het profielmenu). Met een gedeelde MariaDB-database is de kopie een `.zip`-bestand met alle tabellen. LibrePM bewaart de laatste vijf kopieën en, zolang een update niet is gelukt, ook de kopie die vóór de eerste poging is gemaakt. Alleen jouw gebruikersaccount kan de kopieën lezen. Als het maken van de kopie mislukt, begint de update niet en blijven je gegevens zoals ze waren.

### Als de update mislukt

LibrePM toont een venster met maximaal vier keuzes:

*   **"Restore the copy"** (alleen voor een lokale database met een kopie): zet je gegevens terug zoals ze vóór de update waren. De gegevens die niet konden worden bijgewerkt, worden niet verwijderd: ze blijven in `backups/failed-upgrade_….db`. Daarna sluit LibrePM af: open het opnieuw met de versie die je eerder gebruikte, of wacht op een oplossing.
*   **"Open the log folder"**: toont de logbestanden.
*   **"Export diagnostics"**: slaat een tekstbestand op met alleen de regels die helpen het probleem te verklaren. LibrePM verwijdert de herkenbare gegevens die het kan vinden (e-mailadressen, fiscale codes, IBAN's, telefoonnummers, lange getallen, tekst tussen aanhalingstekens, het adres van de gedeelde database, je gebruikersnaam in bestandspaden): controleer het bestand toch voordat je het verstuurt.
*   **"Quit"**.

### Gegevens aanvullen

Een update verwijdert nooit gegevens. Als LibrePM niet zeker weet waar sommige gegevens thuishoren, zet het ze op de meest waarschijnlijke plaats en vraagt het je om bevestiging op de pagina **"Gegevens aanvullen"**. Die pagina verschijnt onder Hulpmiddelen alleen zolang er gevallen wachten, met het aantal ernaast.

1.  Een banner toont hoeveel gevallen op je wachten; klik op **"Controle starten"**.
2.  Je ziet één geval tegelijk: links de gegevens zoals ze waren, rechts waar ze naartoe gaan. Behoud het voorstel en klik op **"Bevestigen"**, of kies een ander project en klik op **"Hierheen verplaatsen"**.
3.  **"Later"** gaat naar het volgende geval zonder te beslissen.

Opgeloste gevallen blijven in de lijst staan, met de gemaakte keuze en de datum. Alleen wie een project kan bewerken, kan de gevallen ervan oplossen; voor sponsors en donateurs is ook het recht nodig om belanghebbenden te bewerken.

De overname met AssociaGo brengt ook koppelvoorstellen: links de verwijzing van AssociaGo, rechts het project of de persoon in LibrePM, al gekozen als de naam overeenkomt. **Koppelen** koppelt het, **Bewaren als verwijzing** laat het zoals het is. Alleen het profiel dat koppelde ziet en beslist over deze voorstellen.

---

## Meldingsvoorkeuren

Een tabel met één soort gebeurtenis per rij (bijv. *Nieuwe notitie*, *Taak toegewezen*, *Vermelding*, *Connectieverzoek*, *Deadline nadert*, *Budgetdrempel*, *Goedkeuring aangevraagd*) en twee kanaalkolommen: **In de app** (de bel) en **Desktop** (systeemmelding). Vink een vakje aan of uit: elke wijziging wordt direct opgeslagen.

Drie knoppen passen een voorinstelling toe op de hele tabel:
*   **Alle**: alle gebeurtenissen ingeschakeld.
*   **Essentieel**: taaktoewijzingen, vermeldingen, naderende deadlines en goedkeuringsverzoeken.
*   **Alleen kritieke**: alleen naderende deadlines en budgetdrempels.

---

## Diagnose

De knop **"Diagnosepakket genereren"** downloadt een ZIP-bestand dat handig is bij het oplossen van problemen. Het pakket bevat **geen** persoonsgegevens of projectinhoud.

---

## Foutrapport

Zo dien je een probleemmelding in:
*   Klik op **"Bug melden"** (gele knop met een enveloppictogram).
*   In de desktop-app opent dit je e-mailprogramma met een vooraf ingevuld bericht aan de ontwikkelaar.
*   Beschrijf het probleem en verstuur de e-mail.

---

## Informatie

Een kaart met:
*   **Versie**: de huidige versie van LibrePM.
*   **Copyright**: © Lorenzo DM 2026.
*   **Licentie**: AGPLv3.
*   **Website**: link naar https://www.lorenzodm.it
*   **Steun**: een uitnodiging om de ontwikkeling te steunen, met een knop **"Donaties"**.
*   **Platform**: Desktop (Electron) of Web.

Dezelfde informatie is beschikbaar via het profielmenu → **Over LibrePM**.

---

## Je gegevens

Onderaan de pagina biedt de kaart **"Je gegevens"** de opties **"Mijn gegevens exporteren"** en **"Verwijdering van gegevens aanvragen"**. Ze worden beschreven in **hoofdstuk 18** (Privacy en gegevensbeheer).

---

## Externe opslag voor documenten

Onder **Instellingen → Externe opslag** stuur je een kopie van goedgekeurde documenten naar een eigen server of cloud. De documenten blijven ook op deze computer.
*   **WebDAV-server** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): adres, gebruiker en een **app-wachtwoord**, aangemaakt in de beveiligingsinstellingen van de server. Voor een Nextcloud stelt LibrePM het juiste adres voor.
*   **Gesynchroniseerde cloudmap**: een map van de desktop-app van je cloud. LibrePM schrijft alleen in de map; de cloud-app stuurt de bestanden door.

**Verbinding testen** controleert of de opslag antwoordt en schrijven toestaat. Zonder https zijn alleen servers in je eigen netwerk toegestaan. Een server met een eigen certificaat bevestig je met **Dit certificaat vertrouwen**, na controle van de vingerafdruk; verandert het certificaat, dan stopt het kopiëren met een melding.
Het wachtwoord blijft in de sleutelhanger van het systeem en bereikt nooit de rest van de app. Kopieën komen in `Suite/LibrePM/<project>/documents/<jaar>/`, elk met een `.sha256`-bestand om ze te controleren. Met **Elk document kopiëren zodra het is goedgekeurd** start de kopie vanzelf; anders gebruik je de wolkknop in het documentenregister. Een mislukte kopie houdt het werk nooit op: de laatste uitkomst blijft hier zichtbaar.

## Suite met AssociaGo

Bij **Instellingen → Suite met AssociaGo** koppel je LibrePM aan AssociaGo op deze computer. Na het koppelen kan elke app de gegevens van de andere opzoeken en koppelen: projecten, taken, mijlpalen en opleverpunten gaan alleen over als verwijzing, dus registercode, naam en status. Personen, bedragen, beschrijvingen en persoonsgegevens gaan nooit over.
*   **Koppelen vanuit AssociaGo**: klik op **Koppelcode tonen** en typ de code van acht tekens in AssociaGo, bij Instellingen › Suite. De code is vijf minuten geldig en werkt één keer; na vijf onjuiste codes is koppelen vijf minuten geblokkeerd.
*   **Koppelen met de code die AssociaGo toont**: als AssociaGo open is, vult het adres zich zelf in; anders typ je het adres dat AssociaGo toont. Alleen adressen op deze computer worden geaccepteerd.

AssociaGo ziet alleen de projecten die het profiel dat koppelde kan lezen. Als je een project aanmaakt, een opleverpunt afrondt of een subsidierapportage indient, meldt LibrePM dat aan AssociaGo; is AssociaGo gesloten, dan wacht de melding en wordt die vanzelf opnieuw verstuurd. Bij **Gebeurtenissen voor AssociaGo** zie je de status en kun je **Nu opnieuw proberen** kiezen. Alleen het profiel dat koppelde kan ontkoppelen; al ontvangen verwijzingen blijven leesbaar.

**Overname**: als je AssociaGo vóór LibrePM gebruikte, of andersom, vindt het profiel dat koppelde de sectie **Overname**. **Verwijzingen van AssociaGo lezen** toont hoeveel verwijzingen er per soort zijn; kies per soort of ze als projecten of als personen worden voorgesteld of als verwijzingen blijven, en druk dan op **Voorstellen maken**. LibrePM zoekt het project of de persoon met dezelfde naam, zonder op accenten, hoofdletters en leestekens te letten, en stelt de koppeling alleen voor als het er precies één vindt. Niets wordt vanzelf gekoppeld: elk voorstel wacht in **Gegevens aanvullen**. Een gekoppeld project toont de verwijzing van AssociaGo in **Projectdetails → Info**.

**Lokaal netwerk**: als AssociaGo op een andere computer in hetzelfde netwerk draait, zet je onderaan het tabblad **Lokaal netwerk** aan: kies het adres van deze computer en de poort (47812 als je hem niet wijzigt), lees de waarschuwing en vink die aan. LibrePM antwoordt dan alleen de suite, via een versleutelde verbinding met een eigen certificaat, en alleen adressen in het lokale netwerk, nooit openbare. Bij het koppelen toont de app die de code toont ook de **vingerafdruk van haar certificaat**; in de app waar je de code typt, druk je op **Vingerafdruk lezen**, controleer je groep voor groep dat hij gelijk is en bevestig je hem. Vanaf dan accepteert elke app alleen dat certificaat: verandert het, dan worden aanroepen geweigerd en moeten de apps opnieuw koppelen. Het certificaat is vijf jaar geldig; een maand voor het verloopt verschijnt een waarschuwing. **Opnieuw maken** maakt een nieuw certificaat en beëindigt de koppelingen in het lokale netwerk. **Lokaal netwerk uitzetten** sluit de poort meteen.

## Lokale API

In **Instellingen → Lokale API** laat je andere programma's op deze computer, zoals een script of een assistent, je gegevens lezen en wijzigen met een persoonlijk token. De lokale API blijft uit tot een profiel hem inschakelt: eerst verschijnt een waarschuwing die je leest en bevestigt met **Ik begrijp het**. LibrePM antwoordt alleen programma's op deze computer; programma's op andere computers worden altijd geweigerd.
*   **Persoonlijke tokens**: kies in **Nieuw token** een naam, de rechten, per onderdeel (projecten, taken, metingen en rapporten, vergaderingen, wiki, documentenregister, iteraties en versies, geregistreerde tijd, deadlines van oproepen) en de geldigheid, van 7 tot 365 dagen. Het token wordt maar één keer getoond: kopieer het meteen, want LibrePM bewaart er alleen een vingerafdruk van.
*   **Rechten**: een token handelt als je profiel, in de projecten die je kunt openen en met de rechten die je daar hebt. Een token om alleen te lezen wijzigt niets en geen enkel token gaat verder dan de rechten van het profiel.
*   **Grenzen**: elk token doet hoogstens 120 verzoeken per minuut, daarna moet het programma wachten; elk profiel houdt tot 20 tokens.
*   **Adres**: de poort verandert bij elke start van LibrePM. Een programma leest de huidige in het bestand `config/backend.port` in de gegevensmap van LibrePM (`.librepm` in je persoonlijke map); de configuratie voor AI-assistenten doet dat zelf.
*   **Intrekken**: **Intrekken** vraagt om bevestiging en stopt het token meteen; een verlopen token werkt vanzelf niet meer. Als je een profiel verwijdert, verdwijnen ook de tokens ervan.

Zolang de API aan staat, toont de kaart het adres en dat van de beschrijving van de routes in OpenAPI-formaat (`openapi.json`, en `openapi-areas.json` voor vergaderingen, wiki, documenten, iteraties, tijd en subsidies), die een programma met zijn token leest. Schakel je hem uit, dan wordt geen enkel token aanvaard tot je hem weer inschakelt.

**AI-assistenten (MCP)**: zolang de API aan staat, toont de kaart de configuratie die je kopieert naar een AI-assistent op deze computer die MCP ondersteunt. De assistent start LibrePM als MCP-server met een van je tokens en ziet alleen de hulpmiddelen die de rechten van het token toestaan: met een token om alleen te lezen kan hij bijvoorbeeld geen taken maken of wijzigen. LibrePM start de assistent en de server nooit uit zichzelf; als je het token intrekt, verliest de assistent meteen de toegang. Wat een assistent leest, wordt verzonden naar het bedrijf dat hem beheert. Geef hem alleen de rechten die hij nodig heeft.

Om een assistent te verbinden, maak je een token, kies je de assistent in de kaart, druk je op **Kopiëren** en plak je de configuratie waar de kaart het aangeeft. Open LibrePM vóór de assistent en laat het open zolang je hem gebruikt: is de assistent eerder gestart, start hem dan opnieuw. Bij de AppImage bevat de configuratie het pad van het bestand: geef het nieuwe bestand na een update de naam en de plaats van het oude, of vervang het pad in de configuratie van de assistent. Wil je een al toegevoegde configuratie wijzigen, bijvoorbeeld met een nieuw token, vervang dan de oude in plaats van er nog een toe te voegen; voer bij Claude Code eerst `claude mcp remove --scope user librepm` uit. Om een project te vinden heeft de assistent ook het recht **Projecten lezen** nodig. Een voorbeeld voor elk:

*   **Claude Desktop**: plak de configuratie in het bestand dat opent via **Settings → Developer → Edit Config**, start Claude Desktop opnieuw en vraag: “Welke deadlines van oproepen vallen in de komende twee maanden?” Recht: **Deadlines van oproepen lezen**.
*   **Claude Code**: voer de opdracht uit in een terminal en vraag dan: “Lees de wikipagina met de installatiestappen en voeg toe wat er vandaag is veranderd.” Rechten: **De wiki lezen** en **Nieuwe versies van wikipagina’s schrijven**; de eerdere versies van de pagina blijven bewaard.
*   **Codex**: voeg de regels toe aan het einde van `~/.codex/config.toml` en vraag dan: “Hoe ver is de actieve iteratie en hoeveel uur heb ik deze week geregistreerd?” Rechten: **Iteraties en versies lezen** en **Geregistreerde tijd lezen**.
*   **Gemini CLI**: voeg de configuratie toe aan `~/.gemini/settings.json` en vraag dan: “Vat de notulen van de laatste vergadering samen en voeg voor elk open punt een actie toe.” Rechten: **Vergaderingen lezen** en **Acties aan vergaderingen toevoegen**; elke actie wordt een taak van het project, aan niemand toegewezen.
*   **Andere assistenten**: voeg de configuratie toe aan hun MCP-bestand en vraag dan: “Welke documenten zijn nog in beoordeling?” Recht: **Het documentenregister lezen**.

LibrePM vertelt de assistent niet wie aan een vergadering deelneemt, wie verantwoordelijk is voor een document of wie tijd heeft geregistreerd: van de tijd ziet de assistent de totalen en je eigen registraties. Namen die in teksten staan, bijvoorbeeld in notulen, leest hij wel.

## Plug-ins

In **Instellingen → Plug-ins** installeer je een plug-in: een JSON-bestand, het *manifest*, dat eigen velden aan taken toevoegt, taaktypen op basis van de bestaande (bijvoorbeeld een ‘vrijwilligersdienst’ op basis van een vergadering) en opgeslagen takenlijsten. Een plug-in is alleen een beschrijving: hij voert geen code uit en kan je gegevens niet lezen of versturen.

*   **Voor het installeren**: kies het bestand bij **Manifest van de plug-in (JSON)**. Klopt er iets niet, dan noemt de kaart elk probleem met zijn plaats in het bestand. Anders toont hij naam, versie, auteur en wat de plug-in kan doen, met zijn velden, typen en lijsten; **Plug-in installeren** wordt pas beschikbaar als je **Ik heb gelezen wat de plug-in toevoegt** aanvinkt.
*   **In projecten**: een geïnstalleerde plug-in verandert niets tot een project hem aanzet. Wie het project beheert, zet hem aan via **Projectdetails → Modules → Plug-ins**; uitzetten bewaart de waarden voor later.
*   **In taken**: met een plug-in aan heeft de taakeditor het tabblad **Plug-ins** met de velden die de plug-in toevoegt. Is de taak van het type waarop een plug-intype is gebouwd (bijvoorbeeld een vergadering), dan maakt **Type van de plug-in** er dat type van en toont het zijn velden. Elke waarde wordt vóór het opslaan aan de grenzen van de plug-in getoetst; **Waarden van de plug-in opslaan** slaat ze op, apart van de velden van de taak.
*   **Lijsten**: de opgeslagen lijsten van de plug-ins die in het project aan staan, verschijnen in **Projectdetails → Lijsten** als tabel van de taken die erbij passen, met de kolommen en de volgorde die de plug-in koos.
*   **Bijwerken**: een manifest met dezelfde identificatie en een nieuwere versie vervangt het geïnstalleerde; waarden van verwijderde velden, of die niet meer aan de nieuwe grenzen voldoen, worden verwijderd, en de kaart meldt dat vooraf.
*   **Verwijderen**: **Verwijderen** haalt de plug-in uit alle projecten en wist elke waarde die hij bewaarde.

## Het project steunen

**LibrePM steunen** opent een intern venster met de onderstaande bedragen. Het verzoek verschijnt na het inloggen één keer per lokale kalendermaand voor elk profiel op dit apparaat; als je het sluit, worden toekomstige maandelijkse verzoeken niet uitgeschakeld. Het wordt niet over een ander venster van de applicatie heen getoond.

| Bedrag | Voorgestelde steun |
| --- | --- |
| 5 € | een avond bugfixes |
| 10 € (Aanbevolen) | een stap dichter bij een nieuwe functie |
| 25 € | een maand onderhoud voor drie systemen |
| 50 € | een volle week ontwikkeling |
| Ander bedrag | een eigen bedrag op PayPal |

Elk vast bedrag opent de bestaande PayPal-ontvanger van LibrePM met het bedrag en de valuta EUR vooraf ingevuld. **Ander bedrag** opent dezelfde pagina zonder bedrag. Kies en bevestig op PayPal; het verzoek bevestigt niet dat een betaling heeft plaatsgevonden. PayPal vereist internettoegang; het steunvenster en de lokale functies blijven offline beschikbaar.

De knop **LibrePM steunen** blijft bovenaan het rechterpaneel staan, boven de contextinformatie die apart schuift. Als je het paneel sluit, verschijnt de knop onderaan de linkerzijbalk. Ga terug naar je werk met **Verder werken**, de sluitknop, **Esc** of een klik buiten het venster. Als je een verzoek sluit dat vanuit een van beide panelen is geopend, keert de focus terug naar de bijbehorende knop.

## Volgend hoofdstuk

Zie hoofdstuk 14: **Projectfinanciën**.


## Privacyverklaring

Elke keer dat je een MariaDB-verbinding opslaat, opent eerst een privacyverklaring: lees de verantwoordelijkheden van de eigenaar van de gegevens, download het ODT-sjabloon en vink het bevestigingsvakje aan om verder te gaan. Dit herhaalt zich bij elke externe opslag, ook bij herstel vóór het inloggen. De verklaring behandelt de aanbieder van de server, de locatie daarvan en de verantwoordelijkheden voor de gegevensverwerking.

De bevestiging bewijst niet dat de geregistreerde personen hun verklaring hebben ontvangen of ondertekend. Het verstrekken van het aangepaste document en het bewaren van ondertekende exemplaren blijven de verantwoordelijkheid van de eigenaar van de gegevens. Het gedeelde suitesjabloon is een Italiaans uitgangspunt dat je vóór gebruik moet aanvullen en controleren.
