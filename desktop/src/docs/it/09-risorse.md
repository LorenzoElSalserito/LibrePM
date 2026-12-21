# Capitolo 9: Risorse e carichi di lavoro

La pagina **Risorse**, intitolata **Risorse & carico**, mostra la distribuzione del lavoro nel progetto e i confronti tra stime e ore registrate.

---

## La griglia delle Risorse

La vista principale è una **tabella a griglia** con:
*   **Righe**: una riga per ogni membro del progetto, con avatar (cerchio con iniziali) e nome, fissa a sinistra. Se ci sono task senza assegnatario nel periodo, compare anche una riga **"Non assegnato"**.
*   **Colonne**: una colonna per giorno dell'intervallo selezionato, con l'abbreviazione del giorno della settimana e il numero del giorno.
*   **Celle**: le ore di lavoro stimate per quel membro in quel giorno (es. "2.5h"). Le celle senza carico restano vuote.
*   **Ultima colonna (est. / act.)**: per ogni membro, il totale delle ore **stimate** e, sotto, delle ore **effettive** dei task del periodo. Il valore effettivo è rosso se supera la stima,  verde altrimenti.

### Da dove vengono le ore
Il carico si basa sull'**effort stimato** dei task assegnati al membro (Capitolo 3):
*   Se il task ha **inizio e fine pianificati**, l'effort viene distribuito in parti uguali su tutti i giorni dell'intervallo.
*   Se ha solo una **scadenza**, tutto l'effort viene conteggiato nel giorno della scadenza.
*   I task senza date, senza effort stimato o archiviati non vengono conteggiati.

### Codifica colori
Le celle sono colorate per mostrare istantaneamente il livello di carico:
*    **Ottimale (≤ 4h)** (verde): carico sano.
*    **Pieno (4h - 8h)** (giallo): a capacità.
*    **Overload (> 8h)** (rosso): carico oltre la soglia prevista.

Una **legenda** sotto la tabella ricorda i colori. Passando il mouse su una cella appare un tooltip con le "ore stimate".

Colori e legenda compaiono solo a chi gestisce il gruppo del progetto. Gli altri vedono le ore pianificate senza alcun giudizio sul carico.

---

## Controlli

*   **Selettore progetto** (nella barra superiore e nella barra strumenti della pagina): scegli di quale progetto visualizzare le risorse. Vengono elencati i progetti non archiviati; all'apertura è selezionato il primo.
*    **Aggiorna** (barra superiore): ricarica i dati.
*   **Data inizio**: scegli il primo giorno dell'intervallo da visualizzare.
*   **Durata intervallo**: scegli quanti giorni mostrare:
    *   **7 giorni**: focus sulla settimana.
    *   **14 giorni**: vista di due settimane.
    *   **21 giorni**: prospettiva di tre settimane.
    *   **30 giorni**: panoramica di un mese.

---

## Dettagli task per cella

Clicca su qualsiasi cella della griglia per vedere quali task pesano su quel membro in quel giorno.

Si apre una finestra **"Attività: nome membro"** che mostra:
*   Il giorno selezionato (**"Giorno:"**).
*   La lista dei task, ognuno con:
    *   Titolo del task.
    *   Effort stimato in minuti (o **"Non impostato"**).
    *   Pulsante **"Rimuovi assegnazione"** (icona persona con X): toglie l'assegnatario dal task.
*   Se non ci sono task: "Nessun task assegnato in questa data."

---

## Gestione membro

Clicca sul **nome di un membro** nella colonna sinistra per aprire la finestra **"Gestione membro: nome"**:
*   **Dettagli**: l'ID del membro.
*   Pulsante **"Rimuovi dal progetto"**: rimuove il membro dal progetto (con conferma). Come nella pagina Team, solo il **Proprietario** del progetto può farlo.

> **Suggerimento:** per aggiungere membri al progetto o cambiarne il ruolo usa la pagina **Team** (Capitolo 6).

---

## Capitolo successivo

Vedi il Capitolo 10: **Template e galleria**.
