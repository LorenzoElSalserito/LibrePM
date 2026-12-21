# Capitolo 7: Calendario

La pagina **Calendario** mostra i task, le milestone e i rilasci di versione nelle viste giorno, settimana, mese e agenda. Con il pulsante **Roadmap** la stessa pagina mostra le versioni, le milestone e le iterazioni mese per mese.

Sopra il calendario scegli quali progetti vedere:
*   **Questo progetto**: solo il progetto corrente (predefinito). Per cambiarlo usa il selettore in Planner, Kanban o Gantt, oppure apri un progetto dalla pagina Progetti.
*   **Tutti i progetti**: tutti i progetti che puoi leggere. Ogni elemento inizia con il nome del suo progetto.

---

## Cosa appare sul Calendario

Il Calendario legge i task dove sono e non ne crea copie (i task archiviati sono esclusi).
*   Se il task ha **Inizio pianificato** e **Fine pianificata**, appare come una barra che copre tutti i giorni dall'inizio alla fine.
*   Se ha solo una **Scadenza**, appare come un elemento di un solo giorno in quella data.
*   Una **milestone** (task di tipo Milestone) appare nel suo giorno con il simbolo **◆** davanti al titolo e il bordo pieno.
*   Una **versione** appare nel giorno di rilascio previsto, oppure nel giorno in cui è stata rilasciata, come **Versione** seguita dal nome, con il bordo tratteggiato.
*   I task senza date pianificate né scadenza non compaiono.

Quando in un giorno ci sono troppi elementi, compare un link "+ N altro": cliccalo per vederli tutti.

---

## Viste del Calendario

Il Calendario supporta quattro diverse viste:
*   **Mese**: Vedi l'intero mese a colpo d'occhio.
*   **Settimana**: Concentrati su una settimana con più dettaglio per giorno.
*   **Giorno**: Approfondisci un singolo giorno.
*   **Agenda**: Una semplice lista degli elementi, ordinata cronologicamente.

Passa tra le viste usando i pulsanti nella barra strumenti del calendario. Nella stessa barra trovi **Indietro**, **Oggi** e **Successivo** per scorrere il periodo visualizzato.

---

## Navigazione

L'intestazione in alto ti dà un controllo preciso sulla navigazione:

*   **Selettore mese**: Un menu a tendina che elenca tutti i mesi (nella tua lingua). Scegli qualsiasi mese per raggiungerlo direttamente.
*   **Selettore anno**: Un menu a tendina con gli anni (anno corrente ± 10). Passa tra gli anni istantaneamente.
*   **Pulsante oggi**: Clicca per tornare alla data odierna immediatamente.
*   **Pulsante aggiorna**: Ricarica i task dal server.

---

## Come si distinguono gli elementi

Ogni elemento ha lo sfondo chiaro e una barra colorata a sinistra; la **Legenda** nel pannello destro riassume i segni.
*   **Barra rossa**: task con la scadenza già passata e non ancora chiusi. Un task in scadenza oggi non è ancora in ritardo; i task **Fatto** o **Cancellato** non lo sono mai.
*   **Barra verde**: task **Fatto**.
*   **Barra blu**: task **In corso**.
*   **Barra grigia**: tutti gli altri task.
*   **◆ e bordo pieno**: milestone. **Bordo tratteggiato**: rilascio di versione.

Il colore non è mai l'unica indicazione: simbolo, bordo e testo dicono già di che elemento si tratta. Cliccando un task, il riquadro laterale ne mostra **stato** e **priorità**.

---

## Creare un task dal Calendario

Clicca su un giorno (o seleziona un intervallo) nel calendario per creare un nuovo task:

1. Si apre l'**Editor task** ("Nuovo task", vedi Capitolo 3) con le date già compilate: **Inizio pianificato** sul giorno cliccato, **Fine pianificata** e **Scadenza** sul giorno successivo.
2. Inserisci almeno il **Titolo**. Se vuoi, nel campo **Tipo** scegli ad esempio **Riunione**, **Chiamata**, **Appuntamento** o **Blocco task**.
3. Clicca **"Crea task"**.

Il task apparirà sul calendario (e anche in Planner, Kanban e Gantt).

Con **Tutti i progetti** il clic su un giorno non crea task: mostra solo il progetto corrente per aggiungerne uno.

---

## Visualizzare i dettagli

Clicca su un elemento del calendario per vederne il **titolo** e la **data** nel **pannello destro**.

Per modificare il task aprilo dal Planner o dalla Kanban.

---

## Statistiche del Calendario

Il pannello destro (**Calendario task**) mostra anche un riquadro **Statistiche**:
*   **Eventi in calendario**: Quanti task del progetto compaiono sul calendario.
*   **Task con scadenza**: Numero totale di task che hanno una scadenza impostata.
*   **Questo mese**: Quanti task cadono nel mese visualizzato (in base all'inizio pianificato o, in mancanza, alla scadenza).
*   **In ritardo**: Quanti task hanno superato la loro scadenza.

---

## Roadmap e versioni

Il pulsante **Roadmap**, accanto a **Calendario**, elenca mese per mese:
*   le **versioni**, con la data di rilascio prevista (o quella di rilascio) e quante delle loro attività sono completate;
*   le **milestone**, con lo stato **Da raggiungere** o **Raggiunta**;
*   le **iterazioni**, con il loro periodo (Capitolo 3).

Gli elementi senza data stanno in fondo, sotto **Senza data**. Con **Tutti i progetti** la roadmap mostra anche il nome del progetto di ogni elemento.

### Le versioni del progetto
Con **Questo progetto**, a destra compare il riquadro **Versioni**. Una versione raccoglie le attività che usciranno insieme, per esempio una nuova apertura dello sportello o un rilascio del sito.
*   **Nuova versione** chiede **Nome**, **Rilascio previsto** e **Descrizione**; **Crea versione** la aggiunge come **Pianificata**.
*   **Modifica** cambia nome, rilascio previsto e descrizione, anche dopo il rilascio; un campo lasciato vuoto viene cancellato. Una versione archiviata non si modifica più.
*   Assegni le attività a una versione dal campo **Versione** dell'editor del task, oppure dalla Kanban con le colonne per versione (Capitolo 3).
*   **Rilascia** segna la versione come **Rilasciata** con la data di oggi; **Archivia** la toglie dalle scelte dell'editor e della Kanban, lasciandola nella roadmap e nelle attività che la nominano.
*   **Elimina** è possibile solo per una versione ancora pianificata: le sue attività restano, senza versione.

Chi può solo leggere il progetto vede roadmap e versioni, senza i comandi per modificarle.

---

## Riunioni

Il pulsante **Riunioni**, accanto a **Roadmap**, raccoglie le riunioni di lavoro del progetto corrente: a sinistra quelle **In programma** e quelle **Passate**, a destra la riunione scelta. Le riunioni compaiono anche sul calendario, all'ora in cui si tengono, con il bordo pieno; una riunione annullata resta visibile, barrata. Cliccandone una, il pannello destro mostra quando e dove si tiene e il pulsante **Apri riunione**.

### Creare una riunione o una serie
**Nuova riunione** chiede **Titolo**, **Data**, **Inizio**, **Fine** e **Luogo o link**. Con **Ripeti** scegli **Ogni settimana**, **Ogni due settimane** o **Ogni mese**; in **Termina** indichi dopo quante riunioni (da 2 a 104) oppure in quale giorno, entro due anni. Ogni riunione della serie è una riunione a sé, con la sua agenda e le sue note. Una serie mensile iniziata il 31 torna al 31 nei mesi che ce l'hanno.

Nei **Dettagli** di una riunione di una serie scegli se modifiche ed eliminazione valgono per **Solo questa riunione** o per **Questa e le successive della serie**: titolo, luogo, scopo e uno spostamento di orario raggiungono anche le riunioni successive, mentre stato e note restano sempre solo su quella riunione.

### Agenda, partecipanti e note
*   L'**Agenda** è fatta di sezioni (per esempio «Avanzamento») con i loro punti in ordine; le frecce spostano sezioni e punti. **Modifica** apre i campi di un punto: **Minuti previsti**, **Presenta**, **Sezione**, **Task collegato**, **Note di preparazione** e **Cosa si è detto**. In alto a destra vedi quanti minuti prevede l'agenda rispetto alla durata della riunione; se li supera compare un avviso.
*   **Partecipanti** elenca le persone del progetto (una volta ciascuna) e gli ospiti, con la loro presenza: **Invitato**, **Presente**, **Assente** o **Giustificato**. Nessuno riceve inviti o messaggi.
*   **Note generali** raccoglie quanto detto fuori dai punti dell'agenda; si salvano con **Salva note**.

### Decisioni e azioni
*   Con **Registra decisione** la decisione entra nel registro delle decisioni di **Controllo modifiche** (Capitolo 16), collegata alla riunione e, se vuoi, a un punto dell'agenda. **Apri una richiesta di modifica** apre una richiesta di modifica in bozza con lo stesso titolo, il testo della decisione e la motivazione.
*   Ogni **azione** è un'attività del progetto: **Crea attività** la crea con assegnatario e scadenza e la segui nel Planner come le altre. Togliere un'azione dalla riunione non elimina l'attività.

Eliminando una riunione si eliminano agenda e note; le decisioni restano nel registro e le attività nel progetto.

### Gli appunti in PDF
**Appunti della riunione (PDF)** scarica gli appunti della riunione nella lingua dell'interfaccia: quando e dove, partecipanti, agenda con quanto detto, decisioni e azioni. Sono appunti di lavoro del progetto: per i verbali degli organi di un'associazione usa lo strumento dedicato.

Chi può solo leggere il progetto vede riunioni, agenda e note e scarica il PDF, senza i comandi per modificarli.

---

## Capitolo successivo

Vedi il Capitolo 8: **Charter e dashboard esecutiva**.
