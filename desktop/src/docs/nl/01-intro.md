# Hoofdstuk 1: Introductie en inloggen

LibrePM beheert projecten, taken, documenten en planningsgegevens. Dit hoofdstuk behandelt het inloggen, de profielen en de navigatie.

Het desktopprofiel gebruikt standaard een lokale SQLite-database. Lokale functies hebben geen internettoegang nodig; een gedeelde database vereist toegang tot het geconfigureerde netwerk.

## Installeren en bijwerken

Download LibrePM alleen van de [officiële releasepagina](https://github.com/LorenzoElSalserito/LibrePM/releases). De pakketten voor Windows en macOS zijn nog niet digitaal ondertekend. Daarom waarschuwt het systeem de eerste keer dat je ze opent dat de uitgever onbekend is. Deze waarschuwing is normaal.

**Windows**
1. Open het bestand `librepm_v<version>.exe`.
2. Kies in **Windows heeft uw pc beschermd** de optie **Meer informatie**.
3. Kies **Toch uitvoeren** en voltooi de installatie.

**macOS**
1. Open het `.dmg`-bestand, sleep LibrePM naar **Apps** en open daarna de app.
2. Als macOS meldt dat de ontwikkelaar niet kan worden geverifieerd, sluit je de melding en open je **Systeeminstellingen › Privacy en beveiliging**.
3. Kies naast de melding over LibrePM **Toch openen** en bevestig met je wachtwoord.

Eén keer is genoeg; na een update kan de waarschuwing nog één keer verschijnen. Vanaf macOS 15 werkt rechtsklik › Open niet meer: gebruik **Toch openen**. Het `.dmg`-bestand is bedoeld voor Macs met Apple silicon (M1 of nieuwer); Macs met een Intel-processor worden niet ondersteund. Als macOS meldt dat de app "is beschadigd en kan niet worden geopend", open je **Terminal**, voer je `xattr -cr /Applications/LibrePM.app` uit en open je de app opnieuw.

**Linux**
- AppImage: maak het bestand uitvoerbaar (`chmod +x librepm_v<version>.AppImage`) en open het.
- Debian en Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora tot en met 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (het pakket is niet ondertekend, dus zonder deze optie stopt zypper om het te vragen). Vanaf Fedora 45 weigert het systeem een niet-ondertekend pakket: installeer LibrePM uit de [ondertekende pakketbron](https://lorenzoelsalserito.github.io/AppRelease/), die ook de updates levert.

**Bijwerken.** Installeer de nieuwe versie over de bestaande heen: je gegevens en instellingen blijven behouden.

## De applicatie starten

Open LibrePM via de geïnstalleerde snelkoppeling. De applicatie start haar Java-backend en wacht tot die beschikbaar is voordat de interface verschijnt. Voor de desktopconfiguratie hoeft geen aparte server te worden gestart. Als je de applicatie sluit, stopt ook de backend die zij heeft gestart.

Als het starten mislukt, lees dan de melding op het opstartscherm. **Configura database** opent het herstel vóór het inloggen: corrigeer host, poort en inloggegevens van MariaDB of kies SQLite. Test de verbinding en pas de keuze na bevestiging toe om de backend opnieuw te starten. Het systeemeigen opstartscherm gebruikt Italiaanse labels; **Riprova** probeert het starten opnieuw. Hoofdstuk 21 beschrijft de beheerconfiguratie van een gedeelde database.

> **Werk je in een team?** Een beheerder kan meerdere computers met dezelfde gedeelde database (MariaDB) verbinden, zodat jij en je collega's dezelfde projecten, notities en berichten zien. Alles wordt uitgelegd in hoofdstuk 21.

---

## Stap 1: Wie ben je? (Het profiel)

Iedereen die LibrePM gebruikt, heeft een **Profiel** dat met een wachtwoord is beveiligd.
Het profiel identificeert de gebruiker in de vastgelegde activiteiten en bewaart zijn of haar voorkeuren.

### Kies meteen je taal
Rechtsboven in het startscherm staat de taalknop, met een wereldbol en de code van de huidige taal (bijvoorbeeld **IT**). Klik erop om de lijst met talen te openen, elk onder de eigen naam, en kies er al vóór het inloggen een. Met het toetsenbord: Enter opent de lijst, de pijltoetsen verplaatsen de selectie, een letter springt naar de taal die met die letter begint, Esc sluit.

### Je profiel maken
Bij de eerste start zijn er nog geen profielen, dus LibrePM toont meteen het formulier **"Maak je profiel"**. (Als er al andere profielen zijn, klik je onder de lijst op **"Nieuw profiel maken"**.)

1. **Gebruikersnaam** *(verplicht)*: een unieke identificatie van minstens 3 tekens (bijv. "mario.rossi").
2. **Weergavenaam** *(verplicht)*: hoe je genoemd wilt worden (bijv. "Mario Rossi").
3. **E-mail** *(optioneel)*: als je een adres invult, moet het geldig zijn.
4. **Wachtwoord** *(verplicht)*: minstens 8 tekens, met minstens één hoofdletter, één kleine letter, één cijfer en één speciaal teken (bijv. `!@#`). Met de oogknop toon of verberg je wat je typt.
5. Vink eventueel **"Automatisch inloggen bij de volgende start"** aan.
6. Klik op **"Profiel maken en beginnen"**.

Als de gebruikersnaam al in gebruik is, meldt LibrePM dat onder het veld.

#### Kies je werkruimte (optioneel)
Direct na het maken verschijnt, als er meer dan één werkruimteprofiel beschikbaar is, het scherm **"Kies je werkruimte"**: klik op het profiel dat het best past bij hoe je werkt, of op **"Voorlopig overslaan"**. Je kunt het later wijzigen in **Instellingen** → **Werkruimteprofiel** (hoofdstuk 13).

 **Klaar!** Je bent binnen.

### Inloggen met een bestaand profiel
Als er al profielen zijn, zie je het scherm **"Selecteer een profiel"**:
1. Klik op de kaart van je profiel (het laatst gebruikte profiel heeft het label **"Laatst gebruikt"**).
2. Typ je **Wachtwoord** en klik op **"Inloggen"** (of druk op Enter). **"Annuleren"** sluit het vak.

### Wachtwoord vergeten?
1. Selecteer je profiel en klik op **"Wachtwoord vergeten?"**.
2. Typ in **"Gebruikersnaam bevestigen"** de gebruikersnaam van het profiel opnieuw (die moet overeenkomen).
3. Vul **"Nieuw wachtwoord"** en **"Nieuw wachtwoord bevestigen"** in (dezelfde regels als bij het maken van een profiel).
4. Klik op **"Wachtwoord opnieuw instellen"**: het wachtwoord wordt gewijzigd en je wordt direct ingelogd.

### Automatisch inloggen
Onder de lijst met profielen staat het selectievakje **"Automatisch inloggen met het laatst gebruikte profiel"**. Als het is aangevinkt wanneer je inlogt, logt LibrePM bij de volgende start zelf in met dat profiel, **zonder om het wachtwoord te vragen**: gebruik dit alleen op een persoonlijke computer. Automatisch inloggen wordt uitgeschakeld wanneer je **Profiel wisselen** of **Afsluiten** gebruikt.

### Een profiel verwijderen
Elke kaart heeft een **prullenbakpictogram** (**"Profiel verwijderen"**). Na je bevestiging wordt het profiel verwijderd: dit kan niet ongedaan worden gemaakt.

> **Aparte profielen:** maak meerdere profielen op dezelfde computer om werk en privéactiviteiten van elkaar te scheiden.

---

## Indeling van de interface

De interface is ingedeeld in vier gebieden.

### 1. De zijbalk (links)
Via de zijbalk open je de pagina's van de applicatie, ingedeeld in de groepen Overzicht, Projecten, Planning, Samenwerking, Governance, Hulpmiddelen en Help. De pagina's verschijnen in deze volgorde:
*   **Dashboard**: het overzicht van je werk (hoofdstuk 5).
*   **Inbox**: snel taken vastleggen die je later in projecten onderbrengt (hoofdstuk 3).
*   **Projecten**: lijst met projecten en toegang tot de bijbehorende gegevens (hoofdstuk 2).
*   **Projectopdracht**: managementdashboard met projectopdracht, OKR's, risico's, deliverables en basislijnen (hoofdstuk 8).
*   **Galerij**: kant-en-klare sjablonen om snel nieuwe projecten te starten (hoofdstuk 10).
*   **Planner**: takenlijst van het project (hoofdstuk 3).
*   **Gantt**: een tijdlijn met afhankelijkheden en mijlpalen (hoofdstuk 4).
*   **Kanban**: kaarten die je tussen kolommen verplaatst (hoofdstuk 3).
*   **Agenda**: een agendaweergave van je taken en afspraken (hoofdstuk 7).
*   **Resources**: werklast en inzet van mensen (hoofdstuk 9).
*   **Tijdregistratie**: timer en handmatige registratie van gewerkte tijd (hoofdstuk 20).
*   **Berichten**: de gedeelde gesprekken van het project (hoofdstuk 19).
*   **Notities**: Markdown-documenten die met de projectleden worden gedeeld (hoofdstuk 5).
*   **Team**: de leden van je projecten en hun rollen (hoofdstuk 6).
*   **Contacten**: je netwerk van andere LibrePM-gebruikers (hoofdstuk 6).
*   **Financiën**: budgetten, financiering en kosten (hoofdstuk 14).
*   **Subsidies**: subsidieoproepen en de bijbehorende verplichtingen (hoofdstuk 15).
*   **Belanghebbenden**: register en kaart van belanghebbenden (hoofdstuk 15).
*   **Wijzigingsbeheer**: wijzigingsverzoeken, branches en beslissingen (hoofdstuk 16).
*   **Portfolio**: programma's die meerdere projecten groeperen (hoofdstuk 17).
*   **Analyses**: grafieken en statistieken over je productiviteit (hoofdstuk 11).
*   **Integraties**: agendafeed, import en export van gegevens (hoofdstuk 12).
*   **Synchronisatieconflicten**: controle van eventuele synchronisatieconflicten (hoofdstuk 21).
*   **Instellingen**: weergave, beveiliging, back-up en voorkeuren (hoofdstuk 13).
*   **Handleidingen**: gebruikershandleiding in de taal van de interface.

Alle items zijn altijd zichtbaar, welk werkruimteprofiel je ook hebt gekozen. Je kunt de zijbalk **inklappen** met de pijlknop onderaan: dan blijven alleen de pictogrammen over (beweeg de muis over een pictogram om de naam te lezen).

> **Laatste pagina:** LibrePM onthoudt de laatste pagina die je hebt geopend en toont die opnieuw wanneer je de volgende keer inlogt.

### 2. De bovenbalk (bovenaan)
Links zie je de titel van de huidige pagina. Rechts staan:

*   **Pagina-acties**: knoppen die per pagina verschillen (bijv. "+ Nieuw project", zoekvelden, filters).
*   **Meldingenbel**: een rood label toont hoeveel ongelezen meldingen je hebt (het aantal wordt elke 30 seconden bijgewerkt). Klik op de bel om je **ongelezen** meldingen te zien, elk met de reden, een zin die zegt wie wat deed, en de datum en tijd:
    *   **Vermelding**: iemand noemde je met **@** en je gebruikersnaam in een notitie, een opmerking bij een taak of een wikipagina.
    *   **Toewijzing**, **Herinnering**, **Nieuw bestand**, **Nieuwe opmerking**, **Reviews en goedkeuringen**, **Contacten**: de overige meldingen van het teamwerk.
    *   **Gevolgd item**: iemand anders wijzigde een taak, wikipagina, document, budget of subsidieoproep die je volgt.
    *   **Je bent verantwoordelijk**: de uitgaven van een project waarvoor je verantwoordelijk bent hebben de waarschuwingsdrempel van het budget, of het hele plan, bereikt.
    *   **Openen** brengt je naar waar de melding over gaat, in het eigen project (voor bestanden: **Bestanden openen**). **Als gelezen markeren** en **Alles als gelezen markeren** halen haar uit de lijst; **Alle meldingen** opent het meldingencentrum.
*   **Meldingencentrum**: verzamelt al je meldingen, ook de gelezen, de nieuwste eerst. Je kunt filteren op **reden**, op **project** en op **alleen ongelezen**, meldingen weer als ongelezen markeren of ze verwijderen (na bevestiging). Meldingen van projecten die je niet meer mag lezen verschijnen niet.
*   **Volgen**: de knop met het oog bij taken, wikipagina’s, documenten, budgetten en subsidieoproepen. Wie een item volgt, krijgt een melding wanneer anderen het wijzigen, zolang die het mag lezen; het getal ernaast zegt hoeveel mensen het volgen.
*   **Vermelden**: opent in de editors van notities en wiki de lijst met mensen van het project en voegt **@gebruikersnaam** aan de tekst toe. Bij het opslaan krijgen alleen mensen die voor het eerst genoemd worden en die tekst mogen lezen een melding.
*   **Paneel ▸ / Paneel ◂**: toont of verbergt het informatiepaneel rechts.
*   **Profielmenu**: je initialen in een cirkel. Klik erop om een menu te openen met:
    *   Bovenaan je naam en gebruikersnaam.
    *   **Instellingen**: opent de pagina Instellingen.
    *   **Over LibrePM**: een venster met versie, website, copyright, licentie en de knop **"Donaties"**.
    *   **Gegevensmap openen**: toont in een melding het pad van de map waarin LibrePM je gegevens bewaart.
    *   **Gegevens exporteren (JSON)**: exporteert snel alle projecten van het profiel naar een JSON-bestand, net als **"JSON exporteren"** in Integraties (hoofdstuk 12). Gebruik Instellingen voor een volledige back-up van de database (hoofdstuk 13).
    *   **Profiel wisselen**: keert terug naar het scherm voor profielselectie (met bevestiging).
    *   **Afsluiten**: beëindigt de sessie (met bevestiging) en schakelt automatisch inloggen uit.

### 3. De werkruimte (in het midden)
Het hoofdgebied toont de geselecteerde pagina, zoals de projectkaarten of de lijst van de Planner.

### 4. Het rechterpaneel (rechterkant)
**LibrePM steunen** staat bovenaan het rechterpaneel en opent het interne steunvenster. De contextinformatie schuift onder de knop door zonder hem te bedekken. Als het paneel verborgen is, blijft de opdracht beschikbaar onderaan de linkerzijbalk.

Aan de rechterkant van het scherm staat een **informatiepaneel** dat zich aanpast aan de pagina waarop je bent. Het kan details over het geselecteerde item, statistieken en tips tonen. Onderaan staat of de database, de dienst en het netwerk beschikbaar zijn. In een smal venster begint het gesloten en opent het over de pagina.

Je kunt het op elk moment tonen of verbergen met de knop **"Paneel"** in de bovenbalk, of sluiten met **Esc**.

---

## Opdrachtenpalet

LibrePM heeft een **Opdrachtenpalet**: een snelle zoekbalk om je te verplaatsen en direct dingen te vinden.

### Zo open je het:
Druk op **Ctrl+K** (of **Cmd+K** op de Mac). Druk nogmaals op **Ctrl+K** of op **Esc** om het te sluiten.

### Wat je kunt doen:
*   **Met een leeg veld** zie je de **Acties** (**Nieuw project**, **Nieuwe vergadering** in het actieve project, **Tijd registreren**, **Gegevens exporteren**), de **recente** items die je vanuit het palet opende en **Naar …** voor elke pagina die je hebt, ook **Meldingen** (pagina’s van uitgeschakelde modules staan er niet bij).
*   **Tijdens het typen** filter je acties en pagina’s; de eerste actie wordt **Taak ‘tekst’ aanmaken**: met **Enter** ontstaat de taak in het actieve project en opent die in de Planner. Vanaf 2 tekens zoekt LibrePM ook in **taken, notities, wikipagina’s, documenten, vergaderingen, subsidieoproepen en stakeholders**, alleen waar je rol ze mag lezen; kies een resultaat om het in zijn project te openen.
*   Als de zoekopdracht taken vindt, verschijnen de eerste drie ook bij de acties als **Aan mij toewijzen: …**: kies het om de taak op te pakken (als je rol die mag wijzigen).
*   Gebruik de **pijltjes** om door de lijst te gaan en **Enter** om te kiezen; **Tab** wisselt tussen het veld en de resultatenlijst, **Esc** sluit en zet de focus terug waar die was.

---

## Sneltoetsen

| Sneltoets | Wat hij doet |
|----------|--------------|
| **Ctrl+K** | Opent/sluit het Opdrachtenpalet |
| **Ctrl+N** | Gaat naar de **Planner** |
| **Ctrl+Shift+N** | Gaat naar **Notities** |
| **Ctrl+L** | Vergrendelt de sessie: gaat direct terug naar de profielselectie (zonder bevestiging) en schakelt automatisch inloggen uit |
| **Esc** | Sluit het rechterpaneel, het Opdrachtenpalet of het geopende venster |

Gebruik op de Mac **Cmd** in plaats van **Ctrl**.

---

## Stap 4: Licht en donker (thema's)

LibrePM ondersteunt twee visuele thema's:
*   **Licht**: helder en overzichtelijk, ideaal om overdag te werken.
*   **Donker**: rustig voor de ogen, perfect voor late werksessies (dit is het standaardthema).

Je wisselt van thema in **Instellingen** → **Weergave** → **Thema**. Het voorbeeld is direct zichtbaar; vergeet niet op te slaan (hoofdstuk 13).

---

## Stap 5: Je taal

LibrePM is beschikbaar in het Italiaans, Engels, Duits, Spaans, Frans, Nederlands, Pools en Portugees. Kies de taal in **Instellingen** → **Weergave** → **Taal**; gebruik op het startscherm de taalknop rechtsboven.

> **Opmerking:** op de pagina **Handleidingen** kun je met een aparte keuzelijst de taal van de handleiding kiezen, los van de taal van de interface.

---

## LibrePM steunen

Bij de eerste keer openen na het inloggen in elke kalendermaand toont de app een verzoek om het project te steunen. Dit geldt ook bij automatisch inloggen en apart voor elk profiel op dit apparaat. Sluit het verzoek met **Verder werken**, de sluitknop, **Esc** of een klik buiten het venster. Er is geen instelling om toekomstige maandelijkse verzoeken uit te schakelen.

De knop **LibrePM steunen** in de zijbalk opent het venster op elk moment, ook als de navigatie is ingeklapt. Hoofdstuk 13 beschrijft de bedragen en de betaalmethode. Bijdragen zijn vrijwillig en worden bevestigd op PayPal; de app start geen automatische betalingen.

## Volgend hoofdstuk

Zie hoofdstuk 2: **Projecten**.
