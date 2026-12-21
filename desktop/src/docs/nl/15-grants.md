# Hoofdstuk 15: Subsidies en belanghebbenden

De pagina's **Subsidies** en **Belanghebbenden** behandelen financiering, vereisten, verplichtingen en de mensen die bij een project betrokken zijn.

Net als de pagina Financiën werken beide met het **actieve project** (gekozen met de projectkiezer in Planner, Kanban, Gantt of Charter, of door een project te openen vanuit **Projecten**). Zonder projecten tonen ze *"Selecteer een project"*.

Wie wat mag wijzigen hangt af van de rol in het project: wie alleen meekijkt, leest alles, terwijl velden, formulieren om toe te voegen en verwijderknoppen alleen verschijnen voor wie subsidies of belanghebbenden mag wijzigen. Elke verwijdering vraagt eerst om bevestiging. Als de server een waarde weigert (een verkeerd datumbereik, een onbekende valuta, een negatief bedrag), springt het veld terug naar de opgeslagen waarde en een melding legt uit waarom.

---

## De pagina Subsidies

Bovenaan vind je drie tabbladen: **Oproepen**, **Verplichtingen** en **Rapportage**.

### Oproepen

Links staat de lijst **Subsidieoproepen**: elke oproep toont titel, status, financier en deadline. Om er een toe te voegen typ je de titel in het veld boven de lijst en klik je op **Toevoegen**. Kies een oproep om rechts de gegevens te openen.

#### Gegevens van de oproep

Het formulier **Gegevens van de oproep** bevat:

*   **Titel** (verplicht) en **Status**: Geïdentificeerd, In beoordeling, In voorbereiding, Ingediend, Toegekend, Afgewezen, Gesloten.
*   **Financier** en **Code van de oproep bij de financier**.
*   **Deadline**, en de **Startdatum** en **Einddatum** van de gefinancierde activiteit.
*   **Beschikbaar budget**, **Toegekend bedrag** en **Cofinanciering**, met de **Valuta**.
*   **Pagina van de oproep**, **Beschrijving** en **Notities**.

Wijzig de velden die je nodig hebt en klik dan op **Wijzigingen opslaan**; **Wijzigingen ongedaan maken** zet de opgeslagen waarden terug. Een leeggemaakte datum of een leeggemaakt bedrag wordt verwijderd. Het einde kan niet vóór het begin liggen.

**Verwijderen**, rechtsboven in de gegevens, haalt de oproep weg samen met de vereisten en inzendingen, na bevestiging.

#### Subsidiabiliteit

De lijst **Subsidiabiliteit** somt op wat de oproep vraagt. Voeg een vereiste toe met **Nieuwe vereiste**; bij elke vereiste kun je:

*   haar aanvinken als eraan is voldaan;
*   tekst en type wijzigen (Subsidiabiliteit, Document, Budget, Partner, Technisch);
*   haar als **Verplicht** of optioneel markeren;
*   het **Bewijsstuk** noteren dat het aantoont (een document, een verwijzing);
*   haar verwijderen.

Het label naast de titel geeft het oordeel: **Subsidiabel** als aan alle verplichte eisen is voldaan, anders hoeveel verplichte eisen nog ontbreken. Optionele vereisten blokkeren een inzending nooit.

#### Inzendingen

Een inzending begint als **concept**: schrijf een notitie in **Notities voor een nieuw concept** en klik op **Nieuw concept**. Een concept kun je verwijderen, of verzenden met **Verzenden** zodra de oproep subsidiabel is. Het verzenden legt vast wie het verzond en wanneer, en zet de oproep op *Ingediend* als die nog werd geïdentificeerd, beoordeeld of voorbereid.

Een verzonden inzending blijft bewaard: je kunt haar alleen **intrekken**, na bevestiging, en een ingetrokken inzending verandert niet meer.

#### Project van de oproep

Als een oproep **Toegekend** is, verschijnt het paneel **Project van de oproep**. Vul de **Projectnaam** in en kies eventueel een **Sjabloon**, en klik dan op **Project starten**. Het nieuwe project krijgt:

*   de oproep, al toegekend, met haar vereisten;
*   het toegekende bedrag als subsidie in de financiering, en de cofinanciering als die er is.

Een oproep start maar één project: daarna toont het paneel **Project openen**, dat naar het dashboard van dat project leidt. Opnieuw starten, ook vanaf een ander apparaat, opent hetzelfde project in plaats van een tweede te maken.

Als de oproep uit AssociaGo komt, noemt een notitie onder de titel de aanvraag waaruit ze komt.

### Verplichtingen

Hier leg je vast wat het project aan zijn financiers verschuldigd is: rapporten, publiciteit, controles. Typ een titel in **Nieuwe verplichting**, kies een **Deadline** als die er is en klik op **Toevoegen**. In de tabel kun je wijzigen:

*   **Titel** en **Type**: Contractueel, Subsidie, Wettelijk, Rapportage.
*   **Deadline**: leegmaken verwijdert de deadline.
*   **Dagen vooraf herinneren**: hoeveel dagen vooraf de herinnering komt (van 0 tot 365).
*   **Verantwoordelijke**: iemand van het project; als niemand gekozen is, staat de **Projecteigenaar** ervoor in.
*   **Status**: In behandeling, Bezig, Voltooid.

Een verplichting waarvan de deadline voorbij is en die niet voltooid is, toont vanzelf het label **Te laat**: je zet het niet met de hand.

#### Herinneringen

Vanaf het opgegeven aantal dagen vóór de deadline krijgt de verantwoordelijke (of de projecteigenaar) één keer per deadline een herinnering: een melding in de app, een systeemmelding als die aan staat in de meldingsvoorkeuren, en een item onder de bel. **Openen** in de bel brengt je rechtstreeks naar de verplichtingen van het project. Een gewijzigde deadline of gewijzigde herinneringsdagen zetten de herinnering opnieuw klaar.

### Rapportage

De tabel **Rapportageperioden** toont de perioden waarover je rapporteert. Vul **Nieuwe periode**, **Van**, **Tot** en, als je die kent, **Rapport in te dienen** in en klik op **Toevoegen**. Elk veld van een periode blijft wijzigbaar in de rij: naam, datums, indiendatum van het rapport (die leeggemaakt kan worden) en **Status**: Aanstaand, Open, Ingediend, Geaccepteerd.

---

## De pagina Belanghebbenden

Bovenaan vind je vier tabbladen: **Belanghebbendenkaart**, **Sponsors**, **Donateurs** en **Partners**. Velden worden opgeslagen als je ze verlaat, lijsten en vakjes zodra je ze wijzigt.

### Belanghebbendenkaart

#### De matrix

De **Invloed-/belangmatrix** is een tabel: de rijen zijn invloedsniveaus (Kritiek, Hoog, Gemiddeld, Laag), de kolommen belangniveaus (Laag, Gemiddeld, Hoog). Elke cel noemt de belanghebbenden die erin staan bij naam. Een naam kiezen, met de muis of met Tab en Enter, brengt je naar de rij van die persoon in het register.

De kleuren van de cellen volgen de vier gebruikelijke aanpakken, genoemd in de legenda onder de matrix en in de kolom **Aanpak** van het register:

*   **Nauw betrekken**: hoge of kritieke invloed, groot belang.
*   **Tevreden houden**: hoge of kritieke invloed, kleiner belang.
*   **Geïnformeerd houden**: kleinere invloed, groot belang.
*   **Monitoren**: alle anderen.

#### Het register

Typ een naam in **Nieuwe belanghebbende** en klik op **Toevoegen**. Kolommen: **Naam**, **Organisatie**, **Rol**, **Invloed**, **Belang**, **Aanpak** en **Kanaal** (E-mail, Telefoon, Vergadering, Portaal). Een andere invloed of een ander belang verplaatst de persoon in de matrix. De pijl aan het eind van de rij opent de **Betrokkenheidsstrategie** en de **Notities**.

### Sponsors

Typ een naam in **Nieuwe sponsor** en klik op **Toevoegen**. Elke sponsor heeft een kaart met **Naam**, **Type** (Bedrijf, Particulier, Stichting, Overheid, Overig), **Organisatie**, **Contactpersoon**, **E-mail** en **Notities**.

Onder **Toezeggingen** legt **Toezegging toevoegen** vast wat de sponsor heeft beloofd: **Beschrijving**, **Bedrag**, **Valuta**, **Status** (Voorgesteld, Overeengekomen, Actief, Voltooid, Ingetrokken) en **Datum van overeenkomst**. Een sponsor verwijderen verwijdert ook zijn toezeggingen.

### Donateurs

Typ een naam in **Nieuwe donateur** en klik op **Toevoegen**. Elke donateur heeft een kaart met **Naam**, **Type**, **Organisatie**, **Telefoon**, **E-mail** en **Notities**.

Onder **Donaties** legt **Donatie toevoegen** een gift vast: **Datum**, **Bedrag**, **Valuta**, **Geoormerkt** voor geld met een vaste bestemming, de **Beperking** zelf en **Notities**. Een donateur verwijderen verwijdert ook zijn donaties.

#### Steungevers die met andere projecten gedeeld worden

Een sponsor of donateur die door een ander project is geregistreerd, maar via een toezegging of een donatie aan dit project verbonden is, verschijnt met een notitie: zijn kaart is hier alleen leesbaar, terwijl zijn toezeggingen of donaties aan dit project wijzigbaar blijven. Verwijderen kan alleen vanuit het project dat hem registreerde, en alleen als hij in andere projecten niets meer heeft.

### Partners

De tabel **Partnerorganisaties** is voor consortiumprojecten. Typ een naam in **Nieuwe partner** en klik op **Toevoegen**. Kolommen: **Naam**, **Land**, **Rol** (Coördinator, Partner, Geassocieerde partner, Onderaannemer), **Contactpersoon**, **E-mail**, **Budgetaandeel** en **Notities**.

---

## Op het dashboard

Het paneel **Financieringsdekking** op het dashboard toont hoeveel van het budget de actieve financiering dekt, in de valuta van het budget, met het tekort dat overblijft. Financiering in andere valuta wordt niet omgerekend: het paneel zegt hoeveel bronnen het heeft weggelaten. **Financiering openen** brengt je naar het tabblad Financiering van de pagina Financiën. Het paneel verschijnt alleen voor wie het budget mag lezen.

## Bij het exporteren

Oproepen met hun vereisten en inzendingen, verplichtingen, rapportageperioden, belanghebbenden, partners, sponsors met hun toezeggingen en donateurs met hun donaties reizen mee met het project in de export van de werkruimte en komen terug met de import. Verplichtingen komen terug zonder verantwoordelijke en koppelingen, die bij de oorspronkelijke werkruimte horen.

---

## Volgend hoofdstuk

Zie hoofdstuk 16: **Wijzigingsbeheer en branches**.
