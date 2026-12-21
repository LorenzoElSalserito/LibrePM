# Capitolo 4: Pianificazione e Gantt

Il **Gantt** mostra attività, date e dipendenze del progetto su una linea temporale.

---

## Cos'è un Gantt?

Il diagramma mostra le date in alto e i task lungo l’asse verticale.
Ogni task è una barra colorata che va da una data di inizio a una data di fine.

Più lunga è la barra, più tempo ci vuole.

Vai nella pagina **"Gantt"** nella barra laterale: il diagramma mostra i task del **progetto corrente**, che puoi cambiare con il selettore in alto.

### Da dove arrivano le date?
Le barre usano l'**Inizio pianificato** e la **Fine pianificata** del task (sezione "Planning & Gantt" dell'Editor Task, Capitolo 3). Se un task non le ha, LibrePM le stima per poterlo comunque disegnare:
*   **Inizio**: dalla scadenza meno la durata stimata (effort), oppure il giorno prima della scadenza, oppure la data di creazione.
*   **Fine**: dalla scadenza, oppure inizio + effort, oppure inizio + 1 giorno.

Queste stime servono solo alla visualizzazione: per una pianificazione precisa, imposta le date nell'editor.

---

## Dipendenze

In un progetto complesso, non puoi fare tutto insieme.
Esempio: "Prima devo comprare la vernice (task A), poi posso dipingere il muro (task B)".


Una dipendenza dice: **"Il task B dipende dal task A"**.
Nel Gantt appare come una **freccia** che collega A a B.

Il motore di pianificazione supporta quattro tipi di dipendenza:
*   **FS (Finish-to-Start)**: Il più comune. B inizia dopo che A finisce.
*   **SS (Start-to-Start)**: B inizia quando A inizia.
*   **FF (Finish-to-Finish)**: B finisce quando A finisce.
*   **SF (Start-to-Finish)**: B finisce quando A inizia.

### Da dove arrivano?
Le dipendenze di un task si gestiscono nell'Editor Task, nel riquadro **Predecessori** della sezione "Pianificazione e Gantt" (visibile per i task già salvati):
1.  Scegli il **Predecessore**, cioè il task che deve venire prima.
2.  Scegli il **Tipo di collegamento**: Fine-inizio, Inizio-inizio, Fine-fine o Inizio-fine.
3.  Se serve, indica un **Ritardo in giorni lavorativi** (un numero negativo fa sovrapporre i due task).
4.  Premi **Aggiungi predecessore**. La X accanto a un predecessore lo rimuove.

Un collegamento che farebbe aspettare due task a vicenda (A dopo B e B dopo A, anche passando per altri task) viene rifiutato con un messaggio. Le dipendenze si creano anche avviando un progetto da un **template della galleria** (Capitolo 10) che le prevede.

### Cosa succede se un task cambia?
Ogni task ha una **Modalità di pianificazione**, nella sezione "Pianificazione e Gantt" dell'Editor Task:
*   **Automatica** (predefinita): quando un predecessore si sposta oltre il suo inizio, il task viene spinto in avanti al **primo giorno lavorativo** consentito, saltando fine settimana e festività del calendario di lavoro, e mantiene la sua durata in giorni lavorativi. Un task non viene mai tirato indietro: se il predecessore si anticipa, resta dov'è.
*   **Manuale**: il task mantiene le date che imposti, anche se un predecessore si sposta.

Se un task ha l'inizio e un effort stimato ma non la fine, la fine pianificata si calcola dall'effort, contando solo il tempo lavorativo. Le milestone restano a durata zero (fine = inizio).

---

## Milestone

Le **milestone** rappresentano traguardi del progetto.
Non sono cose da fare (durano zero minuti), ma sono **traguardi importanti**.
Esempio: "Consegna del progetto", "Approvazione cliente", "Lancio sito web".

Nel Gantt le Milestone sono evidenziate in **arancione** (nella legenda sono indicate da un rombo).
Servono per vedere subito le date cruciali.

### Come crearle?
Nell'Editor Task, nel campo **"Tipo"**, scegli **"Milestone"**.
Automaticamente la fine pianificata coincide con l'inizio e l'effort diventa "0 min".

---

## Muoversi nel tempo

### Modalità vista
In alto a destra, troverai tre **pulsanti vista** per cambiare la scala temporale:
*   **Giorno**: Vedi ogni singolo giorno — ideale per la pianificazione a breve termine.
*   **Settimana**: Vedi il progetto per settimane — la vista predefinita.
*   **Mese**: Vedi il quadro generale — ideale per progetti a lungo termine.

La modalità selezionata appare in grassetto.

Il pulsante flottante **"Oggi"** nell'angolo del diagramma riporta la vista sulla data odierna (il Gantt si centra su oggi anche all'apertura).

### Funzionalità interattive
*   **Trascinare una barra**: sposta il task nel tempo; le maniglie ai lati della barra (visibili passandoci sopra) ne cambiano l'inizio o la fine. Al rilascio LibrePM salva le nuove date, mantenendo l'ora del giorno che il task aveva, e rilegge il diagramma: i task automatici che lo seguono si spostano. Se il salvataggio non riesce, compare un messaggio e la barra torna al suo posto. I task riepilogativi non si trascinano: le loro date seguono i sotto-task.
*   **Click**: mostra un riepilogo (titolo, eventuale badge del percorso critico, tipo, inizio, fine, avanzamento, stato e, se scegli una baseline, le date approvate e lo scostamento).
*   **Doppio click**: apre l'Editor Task per aggiornare dettagli, date, effort, modalità di pianificazione e predecessori. Alla chiusura il diagramma si aggiorna.
*   **Avanzamento**: la percentuale che imposti nell'editor dell'attività (**Avanzamento (%)**, Capitolo 3) o trascinando la piccola maniglia alla fine della parte colorata della barra; la modifica è salvata subito. Finché un'attività non ha un avanzamento impostato, il grafico lo stima dalla checklist, altrimenti dal rapporto tra effort effettivo e stimato. I task in uno stato completato valgono sempre 100%.

Chi può solo leggere il progetto vede il diagramma con l'avviso di sola lettura: le barre non si spostano e i pulsanti per aggiungere task non compaiono.

### Pulsanti barra strumenti
*   **Selettore progetto** e **+ Attività** nell'intestazione della pagina.
*   **Confronta con la baseline**: sceglie una baseline del progetto da mostrare sotto le barre (vedi sotto).
*   **Giorno**, **Settimana**, **Mese**: la scala temporale.
*   **PNG** e **PDF**: esportano il diagramma (vedi sotto).
*   **Aggiorna**: ricarica tutti i dati Gantt dal server.
*   **+ Aggiungi task**: crea un nuovo task direttamente dalla vista Gantt (apre l'Editor Task).

Se il progetto non ha task, vedrai un messaggio che ti invita ad aggiungere task con date di inizio e fine.

---

## La legenda

Quando il progetto ha dei task, accanto al titolo "| Timeline" appare una **legenda**:
*    **Critica** (rosso): task sul percorso critico.
*    **Milestone** (arancione): checkpoint a durata zero.
*    **Attività** (blu): task standard.
*    **Giorno non lavorativo** (colonne ombreggiate, nelle viste Giorno e Settimana): fine settimana e festività del calendario di lavoro.
*    **Baseline** (linea sottile sotto la barra): le date approvate, quando scegli una baseline.

I **Task riepilogativi** (tipo "Task riepilogativo") sono disegnati in **grigio scuro**.

---

## Confronto con la baseline

Una **baseline** è una fotografia del piano approvato, creata nella pagina **Charter** (Capitolo 8, "Baseline e varianza"). Nel Gantt, il menu **Confronta con la baseline** ne sceglie una: sotto ogni barra compare una linea sottile con le date approvate, e il riepilogo di ogni task indica le date della baseline e lo **scostamento in giorni** della fine (positivo se il task finisce più tardi del previsto). Scegli **Nessuna baseline** per toglierla.

---

## Esportare il diagramma

I pulsanti **PNG** e **PDF** salvano il diagramma così come lo vedi, con la vista e la baseline scelte: PNG come immagine, PDF come una pagina A4 orizzontale. Il nome del file contiene il nome del progetto e la data di oggi. L'esportazione avviene sul tuo computer: nulla viene inviato altrove.

---

## Codici WBS

Quando un task fa parte di una struttura WBS (Work Breakdown Structure), il suo **codice WBS** (es. "1.1", "1.2.3") appare davanti al titolo nella barra e nel riepilogo. Aiuta a identificare la posizione di ogni task nella struttura del progetto.

> **Nota:** Nella versione attuale l'interfaccia non ha un editor della struttura WBS: i codici compaiono solo per i task a cui è già stato assegnato un nodo WBS. Se nessun task ne ha uno, le barre mostrano semplicemente il titolo.

---

## Il percorso critico (critical path)

Alcuni task sono più importanti di altri per finire in tempo.
Se ritardi "Comprare le sedie", forse non succede nulla.
Ma se ritardi "Costruire il tetto", ritardi tutta la casa!

I task che non possono essere ritardati senza ritardare tutto il progetto formano il **Percorso critico**.
LibrePM li colora di **Rosso** nel Gantt e mostra il badge **CRITICAL** nel riepilogo. Tienili d'occhio!

Il percorso critico viene calcolato automaticamente dal **Planning Engine** di LibrePM usando l'algoritmo CPM (Critical Path Method), a partire dalle date pianificate e dalle dipendenze tra i task.

---

## Capitolo successivo

Vedi il Capitolo 5: **Note, indicatori e gestione dei dati**.
