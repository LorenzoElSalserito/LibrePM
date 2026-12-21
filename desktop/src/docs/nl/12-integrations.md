# Hoofdstuk 12: Import, export en integraties

De pagina **Integraties**, met de titel **Integraties en gegevens**, beheert agendafeeds, coderepository’s, import, export en koppelingsprofielen.

De knop **Vernieuwen** in de kop laadt de koppelprofielen opnieuw.

---

## Externe agenda (iCal)

LibrePM maakt een persoonlijke **iCal-feed** (ICS-standaard): een link die een agenda-app, zoals Microsoft Outlook of Apple Agenda, leest om je taken en de mijlpalen van je projecten te tonen.

De kaart **"Externe agenda (iCal)"** is dezelfde als in **Instellingen** (Hoofdstuk 13): wat je hier wijzigt, geldt daar ook.
*   Het alleen-lezen veld met de link en de knop **Kopiëren**.
*   **Token opnieuw genereren**: maakt na bevestiging een nieuwe link. De vorige link werkt meteen niet meer en moet worden vervangen in elke agenda waar je hem hebt toegevoegd.
*   **Feed uitschakelen**: zet de feed na bevestiging uit. Geen enkele link werkt tot je **Inschakelen met een nieuwe link** kiest.

---

## Uitgaande webhooks

In de kaart **Uitgaande webhooks** kies je een programma dat moet horen wat er in je projecten gebeurt: een teamchat, een spreadsheet, een script. Voor elke bestemming geef je een naam, het adres en de gebeurtenissen op: project aangemaakt, taak gemaakt, taak voltooid, opleverpunt afgerond, subsidierapportage ingediend. Alleen gebeurtenissen van projecten die je profiel kan lezen worden verstuurd.

*   Openbare adressen moeten `https://` gebruiken. Een adres op deze computer of in het privénetwerk wordt alleen aanvaard als je **Deze computer en het privénetwerk toestaan** aanvinkt.
*   Als je de bestemming toevoegt, toont LibrePM het **ondertekeningsgeheim** **maar één keer**: kopieer het naar het ontvangende programma.
*   Elk verzoek heeft de header `X-LibrePM-Signature`: `sha256=` gevolgd door de HMAC-SHA256, berekend met het geheim, van de waarde van `X-LibrePM-Timestamp`, een punt en de inhoud van het verzoek. Het programma berekent de handtekening opnieuw en negeert verzoeken die niet overeenkomen. De header `X-LibrePM-Event` zegt om welke gebeurtenis het gaat.
*   Alleen de code, de naam en de status van het project en de taak gaan mee, nooit beschrijvingen, personen of bedragen.
*   **Test versturen** controleert de bestemming meteen. Onder **Laatste leveringen** zie je hoe elke levering ging: een mislukte wordt vanzelf opnieuw geprobeerd, met een wachttijd van een minuut tot zes uur, en stopt na tien pogingen. **Nu opnieuw proberen** verstuurt haar meteen opnieuw.

---

## Coderepository’s

De kaart **Coderepository’s** koppelt het geselecteerde project aan een Git-map op deze computer, een GitHub-repository of een GitLab-project. Je hebt het recht nodig om het project te wijzigen; wie het project leest, ziet de lijst en de code die aan taken is gekoppeld.

### Een repository koppelen

1. Druk op **Repository toevoegen** en kies **Lokale map**, **GitHub** of **GitLab**.
2. Geef voor een lokale map het pad op of druk op **Kiezen…**: LibrePM leest de map alleen, met het op de computer geïnstalleerde commando `git`, en wijzigt hem nooit. Bij een serverinstallatie kunnen alleen de mappen worden gekoppeld die de beheerder toestaat.
3. Schrijf voor GitHub `eigenaar/repository`, voor GitLab het adres van de instantie (https) en `groep/project`. Het **toegangstoken** is optioneel en nodig voor privérepository’s: het wordt versleuteld bewaard en nooit meer getoond.

### Een taak in de code noemen

Elke taak heeft een registernummer. Schrijf `#12`, `LP#12` of `LP-12` in een commitbericht, in de titel of beschrijving van een mergeverzoek, of gebruik de branch die LibrePM voorstelt: het tabblad **Ontwikkeling** van de taak toont de **branchnaam** (bijvoorbeeld `lp-12-de-zaal-klaarmaken`) om te kopiëren. **Analyseren** leest de nieuwste commits en branches van een lokale map; **Bijwerken** vraagt GitHub of GitLab om de nieuwste mergeverzoeken. Elke nieuwe koppeling verschijnt in de **Geschiedenis** van de taak.

### Ondertekende webhooks

Bij een installatie die GitHub of GitLab kan bereiken, kun je **Webhooks ontvangen** inschakelen. LibrePM toont één keer het adres en het geheim om in de webhookinstellingen van de repository te kopiëren; elke aanroep moet met dat geheim zijn ondertekend, anders wordt hij geweigerd. Ben je het geheim kwijt, maak dan een nieuw bij het bewerken van de repository. Tokens en geheimen hebben de systeemsleutelhanger nodig.

### Als een verzoek wordt samengevoegd

Wordt een gekoppeld mergeverzoek samengevoegd, dan legt de geschiedenis van de taak dat vast en krijgt wie de taak draagt een melding **Code**: het tabblad **Ontwikkeling** biedt **Markeren als voltooid** aan. De status verandert nooit vanzelf.

## Gegevens exporteren

De kaart **"Gegevens importeren / exporteren"** heeft twee groepen knoppen. In de desktop-app opent elke knop het systeemvenster om het bestand te kiezen; terwijl de bewerking loopt, wordt een voortgangsindicator getoond, gevolgd door een melding met het resultaat en het pad van het bestand.

### Werkruimte (JSON) → JSON exporteren
De knop **"JSON exporteren"** (blauw) slaat een bestand `LibrePM-export-….json` op met **alle projecten van het huidige profiel**, inclusief taken, subtaken, status, prioriteit, datums, tags en checklists. Dit werkt zowel met de lokale database als met een **gedeelde database** (MariaDB). Dezelfde export is beschikbaar in het profielmenu, **"Gegevens exporteren (JSON)"**.

### Projecttaken (CSV) → CSV exporteren (project)
De knop **"CSV exporteren (project)"** (grijs, spreadsheetpictogram) exporteert de taken van het **huidig project** naar een CSV-bestand dat je kunt openen in Excel, LibreOffice of Google Sheets.
*   De knop is **uitgeschakeld** als er geen project is geselecteerd.
*   Beschrijvingen van meerdere regels worden tussen aanhalingstekens gezet, zodat het bestand zonder verlies opnieuw kan worden geïmporteerd.

---

## Gegevens importeren

### JSON importeren
De knop **"JSON importeren"** opent een bestand dat met **"JSON exporteren"** is gemaakt en **voegt** de projecten erin **toe** als **nieuwe projecten** van het huidige profiel (met hun taken, subtaken, tags en checklists). Bestaande gegevens worden **niet gewijzigd of verwijderd**: als je hetzelfde bestand twee keer importeert, ontstaan twee kopieën. Als het bestand ongeldig is, wordt er niets geïmporteerd. Na afloop wordt de pagina opnieuw geladen om de nieuwe projecten te tonen.
*   Tags worden hergebruikt als je er al een met dezelfde naam hebt. Als de naam al door **een ander profiel** wordt gebruikt, wordt de tag niet toegepast en krijg je een waarschuwing.
*   Een **versleutelde back-up** (`.enc.json`) kan hier niet worden geïmporteerd: gebruik **"Versleutelde back-up importeren"** in Instellingen (hoofdstuk 13).

### CSV importeren (project)
De knop **"CSV importeren (project)"** voegt de taken uit een CSV-bestand, bijvoorbeeld een bestand dat met **"CSV exporteren (project)"** is gemaakt, toe aan het **huidig project**. Herkende kolommen: `title` (verplicht), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Rijen zonder titel worden overgeslagen en gemeld.

---

### Gebruikers uit een ODS- of XLSX-blad

De kaart **Gebruikers uit een spreadsheet** maakt in één keer de profielen aan van de leden van een vereniging of een werkgroep. ODS is het hoofdformaat en opent in LibreOffice; XLSX is het alternatief voor andere programma’s; ook een CSV met dezelfde kolommen wordt geaccepteerd. De knoppen **CSV importeren** en **JSON importeren** van de kaart «Gegevens importeren / exporteren» laden dit gebruikersformaat niet: gebruik deze kaart.

1. Download het **ODS-sjabloon** of het **XLSX-sjabloon**.
2. Vul in het blad **members** vanaf de derde rij één persoon per rij in. Rij één bevat de veldnamen, rij twee leesbare labels die niet worden geïmporteerd. Het blad **examples** bevat verzonnen voorbeelden en wordt nooit geïmporteerd; **instructions** bevat de instructies en het veldenoverzicht (voorlopig alleen in het Italiaans).
3. **Upload het ingevulde bestand**: LibrePM leest het zonder iets op te slaan en toont elke rij met haar problemen. Je kunt waarden in de tabel corrigeren, een rij weglaten of alleen de te corrigeren rijen tonen; druk na een wijziging op **Rijen opnieuw controleren**.
4. Als alle rijen kloppen, maakt de knop **Importeren** alle profielen samen aan. Is een rij intussen niet meer geldig, bijvoorbeeld omdat een gebruikersnaam net is genomen, dan wordt geen enkel profiel aangemaakt en worden de te corrigeren rijen aangegeven.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Voorbeeldlid 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Voorbeeldvrijwilliger 02 | | SI | PLACEHOLDER |

De voorbeelden zijn verzonnen. `username` vraagt 3 tot 50 tekens zonder spaties; `displayName` hoogstens 100; het e-mailadres is optioneel, hoogstens 100. `active` accepteert SI of NO (leeg betekent SI). `PLACEHOLDER` maakt een plaatshouder zonder inloggegevens die aan teams kan worden toegewezen; `UTENTE_DA_ATTIVARE` maakt een profiel dat pas kan inloggen na activering. Activering is nog niet beschikbaar in de app. Zet nooit wachtwoorden, tokens of herstelcodes in het bestand. Gebruikersnamen en e-mailadressen die al in gebruik zijn worden gemeld: de import werkt bestaande profielen niet bij en voegt ze niet samen.

### Taken uit OpenProject of Jira

De kaart **Uit OpenProject of Jira** brengt de werkpakketten die uit OpenProject zijn geëxporteerd of de issues die uit Jira zijn geëxporteerd naar het geselecteerde project, als CSV of XLSX. De bron wordt herkend aan de kolomkoppen. Je hebt toestemming nodig om de taken van het project te wijzigen.

*   Het uploaden is een **proef zonder schrijven**: voor elke rij zie je type, status, prioriteit, datums, geschatte uren, toegewezen persoon en bovenliggende taak, met de waarschuwingen (onbekende status of onbekend type, ongeldige datum, toegewezen persoon die geen projectlid is, ontbrekende bovenliggende taak).
*   Rijen zonder titel of met een herhaalde identificatie worden overgeslagen; bovenliggende taken worden vóór hun subtaken aangemaakt en een kring tussen bovenliggende taken wordt doorbroken.
*   **Importeren** maakt alle taken samen aan; hetzelfde verzoek opnieuw sturen maakt ze niet dubbel aan.

### Wikipagina’s uit Markdown

De kaart **Wikipagina’s uit Markdown** brengt één `.md`-bestand of een `.zip`-archief met mappen en Markdown-bestanden naar de projectwiki. Je hebt toestemming nodig om de kennis van het project te wijzigen.

*   Mappen worden de paginaboom; de `README.md` of `index.md` van een map is de pagina van de map; de eerste kop `#` geeft de pagina haar naam.
*   Bestanden die geen Markdown zijn, verborgen bestanden, bestanden die niet in UTF-8 zijn, bestanden boven 1 MB en paden die het archief verlaten worden weggelaten en gemeld.
*   Ook hier schrijft het uploaden niets; **Importeren** maakt alle pagina’s samen aan. Koppelingen tussen Markdown-bestanden blijven zoals ze zijn en worden niet herschreven.

### Werkruimtepakket

De kaart **Werkruimtepakket** bewaart alle projecten van het profiel in een bestand `LibrePM-workspace-….zip` met de gegevens (`workspace.json`) en een controlelijst (`manifest.json`): formaat, versie van LibrePM, aantal projecten en taken en de SHA-256-vingerafdruk van elk bestand.

*   **Pakket exporteren** downloadt het bestand.
*   **Pakket importeren** controleert het volledig voordat er iets wordt geschreven. Ontbreekt de controlelijst, is een bestand na de export gewijzigd, zijn er bestanden bij gekomen of weggevallen of kloppen de aantallen niet, dan wordt het pakket geweigerd en verandert er niets. Is het geldig, dan worden de projecten als nieuwe toegevoegd, zoals bij **JSON importeren**. Hetzelfde verzoek opnieuw sturen, bijvoorbeeld na een netwerkonderbreking, importeert het pakket geen tweede keer.

Aan het eind leest LibrePM opnieuw wat het heeft opgeslagen en vergelijkt dat met het bestand; dezelfde vergelijking volgt op **JSON importeren**. Verschillen verschijnen in het hieronder beschreven vak.

### Begeleid herstel na een import: alleen als terugvaloptie

Begeleid herstel is **alleen een terugvaloptie** voor wanneer de vergelijking na een import verschillen vindt tussen het bestand en de opgeslagen gegevens: bijvoorbeeld een naam die is ingekort omdat die te lang was, of een tag die niet is toegepast omdat een ander profiel de naam al gebruikt. Het bestand blijft zoals het is. Alleen wisselen tussen SQLite en MariaDB is geen migratie en start dit herstel niet.

In het vak **Te controleren na het importeren** verschijnen de verschillen **één voor één**:

1. LibrePM toont de waarde **in het bestand** en de waarde die **nu is opgeslagen**, met het veld al ingevuld met de waarde uit het bestand.
2. Corrigeer de waarde (de teller toont het maximale aantal tekens) en druk op **Bevestigen en opnieuw controleren**. De correctie geldt alleen als niemand de waarde intussen heeft gewijzigd; daarna leest LibrePM haar opnieuw en sluit het verschil alleen als de nieuwe controle slaagt.
3. **Later** gaat naar het volgende verschil en laat het huidige open: overslaan is geen oplossing. Open verschillen blijven in het vak staan, ook de volgende keer dat de pagina opent.

Geen enkel ander veld wordt overschreven. Wordt het project of de taak verwijderd, dan sluit het verschil vanzelf. Andere herstelgevallen, zoals een gebruiker die na een databasemigratie ontbreekt, een verloren projectlidmaatschap of een e-mailadres dat al door een ander profiel wordt gebruikt, zijn nog niet beschikbaar.

---

## Koppelingsprofielen voor import

De laatste kaart, **"Koppelingsprofielen voor import"**, toont de opgeslagen profielen voor kolomkoppeling bij CSV-import, met **Naam**, **Entiteitstype** en aanmaakdatum (**Gemaakt**). Je kunt een profiel verwijderen met het prullenbakpictogram (na bevestiging).

Als er geen profielen zijn, zie je *"Nog geen koppelingsprofielen opgeslagen."* De app biedt op dit moment geen manier om vanaf deze pagina nieuwe profielen te maken.

---

## Ook beschikbaar in Instellingen

De agendafeed, de export/import van het databasebestand (.db) en de **versleutelde back-up** (export en import) staan in **Instellingen → Back-up en synchronisatie** (hoofdstuk 13). Zie hoofdstuk 21 als je een **gedeelde database** (MariaDB) gebruikt.

---

## Volgend hoofdstuk

Zie hoofdstuk 13: **Instellingen en voorkeuren**.
