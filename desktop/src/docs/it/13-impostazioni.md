# Capitolo 13: Impostazioni e preferenze

La pagina **Impostazioni** raccoglie preferenze, profilo, backup, feed calendario, notifiche e segnalazioni. Si apre dalla barra laterale o dal menu del profilo.

---

## Salvare le preferenze

In alto a destra della pagina trovi due pulsanti:
*   **"Salva modifiche"**: diventa **verde** quando ci sono modifiche non salvate (tema, lingua, backup automatico) ed è disattivato quando tutto è salvato.
*   **"Ripristina predefiniti"**: riporta le impostazioni ai valori originali (con conferma).

Le altre sezioni (profilo workspace, password, notifiche, export) agiscono **subito**, senza passare da "Salva modifiche".

---

## Aspetto

### Tema
Scegli tra due temi visivi:
*   **Chiaro**: Interfaccia pulita e luminosa.
*   **Scuro**: Interfaccia più scura, più riposante per gli occhi in condizioni di poca luce.

Il cambiamento si vede **subito** come anteprima; clicca **"Salva modifiche"** per renderlo permanente.

### Zoom dell'interfaccia
Ingrandisce o rimpicciolisce tutta l'interfaccia, dal 25% al 200%. Si applica subito e resta su questo computer. Da tastiera: **Ctrl +** e **Ctrl −** (su macOS **Cmd**) passano al livello successivo, **Ctrl 0** torna al 100%.

### Densità
**Compatta** (predefinita) mostra più righe nelle tabelle e nel Gantt; **Comoda** lascia più spazio tra gli elementi. Si applica subito e resta su questo computer.

### Lingua
Scegli una delle lingue disponibili, ognuna indicata con il proprio nome (per esempio **Deutsch** o **Français**). Interfaccia, date e importi si aggiornano subito e la Guida si apre nella stessa lingua; salva per mantenere la scelta al prossimo avvio.

> **Nota:** la lingua di questa **Guida** si sceglie a parte, con il selettore in alto nella pagina Guide.

---

## Profilo workspace

Una serie di card con i profili disponibili (es. **Personale**, **Operazioni team**, **PM / PMO Light**, **No-Profit e donazioni**, **Bandi e finanziamenti**, **Agenzia / consulenza**, **Consorzio R&S**). Ogni card mostra una descrizione e i moduli associati; quello attivo ha il bordo blu e un segno di spunta. Clicca una card per attivarla: la scelta viene salvata subito.

### Moduli
Sotto i profili, gli interruttori **Moduli** accendono o spengono **Pianificazione** (pagine Gantt e Risorse), **Finanza**, **Bandi** e **Portfolio**. Un modulo spento esce dal menu; Finanza e Bandi chiudono anche i loro dati finché non li riaccendi. Non si cancella nulla: riaccendendo il modulo ritrovi tutto com'era. Scegliere un profilo imposta i moduli del profilo; finché non scegli un profilo né tocchi un interruttore, tutti i moduli restano accesi. Puoi scegliere il profilo anche durante la creazione del profilo utente (Capitolo 1).

---

## Flusso di lavoro

La scheda **Flusso di lavoro** decide quali cambi di stato ammette ogni tipo di attività, per tutto lo spazio di lavoro.
*   Scegli il **Tipo di attività**: la tabella ha una riga per lo stato di partenza e una colonna per lo stato di arrivo.
*   Spunta i cambi ammessi e premi **Salva il flusso di lavoro**. Per esempio, per i difetti puoi ammettere solo «Da fare → In corso» e «In corso → Fatto».
*   Un tipo senza nessuna spunta resta **libero**: può passare a qualsiasi stato. **Ammetti ogni cambio** torna a questa situazione.

Con un flusso impostato, Kanban ed editor propongono solo gli stati ammessi e LibrePM rifiuta gli altri cambi da qualsiasi punto.

## Sicurezza

### Cambia password
Compila **Password attuale**, **Nuova password** e **Conferma password** (ogni campo ha un pulsante con l’icona di un occhio per mostrare o nascondere il testo), poi clicca **"Cambia password"**.
*   La nuova password deve avere almeno **4 caratteri** e i due campi devono coincidere.
*   Se il tuo profilo non ha ancora una password, lascia vuota "Password attuale".

### Rimuovi password
Il pulsante **"Rimuovi password"** toglie la password dal profilo; richiede la **Password attuale**. Senza password chiunque usi il computer potrà aprire il tuo profilo.

> **Password dimenticata?** Si recupera dalla schermata di accesso, confermando il proprio username (Capitolo 1).

---

## Calendario esterno (iCal)

LibrePM espone un **feed iCal** personale con:
*   i task **assegnati a te**, non archiviati, che hanno una scadenza o un inizio pianificato;
*   le **milestone** dei progetti che puoi leggere, con il simbolo ◆ davanti al titolo.

Nella card trovi:
*   **Link**: il tuo indirizzo personale, in sola lettura, con il pulsante **Copia**. Sotto compare quando un calendario lo ha letto l'ultima volta.
*   **Rigenera token**: crea un nuovo link dopo conferma; il precedente smette di funzionare.
*   **Disattiva il feed**: dopo conferma il link smette subito di funzionare e la card lo segnala. **Attiva con un nuovo link** riaccende il feed con un indirizzo nuovo.

> **Raggiungibilità:** il link punta al backend in esecuzione sul tuo computer (`localhost`). Funziona con le app calendario installate sullo stesso computer mentre LibrePM è aperto; servizi online come Google Calendar non possono raggiungerlo.

La pagina Integrazioni mostra la stessa card (Capitolo 12).

---

## Connessione database

Nell’app desktop scegli **SQLite** locale oppure **MariaDB** condiviso. La voce **Database attivo** indica il motore realmente in uso; i campi del modulo descrivono la configurazione da applicare.

1. Seleziona **Tipo database**. Per MariaDB compila **Host**, **Porta**, **Nome database**, **Utente database** e **Password database**. Ogni campo resta modificabile per correggere errori.
2. Mantieni **TLS con verifica del certificato e del nome host** per una connessione protetta. Disattivalo solo su una rete di prova controllata.
3. Premi **Prova connessione**: controlla accesso e compatibilità senza modificare lo schema remoto. Database estranei o di versione incompatibile vengono rifiutati.
4. Se il database è vuoto, compare **Inizializza schema vuoto**. La conferma di sistema crea solo lo schema LibrePM: nessun dato SQLite viene copiato. Lo schema inizializzato rimane anche se il successivo cambio di connessione fallisce.
5. Premi **Applica e riavvia** e conferma. L’app riavvia il backend locale e chiede un nuovo accesso ai profili del database scelto. La configurazione viene salvata dopo la verifica del backend. In caso di errore tenta il ritorno alla connessione precedente; correggi i parametri e riprova.

**Ricorda password nel portachiavi di sistema** è disponibile soltanto con un archivio protetto del sistema operativo. Altrimenti la password rimane in memoria per la sessione: alla riapertura premi **Configura database** nella finestra di avvio e reinseriscila. Nessuna password viene salvata in chiaro; lasciare il campo vuoto conserva una password già disponibile solo per la stessa destinazione. Cambiare host, porta, database, utente o TLS richiede di reinserirla.

**Recupero:** se il server è irraggiungibile o la configurazione è errata, **Configura database** è accessibile prima dell’accesso. Correggi i campi oppure scegli SQLite e applica. Tornare a SQLite riapre l’archivio locale conservato; i dati remoti restano sul server. Il cambio non unisce né trasferisce archivi.

Nel browser o con un backend gestito esternamente, la configurazione resta di competenza dell’amministratore. Per collaborazione e backup condivisi vedi **Capitolo 21**.

---

## Backup e sincronizzazione

### Backup automatico
Un interruttore che memorizza la tua preferenza (attivo di default). Viene salvato con **"Salva modifiche"**.

> **Stato attuale:** in questa versione non c'è un processo che esegua backup programmati in base a questo interruttore: non considerarlo una copia di sicurezza.

### Backup completo (database e allegati)
*   **"Salva un backup completo (.zip)"** (bordo blu): salva in un unico file `LibrePM-backup-….zip` il database locale (tutti i profili), **tutti gli allegati** e un elenco con la dimensione e l'impronta SHA-256 di ogni file.
*   **"Ripristina un backup completo"** (bordo rosso): dopo la conferma, LibrePM **controlla ogni file** del backup con la sua impronta prima di toccare qualsiasi dato. Se un file è cambiato, manca o è in più, il ripristino si ferma con un messaggio che dice cosa non torna e **non viene ripristinato nulla**. Se il controllo riesce, LibrePM riavvia il backend: il database e gli allegati attuali vengono messi da parte in `config/backup` (accanto al file `.db`, nella cartella dati) e sostituiti da quelli del backup, file per file.
*   Serve spazio libero sul disco pari almeno alla dimensione del backup, più un margine: altrimenti il controllo non parte e i dati restano come sono.

### File del database (.db)
*   **"Esporta database (.db)"** (bordo blu): salva una copia completa e coerente del database locale (tutti i profili) in un file `LibrePM-db-….db` scelto con la finestra di sistema.
*   **"Importa database (.db)"** (bordo rosso): ripristina un file `.db` esportato in precedenza, **sostituendo tutti i dati correnti**. Dopo la conferma LibrePM:
    1.  controlla che il file sia davvero un database LibrePM integro e non creato da una versione più recente (altrimenti lo rifiuta senza toccare nulla);
    2.  salva una **copia di sicurezza** del database attuale in `config/backup/librepm-before-import-….db` dentro la cartella dati (la trovi con **"Apri cartella dati"** nel menu del profilo);
    3.  riavvia il backend, applica il file e ricarica l'app.

Durante il ripristino compare un indicatore di avanzamento; non chiudere l'app finché non si ricarica.

> **Database condiviso (MariaDB):** se l'amministratore ha configurato un database condiviso, i pulsanti del file `.db` e del backup cifrato sono **disattivati** con un avviso: con un server condiviso il backup è compito dell'amministratore (Capitolo 21). Puoi comunque usare l'export/import **JSON** in Integrazioni (Capitolo 12).

### Backup cifrato

La passphrase rimane nel campo quando cambi visibilità o altre impostazioni. Uscendo dalla pagina o ricaricando l’app devi reinserirla.
Inserisci una **Passphrase** (almeno 4 caratteri) e clicca **"Esporta cifrato"**: LibrePM salva un file `LibrePM-encrypted-….enc.json` contenente il database cifrato con **AES-256-GCM**. Conserva la passphrase in un luogo sicuro: senza di essa il file non può essere decifrato.

Per ripristinarlo inserisci **la stessa passphrase** e clicca **"Importa backup cifrato"**, poi scegli il file. Il ripristino funziona come l'import del `.db` (verifica, copia di sicurezza, riavvio). Con una passphrase sbagliata compare un errore e i dati attuali restano invariati.

---

## Aggiornamenti e copia automatica

Quando installi una nuova versione, LibrePM può dover aggiornare la struttura dell'archivio. Prima di farlo salva da solo una **copia di sicurezza** in `backups/pre-migration_v…_….db`, dentro la cartella dati (la trovi con **"Apri cartella dati"** nel menu del profilo). Con un database MariaDB condiviso la copia è un file `.zip` con tutte le tabelle. Tiene le ultime cinque copie e, finché un aggiornamento non riesce, anche quella fatta prima del primo tentativo. Le copie sono leggibili solo dal tuo account utente. Se la copia non riesce, l'aggiornamento non parte e i dati restano come prima.

### Se l'aggiornamento non riesce

LibrePM mostra una finestra con al massimo quattro scelte:

*   **"Ripristina la copia"** (solo per un archivio locale con una copia): rimette l'archivio com'era prima dell'aggiornamento. L'archivio non aggiornato non viene cancellato: resta in `backups/failed-upgrade_….db`. LibrePM poi si chiude: riaprilo con la versione che usavi prima, oppure attendi una correzione.
*   **"Apri la cartella dei log"**: mostra i file di registro.
*   **"Esporta la diagnostica"**: salva un file di testo con le sole righe utili a capire il problema. LibrePM toglie i dati riconoscibili che riesce a individuare (email, codici fiscali, IBAN, numeri di telefono, numeri lunghi, testi tra virgolette, indirizzo del database condiviso, il tuo nome utente nei percorsi): controlla comunque il file prima di inviarlo.
*   **"Esci"**.

### Completa i dati

Un aggiornamento non cancella mai dati. Quando LibrePM non sa con certezza dove collocarne alcuni, li mette al posto più probabile e ti chiede di confermare nella pagina **"Completa i dati"**. La voce compare in Strumenti solo quando ci sono casi in attesa, con il loro numero accanto.

1.  Un riquadro mostra quanti casi aspettano la tua conferma; clicca **"Inizia"**.
2.  Vedi un caso alla volta: a sinistra i dati com'erano, a destra dove vanno. Puoi lasciare la proposta e cliccare **"Conferma"**, oppure scegliere un altro progetto e cliccare **"Sposta qui"**.
3.  **"Più tardi"** passa al caso successivo senza decidere.

I casi risolti restano elencati, con la scelta fatta e la data. Solo chi può modificare un progetto può risolverne i casi; per sponsor e donatori serve il permesso di modificare i portatori di interesse.

Dall'adozione con AssociaGo arrivano anche proposte di collegamento: a sinistra il riferimento di AssociaGo, a destra il progetto o la persona di LibrePM, già scelto quando il nome corrisponde. **Collega** lo collega, **Tieni come riferimento** lo lascia com'è. Queste proposte le vede e le risolve solo il profilo che ha fatto l'abbinamento.

---

## Preferenze notifiche

Una tabella con un tipo di evento per riga (es. *Nuova Nota*, *Task Assegnato*, *Menzione*, *Richiesta di Connessione*, *Scadenza in Avvicinamento*, *Soglia Budget*, *Approvazione Richiesta*) e due colonne di canale: **In-App** (la campanella) e **Desktop** (notifica di sistema). Spunta o togli la spunta: ogni modifica viene salvata subito.

Tre pulsanti applicano un preset a tutta la tabella:
*   **Tutti**: tutti gli eventi attivi.
*   **Essenziali**: task assegnati, menzioni, scadenze in avvicinamento e richieste di approvazione.
*   **Solo critiche**: solo scadenze in avvicinamento e soglie di budget.

---

## Diagnostica

Il pulsante **"Genera pacchetto diagnostico"** scarica un file ZIP utile per la risoluzione dei problemi. Controlla il contenuto del pacchetto prima di condividerlo.

---

## Segnalazione bug

Per inviare una segnalazione:
*   Clicca **"Segnala un bug"** (pulsante giallo con icona busta).
*   Nell'app desktop si apre il tuo client email con un messaggio pre-compilato indirizzato allo sviluppatore.
*   Descrivi il problema e invia l'email.

---

## Informazioni

Una card che mostra:
*   **Versione**: numero di versione corrente di LibrePM.
*   **Copyright**: © Lorenzo DM 2026.
*   **Licenza**: AGPLv3.
*   **Sito web**: link a https://www.lorenzodm.it
*   **Supporto**: un invito a sostenere lo sviluppo, con il pulsante **"Donazioni"**.
*   **Piattaforma**: Desktop (Electron) o Web.

Le stesse informazioni sono disponibili dal menu del profilo → **Info LibrePM**.

---

## I tuoi dati

In fondo alla pagina, la card **"I tuoi dati"** offre **"Esporta i miei dati"** e **"Richiedi cancellazione dati"**. Sono descritti nel **Capitolo 18** (Privacy e Conformità).

---

## Archivio remoto dei documenti

In **Impostazioni → Archivio remoto** puoi inviare una copia dei documenti approvati su un server o un cloud tuo. I documenti restano comunque su questo computer.
*   **Server WebDAV** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): indirizzo, utente e una **password per app**, creata nelle impostazioni di sicurezza del server. Per un Nextcloud LibrePM suggerisce l'indirizzo giusto.
*   **Cartella cloud sincronizzata**: una cartella tenuta dall'app desktop del tuo cloud. LibrePM scrive solo nella cartella; l'invio lo fa l'app del cloud.

**Prova la connessione** verifica che l'archivio risponda e accetti la scrittura. Senza https sono ammessi solo server della tua rete. Un server con un certificato proprio va confermato con **Fidati di questo certificato**, dopo averne verificato l'impronta; se il certificato cambia, la copia si ferma e te lo dice.
La password resta nel portachiavi del sistema e non arriva mai al resto dell'app. Le copie finiscono in `Suite/LibrePM/<progetto>/documents/<anno>/`, ciascuna con un file `.sha256` per verificarla. Con **Copia ogni documento quando viene approvato** la copia parte da sola; altrimenti usa il pulsante della nuvola nel registro documenti. Una copia non riuscita non blocca mai il lavoro: l'ultimo esito resta visibile qui.

## Suite con AssociaGo

In **Impostazioni → Suite con AssociaGo** abbini LibrePM ad AssociaGo installato su questo computer. Dopo l'abbinamento ogni app può cercare e collegare le schede dell'altra: progetti, attività, milestone e deliverable viaggiano solo come riferimento, cioè codice di registro, nome e stato. Persone, importi, descrizioni e dati personali non passano mai.
*   **Abbina da AssociaGo**: premi **Mostra un codice di abbinamento** e scrivi il codice di otto caratteri in AssociaGo, in Impostazioni › Suite. Il codice vale cinque minuti e una volta sola; dopo cinque codici sbagliati l'abbinamento si blocca per cinque minuti.
*   **Abbina con il codice mostrato da AssociaGo**: con AssociaGo aperto l'indirizzo si compila da solo; altrimenti scrivi quello che AssociaGo mostra. Sono ammessi solo indirizzi di questo computer.

AssociaGo vede solo i progetti che può leggere il profilo che ha fatto l'abbinamento. Quando crei un progetto, completi un deliverable o invii un rendiconto del bando, LibrePM lo segnala ad AssociaGo; se AssociaGo è chiuso l'avviso aspetta e riprova da solo, e in **Eventi per AssociaGo** puoi vedere lo stato e premere **Riprova ora**. Solo il profilo che ha fatto l'abbinamento può annullarlo; i riferimenti già ricevuti restano leggibili.

**Adozione**: se hai usato AssociaGo prima di LibrePM, o il contrario, il profilo che ha fatto l'abbinamento trova la sezione **Adozione**. **Leggi i riferimenti di AssociaGo** mostra quanti riferimenti ci sono per tipo; per ogni tipo scegli se proporli come progetti, come persone o tenerli come riferimenti, poi premi **Crea le proposte**. LibrePM cerca per nome, senza badare ad accenti, maiuscole e punteggiatura, il progetto o la persona corrispondente e propone il collegamento solo se ne trova uno solo. Nulla si collega da solo: ogni proposta aspetta in **Completa i dati**. Un progetto collegato mostra il riferimento di AssociaGo in **Dettaglio progetto → Info**.

**Rete locale**: se AssociaGo funziona su un altro computer della stessa rete, accendi **Rete locale** in fondo alla scheda: scegli l'indirizzo di questo computer e la porta (47812 se non la cambi), leggi l'avviso e spuntalo. LibrePM risponde allora solo alla suite, con una connessione cifrata e un proprio certificato, e solo a indirizzi della rete locale, mai a indirizzi pubblici. Per abbinare, chi mostra il codice mostra anche l'**impronta del certificato**; chi scrive il codice preme **Leggi l'impronta**, controlla che sia la stessa gruppo per gruppo e la conferma. Da quel momento ogni app accetta solo quel certificato: se cambia, le chiamate vengono rifiutate e serve un nuovo abbinamento. Il certificato vale cinque anni; un mese prima della scadenza compare un avviso. **Rigenera** crea un nuovo certificato e annulla gli abbinamenti nella rete locale. **Spegni la rete locale** chiude subito la porta.

## API locale

In **Impostazioni → API locale** permetti ad altri programmi su questo computer, per esempio uno script o un assistente, di leggere e modificare i tuoi dati con un token personale. L'API locale resta disattivata finché un profilo non la attiva: prima compare un avviso da leggere e confermare con **Ho capito**. LibrePM risponde solo ai programmi di questo computer; quelli di altri computer vengono sempre rifiutati.
*   **Token personali**: in **Nuovo token** scegli un nome, i permessi, area per area (progetti, attività, metriche e report, riunioni, wiki, registro dei documenti, iterazioni e versioni, tempo registrato, scadenze dei bandi) e la scadenza, da 7 a 365 giorni. Il token compare una volta sola: copialo subito, perché LibrePM ne conserva solo un'impronta.
*   **Permessi**: un token agisce come il tuo profilo, nei progetti che puoi aprire e con i permessi che vi hai. Un token di sola lettura non modifica nulla e nessun token va oltre i permessi del profilo.
*   **Limiti**: ogni token fa al massimo 120 richieste al minuto, oltre le quali il programma deve attendere; ogni profilo tiene fino a 20 token.
*   **Indirizzo**: la porta cambia a ogni avvio di LibrePM. Un programma legge quella attuale nel file `config/backend.port` della cartella dati di LibrePM (`.librepm` nella tua cartella personale); la configurazione per gli assistenti IA lo fa da sola.
*   **Revoca**: **Revoca** chiede conferma e ferma subito il token; un token scaduto smette di funzionare da solo. Eliminando un profilo si eliminano anche i suoi token.

Quando l'API è attiva la scheda ne mostra l'indirizzo e quello della descrizione delle rotte in formato OpenAPI (`openapi.json`, e `openapi-areas.json` per riunioni, wiki, documenti, iterazioni, tempo e bandi), che un programma legge con il suo token. Se la disattivi, nessun token viene accettato finché non la riattivi.

**Assistenti IA (MCP)**: con l'API attiva, la scheda mostra la configurazione da copiare in un assistente IA di questo computer che supporta MCP. L'assistente avvia LibrePM in modalità server MCP con un tuo token e vede solo gli strumenti che i permessi del token consentono: per esempio, con un token di sola lettura non può creare né modificare attività. LibrePM non avvia mai l'assistente né il server da solo; revocando il token l'assistente perde subito l'accesso. Ciò che un assistente legge viene inviato all'azienda che lo gestisce. Dagli solo i permessi che gli servono.

Per collegare un assistente crea un token, scegli l'assistente nella scheda, premi **Copia** e incolla dove la scheda indica. Apri LibrePM prima dell'assistente e lascialo aperto mentre lo usi: se l'assistente è partito prima, riavvialo. Con l'AppImage la configurazione contiene il percorso del file: dopo un aggiornamento dai al nuovo file il nome e la posizione del vecchio, oppure sostituisci il percorso nella configurazione dell'assistente. Per cambiare una configurazione già aggiunta, per esempio con un nuovo token, sostituisci quella vecchia invece di aggiungerne un'altra; con Claude Code esegui prima `claude mcp remove --scope user librepm`. Per trovare un progetto serve anche il permesso **Leggere i progetti**. Un esempio per ciascuno:

*   **Claude Desktop**: incolla la configurazione nel file che si apre da **Settings → Developer → Edit Config**, riavvia Claude Desktop e chiedi «Quali scadenze dei bandi cadono nei prossimi due mesi?». Permesso: **Leggere le scadenze dei bandi**.
*   **Claude Code**: esegui il comando in un terminale, poi chiedi «Leggi la pagina wiki con i passi dell'installazione e aggiungi quello che è cambiato oggi». Permessi: **Leggere la wiki** e **Scrivere nuove versioni delle pagine wiki**; le versioni precedenti della pagina restano.
*   **Codex**: aggiungi le righe alla fine di `~/.codex/config.toml`, poi chiedi «A che punto è l'iterazione attiva e quante ore ho registrato questa settimana?». Permessi: **Leggere iterazioni e versioni** e **Leggere il tempo registrato**.
*   **Gemini CLI**: aggiungi la configurazione a `~/.gemini/settings.json`, poi chiedi «Riassumi il verbale dell'ultima riunione e aggiungi un'azione per ogni punto aperto». Permessi: **Leggere le riunioni** e **Aggiungere azioni alle riunioni**; ogni azione diventa un'attività del progetto, senza assegnatario.
*   **Altri assistenti**: aggiungi la configurazione al loro file MCP, poi chiedi «Quali documenti sono ancora in revisione?». Permesso: **Leggere il registro dei documenti**.

LibrePM non dice all'assistente chi partecipa a una riunione, chi è responsabile di un documento o chi ha registrato del tempo: del tempo l'assistente vede i totali e le tue registrazioni. Legge però i nomi scritti nei testi, per esempio in un verbale.

## Plugin

In **Impostazioni → Plugin** installi un plugin: un file JSON, il *manifest*, che aggiunge campi propri ai task, tipi di task basati su quelli esistenti (per esempio un «turno di volontariato» costruito su una riunione) ed elenchi salvati di task. Un plugin è solo una descrizione: non esegue codice e non può leggere né inviare i tuoi dati.

*   **Prima di installare**: scegli il file in **Manifest del plugin (JSON)**. Se qualcosa non va, la scheda elenca ogni problema con la sua posizione nel file. Altrimenti mostra nome, versione, autore e cosa il plugin potrà fare, con i suoi campi, tipi ed elenchi; **Installa plugin** si attiva solo dopo aver spuntato **Ho letto cosa aggiunge il plugin**.
*   **Nei progetti**: un plugin installato non cambia nulla finché un progetto non lo attiva. Chi gestisce il progetto lo attiva in **Dettaglio progetto → Moduli → Plugin**; disattivandolo, i valori restano per quando lo riattiva.
*   **Nei task**: con un plugin attivo, l'editor del task ha la scheda **Plugin** con i campi che il plugin aggiunge. Se il task è del tipo su cui il plugin costruisce un suo tipo (per esempio una riunione), **Tipo del plugin** lo trasforma in quel tipo e mostra i suoi campi. Ogni valore è controllato sui limiti del plugin prima del salvataggio, che si fa con **Salva i valori del plugin**, a parte rispetto ai campi del task.
*   **Elenchi**: gli elenchi salvati dei plugin attivi compaiono in **Dettaglio progetto → Elenchi**, come tabella dei task che vi corrispondono, con le colonne e l'ordine scelti dal plugin.
*   **Aggiornare**: un manifest con lo stesso identificativo e una versione più recente sostituisce quello installato; i valori dei campi tolti, o che non rispettano più i nuovi limiti, vengono eliminati, e la scheda lo dice prima.
*   **Rimuovere**: **Rimuovi** toglie il plugin da tutti i progetti ed elimina ogni valore che conservava.

## Sostegno al progetto

**Sostieni LibrePM** apre una finestra interna con questi importi. Il richiamo compare dopo l’accesso una volta per mese di calendario locale e una volta dopo un aggiornamento quando è nota la versione precedente, per profilo su questo dispositivo; chiuderlo non disattiva i mesi successivi. Non viene mostrato sopra un altro dialogo applicativo.

| Importo | Sostegno proposto |
| --- | --- |
| 5 € | una sera di correzioni |
| 10 € — Suggerito | una nuova funzione più vicina |
| 25 € | un mese di manutenzione su tre sistemi |
| 50 € | una settimana intera di sviluppo |
| Altro importo | importo libero su PayPal |

Ogni importo fisso apre il destinatario PayPal già usato da LibrePM, con cifra e valuta EUR precompilate. **Altro importo** apre la stessa pagina senza cifra. Scegli e conferma sul sito PayPal; il richiamo non conferma che sia avvenuto un pagamento. Serve una connessione Internet per usare PayPal, mentre la finestra e le funzioni locali restano disponibili offline.

Il pulsante **Sostieni LibrePM** è fisso in cima al pannello destro, sopra i contenuti dinamici che scorrono separatamente. Se chiudi il pannello, lo trovi in fondo alla barra sinistra. Per tornare al lavoro usa **Continua a lavorare**, la chiusura, **Esc** o un clic fuori dalla finestra. La chiusura del richiamo aperto dal pannello o dalla barra sinistra restituisce il focus al pulsante.

## Capitolo successivo

Vedi il Capitolo 14: **Finanza di progetto**.


## Privacy e informativa

Ogni salvataggio di una connessione MariaDB apre prima un avviso privacy: leggi le responsabilità del titolare, scarica il modello ODT e spunta la presa d’atto per continuare. Questo passaggio si ripete a ogni salvataggio remoto, anche durante il recupero prima dell’accesso. L’avviso richiama fornitore e collocazione del server e responsabilità del trattamento.

La presa d’atto non dimostra che le persone registrate abbiano ricevuto o firmato l’informativa. Consegna del documento adattato e conservazione delle firme restano responsabilità del titolare. Il modello comune della suite è un punto di partenza in italiano, da completare e verificare prima dell’uso.
