# Capitolo 5: Note, indicatori e gestione dei dati

Le **note** raccolgono documenti e informazioni collegati a progetti o task. Questo capitolo descrive anche indicatori, Markdown e strumenti di esportazione.


---

## Note

Le **Note** sono pagine dove puoi scrivere tutto quello che vuoi, in Markdown.
Esempio: "Idee per il nuovo logo", "Verbale riunione", "Motivazione della scelta del fornitore".

Vai nella pagina **"Note"** nella barra laterale: il titolo della pagina è **"Note & feed"**.

> **Serve un progetto:** la pagina Note lavora sempre nel contesto del **progetto corrente**. Se non hai ancora un progetto, vedrai il messaggio *"Seleziona o crea un progetto per gestire le note."*

La ricerca nella pagina Note comprende le note condivise del progetto secondo i permessi di accesso. La ricerca personale restituisce soltanto le tue note non eliminate, per titolo o contenuto; i caratteri `%`, `_` e `!` si cercano come testo, senza ampliare i risultati.

### Come creare una nota
1. Clicca su **"Nuova nota"** in alto a destra.
2. Si apre un dialogo che chiede:
    *   **Titolo** (obbligatorio): Scrivi un nome (es. "Idee logo").
    *   **Tipo nota**: Che genere di nota è? Puoi scegliere tra *Promemoria* (predefinito), *Razionale*, *Nota Riunione*, *Nota Rischio*, *Nota Bando*, *Nota Sponsor*, *Nota Audit*, *Decisione* e *Brief*.
    *   **Associa a**: Scegli se collegare la nota al **Progetto corrente** o a un **Task specifico**.
    *   Se scegli "Task specifico", appare un selettore a tendina con i task del progetto.
3. Clicca **"Crea nota"**.

> **Suggerimento:** Se nella barra laterale hai già filtrato per un task, il dialogo propone già quel task come destinazione.

Puoi creare note anche da altri punti dell'app: dalla scheda note dell'**Editor task** (Capitolo 3) e dal riquadro **"Note del progetto"** della Dashboard (vedi sotto).

### Collegare le Note
Le note non vivono nel vuoto: sono sempre collegate a un **progetto** o a un **task**.
Esempio: La nota "Idee logo" serve per il progetto "Sito web".

### Note condivise con il team
Le note sono condivise con tutti i **membri del progetto** (Capitolo 6):
*   Ogni membro (OWNER, EDITOR o VIEWER) può **leggere** le note del progetto e dei suoi task.
*   Solo l'**autore** di una nota può modificarla o eliminarla.
*   Quando qualcuno crea una nota, gli altri membri del progetto ricevono una **notifica** nella campanella.

> **Note ≠ messaggi:** le note sono documenti collegati a un progetto o a un task. Per una conversazione libera con il team usa la pagina **Messaggi** (Capitolo 19).

### Ambiti delle Note (feed)
La pagina Note ha una barra laterale a sinistra con tre **pulsanti ambito**:
*   **Tutti**: Tutte le note dei progetti di cui sei membro.
*   **In arrivo**: Le note scritte dagli **altri** membri nei tuoi progetti.
*   **Inviate**: Le note che hai scritto **tu**.

> **Nota:** il feed comprende le note di **tutti** i progetti di cui fai parte, non solo del progetto corrente. Cambiare ambito azzera il filtro per contesto.

### Filtri
Sotto i pulsanti ambito puoi filtrare ulteriormente:
*   **Tutti i contesti**: Il feed dell'ambito scelto.
*   **Progetto**: Solo le note collegate direttamente al progetto corrente.
*   **Attività**: Solo le note di un task (appare un selettore **"Seleziona task..."** per sceglierlo).
*   **Tutti i tipi**: Un menu per mostrare solo un tipo di nota (es. solo le *Decisioni*).
*   **Solo evidenze** (icona scudo): Mostra solo le note segnate come evidenza.

In alto a destra trovi anche il campo **"Cerca note..."**, che filtra le note per titolo e contenuto.

### La lista delle Note
Ogni nota nella lista mostra titolo, un'anteprima del contenuto e la data di modifica. Inoltre:
*   Il **bordo sinistro verde** indica le tue note, quello **grigio** le note degli altri (per queste viene mostrato anche il nome dell'autore).
*   Un'icona scudo indica una nota **Evidenza**, un lucchetto una nota **Congelata**.

### L'editor
Selezionando una nota, l'area principale mostra un editor Markdown. Hai **tre modalità** (pulsanti in alto a destra):
*   **Editore**: Scrivi e modifica il sorgente Markdown.
*   **Editor + Anteprima**: Editor e anteprima live affiancati.
*   **Anteprima**: Solo il risultato renderizzato.

Accanto al titolo puoi cambiare il **tipo** della nota. Il pulsante **"Salva"** diventa **verde** quando ci sono modifiche non salvate e mostra **"Salvato"** quando tutto è aggiornato.

> **Sola lettura**: Se una nota è stata scritta da qualcun altro, puoi leggerla ma non modificarla. Un badge **"Sola lettura"** appare accanto al titolo e l'editor mostra solo l'anteprima.

### Evidenze, congelamento e revisioni
Sulle tue note hai a disposizione alcuni strumenti di governance:
*   **Segna come evidenza** (icona scudo): Marca la nota come prova documentale (es. un verbale da conservare). Ricliccando scegli **"Rimuovi evidenza"**.
*   **Congela nota** (icona lucchetto): Blocca la nota. Una nota **Congelata** non può essere modificata finché non la sblocchi con **"Scongela nota"**.
*   **Revisioni** (icona orologio, disponibile per tutti): Apre il pannello con la cronologia. Ogni volta che salvi una modifica al contenuto, LibrePM registra una revisione numerata. Clicca su una revisione per ricaricarla nell'editor, poi clicca **"Salva"** per ripristinarla.

### Eliminare le Note
Puoi eliminare le note di cui sei autore cliccando l'**icona cestino** sulla nota nella lista. Verrà chiesta conferma.

### Chi legge una nota
Il pulsante accanto al tipo della nota dice chi può leggerla; l'autore lo cambia in qualsiasi momento:
*   **Tutti nel progetto**: chiunque legge il progetto, come prima.
*   **Squadra del progetto**: solo i membri che possono scrivere note.
*   **Ruoli scelti**: solo i ruoli che spunti (proprietario, amministratore, editor, lettore e i ruoli del catalogo).

L'autore legge sempre le proprie note. Chi non può leggere una nota non la vede negli elenchi, nella ricerca, nel feed né nelle notifiche.

---

## Wiki, documenti e archivio file

In cima alla pagina Note, con un progetto aperto, quattro pulsanti cambiano vista: **Note**, **Wiki**, **Documenti** e **File**. Le viste seguono il ruolo nel progetto: chi non ha accesso a wiki e documenti vede un messaggio che lo spiega.

### Wiki del progetto
Le pagine formano un albero: **Nuova pagina** crea una pagina in cima, **Nuova sottopagina** una pagina sotto quella aperta. Il testo è Markdown, con anteprima.
*   `[[Titolo]]` collega un'altra pagina del progetto; se la pagina non esiste, l'anteprima lo dice.
*   `{{tasks}}` inserisce la tabella delle attività del progetto. Filtri: `status`, `type`, `priority`, `tag`, `assignee` (un nome o `me`), `due=overdue`, `limit`. Esempio: `{{tasks status="In corso" assignee=me}}`. La tabella si aggiorna da sola e non esegue codice.
*   Ogni salvataggio è una nuova **versione**. In **Cronologia** confronti due versioni riga per riga e **ripristini** una versione precedente, che diventa la più recente: nulla va perso.
*   Se qualcuno salva la pagina mentre scrivi, il tuo salvataggio viene rifiutato e il testo resta sullo schermo: copia ciò che ti serve e ricarica la pagina.

### Registro documenti
Il registro raccoglie i documenti di lavoro del progetto: tipo (piano, relazione, contratto, prodotto, regolamento, verbale, altro), stato (bozza, in revisione, approvato, sostituito), versione, responsabile, scadenza e file allegato.
Un documento può soddisfare un **requisito di un bando** (Capitolo 15): quando passa ad **Approvato**, il requisito viene spuntato. Collegare un requisito spetta a chi può modificare i bandi.

### Archivio file
La vista **File** elenca tutti i file del progetto e delle sue attività, con dimensione, autore e data.
*   **Controlla tutti i file** rilegge ogni file e lo confronta con l'impronta presa al caricamento: *Integro*, *Modificato dopo il caricamento* o *Non presente su questo computer*.
*   **Nuova versione** sostituisce il contenuto che tutti scaricano; le versioni precedenti restano nella cronologia, sul computer che le ha ricevute.
*   I file restano su questo computer e nel database del progetto.

---

## Scrivere con stile (Markdown)

LibrePM supporta la formattazione **Markdown**.

Invece di cliccare bottoni per fare grassetto o liste, usi dei simboli sulla tastiera.

Ecco i trucchi principali:

*   **Titoli**: Metti un `#` davanti al testo.
    *   `# Titolo grande` -> **Titolo grande**
    *   `## Titolo medio` -> **Titolo medio**
*   **Grassetto**: Metti due asterischi `**` intorno alla parola.
    *   `**Importante**` -> **Importante**
*   **Corsivo**: Metti un asterisco `*` intorno.
    *   `*Corsivo*` -> *Corsivo*
*   **Liste puntate**: Metti un trattino `-` e uno spazio.
    *   `- Pane`
    *   `- Latte`
*   **Liste numerate**: Metti un numero e un punto.
    *   `1. Primo`
    *   `2. Secondo`
*   **Link**: Metti il testo tra parentesi quadre `[]` e l'indirizzo tra tonde `()`.
    *   `[Google](https://google.com)`

Prova a scrivere nella nota e passa in **Anteprima** per vedere come viene!

---

## Indicatori della Dashboard

La **Dashboard** è il riassunto di tutto il tuo lavoro. Alla prima apertura LibrePM parte da qui; in seguito riapre l'ultima pagina che stavi usando. I suoi numeri sono calcolati da LibrePM con le stesse regole ovunque, così dashboard, report di Analytics e notifiche coincidono sempre.

*   **Progetto in evidenza**: il menu in alto sceglie il progetto delle tessere indicatore e dei pannelli budget, copertura del finanziamento, obblighi, scostamento e note.
*   **Tessere indicatore**: completamento, task in ritardo, milestone in ritardo e slittamento in giorni, rischi alti, budget utilizzato, copertura del finanziamento, ore registrate, obblighi in scadenza e scaduti, rendiconti in ritardo. Ogni tessera mostra il valore e uno stato (**In regola**, **Da seguire**, **Critico**) a parole e con un'icona, mai solo con il colore. Le cifre di budget e bandi compaiono solo se il tuo ruolo può leggerli e se i moduli sono attivi; una tessera senza dati dice perché.
*   **Salute dei progetti**: ogni progetto attivo che puoi leggere, per nome, con lo stato peggiore fra task in ritardo, milestone in ritardo e rischi alti. Nessuna classifica. Scegli un nome per metterlo in evidenza.
*   **Task in ritardo** e **Milestone in ritardo**: i dieci più vecchi di ciascun elenco, con il totale.
*   **Budget: effettivo e pianificato**, **Copertura del finanziamento**, **Obblighi dei bandi**: le cifre del progetto in evidenza, con il motivo quando non si possono mostrare.
*   **Approvazioni in attesa**, **Note del progetto**, **Tempo di concentrazione**, **Stime** e **Scostamento dell'impegno**, come prima.
*   **File del progetto** e **Progetti completati / archiviati** restano sotto i pannelli.

### Personalizzare la dashboard
**Personalizza la dashboard** in alto apre il pannello di modifica: **Aggiungi un widget** propone tessere indicatore e pannelli, **Ripristina la disposizione predefinita** torna alla scelta iniziale e **Fatto** chiude il pannello. Ogni widget mostra allora **Sposta prima**, **Sposta dopo** e **Togli**. Tutto funziona da tastiera, ogni modifica è annunciata e salvata subito nel tuo profilo, solo per te. Con un database condiviso la disposizione è la stessa su ogni computer che lo usa.

Il pulsante **Aggiorna** in alto ricarica tutti i dati. Se non hai ancora progetti, un riquadro **«Nessun progetto»** ti invita a crearne uno con **«Vai ai progetti»**.

> **Pagina collegata:** per una dashboard più avanzata con OKR, baseline, rischi, deliverable e project charter, vai alla pagina **Charter** (Capitolo 8).

---

## Salvare e esportare (backup)

LibrePM salva tutto automaticamente nel database: non devi premere "salva" per i tuoi progetti.
Se vuoi una copia di sicurezza, gli strumenti si trovano in due posti:

*   **Impostazioni → backup e sincronizzazione**: export/import del file di database (.db) e **backup cifrato** con ripristino (Capitolo 13).
*   **Integrazioni → importa / esporta dati**: export/import JSON dei progetti ed export/import CSV dei task di un progetto (Capitolo 12).

C'è anche la voce **"Esporta dati (JSON)"** nel menu del profilo (in alto a destra).

> **Consiglio:** per una copia di sicurezza completa usa il **backup completo** (database e allegati, ogni file controllato al ripristino); l'export del database (.db) e il backup cifrato salvano il solo database; l'export JSON è comodo per spostare progetti tra profili o computer. Su **database condiviso** (MariaDB) il backup completo è compito dell'amministratore del server (Capitolo 21), ma l'export/import JSON resta disponibile.

Per il **feed calendario (iCal)** vedi il Capitolo 13.

---

## Capitolo successivo

Vedi il Capitolo 6: **Team e collaborazione**.
