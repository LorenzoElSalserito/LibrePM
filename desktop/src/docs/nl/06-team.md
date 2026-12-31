# Hoofdstuk 6: Team en samenwerking

Een **team** verbindt mensen en rollen met projecten. Virtuele leden vertegenwoordigen resources zonder account; rechten bepalen welke acties elk lid kan uitvoeren.

> **Echt samenwerken:** de andere LibrePM-gebruikers die je kunt vinden en toevoegen, zijn die in **dezelfde database**: andere profielen die op deze computer zijn gemaakt of, als je beheerder een gedeelde MariaDB-database heeft ingericht, collega's die dezelfde server gebruiken. Zie hoofdstuk 21.

---

## De pagina Team

Klik in de zijbalk op **"Team"** (de titel van de pagina is **"Teambeheer"**). Hier beheer je wie toegang heeft tot je projecten en met welke rol.

### De teamtabel
De hoofdweergave is een tabel met de leden van al je actieve projecten (één rij per combinatie van lid en project):

| Kolom | Wat ze toont |
|--------|---------------|
| **Lid** | Avatar (cirkel met initialen), weergavenaam en @gebruikersnaam |
| **Accounttype** | Label **"LibrePM"** (echte gebruiker) of label **"Lokaal"** (virtuele gebruiker) |
| **Project** | Bij welk project dit lidmaatschap hoort |
| **Rol** | Een label **"Eigenaar"** voor de eigenaar; voor alle anderen een keuzelijst met **Beheerder**, **Editor**, **Lezer** |
| **Systeemrol** | Een optionele keuzelijst (**"Geen"** of een systeemrol), niet beschikbaar voor de eigenaar |
| **Acties** |  **"Lid bewerken"** (alleen lokale gebruikers) en  **"Uit project verwijderen"** (niet beschikbaar voor de eigenaar) |

### Filteren op project
Gebruik de **projectkeuze** linksboven om alleen de leden van één project te tonen, of kies **"Alle projecten"** om iedereen te zien.

---

## Rollen en rechten

Elk projectlid heeft een **projectrol**:

| Rol | Wat het lid kan doen |
|------|------------------|
| **Eigenaar** (OWNER) | Alles. De persoon die het project heeft gemaakt; deze rol kan niet worden gewijzigd en de eigenaar kan niet worden verwijderd. Alleen de eigenaar kan leden **toevoegen** of **verwijderen**. |
| **Beheerder** (ADMIN) | Alle rechten op de inhoud van het project, en kan de **rollen** van andere leden **wijzigen**. |
| **Editor** (EDITOR) | Kan de inhoud van het project lezen en wijzigen (taken, notities, berichten...). Dit is de standaardrol voor nieuwe leden. |
| **Lezer** (VIEWER) | Alleen-lezentoegang: ziet de inhoud maar kan die niet wijzigen of schrijven. |

### Een rol wijzigen
Kies in de kolom **Rol** de nieuwe waarde in de keuzelijst. De wijziging gaat direct in (er verschijnt de melding "Rol bijgewerkt"). Alleen de **Eigenaar** of een **Beheerder** van het project kan rollen wijzigen: voor ieder ander wordt de bewerking met een foutmelding geweigerd.

### Systeemrol (optioneel)
De kolom **Systeemrol** koppelt een lid aan een catalogusrol (bijvoorbeeld **Financieel beheerder** of **Planner**). Als die is ingesteld, krijgen leden die geen Eigenaar of Beheerder zijn hun rechten uit die rol in plaats van uit hun projectrol. Laat **"Geen"** staan om gewoon de projectrol te gebruiken. Rollen die met LibrePM worden meegeleverd, kunnen niet worden gewijzigd of verwijderd.

### Het rechtenrapport
Onder de teamtabel toont de sectie **Rollen en rechten** wat een projectrol, een catalogusrol of één lid van het gekozen project kan doen: per gebied (taken, notities, budgetten, Gantt...) staat er of lezen en bewerken zijn toegestaan. Taken, notities en tijdregistraties hebben geen eigen leesrecht: wie het project kan lezen, leest ze ook. Voor een lid toont het de werkelijke rechten, dezelfde die LibrePM bij het opslaan toepast. **CSV exporteren** downloadt de volledige tabel van alle rollen om in een spreadsheet te openen; **Afdrukken** drukt alleen het rapport af.

Wie de rol **Lezer** heeft, ziet de taken maar niet de opdrachten die ze wijzigen: in de Planner en op het Kanban-bord ontbreken de knop voor een nieuwe taak, het slepen en het actiemenu, en een melding zegt dat de toegang alleen-lezen is.

Als je rol een onderdeel van het project niet omvat (bijvoorbeeld Financiën of Subsidies), zegt de pagina dat. Als je een project met je rol niet kunt openen, staat dat op zijn kaart op de pagina **Projecten**.

---

## Teamleden toevoegen

Klik rechtsboven op de knop **"+ Nieuw lid"**. Het venster **"Lid aan team toevoegen"** opent:

### 1. Een project selecteren
Kies eerst in **"Project \*"** aan welk project je het lid wilt toevoegen (verplicht).

### 2. Het soort lid kiezen
Met een schakelaar kies je tussen twee modi:

#### LibrePM-gebruiker koppelen (vriend)
Gebruik deze modus om iemand toe te voegen die al bestaat:
*   De keuzelijst **"Contact selecteren \*"** toont twee groepen: **"Contacten"** (je gekoppelde LibrePM-contacten) en **"Virtuele leden"** (lokale gebruikers die je al hebt gemaakt).
*   Mensen die al lid zijn van het geselecteerde project, zijn uitgeschakeld.
*   Klik op **"Aan team toevoegen"**. Het lid wordt toegevoegd met de rol **Editor**; je kunt die meteen in de tabel wijzigen.

> **Opmerking:** een echte LibrePM-gebruiker moet eerst een van je **Contacten** zijn (zie hieronder). Als je nog geen connecties hebt, meldt het venster dat.

#### Lokale gebruiker maken (virtueel)
Gebruik deze modus voor een **plaatsvervangend lid**: iemand die LibrePM niet gebruikt maar wel in het project moet verschijnen:
*   Vul een **"Weergavenaam \*"** in (bijv. "John Doe (Extern)").
*   Vul een **"Gebruikersnaam-ID \*"** in (bijv. "john.doe.ext"); die moet uniek zijn in het systeem.
*   Klik op **"Lokaal maken"**. De gebruiker wordt gemaakt en als **Editor** aan het project toegevoegd.

Lokale gebruikers kunnen niet inloggen. Ze zijn handig voor:
*   Externe belanghebbenden of leveranciers die de app niet gebruiken.
*   Taken toewijzen aan mensen die nog niet op LibrePM zitten.
*   Resources plannen en toewijzen voordat het team volledig is samengesteld.

> **Rechten:** alleen de **Eigenaar** van het project kan leden toevoegen.

### De soorten begrijpen
Het **rechterpaneel** van de pagina ("Ledenbeheer") legt het verschil uit:
*   **LibrePM** (**Echte gebruiker**): een van je LibrePM-contacten met een eigen account.
*   **Lokaal** (**Virtuele gebruiker**): een plaatsvervanger zonder login, gebruikt om taken aan externe resources toe te wijzen.

---

## Een lokale gebruiker bewerken

Bij lokale gebruikers opent de knop  **"Lid bewerken"** een venster waarin je:
*   De **"Weergavenaam \*"** en de **"Gebruikersnaam-ID \*"** kunt wijzigen.
*   De **Projecten** waartoe de gebruiker behoort kunt aan- of uitvinken (nieuw aangevinkte projecten voegen hem of haar toe als Editor, uitgevinkte verwijderen hem of haar).

Klik op **"Wijzigingen opslaan"** om te bevestigen.

---

## Leden verwijderen
Zo verwijder je een lid uit een project:
1. Zoek het lid in de tabel.
2. Klik op het **prullenbakpictogram** in de kolom Acties.
3. Bevestig het verwijderen.

> **Opmerking:** alleen de **Eigenaar** kan leden verwijderen, en de Eigenaar zelf kan niet worden verwijderd.

---

## Externe medewerkers

Onder de ledentabel staat de sectie **"Externe medewerkers"**: een register van externe personen (consultants, beoordelaars, partners) die aan het werk bijdragen zonder projectlid te zijn.

1. Klik op **"+ Extern toevoegen"**.
2. Vul **"Weergavenaam \*"**, **E-mail** en **Organisatie** in.
3. Kies eventueel een **Systeemrol**.
4. Kies het **Bereik**: **Project**, **Deliverable** of **Beoordeling**, en de **Gekoppelde entiteit** (bij het bereik Project een project of **"Alle"**; bij de andere de ID van het item).
5. Klik op **"Extern toevoegen"**.

De tabel toont Naam, E-mail, Organisatie, Systeemrol en Bereik. De knop **"Toegang intrekken"** verwijdert de medewerker uit het register (met bevestiging).

> **Opmerking:** externe medewerkers zijn een informatief register: ze krijgen geen account en geen toegang tot de app.

---

## Contacten: je professionele netwerk

Ga in de zijbalk naar de pagina **"Contacten"**. Hier beheer je je netwerk van LibrePM-gebruikers en je virtuele leden.

### Linkerkolom: je netwerk

#### Inkomende verzoeken
Als iemand je een contactverzoek heeft gestuurd, zie je de kaart **"Inkomende verzoeken"** met:
*   De naam en gebruikersnaam van de persoon.
*   De knop **"Accepteren"**: voeg de persoon toe aan je netwerk.
*   De knop **"Weigeren"**: wijs het verzoek af.

Nieuwe verzoeken en geaccepteerde connecties komen ook als meldingen in de bel binnen (hoofdstuk 1).

#### Je contacten
Een lijst met je gekoppelde contacten, elk met avatar, weergavenaam en gebruikersnaam, en een knop **"Verwijderen"** (rood persoonspictogram) om de connectie te verbreken.

#### Virtuele leden
De kaart **"Virtuele leden"** toont de lokale gebruikers die je hebt gemaakt (label **"Virtueel"**):
*    **Bewerken**: weergavenaam en gebruikersnaam wijzigen.
*    **Verwijderen**: het virtuele lid verwijderen (met bevestiging).
*   Onderaan de kaart kun je een nieuw virtueel lid maken door **Weergavenaam** en **Gebruikersnaam** in te vullen en op **"Maken"** te klikken. Als je actieve projecten hebt, opent meteen het venster **"Aan projecten toewijzen"**: vink de projecten aan en klik op **"Toewijzen"** (het lid wordt toegevoegd als Editor), of klik op **"Overslaan"**.

### Rechterkolom: zoeken en verbinden

#### Contacten zoeken
*   Typ minstens 2 tekens van een **gebruikersnaam, naam of e-mailadres** in het veld **"Gebruikersnaam of e-mail..."**.
*   Klik op **"Zoeken..."** (of druk op Enter).
*   Klik in de resultaten (zonder jezelf, bestaande contacten en openstaande verzoeken) op **"Verzoek sturen"** om een verzoek te versturen.

#### Verzonden verzoeken
Onder de resultaten zie je je openstaande **"Verzonden verzoeken"** ("Aan: naam") met een label **"In behandeling"**.

---

## Volgend hoofdstuk

Zie hoofdstuk 7: **Agenda**.


## Privacyverklaring

Kies, voordat je persoonsgegevens opent in Team, Contacten of Belanghebbenden, **Persoonsgegevens openen**, lees de verklaring en vink het verplichte bevestigingsvakje aan. Vooraf worden er geen gegevens getoond. Escape, klikken buiten het venster en navigatiesneltoetsen sluiten de verklaring niet; bevestiging is vereist om verder te gaan.

De bevestiging geldt voor het profiel van de eigenaar van de gegevens op dit apparaat en legt een ISO-datum vast. Een ander profiel bevestigt afzonderlijk. **Privacyverklaring** in elk register opent de verklaring opnieuw en biedt het ODT-sjabloon aan. De app verstrekt geen verklaringen aan mensen en verzamelt hun handtekeningen niet voor je.
