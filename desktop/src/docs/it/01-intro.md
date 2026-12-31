# Capitolo 1: Introduzione e accesso

LibrePM permette di gestire progetti, attività, documenti e dati di pianificazione. Questo capitolo descrive accesso, profili e navigazione.

Il profilo desktop usa SQLite locale per impostazione predefinita. Le funzioni locali non richiedono Internet; un database condiviso richiede accesso alla rete configurata.

## Installare e aggiornare

Scarica LibrePM solo dalla [pagina delle release ufficiali](https://github.com/LorenzoElSalserito/LibrePM/releases). I pacchetti per Windows e macOS non sono ancora firmati digitalmente: alla prima apertura il sistema avvisa che l’editore è sconosciuto. È un avviso previsto.

**Windows**
1. Apri il file `librepm_v<versione>.exe`.
2. Nella finestra **Windows ha protetto il PC** seleziona **Ulteriori informazioni**.
3. Seleziona **Esegui comunque** e completa l’installazione.

**macOS**
1. Apri il file `.dmg` e trascina LibrePM nella cartella **Applicazioni**, poi apri l’app.
2. Quando macOS dice che non può verificare lo sviluppatore, chiudi il messaggio e apri **Impostazioni di Sistema › Privacy e sicurezza**.
3. Accanto al messaggio su LibrePM seleziona **Apri comunque** e conferma con la tua password.

Basta farlo una volta; dopo un aggiornamento l’avviso può comparire ancora una volta. Su macOS 15 e successivi il clic destro › Apri non basta più: usa **Apri comunque**. Il file `.dmg` è per i Mac con Apple silicon (M1 o successivi); i Mac con processore Intel non sono supportati. Se macOS dice che l’app «è danneggiata e non può essere aperta», apri **Terminale**, esegui `xattr -cr /Applications/LibrePM.app` e riapri l’app.

**Linux**
- AppImage: rendi eseguibile il file (`chmod +x librepm_v<versione>.AppImage`) e aprilo.
- Debian e Ubuntu: `sudo apt install ./librepm_v<versione>.deb`.
- Fedora fino alla 44: `sudo dnf install ./librepm_v<versione>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<versione>.rpm` (il pacchetto non è firmato, senza l’opzione zypper si ferma a chiedere). Dalla Fedora 45 il sistema rifiuta un pacchetto non firmato: installa LibrePM dal [repository firmato](https://lorenzoelsalserito.github.io/AppRelease/), che porta anche gli aggiornamenti.

**Aggiornare.** Installa la nuova versione sopra quella esistente: dati e impostazioni restano.

## Avviare l’applicazione

Apri LibrePM dal collegamento installato. L’applicazione avvia il backend Java e attende che sia disponibile prima di mostrare l’interfaccia. Non occorre avviare un server separato nella configurazione desktop. La chiusura dell’applicazione arresta il backend che ha avviato.

Se l’avvio non riesce, consulta il messaggio nella schermata iniziale. **Configura database** permette di correggere host, porta e credenziali MariaDB o tornare a SQLite prima dell’accesso. **Prova connessione** verifica i dati; **Applica e riavvia** applica la scelta dopo conferma. Puoi anche usare **Riprova**. La configurazione amministrativa di un database condiviso è descritta nel Capitolo 21.

> **Lavori in team?** Un amministratore può collegare più computer allo stesso database condiviso (MariaDB): così tu e i tuoi colleghi vedete gli stessi progetti, note e messaggi. Trovi tutto nel Capitolo 21.

---

## Passo 1: Chi sei tu? (il profilo)

Ogni persona che usa LibrePM ha un **Profilo**, protetto da una password.
Il profilo identifica l’utente nelle attività e conserva le sue preferenze.

### Scegli la lingua subito
In alto a destra della schermata di avvio c'è il pulsante della lingua, con il globo e il codice della lingua attuale (per esempio **IT**). Cliccalo per aprire l'elenco delle lingue, ognuna con il proprio nome, e sceglierne una ancora prima di entrare. Da tastiera: Invio apre l'elenco, le frecce si spostano, una lettera porta alla lingua che inizia con quella lettera, Esc chiude.

### Creare il tuo profilo
Al primo avvio non ci sono profili, quindi LibrePM ti mostra direttamente il modulo **"Crea il tuo profilo"**. (Se esistono già altri profili, clicca **"Crea nuovo profilo"** sotto l'elenco.)

1. **Username** *(obbligatorio)*: un identificativo univoco di almeno 3 caratteri (es. "mario.rossi").
2. **Nome visualizzato** *(obbligatorio)*: come vuoi essere chiamato (es. "Mario Rossi").
3. **Email** *(facoltativa)*: se la inserisci deve essere un indirizzo valido.
4. **Password** *(obbligatoria)*: almeno 8 caratteri, con almeno una lettera maiuscola, una minuscola, un numero e un carattere speciale (es. `!@#`). Il pulsante con l’icona di un occhio mostra o nasconde quello che scrivi.
5. Se vuoi, spunta **"Accedi automaticamente al prossimo avvio"**.
6. Clicca **"Crea profilo e inizia"**.

Se lo username è già usato, LibrePM te lo segnala sotto il campo.

#### Scegli il tuo workspace (facoltativo)
Subito dopo la creazione, se sono disponibili più profili di workspace, compare la schermata **"Scegli il tuo workspace"**: clicca il profilo che descrive meglio il tuo modo di lavorare, oppure **"Salta per ora"**. Potrai cambiarlo in seguito da **Impostazioni** → **Profilo workspace** (Capitolo 13).

 **Fatto!** Ora sei dentro.

### Entrare con un profilo esistente
Se ci sono già dei profili, vedrai la schermata **"Seleziona un profilo"**:
1. Clicca sulla card del tuo profilo (l'ultimo usato ha il badge **"Ultimo usato"**).
2. Scrivi la tua **Password** e clicca **"Accedi"** (o premi Invio). **"Annulla"** chiude il riquadro.

### Password dimenticata?
1. Seleziona il tuo profilo e clicca **"Password dimenticata?"**.
2. In **"Conferma username"** riscrivi lo username del profilo (deve corrispondere).
3. Inserisci **"Nuova password"** e **"Conferma nuova password"** (stesse regole della creazione).
4. Clicca **"Ripristina password"**: la password viene cambiata e entri direttamente.

### Accesso automatico
Sotto l'elenco dei profili c'è la casella **"Accedi automaticamente con l'ultimo profilo usato"**. Se è attiva quando accedi, al prossimo avvio LibrePM entra da solo con quel profilo **senza chiedere la password**: usala solo su un computer personale. L'accesso automatico si disattiva quando usi **Cambia profilo** o **Esci**.

### Eliminare un profilo
Ogni card ha un'**icona cestino** (**"Elimina profilo"**). Dopo la conferma il profilo viene eliminato: l'azione non si può annullare.

> **Profili separati:** sullo stesso computer puoi creare più profili, per esempio per distinguere attività di lavoro e personali.

---

## Struttura dell’interfaccia

L’interfaccia è organizzata in quattro aree.

### 1. La barra laterale (A sinistra)
La barra laterale permette di aprire le pagine dell’applicazione, organizzate nei gruppi Panoramica, Progetti, Pianificazione, Collaborazione, Gestione, Strumenti e Guida. Le voci seguono questo ordine:
*   **Dashboard**: Il cruscotto con i riassunti del tuo lavoro (Capitolo 5).
*   **In arrivo**: Cattura veloce di task da smistare poi nei progetti (Capitolo 3).
*   **Progetti**: Elenco dei progetti e accesso ai relativi dati (Capitolo 2).
*   **Charter**: Dashboard esecutiva con charter di progetto, OKR, rischi, deliverable e baseline (Capitolo 8).
*   **Galleria**: Template preconfigurati per avviare nuovi progetti rapidamente (Capitolo 10).
*   **Planner**: Elenco delle attività del progetto (Capitolo 3).
*   **Gantt**: Un diagramma temporale con dipendenze e milestone (Capitolo 4).
*   **Kanban**: Cartellini da spostare tra colonne (Capitolo 3).
*   **Calendario**: Una vista calendario dei tuoi task ed eventi (Capitolo 7).
*   **Risorse**: Carichi di lavoro e allocazione delle persone (Capitolo 9).
*   **Registrazione tempo**: Timer e inserimento manuale delle ore lavorate (Capitolo 20).
*   **Messaggi**: Le conversazioni condivise del progetto (Capitolo 19).
*   **Note**: Documenti Markdown condivisi con i membri del progetto (Capitolo 5).
*   **Team**: I membri dei tuoi progetti e i loro ruoli (Capitolo 6).
*   **Contatti**: La tua rete di altri utenti LibrePM (Capitolo 6).
*   **Finanza**: Budget, finanziamenti e costi (Capitolo 14).
*   **Bandi**: Bandi di finanziamento e relativi obblighi (Capitolo 15).
*   **Stakeholder**: Registro e mappa degli stakeholder (Capitolo 15).
*   **Controllo modifiche**: Richieste di modifica, branch e decisioni (Capitolo 16).
*   **Portfolio**: Programmi che raggruppano più progetti (Capitolo 17).
*   **Analisi**: Grafici e statistiche sulla tua produttività (Capitolo 11).
*   **Integrazioni**: Feed calendario, import/export dei dati (Capitolo 12).
*   **Conflitti sincronizzazione**: Revisione di eventuali conflitti di sincronizzazione (Capitolo 21).
*   **Impostazioni**: Aspetto, sicurezza, backup e preferenze (Capitolo 13).
*   **Guide**: Manuale utente nella lingua dell'interfaccia.

Tutte le voci sono sempre visibili, qualunque profilo di workspace tu abbia scelto. La barra laterale può essere **compressa** cliccando il pulsante con la freccia in basso: restano solo le icone (passaci sopra con il mouse per leggerne il nome).

> **Ultima pagina:** LibrePM ricorda l'ultima pagina che hai aperto e la ripropone al prossimo accesso.

### 2. La barra superiore (in alto)
A sinistra trovi il titolo della pagina dove ti trovi. Sul lato destro:

*   **Azioni pagina**: Pulsanti che cambiano in base alla pagina (es. "+ Nuovo progetto", ricerche, filtri).
*   **Campanella notifiche**: un badge rosso mostra quante notifiche non lette hai (il conteggio si aggiorna ogni 30 secondi). Clicca la campanella per vedere le notifiche **non lette**, ciascuna con il motivo, la frase che dice chi ha fatto cosa, la data e l’ora:
    *   **Menzione**: qualcuno ti ha nominato con **@** e il tuo nome utente in una nota, in un commento a un task o in una pagina wiki.
    *   **Assegnazione**, **Promemoria**, **Nuovo file**, **Nuovo commento**, **Revisioni e approvazioni**, **Contatti**: gli altri avvisi del lavoro di squadra.
    *   **Elemento seguito**: qualcun altro ha modificato un task, una pagina wiki, un documento, un budget o un bando che segui.
    *   **Sei responsabile**: la spesa di un progetto di cui sei responsabile ha raggiunto la soglia di avviso del budget, o l'intero pianificato.
    *   Il pulsante **Apri** porta a ciò di cui parla la notifica, nel suo progetto (per i file: **Apri i file**). **Segna letta** e **Segna tutte lette** la tolgono dall’elenco; **Tutte le notifiche** apre il centro notifiche.
*   **Centro notifiche**: raccoglie tutte le tue notifiche, anche già lette, dalla più recente. Puoi filtrarle per **motivo**, per **progetto** e **solo da leggere**, segnarle di nuovo da leggere o eliminarle (con conferma). Le notifiche dei progetti che non puoi più leggere non compaiono.
*   **Segui**: il pulsante con l’occhio su task, pagine wiki, documenti, budget e bandi. Chi segue un elemento riceve una notifica quando altre persone lo modificano, finché può leggerlo; il numero accanto dice quante persone lo seguono.
*   **Menziona**: negli editor delle note e della wiki apre l’elenco delle persone del progetto e aggiunge **@nomeutente** al testo. Al salvataggio solo le persone nominate per la prima volta, e che possono leggere quel testo, ricevono la notifica.
*   **Pannello ▸ / pannello ◂**: Mostra o nasconde il pannello informativo a destra.
*   **Menu profilo**: Le tue iniziali in un cerchio. Cliccaci sopra per aprire un menu con:
    *   Il tuo nome e username in alto.
    *   **Impostazioni**: Apre la pagina Impostazioni.
    *   **Info LibrePM**: Un popup con versione, sito web, copyright, licenza e il pulsante **"Donazioni"**.
    *   **Apri cartella dati**: Mostra in un avviso il percorso della cartella in cui LibrePM salva i tuoi dati.
    *   **Esporta dati (JSON)**: Esporta rapidamente in un file JSON tutti i progetti del profilo, come **"Esporta JSON"** in Integrazioni (Capitolo 12). Per un backup completo del database usa le Impostazioni (Capitolo 13).
    *   **Cambia profilo**: Torna alla schermata di selezione dei profili (con conferma).
    *   **Esci**: Chiude la sessione (con conferma) e disattiva l'accesso automatico.

### 3. L'area di lavoro (al centro)
L’area centrale mostra i contenuti della pagina selezionata, per esempio le card dei progetti o la lista del Planner.

### 4. Il pannello destro (lato destro)
**Sostieni LibrePM** resta fisso in cima al pannello destro e apre la finestra interna di sostegno. I contenuti informativi scorrono sotto il pulsante, senza coprirlo. Se nascondi il pannello, il comando resta disponibile in fondo alla barra sinistra.

Sul lato destro dello schermo c'è un **pannello informativo** che si adatta alla pagina in cui ti trovi. Può mostrare dettagli sull'elemento selezionato, statistiche e suggerimenti. In fondo dice se il database, il servizio e la rete sono disponibili. In una finestra stretta parte chiuso e si apre sopra la pagina.

Puoi mostrarlo o nasconderlo in qualsiasi momento con il pulsante **"Pannello"** nella barra superiore, oppure chiuderlo con **Esc**.

---

## Passo 3: La command palette (scorciatoia da professionista)

LibrePM ha una **Command palette** — una barra di ricerca rapida per muoverti e trovare le cose all'istante.

### Come aprirla:
Premi **Ctrl+K** (o **Cmd+K** su Mac). Premi di nuovo **Ctrl+K** o **Esc** per chiuderla.

### Cosa puoi fare:
*   **A campo vuoto** vedi le **Azioni** (**Nuovo progetto**, **Nuova riunione** nel progetto attivo, **Registra tempo**, **Esporta i dati**), gli elementi **Recenti** aperti dalla palette e **Vai a…** per ogni pagina che hai, compresa **Notifiche** (le pagine dei moduli disattivati non compaiono).
*   **Scrivendo** filtri azioni e pagine; la prima azione diventa **Crea l’attività «testo»**: con **Invio** l’attività nasce nel progetto attivo e si apre nel Planner. Da 2 caratteri in su LibrePM cerca anche in **attività, note, pagine wiki, documenti, riunioni, bandi e stakeholder**, solo dove il tuo ruolo li può leggere; scegli un risultato per aprirlo nel suo progetto.
*   Quando la ricerca trova attività, le prime tre compaiono anche fra le azioni come **Assegna a me: …**: sceglila per prendere l'attività (se il tuo ruolo può modificarla).
*   Usa le **frecce** per scorrere la lista e **Invio** per scegliere; **Tab** passa dal campo all’elenco dei risultati e ritorno, **Esc** chiude e riporta il focus dov’era.

---

## Scorciatoie da tastiera

| Scorciatoia | Cosa fa |
|-------------|---------|
| **Ctrl+K** | Apre/chiude la Command Palette |
| **Ctrl+N** | Va al **Planner** |
| **Ctrl+Shift+N** | Va alle **Note** |
| **Ctrl+L** | Blocca la sessione: torna subito alla selezione profili (senza conferma) e disattiva l'accesso automatico |
| **Esc** | Chiude il pannello destro, la Command Palette o la finestra aperta |

Su Mac usa **Cmd** al posto di **Ctrl**.

---

## Passo 4: Chiaro e scuro (temi)

LibrePM supporta due temi visivi:
*   **Chiaro**: Pulito e luminoso, ideale per lavorare di giorno.
*   **Scuro**: Riposante per gli occhi, perfetto per le sessioni notturne (è il tema predefinito).

Puoi passare da un tema all'altro in **Impostazioni** → **Aspetto** → **Tema**. L'anteprima è immediata; ricordati di salvare (Capitolo 13).

---

## Passo 5: La tua lingua

LibrePM è disponibile in italiano, inglese, tedesco, spagnolo, francese, olandese, polacco e portoghese. Scegli la lingua da **Impostazioni** → **Aspetto** → **Lingua**; dalla schermata di avvio la scegli con il pulsante della lingua in alto a destra.

> **Nota:** Nella pagina **Guide** puoi scegliere la lingua del manuale con un selettore dedicato, indipendente dalla lingua dell'interfaccia.

---

## Sostenere LibrePM

Alla prima apertura dopo l’accesso di ogni mese viene mostrato un richiamo a sostenere il progetto. Vale anche per l’accesso automatico ed è separato per profilo su questo dispositivo. Puoi chiudere il richiamo con **Continua a lavorare**, il pulsante di chiusura, **Esc** o un clic fuori dalla finestra. Non esiste un’opzione per disattivare i mesi successivi.

Il pulsante **Sostieni LibrePM** nella barra laterale permette di riaprire la finestra in qualsiasi momento, anche con la navigazione ridotta. Importi e modalità sono descritti nel Capitolo 13. La donazione è volontaria e si conferma su PayPal; l’app non avvia pagamenti automatici.

## Capitolo successivo

Vedi il Capitolo 2: **Progetti**.
