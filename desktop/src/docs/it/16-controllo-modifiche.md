# Capitolo 16: Controllo modifiche e branch

La pagina **Controllo modifiche** raccoglie richieste di modifica, branch di scenario e registro delle decisioni.

Lavora sul **progetto attivo** (scelto dal selettore progetto di Planner, Kanban, Gantt o Charter, o aprendo un progetto da **Progetti**). Senza progetti mostra *"Seleziona un progetto"*.

In alto trovi tre schede: **Richieste di modifica**, **Branch** e **Registro decisioni**.

> **Attenzione:** L’eliminazione di richieste e decisioni modificabili è immediata. Rimozione proposte ed eliminazione branch richiedono conferma. Le registrazioni di merge sono protette.

---

## Richieste di modifica

A sinistra c'è l'elenco delle richieste; a destra il modulo della richiesta selezionata.

### Creare una richiesta
1. Clicca **"Nuovo"**.
2. LibrePM crea una "Nuova richiesta di modifica" in **Bozza**, a tuo nome, e la apre a destra.
3. Compila titolo, priorità, ambito, descrizione, motivazione e impatto previsto. I campi di testo si salvano quando ne esci; priorità e ambito appena li scegli.

### Il percorso di una richiesta

Il menu **Stato** mostra solo i passaggi che puoi fare da lì:

*   **Bozza** → **Inviata**: chi scrive la richiesta la invia. Da **Inviata** può riportarla in **Bozza** per ritirarla.
*   **In revisione**, **Approvata** e **Rifiutata** li decide chi gestisce il progetto, cioè il proprietario o un amministratore. Un'approvazione si riapre riportandola in **In revisione**. Anche far uscire una richiesta da **In revisione** o da **Approvata** spetta solo a chi gestisce il progetto.
*   **Implementata** non si sceglie a mano: arriva quando si unisce un branch collegato alla richiesta.

Una richiesta approvata, rifiutata o implementata è un documento: il suo contenuto è in sola lettura. Si eliminano soltanto le bozze e le richieste rifiutate che non hanno branch o decisioni collegati.

Sotto il modulo trovi **Branch collegati** e **Decisioni collegate**: clicca un branch per aprirne l'anteprima.

---

## Branch

Un branch raccoglie proposte senza copiare i task. **Nuovo branch** crea uno scenario attivo. Gli stati selezionabili sono Attivo, Approvato, Rifiutato e Archiviato: **Unito** viene assegnato soltanto dal merge riuscito. La scheda del branch mostra la richiesta collegata e il suo stato.

### Proporre modifiche

1. Apri **Anteprima e unione** sul branch.
2. Per un'attività: sceglila e cambia titolo, descrizione, inizio e fine pianificati, scadenza o stima in ore, poi premi **Salva proposta**. Una descrizione vuota ne propone la rimozione. Il task originale resta invariato.
3. Per il budget, se puoi vederlo: in **Proponi modifiche al budget** scegli una voce e scrivi il nuovo importo pianificato. Le voci calcolate da quantità e costo unitario si cambiano in una revisione del budget, non qui.
4. Controlla la tabella **Valore iniziale**, **Valore proposto**, **Valore attuale**. **Aggiorna anteprima** rilegge i dati correnti.
5. Se compare un conflitto, rimuovi la proposta con conferma e ricreala sui valori aggiornati. Nessun dato viene sovrascritto per risolvere un conflitto.
6. Per le voci di un budget in vigore con una revisione in corso, il valore di partenza è quello della revisione, dove finirà l'importo. Se il budget viene sostituito, o nella revisione la voce sparisce o diventa calcolata, la proposta è segnalata e il branch non si unisce finché resta.

### Impatto e baseline

La sezione **Impatto** dice cosa cambierebbe: la fine del progetto (la data più lontana fra fine pianificata e scadenza), le ore stimate e, per chi vede il budget, il totale pianificato di ogni budget toccato. Con **Confronta con una baseline** vedi, per ogni attività proposta, la fine nella baseline, quella proposta e lo scostamento in giorni. Il confronto non scrive nulla.

### Proporre l'unione

**Proponi l’unione** crea la richiesta collegata, se il branch non ne ha una, con l'impatto sulla pianificazione già scritto, e la invia. Una richiesta copre un solo branch. I totali di budget restano fuori dal testo, perché la richiesta la leggono tutti i membri del progetto. Da quel momento le proposte sono bloccate: per cambiarle, la richiesta deve tornare in **Bozza**. Così chi approva vede esattamente ciò che verrà applicato.

### Unire le modifiche

Come proprietario o amministratore, premi **Unisci modifiche** su un branch attivo o approvato e conferma. Prima salva o scarta eventuali bozze.

*   Se il branch ha una richiesta collegata, deve essere **Approvata**; dopo l'unione diventa **Implementata**.
*   Per le voci di budget serve anche il permesso di modificare il budget. Un budget in bozza prende il nuovo importo subito. Un budget in vigore non cambia: l'importo va nella sua revisione in bozza, che LibrePM crea se manca e che poi si approva dal modulo Finanza. Un budget superato non accetta proposte.
*   Se cambiano date o stime, LibrePM ricalcola il piano del progetto.

Il server ricontrolla tutte le proposte: se una fallisce, nessuna viene applicata. Creazione o eliminazione di task, allegati e gli altri campi restano fuori dall'unione.

Dopo il successo, il branch e le decisioni associate diventano di sola lettura. **Unione verificata** identifica il merge registrato dal server; **Storico non verificato** indica un vecchio stato che non prova l’applicazione delle modifiche. Le proposte non supportate restano consultabili. Un branch con proposte o decisioni non può essere eliminato.

---

## Registro decisioni

Tiene traccia delle decisioni prese nel progetto, con data.

1. Clicca **"Aggiungi"**: LibrePM crea una "Nuova decisione" a tuo nome, con la data di oggi.
2. Su ogni voce puoi scrivere il **titolo** (prima riga), la **Decisione** e la **Motivazione**.
3. I testi si salvano quando esci dal campo.

A destra di ogni voce vedi la richiesta e il branch a cui la decisione è collegata, la data e l'**icona cestino** per eliminarla.

Le decisioni associate a un branch unito e la registrazione server del merge sono di sola lettura, con valori iniziali e finali conservati.

---

## Capitolo successivo

Vedi il Capitolo 17: **Portfolio e programmi**.
