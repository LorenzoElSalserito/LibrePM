# Capitolo 3: Task, Planner e Kanban

I **task** rappresentano il lavoro da svolgere. Planner e Kanban permettono di consultarli e aggiornarli con viste diverse.

Ogni task può includere:
*   **Stato**: A che punto siamo? (TODO, IN_PROGRESS, REVIEW, DONE, BLOCKED, CANCELLED)
*   **Priorità**: Quanto è urgente? (Visibile a colpo d'occhio).
*   **Tempo**: Scadenze, pianificazione e tracciamento del tempo reale (Focus Timer).
*   **Sotto-attività**: Checklist dettagliate.
*   **Contesto**: Note, allegati e discussioni.

I task hanno tre punti di accesso principali:
1.  **In arrivo (Inbox)**: Per catturare al volo un'idea senza ancora decidere a quale progetto appartiene.
2.  **Planner (lista)**: Per una visione d'insieme strutturata e ordinabile.
3.  **Kanban (lavagna)**: Per un flusso di lavoro visivo e dinamico.

Planner, Kanban, Gantt e Calendario lavorano sempre sul **progetto corrente**, che puoi cambiare dal selettore in alto in ciascuna pagina.

---

## In arrivo: Cattura veloce

La pagina **"In arrivo"** (Inbox) nella barra laterale permette di registrare attività prima di assegnarle a un progetto: *"Cattura veloce task — spostali in un progetto quando sei pronto."*

### Aggiungere un task
1. Scrivi il titolo nel campo **"Aggiungi task veloce..."** in alto.
2. Premi Invio o clicca **"Aggiungi"**.

Il task finisce nella tua Inbox personale, senza bisogno di scegliere un progetto. Un badge in alto a destra mostra quanti task ci sono in Inbox.

### Cosa vedi per ogni task
*   Titolo ed eventuale descrizione.
*   Badge colorati di **stato** e **priorità**.
*   La **scadenza**, se presente.

### Spostare un task in un progetto
1. Clicca **"Sposta"** accanto al task.
2. Scegli il progetto dal menu **"Seleziona progetto"**.
3. Conferma con il pulsante verde con il segno di spunta, oppure annulla con il pulsante **X**.

Il task lascia l'Inbox e compare nel progetto scelto (Planner, Kanban, ecc.).

Se l'Inbox è vuota vedrai: *"La tua inbox è vuota. Aggiungi un task per iniziare."*

---

## Creazione avanzata di un task

Dal Planner e dalla Kanban il pulsante **"+ Attività"** in alto apre l'editor completo (nel Gantt c'è anche **"Aggiungi task"**; nel Calendario basta cliccare un giorno).

### L'editor dei task
L’editor contiene dettagli e azioni dell’attività. Per un task nuovo il titolo è **"Nuovo task"**; per un task esistente è **"Modifica task"** e compaiono **tre schede (tab)**: **Dettagli**, **Note & discussione** e **Cronologia**.

#### Tab 1: Dettagli
1.  **Titolo** (Obbligatorio): Cosa devi fare? (es. "Scrivere email"). Massimo 500 caratteri.
2.  **Descrizione breve**: Una spiegazione del task, massimo 5000 caratteri.
3.  **Stato**: Seleziona da un menu a tendina con gli stati del flusso di lavoro caricati dal sistema (TODO, IN_PROGRESS, REVIEW, DONE, BLOCKED, CANCELLED). Il predefinito per nuovi task è TODO.
4.  **Priorità**: Quanto è urgente? Seleziona dalle priorità di sistema — ognuna ha il suo colore per l'identificazione rapida:
    *    **Bassa**: Può aspettare (grigio).
    *    **Media**: Normale (blu, predefinita).
    *    **Alta**: Importante (arancione).
    *    **Critica**: Priorità critica (rosso).
5.  **Scadenza**: Entro quando? Scegli una data con il selettore. Puoi cancellarla se il task non ha scadenza.
6.  **Proprietario**: Chi è responsabile? Seleziona tra i membri del team del progetto.
7.  **Planning & Gantt** (riquadro dedicato):
    *   **Tipo**: Scegli il tipo di task: Task, Milestone, Riunione, Chiamata, Appuntamento, Scadenza, Promemoria, Blocco Task, Task Riepilogativo, Task Deliverable, Task di Revisione, Task Finanziario, Bug, Funzionalità. Selezionando **Milestone** la fine coincide con l'inizio e l'effort diventa "0 min".
    *   **Inizio pianificato**: Quando dovrebbe iniziare? Seleziona data e ora.
    *   **Fine pianificata**: Quando dovrebbe terminare? Se è vuota quando scegli l'inizio, viene impostata automaticamente a inizio + 1 giorno. Non può essere precedente all'inizio.
    *   **Effort stimato**: Il tempo necessario, in minuti. Un'icona calcolatrice appare quando l'effort è **calcolato automaticamente dalle date**: LibrePM conta i giorni lavorativi (Lun–Ven) tra inizio e fine (minimo 1), moltiplicati per 8 ore (480 min/giorno). Puoi sempre sovrascriverlo manualmente. Da 480 minuti in su un'etichetta mostra l'equivalente in giorni (es. "≈ 5.0 giorni").
    *   **Iterazione** e **Versione**: l'iterazione (vedi Backlog e iterazioni, più avanti) e la versione (Capitolo 7) a cui appartiene il task. Le versioni archiviate non sono proposte.
    *   **Promemoria**: scegli data e ora; vuoto significa nessun promemoria. A quell'ora LibrePM mostra una notifica di sistema e un messaggio nella finestra, una sola volta, e lo conserva tra le notifiche della campanella; dopo la consegna il campo torna vuoto. Il promemoria arriva alla persona assegnata o, se il task non è assegnato, al proprietario del progetto; se LibrePM è chiuso a quell'ora, arriva alla successiva apertura.
8.  **Pianificazione avanzata** (sezione richiudibile, clicca sul titolo per aprirla): **Inizio effettivo**, **Fine effettiva**, **Ore stimate**, **Ore effettive**, e i campi **Deliverable** e **Stakeholder** in cui inserire l'ID di un deliverable o di uno stakeholder collegato. Una volta registrato del tempo sull'attività (Capitolo 20), **Ore effettive** è la loro somma e non si può più scrivere a mano. **Avanzamento (%)** dice a che punto è l'attività, da 0 a 100; con una stima, il campo mostra le ore che restano. La barra del Gantt lo mostra (Capitolo 4); un'attività in uno stato completato vale 100%.
9.  **Contesto finanziario** (sezione richiudibile): il campo **Contesto di finanziamento** per annotare da dove arrivano i fondi (es. "Bando XYZ, voce di budget 42").
10. **Checklist**: Suddividi un task complesso in passi più piccoli, massimo 1000 caratteri per voce.
    *   *Esempio*: Task "Preparare release" → Checklist: "Aggiornare versione", "Scrivere changelog", "Upload build".
    *   Scrivi un elemento e premi Invio (o clicca il pulsante **+**) per aggiungerlo.
    *   Spunta le voci man mano. Un indicatore percentuale mostra il progresso (es. "67% completed").
    *   Clicca il pulsante **X** per rimuovere un elemento.
11. **Tag**: Aggiungi etichette per categorizzare i tuoi task.
    *   Scrivi il nome di un tag e premi Invio (o clicca **+**) per aggiungerlo.
    *   I tag appaiono come badge. Clicca la **X** sul tag per rimuoverlo.
    *   Utile per raggruppare task per argomento (es. "frontend", "urgente", "design").
Su un task condiviso puoi conservare o rimuovere i tag già presenti; questo non elimina i tag dal profilo dell’autore. I nuovi tag appartengono al tuo profilo.

12. **Note Markdown (personali)**: Un editor di testo per appunti formattati con stili, link e codice. Attiva lo switch **Anteprima** per vedere come viene renderizzato.
13. **Relazioni** (solo per task esistenti): collega il task a un altro task dello stesso progetto.
    *   **Correlato a**: i due task trattano lo stesso argomento; la relazione compare su entrambi.
    *   **Duplicato di**: questo task ripete un altro task; sull'altro compare come **Duplicato da**.
    *   Scegli tipo e task, poi clicca **Aggiungi relazione**. La **X** accanto a una relazione la rimuove. Una relazione già presente non si può aggiungere due volte.
    *   Sottotask e blocchi hanno i loro campi: le relazioni non cambiano la pianificazione.
14. **Allegati**: Trascina file (Drag & Drop) direttamente nella zona di caricamento o clicca per sfogliare.
    *   **Task nuovo**: i file vengono caricati quando salvi il task.
    *   **Task esistente**: il riquadro **Allegati** mostra i file già presenti con dimensione, autore e data. Clicca **Carica file** (o trascina i file nel riquadro) per caricarli subito, senza dover salvare il task.
    *   Clicca l'icona di **download** per aprire o salvare un file. Funziona anche con i file caricati da un collega su un altro PC: il contenuto viaggia insieme al database (Capitolo 21).
    *   Solo **chi ha caricato** un file vede il cestino: dopo la conferma **"Eliminare per tutti?"** il file sparisce per tutti i membri del progetto.
    *   Massimo **50 MB** per file. Formati accettati: immagini (png, jpg, jpeg, webp, gif), pdf, testo (txt, md, json, csv), documenti Office e OpenDocument (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) e zip.
    *   Gli allegati del progetto (non legati a un task) si gestiscono dal riquadro **File del progetto** della Dashboard.

Nel riquadro Allegati di un task esistente, un file fallito resta nella coda con **Riprova**. Se il file viene rifiutato definitivamente, **Scarta caricamento** libera il tentativo locale e permette di salvare le altre modifiche del task. Non elimina un file eventualmente già ricevuto dal server: l’elenco viene ricaricato per mostrarlo.

#### Tab 2: Note & discussione (solo per task esistenti)
Un'**interfaccia chat** integrata nel task per comunicare con il team. Ogni messaggio è una **nota collegata al task**, quindi la ritrovi anche nella pagina Note (Capitolo 5):
*   In alto, il riquadro **Note collegate** elenca le note che fanno riferimento a questo task; cliccandone una la apri nella pagina Note.
*   I tuoi messaggi appaiono a destra (blu), quelli degli altri membri a sinistra (grigio) con le loro iniziali.
*   Ogni messaggio mostra autore, data/ora e contenuto.
*   Scrivi nel campo **"Scrivi una nota..."** e premi Invio o il pulsante di invio.
*   Sui **tuoi** messaggi trovi la matita (apre la nota nella pagina Note per modificarla) e il cestino (elimina, con conferma). I messaggi degli altri sono in sola lettura.
*   Gli altri membri del progetto ricevono una notifica della nuova nota.

> **Nota:** Questa discussione è legata al singolo task. Per una chat generale del progetto usa la pagina **Messaggi** (Capitolo 19).

#### Tab 3: Cronologia (solo per task esistenti)
Mostra l'**attività** del task, dalla più recente: creazione, cambi di titolo, tipo, stato, priorità, assegnatario, date, impegno stimato e task padre (con valore precedente e nuovo), modifiche alla descrizione, note aggiunte, relazioni e blocchi aggiunti o rimossi. Ogni voce indica chi l'ha fatta e quando. Se non c'è ancora attività vedrai *"Nessuna cronologia"*.

### Salvare il task

Clicca **Crea task** o **Aggiorna**. Durante il salvataggio i controlli restano bloccati. L’editor si chiude dopo la conferma di task, checklist e file richiesti.

Se un passaggio fallisce, l’editor resta aperto con errore e bozza conservata. Correggi il problema e riprova dallo stesso editor: i risultati già confermati vengono mantenuti, senza ricreare task, voci checklist o allegati. I passaggi non formano una transazione unica: un task può essere già presente mentre un file è ancora da caricare. Chiudendo volontariamente l’editor si perdono le modifiche non salvate e i file ancora in attesa; gli elementi già salvati restano.

Tag e checklist si conservano alla riapertura. Le date mantengono il giorno e l’ora locali scelti. Puoi svuotare i campi facoltativi; se i vincoli di pianificazione impediscono la cancellazione, compare un errore e puoi correggere i campi collegati. Aprendo un task da Gantt si caricano i dati completi: le date visualizzate solo per disegnare la barra non diventano date pianificate.

**Chiudi** scarta le modifiche non salvate. **Richiedi revisione**, disponibile per task esistenti, invia una notifica al membro scelto.

---

## Il Planner: Ordine e precisione

Vai nella pagina **"Planner"** (oppure, dal Dettaglio Progetto, clicca **"Vai a Planner"**).

### Controlli in alto
*   **Selettore progetto**: Un menu a tendina per passare tra i tuoi progetti. Scegliendo la voce **"Seleziona progetto..."** vieni portato alla pagina Progetti.
*   **Ricerca** (**"Cerca..."**): Filtra i task cercando il testo nel titolo o nella descrizione.
*   **+ Attività**: Il pulsante blu per creare un nuovo task (disabilitato se nessun progetto è selezionato).

### La lista dei task
Qui vedi i tuoi task uno sotto l'altro, ognuno con:

*   **Maniglia di trascinamento** (⋮⋮): Afferra la riga per **riordinare i task** trascinandoli su o giù. LibrePM salva il nuovo ordine automaticamente.
*   **Checkbox**: Clicca il quadratino per alternare un task tra DONE e TODO. I task completati appaiono barrati e grigi.
*   **Titolo**: Cliccaci sopra per aprire l'Editor Task completo.
*   **Indicatori visivi**:
    *    **Badge scaduto**: Se la scadenza è passata e il task non è DONE, appare un badge rosso "IN RITARDO" e la riga ha il bordo rosso.
    *    **Badge priorità**: Un badge colorato con il nome della priorità.
    *    **Scadenza**: La data di scadenza con un'icona calendario.
    *    **Proprietario** e  **Assegnatario**: Chi è responsabile del task.
    *    **Progresso checklist**: Quanti sotto-elementi sono completati (es. "3/5").

### Azioni rapide
*   **Pulsante Note**: Un pulsante su ogni task che ti porta direttamente alla pagina Note filtrata su quel task, senza aprire l'editor completo.
*   **Menu tre puntini** (⋮):
    *   **Segna come completato** / **Riapri**: Cambia lo stato del task.
    *   **Elimina task**: Rimuovi il task (con conferma).

### Stato vuoto
Se non ci sono task, vedrai un messaggio: *"Nessun task trovato. Clicca su '+ Attività' per crearne uno."*

### Vista tabella
Il pulsante **Tabella**, accanto a **Elenco** in alto, mostra i task del progetto in una tabella. LibrePM ricorda la scelta sul computer per il tuo profilo.

*   **Colonne e ordinamento**: clicca l'intestazione di una colonna per ordinare in modo crescente, cliccala di nuovo per l'ordine decrescente. Le priorità seguono il loro livello e i valori vuoti restano in fondo. Con **Colonne** scegli quali mostrare; il titolo resta sempre visibile.
*   **Filtri**: **Testo** cerca nel titolo e nella descrizione; **Tipo**, **Stato**, **Priorità** e **Assegnatario** mostrano solo il valore scelto (**Qualsiasi** li disattiva); **Solo in ritardo** mostra i task con la scadenza passata e non completati. Sopra la tabella compaiono il numero di task mostrati e i filtri attivi: clicca un filtro per toglierlo, oppure **Azzera filtri**.
*   **Raggruppa per**: raccoglie i task per stato, tipo, priorità o assegnatario, con il numero di task di ogni gruppo.
*   **Viste salvate**: **Salva come vista** conserva filtri, ordinamento, raggruppamento e colonne con un nome. Le viste sono private, valgono per il progetto in cui le salvi e si riaprono dal menu delle viste; **Elimina vista** la cancella dopo una conferma.
*   **Dettaglio**: clicca il titolo di un task per aprirlo a destra della tabella. Da lì cambi stato e priorità senza uscire dalla tabella, oppure apri l'editor completo con **Apri l'editor**.
*   **Larghezza**: trascina la linea tra tabella e dettaglio per cambiare le proporzioni. Da tastiera, porta il focus sulla linea e usa le frecce sinistra e destra, Home o Fine. LibrePM ricorda la larghezza. Nelle finestre strette il dettaglio compare sotto la tabella.

Esempio: per seguire le milestone in ritardo, scegli **Tipo** → **Milestone**, attiva **Solo in ritardo** e salva come vista con il nome «Milestone in ritardo».

---

## La Kanban board: Il flusso di lavoro

Apri **Kanban** per vedere i task raggruppati per stato.

### 1. Colonne dinamiche
Le colonne vengono caricate dagli stati di sistema: **Da fare**, **In corso**, **Revisione**, **Fatto**, **Bloccato** e **Cancellato**. Ogni intestazione di colonna mostra:
*   L'**icona stato** e il **nome** su sfondo colorato.
*   Un **badge conteggio** che mostra quanti task ci sono in quella colonna.

### 2. Drag & drop intelligente
*   **Prendi e sposta**: Clicca una card, tieni premuto e trascinala in un'altra colonna.
*   Rilascia il mouse. Lo stato del task cambia **automaticamente e istantaneamente** (un messaggio conferma "Task spostato in...").
*   La card trascinata si inclina leggermente con un effetto ombra.
*   Un bordo blu tratteggiato evidenzia la colonna di destinazione.

Il cambio di stato avviene direttamente dalla board, senza aprire l’editor.

### 3. La "Card" potenziata
Ogni cartellino sulla lavagna è ricco di funzioni accessibili senza aprirlo:
*   **Bordo colorato**: Il lato sinistro della card ha il colore della **Priorità** (rosso per Critica, arancione per Alta, blu per Media, grigio per Bassa).
*   **Titolo**: Il nome del task, in evidenza.
*   **Descrizione**: Un'anteprima troncata (2 righe) della descrizione del task.
*   **Badge priorità**: Un'etichetta colorata con il nome della priorità.
*   **Badge checklist**: Vedi a colpo d'occhio il progresso dei sotto-task (es. `2/4`).
*   **Scadenza**: Giorno e mese di scadenza. Se scaduta, diventa **rossa** con icona di avviso.
*   **Timer**:
    *   Su ogni card c'è un pulsante **Play (▶)** ("Avvia timer"). Cliccalo per avviare il timer su quell'attività: è lo stesso timer unico della pagina **Registrazione tempo** (Capitolo 20) e resta in corso quando cambi pagina. Il pulsante compare a chi può registrare tempo sul progetto.
    *   **Automazione**: Quando avvii il timer, un task non ancora "In corso" ci passa da solo, se puoi modificare i task e il suo flusso di lavoro consente il passaggio.
    *   Il bordo destro della card dell'attività in corso diventa **verde** e il suo pulsante diventa **Stop (■)** ("Ferma timer"). La barra in alto mostra il timer in corso su ogni pagina. Gira un solo timer alla volta: se è in corso su un'altra attività, LibrePM ti chiede di fermarlo prima.
    *   Cliccando **Stop (■)** si apre la finestra in cui scegli se salvare il tempo, con minuti, giorno e tipo di lavoro, oppure scartarlo. Nulla viene registrato senza la tua scelta.
    *   Il tempo salvato si somma alle Ore effettive dell'attività e alimenta la mappa del tempo in Analisi (Capitolo 11).
*   **Menu rapido** (⋮): I tre puntini in alto a destra offrono **Modifica** (apre l'editor) ed **Elimina** (con conferma).

### 4. Filtri e controlli
*   **Selettore progetto**: Cambia il progetto mostrato sulla lavagna.
*   **"Cerca task..."**: Filtra la lavagna istantaneamente per titolo.
*   **+ Attività**: Crea un nuovo task.
*   **Aggiorna**: Ricarica task e timer attivi dal server.

### 5. Colonne, righe e iterazione
Sopra la lavagna trovi le opzioni della board:
*   **Colonne**: raggruppa le card per **Stato** (predefinito), **Assegnatario**, **Priorità**, **Iterazione** o **Tipo**. Trascinare una card in un'altra colonna cambia quel campo del task: per esempio, con le colonne per assegnatario, la card passa alla persona della colonna di arrivo. Anche **Versione** è tra le scelte: ogni colonna è una versione del progetto, più **Nessuna versione**; le versioni archiviate non sono più proposte. Nella Kanban la colonna di una versione archiviata mostra ancora le sue attività, ma non ne accetta di nuove.
*   **Righe**: divide la lavagna in righe per assegnatario, priorità o tipo. Rilasciare una card in un'altra riga cambia anche quel campo.
*   **Iterazione**: mostra tutte le attività, solo quelle dell'iterazione attiva, solo il backlog o una singola iterazione.

La board legge i task del progetto e non ne tiene copie: quello che sposti qui è lo stesso task che vedi nel Planner e nel Gantt. In alternativa al trascinamento, il menu **⋮ → Sposta in** elenca le colonne di arrivo.

Se per il tipo dell'attività è impostato un flusso di lavoro (Capitolo 13), la lavagna propone solo gli stati ammessi; un trascinamento verso uno stato non previsto viene rifiutato con un avviso.

### 6. Limiti WIP
Con le colonne per stato, il pulsante **Limiti WIP** apre i campi per indicare il numero massimo di task che vuoi in ogni stato nello stesso momento (vuoto = nessun limite) e **Salva i limiti**.
*   L'intestazione mostra il conteggio e il limite, per esempio `3 / 2`.
*   Una colonna sul limite ha il bordo giallo; oltre il limite ha il bordo rosso e la scritta **Oltre il limite WIP**.
*   Il limite è un avviso: nessuno spostamento viene bloccato.

## Backlog e iterazioni

Il pulsante **Backlog e iterazioni**, accanto a **Board**, apre la pianificazione per periodi di lavoro brevi.

### Il backlog
A destra c'è il **backlog**: le attività aperte che non sono in nessuna iterazione. Dal menu **Aggiungi a un'iterazione…** di ogni riga la porti in un'iterazione aperta.

### Creare un'iterazione
**Nuova iterazione** chiede **Nome**, **Obiettivo**, **Inizio**, **Fine** e **Capacità in ore** (il tempo che il gruppo può dedicare, nel complesso). Dopo **Crea iterazione** la scheda mostra:
*   le ore stimate impegnate rispetto alla capacità, con una barra; se il lavoro supera la capacità compare **Più lavoro della capacità**;
*   quante attività sono completate sul totale;
*   l'elenco delle attività, ciascuna con il pulsante per riportarla al backlog.

Anche l'editor del task ha i campi **Iterazione** e **Versione**, nella sezione di pianificazione.

### Avviare e chiudere
*   **Avvia iterazione** la rende attiva. Un progetto ha una sola iterazione attiva alla volta.
*   **Chiudi iterazione** chiede conferma, poi riporta al backlog le attività non finite e conserva un riepilogo: attività impegnate, completate, tornate al backlog e ore completate. Il riepilogo contiene solo totali, mai dati per persona.
*   Le iterazioni chiuse restano sotto **Iterazioni chiuse**, con il loro riepilogo; non accettano nuove attività.
*   Nel campo **Retrospettiva** annoti cosa è andato bene e cosa cambiare, poi **Salva la retrospettiva**.

Chi può solo leggere il progetto vede backlog, iterazioni e limiti, senza i comandi per modificarli.

---

## Checklist

Usa la checklist per suddividere un’attività, per esempio «Preparare il rilascio», in passaggi verificabili.

1. Apri il task da Planner o con **Modifica** nella card Kanban.
2. Nella sezione Checklist aggiungi «Aggiornare il changelog» e «Verificare gli artefatti» con Invio.
3. Premi **Aggiorna** per salvare.
4. Alla successiva modifica spunta i passaggi completati e salva. Quando tutto il lavoro è concluso, porta il task in stato DONE.

---

## Sequenza di lavoro

1.  **Registrare le attività in arrivo**: Durante il giorno butta ogni idea in **In arrivo**; spostala in un progetto quando hai tempo.
2.  **Inizia la giornata**: Apri la Kanban, guarda la colonna "In corso".
3.  **Focus**: Clicca "Play" sul task più importante. Il timer parte, lo stato si aggiorna.
4.  **Esecuzione**: Lavora. Se hai bisogno di info, apri il task e controlla gli Allegati o la Checklist.
5.  **Completamento**: Quando hai finito, trascina la card in "Fatto". Ferma il timer se non l'hai già fatto.
6.  **Review**: A fine giornata, guarda la colonna "Fatto" per gratificarti del lavoro svolto!

---

## Capitolo successivo

Vedi il Capitolo 4: **Pianificazione e Gantt**.
