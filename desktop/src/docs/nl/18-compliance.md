# Hoofdstuk 18: Privacy en gegevensbeheer

LibrePM bewaart gegevens in een lokale database of in een gedeelde database die door een beheerder is ingesteld. Dit hoofdstuk beschrijft de beschikbare instellingen voor persoonsgegevens en hun grenzen.

---

## Je gegevens (Instellingen)

Ga naar **Instellingen** en scrol naar de kaart **"Je gegevens"** onderaan de pagina. Daar vind je twee knoppen:

*   **"Mijn gegevens exporteren"**: legt een verzoek vast om je persoonsgegevens te exporteren. Je ziet de melding *"Gegevensexport aangevraagd"*.
*   **"Verwijdering van gegevens aanvragen"**: legt na een bevestiging (*"Weet je zeker dat je verwijdering van je gegevens wilt aanvragen? Dit kan niet ongedaan worden gemaakt."*) een verwijderingsverzoek vast. Je ziet de melding *"Verwijderingsverzoek ingediend"*.

> **Belangrijk:** deze knoppen **leggen een verzoek vast** (met de status "in behandeling") dat daarna moet worden afgehandeld door wie de installatie beheert: ze maken geen bestand aan en verwijderen niets direct. Gebruik in plaats daarvan de database-export uit de hoofdstukken 5, 12 en 13 als je meteen een kopie van je gegevens wilt.

---

## Gegevenscategorieën en bewaartermijnen

De database van LibrePM bevat al vijf vooraf gedefinieerde gegevenscategorieën, elk met een gevoeligheidsniveau en een voorgestelde bewaartermijn:

| Categorie | Gevoeligheid | Voorgestelde bewaartermijn |
|----------|-------------|---------------------|
| Persoonsgegevens | Gevoelig | 3 jaar |
| Financiële gegevens | Beperkt | 10 jaar |
| Projectgegevens | Normaal | geen vervaldatum |
| Bewijsstukken | Gevoelig | 10 jaar |
| Auditlogboeken | Normaal | 2 jaar |

> **Opmerking:** categorieën en bewaarbeleid zijn backendconfiguratie: ze zijn op dit moment niet zichtbaar of bewerkbaar in de interface, en LibrePM verwijdert gegevens niet automatisch wanneer deze termijnen verstrijken.

---

## Toegankelijkheid

Enkele maatregelen die al in de interface aanwezig zijn:
*   **Minder beweging**: als je in je besturingssysteem minder beweging hebt ingeschakeld (`prefers-reduced-motion`), beperkt LibrePM animaties en overgangen tot een minimum.
*   **Toegankelijke zijnavigatie**: de items in de zijbalk zijn knoppen met een label die je met de Tab-toets bereikt; de actieve pagina wordt ook aan schermlezers doorgegeven. Als de zijbalk is ingeklapt, verschijnt de naam van de pagina als tooltip wanneer je er met de muis overheen beweegt.
*   **Sneltoetsen**: met het Opdrachtenpalet (**Ctrl+K**) en de andere sneltoetsen uit hoofdstuk 1 kun je je zonder muis verplaatsen.
*   **Licht en donker thema**: kies in **Instellingen** (hoofdstuk 13) het thema dat voor jou het best leest.

---

## Volgend hoofdstuk

Zie hoofdstuk 19: **Projectberichten**.
