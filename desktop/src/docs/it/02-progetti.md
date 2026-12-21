# Capitolo 2: Progetti

Un **progetto** riunisce attività, note e altri dati relativi a un obiettivo, per esempio una ristrutturazione o una campagna di marketing.

Attività e note sono collegate al progetto di appartenenza.

---

## Creare un progetto

### 1. Aprire l’elenco progetti
Clicca su **"Progetti"** nel menu a sinistra.

### 2. Inserire i dati
1. In alto a destra, c'è un bottone blu: **"+ Nuovo progetto"**. Clicca il pulsante.
   *   Se non hai ancora nessun progetto, al centro della pagina trovi anche il pulsante **"Crea progetto"**.
2. Apparirà una finestrella (un "popup") che ti chiederà due cose:
    *   **Titolo**: Scrivi un nome chiaro (es. "Sito web azienda"). È obbligatorio: finché è vuoto il pulsante "Crea" resta disattivato.
    *   **Descrizione**: Spiega cosa devi fare (es. "Rifare il design del sito web aziendale"). È opzionale, ma aiuta a ricordare.
    *   **Progetto padre**: lascia **"Nessuno (primo livello)"** per un progetto autonomo, oppure scegli un progetto attivo per creare un sottoprogetto.
3. Clicca su **"Crea"** (oppure premi Invio; **"Annulla"** per rinunciare).

Il progetto creato diventa automaticamente il **progetto corrente** (quello mostrato da Planner, Kanban, Gantt e Calendario).

> **Suggerimento:** Puoi creare un progetto anche dalla **Command palette**: premi **Ctrl+K** e, senza scrivere nulla nella ricerca, scegli **"Nuovo progetto"** dalla lista iniziale.

> **Chi può fare cosa:** chi crea il progetto ne è l'**OWNER**. Gli altri membri possono essere **EDITOR** (modificano) o **VIEWER** (sola lettura). Vedi il Capitolo 6.

---

## Sottoprogetti, stato e fase

Un progetto può contenere **sottoprogetti**, senza limiti di profondità: per esempio un programma con i suoi pacchetti di lavoro.

*   **Creare un sottoprogetto**: dai tre puntini (⋮) della card del progetto scegli **"Nuovo sottoprogetto"**: il progetto padre è già selezionato. In alternativa scegli il **Progetto padre** nella finestra "Nuovo progetto".
*   **Spostare un progetto**: nella scheda **Info** del Dettaglio Progetto cambia il **Progetto padre**, oppure scegli **"Nessuno (primo livello)"**. L'elenco non propone il progetto stesso né i suoi sottoprogetti, per evitare cicli.
*   **Nell'elenco** ogni sottoprogetto segue il suo padre, ha un bordo blu a sinistra e la riga **"Sottoprogetto di …"**; il padre mostra quanti sottoprogetti ha.
*   **Chi può farlo**: per creare o spostare serve il ruolo OWNER, ADMIN o EDITOR sul nuovo progetto padre. Chi modifica solo il sottoprogetto lo salva senza diritti sul padre; se non vede il padre, il campo mostra «Padre attuale (non condiviso con te)».

Nella scheda **Info** puoi anche indicare:

*   **Stato**: In linea, A rischio, Fuori controllo, In pausa, Chiuso. È la tua valutazione, distinta dal colore della salute calcolato sui task scaduti.
*   **Fase del ciclo di vita**: Idea, Avvio, Pianificazione, Esecuzione, Monitoraggio, Chiusura.

Entrambi compaiono sulla card come etichette con testo e icona. **"Non impostato"** li rimuove. L'archiviazione resta un'azione a parte (vedi sotto).

---

## Il colore della salute

Il bordo della card e la barra di avanzamento rappresentano la salute del progetto, calcolata dai task scaduti secondo le soglie descritte sotto. È distinta dallo **Stato** che scegli tu.

*   **Nessun bordo colorato (OK)**: Non ci sono task scaduti.
*   **Bordo giallo (WARNING)**: Da 1 a 3 task scaduti.
*   **Bordo rosso (CRITICAL)**: Più di 3 task scaduti. Anche la barra di avanzamento diventa rossa.

Un task è "scaduto" quando ha una scadenza già passata e non è nello stato DONE.

### Cosa mostra la card del progetto?
Ogni card del progetto mostra informazioni utili a colpo d'occhio:
*   **Descrizione**: Il testo che hai scritto alla creazione.
*   **Avanzamento task**: Un contatore che mostra i task completati sul totale (es. "3/10 attività").
*   **Conteggio ritardi**: Se ci sono task scaduti, appare un avviso rosso (es. "2 in ritardo").
*   **Barra di progresso**: Una barra sottile che mostra quanta parte dei task è stata completata.
*   **Icona archivio**: Se il progetto è archiviato, il titolo appare barrato con un'icona archivio e la card è grigia.

---

## Aprire, chiudere e archiviare

### 1. Aprire il progetto
Per consultare i dettagli del progetto, clicca sul bottone **"Apri progetto"** in fondo alla card (il pulsante è disattivato per i progetti archiviati). Questo apre la finestra **Dettaglio progetto**.

#### La finestra dettaglio progetto
La finestra contiene **quattro schede (tab)**:

*   **Info**: Qui puoi modificare **Nome progetto**, **Descrizione**, **Progetto padre**, **Stato** e **Fase del ciclo di vita**. Clicca **"Salva modifiche"** quando hai finito.
*   **Note**: Mostra le ultime note collegate al progetto. Con il pulsante **+** crei al volo una nuova nota di progetto (che si apre nella pagina Note); cliccando una nota la apri nella pagina Note. Se le note sono più di cinque compare il link **"Vedi tutti"**.
*   **Team**: Il pulsante **"Apri gestione team"** apre una finestra dove vedi i **Membri** del progetto con il loro ruolo (e puoi rimuovere chi non è OWNER con l'icona cestino) e, nella scheda **Aggiungi**, puoi aggiungere un utente LibrePM (**"Collega utente LibrePM"**) o creare un utente locale (**"Crea utente locale"**) scegliendo il **Ruolo** (Editore o Visualizzatore). Solo l'OWNER può aggiungere membri.
*   **Moduli**: Interruttori per abilitare o disabilitare i moduli funzionali del progetto: **Registrazione tempo**, **Pianificazione**, **Finanza** e **Bandi & stakeholder**. Clicca **"Salva modifiche"** per memorizzare la scelta.
*   **Tipi di attività offerti**: Nella stessa scheda scegli quali tipi di attività offre il progetto. Attività e attività di riepilogo sono sempre disponibili; le attività esistenti mantengono il loro tipo anche se lo spegni.
*   **Plugin**: In fondo alla scheda, chi gestisce il progetto attiva i plugin installati in **Impostazioni → Plugin**. L'interruttore ha effetto subito, senza **"Salva modifiche"** (Capitolo 13).

> **Nota:** Nella versione attuale le impostazioni della scheda Moduli vengono salvate nel progetto, ma tutte le pagine restano comunque raggiungibili dalla barra laterale.

In fondo alla finestra troverai:
*   **Elimina** (pulsante rosso, a sinistra): Elimina il progetto definitivamente (con conferma).
*   **Archivia / riapri** (pulsante grigio, a sinistra): Archivia un progetto finito o riapri uno archiviato.
*   **Vai a Planner** (pulsante verde, a destra): Imposta il progetto come corrente e salta alla vista Planner per iniziare a lavorare sui task.

### 2. Modificare il progetto
Hai sbagliato nome? Clicca **"Apri progetto"**, resta nella scheda **Info**, cambia il nome o la descrizione e clicca **"Salva modifiche"**.

I VIEWER non possono modificare il progetto, né archiviarlo o riaprirlo.

### 3. Azioni rapide dalla card
Ogni card del progetto ha un **menu tre puntini** (⋮) nell'angolo in alto a destra con azioni rapide:
*   **Archivia** (o **Riapri** se già archiviato): Metti il progetto in soffitta senza eliminarlo.
*   **Elimina**: Rimuovi il progetto permanentemente (con conferma).

### 4. Archiviare il progetto
Hai finito il lavoro? Non buttarlo via! Puoi metterlo in soffitta (**Archivio**).
1. Clicca sui tre puntini (⋮).
2. Scegli **"Archivia"**.
Il progetto sparirà dalla lista principale, ma non è perso! I suoi sottoprogetti restano dove sono e continuano a indicare il padre archiviato.

### 5. Rivedere i vecchi lavori
Vuoi vedere i progetti finiti?
1. In alto nella pagina Progetti, attiva l'interruttore **"Mostra archiviati"**.
2. Ora la lista mostra **solo** i progetti archiviati: sono grigi e con il titolo barrato per farti capire che sono chiusi. Disattiva l'interruttore per tornare ai progetti attivi.
3. Se vuoi riaprirne uno, clicca sui tre puntini e scegli **"Riapri"**.

---

## Eliminare per sempre (attenzione!)
Se hai creato un progetto per errore e vuoi cancellarlo definitivamente:
1. Clicca sui tre puntini (⋮).
2. Scegli **"Elimina"**.
3. Ti chiederà conferma (**"Eliminare il progetto?"**) con il pulsante **"Elimina progetto"**. Se confermi, il progetto **sparisce** con tutti i suoi task e le note. I suoi **sottoprogetti restano** e passano al primo livello. Usalo con cautela!

Puoi anche eliminare dall'interno della finestra **Dettaglio progetto** usando il pulsante rosso **"Elimina"** in basso a sinistra.

> **Nota:** Solo l'**OWNER** del progetto può eliminarlo. Se sei EDITOR o VIEWER, l'eliminazione viene rifiutata.

---

## Partire da un template
Non vuoi partire da zero? LibrePM offre una **Galleria** di template di progetto preconfigurati! Vai nella pagina **Galleria** nella barra laterale per sfogliare e usare i template. Maggiori dettagli nel Capitolo 10.

---

## Capitolo successivo

Vedi il Capitolo 3: **Task, Planner e Kanban**.
