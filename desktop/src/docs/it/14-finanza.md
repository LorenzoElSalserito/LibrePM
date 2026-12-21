# Capitolo 14: Finanza di progetto

La pagina **Finanza** pianifica quanto spenderà il progetto, registra quanto spende e mostra a che punto è: budget con le loro versioni, finanziamenti, costi, tariffe orarie e analisi.

---

## Su quale progetto lavori?

La pagina **Finanza** non ha un selettore proprio: mostra sempre il **progetto attivo**, cioè quello scelto con il selettore progetto di Planner, Kanban, Gantt o Charter, oppure aprendo un progetto dalla pagina **Progetti**. All'avvio il progetto attivo è il primo della lista.

Se non c'è nessun progetto, la pagina mostra il messaggio *"Seleziona un progetto"*.

In alto trovi cinque schede: **Budget**, **Finanziamenti**, **Costi**, **Tariffe** e **Analisi**.

Chi vede il progetto legge tutte le schede. Per modificare budget, finanziamenti e tariffe serve il permesso di modificare i budget; per registrare i costi serve quello di gestire i costi (ruoli e permessi sono nel capitolo 6). Senza permesso non si può cambiare nulla e i pulsanti non compaiono.

---

## Scheda budget

### Gli stati di un budget
Un budget attraversa tre stati, mostrati accanto al nome e nell'elenco **Budget**:

| Stato | Cosa significa |
|-------|----------------|
| **Bozza** | Tutto si può cambiare: nome, voci, quantità e importi. Una bozza si può eliminare. |
| **Approvato** | Il budget in vigore. Gli importi pianificati sono bloccati; impegnato e previsione si aggiornano ancora e i costi si registrano sulle sue voci. Un progetto ha un solo budget approvato alla volta. |
| **Sostituito** | Una versione precedente, rimpiazzata da una revisione. Resta leggibile e non cambia più. |

Una breve nota sotto il nome dice cosa consente il budget selezionato.

### Creare un budget
1. Clicca **"Nuovo budget"**.
2. LibrePM crea una bozza chiamata "Budget" e la seleziona. Clicca sul nome per rinominarla.

L'elenco **Budget** mostra tutti i budget del progetto come *nome · versione · stato*. Scegline uno per vederne cifre e voci.

### Il riepilogo
Sopra le voci quattro cifre riassumono il budget selezionato:

*   **Pianificato**: la somma degli importi pianificati.
*   **Impegnato**: quanto è già impegnato (ordini, contratti).
*   **Speso**: i costi registrati sulle sue voci.
*   **Disponibile**: pianificato meno speso meno impegnato. Diventa rosso quando scende sotto zero.

### Soglia di avviso
Sotto il riepilogo, **Soglia di avviso (%)** stabilisce quando avvisare il responsabile del progetto: 80% se non scegli un altro numero intero da 1 a 100. Quando i costi registrati sul budget raggiungono quella quota del pianificato, e di nuovo al 100%, il proprietario del progetto riceve una notifica con il motivo **Sei responsabile**, una volta per ciascuna; se la spesa scende sotto, l'avviso torna pronto. La soglia si può cambiare su ogni budget non sostituito, passa alle revisioni e viaggia con l'export. Solo i ruoli che possono modificare il budget la salvano; la notifica si può disattivare nelle preferenze delle notifiche.

### Le voci di budget
In una bozza clicca **"Aggiungi voce"** per inserire una riga "Nuova voce di budget" nella categoria **Varie**. Le celle si modificano direttamente:

| Colonna | Cosa contiene |
|---------|---------------|
| **Nome** | Il nome della voce |
| **Categoria** | Personale, Fornitori, Software, Viaggi, Eventi, Attrezzature, Costi generali, Varie |
| **Quantità** e **Costo unitario** | Facoltativi: per esempio 12 giornate a 50,00. Quando ci sono entrambi, il pianificato è il loro prodotto e non si scrive a mano. |
| **Pianificato** | L'importo previsto a budget |
| **Impegnato** | L'importo già impegnato |
| **Effettivo** | La somma dei costi registrati nella scheda **Costi**, in sola lettura |
| **Previsione** | La tua stima a finire |

Testi e importi si salvano quando lasci la cella; la categoria si salva appena la scegli. L'**icona cestino** a fine riga chiede conferma (*"Eliminare questa voce?"*): la voce se ne va con i costi registrati su di essa. La riga **Totale** somma le colonne degli importi.

### Approvare un budget
In una bozza clicca **"Approva"** e conferma. Il budget entra in vigore e i suoi importi pianificati si bloccano. Se c'è già un altro budget in vigore LibrePM rifiuta: in quel caso cambia il budget in vigore con una revisione.

### Rivedere il budget in vigore
Per cambiare il piano di un budget approvato:

1. Selezionalo e clicca **"Nuova revisione"**. LibrePM crea una bozza con il numero di versione successivo e una copia di ogni voce, senza costi.
2. Cambia il piano della revisione: importi, quantità, nuove voci. Le voci copiate dal budget in vigore non si possono eliminare se hanno costi o finanziamenti registrati: porta il loro pianificato a zero.
3. Clicca **"Approva"**. La revisione entra in vigore, la versione precedente diventa **Sostituito** e i costi registrati su di essa passano alle voci corrispondenti della revisione.

Per ogni budget in vigore può essere aperta una sola revisione alla volta. Se, mentre la revisione è aperta, si registra un costo su una voce del budget in vigore che la revisione non ha più, l'approvazione viene rifiutata: sposta prima quel costo su un'altra voce.

### Cronologia
**"Cronologia"** apre il registro di ciò che è cambiato nel budget selezionato e nelle versioni che rivede, dal più recente: voci aggiunte ed eliminate, ogni valore modificato (da cosa a cosa), approvazioni e sostituzioni, con data, versione e autore.

### Eliminare un budget
**"Elimina budget"** compare solo per le bozze. Chiede conferma e rimuove la bozza con le sue voci.

---

## Scheda finanziamenti

Clicca **"Aggiungi fonte di finanziamento"** per creare una riga "Nuova fonte di finanziamento" di tipo **Interno**. Anche qui ogni cella si modifica direttamente:

| Colonna | Cosa contiene |
|---------|---------------|
| **Nome** | Il nome della fonte |
| **Tipo** | Interno, Bando, Sponsor, Donazione, Co-finanziamento |
| **Importo totale** | L'importo messo a disposizione |
| **Valuta** | Codice valuta (predefinito EUR) |
| **Stato** | Attivo, In Sospeso, Esaurito, Annullato |
| **Nome contatto** / **Email contatto** | Il riferimento presso il finanziatore |
| **Vincolato** | Casella da spuntare se i fondi hanno un vincolo d'uso |

Quando spunti **Vincolato** appare sotto la riga un campo *"Descrizione restrizione..."* (con l'icona lucchetto) dove spiegare il vincolo.

L'**icona cestino** chiede conferma (*"Eliminare questa fonte di finanziamento?"*). Se non ci sono fonti vedrai *"Nessuna fonte di finanziamento"*. Le fonti annullate non contano nella copertura.

---

## Scheda costi

La scheda **Costi** è il registro delle singole spese.

1. In **Registra un costo** scegli la **Voce di budget**, la **Data** (oggi per impostazione predefinita), l'**Importo** e una **Descrizione**.
2. Clicca **"Registra"**: il costo compare nell'elenco e si somma all'effettivo della voce.

Sono proposte solo le voci delle bozze e del budget in vigore: le versioni sostituite non ricevono nuovi costi. Il costo prende la valuta della sua voce.

*   La **matita** apre il costo sul posto: correggi importo, data, descrizione o spostalo su un'altra voce; gli effettivi di entrambe le voci seguono. Clicca **"Salva modifiche"** (oppure **"Annulla"**).
*   Il **cestino** chiede conferma (*"Eliminare questo costo?"*) e toglie l'importo dall'effettivo della sua voce.

I costi richiedono una voce di budget: se il progetto non ne ha, la scheda invita ad aggiungerne una prima nella scheda **Budget**.

---

## Scheda tariffe

Le tariffe orarie trasformano in costo il tempo registrato sul progetto (capitolo 3 e pagina **Registrazione tempo**).

1. In **Aggiungi una tariffa** scegli a chi **Si applica**: **Tutto il progetto**, oppure una persona tra proprietario e membri.
2. Indica la **Tariffa oraria**, **Valida dal** e, se la tariffa finisce, **Valida fino al**. Lascia vuoto l'ultimo giorno per una tariffa ancora in uso.
3. Clicca **"Aggiungi"**.

Ogni ora registrata si valorizza alla tariffa della persona in quel giorno; se la persona non ne ha, a quella del progetto. I periodi della stessa tariffa non possono sovrapporsi: chiudi la vecchia (indicando l'ultimo giorno) prima di aggiungere la successiva. La **matita** modifica una tariffa, il **cestino** la elimina dopo una conferma.

---

## Scheda analisi

Se il progetto non ha ancora un budget, la scheda mostra *"Crea un budget per visualizzare le analisi"* e solo il report per periodo.

Altrimenti le analisi si basano sul budget in vigore; se non c'è, sulla bozza con la versione più alta. Trovi:

*   **Le cifre del budget**: pianificato, impegnato, speso, disponibile e previsione, con la barra **Tasso di consumo** (speso sul pianificato: verde sotto la soglia di avviso, giallo dalla soglia, rosso dal 100%).
*   **Costo del tempo registrato**: le ore registrate, il loro costo alle tariffe del progetto e quanto il budget pianifica per il personale. Le ore senza tariffa sono contate a parte, con il promemoria di aggiungerne una in **Tariffe**.
*   **Copertura finanziaria**: i finanziamenti del progetto, quanta parte del pianificato coprono e il **Gap** in rosso se manca qualcosa.
*   **Effettivo per categoria**: i costi raggruppati per categoria.
*   **Costi per periodo**: scegli **Dal** e **Al** (per impostazione predefinita l'anno in corso; al massimo cinque anni) e clicca **"Mostra"**. La tabella elenca, mese per mese, i costi per categoria, il costo del tempo registrato e il totale, con i totali del periodo in fondo.

---

## Esportazione e importazione

Il file di **"Esporta JSON"** (capitolo 12) porta con sé i budget con versioni e voci, i costi, i finanziamenti e le tariffe orarie del progetto. Le tariffe delle singole persone non si esportano, perché quelle persone potrebbero non esistere dove il file viene importato.

---

## Per iniziare

1. Scegli il progetto attivo (per esempio dal selettore del Planner).
2. Vai alla pagina **Finanza** → scheda **Budget** → **"Nuovo budget"**.
3. Aggiungi le voci con **"Aggiungi voce"** e compila i pianificati, oppure quantità e costo unitario.
4. Clicca **"Approva"** quando il piano è condiviso.
5. Nella scheda **Finanziamenti** registra chi finanzia il progetto; nella scheda **Tariffe** imposta la tariffa oraria.
6. Man mano che spendi, registra ogni spesa nella scheda **Costi** e aggiorna le colonne **Impegnato** e **Previsione**.
7. Quando il piano deve cambiare, crea una **revisione** e approvala.
8. Consulta la scheda **Analisi** per tasso di consumo, costo del tempo registrato, copertura e costi di un periodo.

---

## Capitolo successivo

Vedi il Capitolo 15: **Bandi e stakeholder**.
