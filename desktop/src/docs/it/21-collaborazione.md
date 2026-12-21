# Capitolo 21: Database condiviso e collaborazione

Il desktop usa un database locale per impostazione predefinita. Un amministratore può configurare MariaDB per consentire a più computer di lavorare sugli stessi progetti.

LibrePM supporta lavoro locale e collaborazione tramite **database condiviso**.

---

## Modalità locale (predefinita)

Di base LibrePM salva tutto in un database **SQLite** nella cartella dati del tuo computer (il percorso lo trovi nel Menu Profilo → **Apri cartella dati**).
*   Le funzioni locali non richiedono Internet né un server esterno: l’app avvia il backend Java locale.
*   Più profili sullo stesso computer condividono lo stesso database: ognuno entra con la propria password.
*   Gli altri computer non vedono i tuoi dati: per spostarli usa l'export del database o il backup cifrato (Capitolo 13) oppure l'export/import JSON (Capitolo 12).

---

## Modalità condivisa (MariaDB)

Un **amministratore** può collegare LibrePM a un database **MariaDB** condiviso. Così più installazioni desktop leggono e scrivono gli stessi dati: progetti, task, note, messaggi, file allegati, notifiche, membri del team.

### Configurazione desktop e amministrazione

Da **Impostazioni → connessione database** puoi scegliere MariaDB, correggere tutti i parametri, provare la connessione e applicarla con riavvio del backend locale. Se l’avvio fallisce, **Configura database** compare nello splash e permette il recupero prima dell’accesso. Il normale avvio non mostra questo pulsante. Il **Capitolo 13** descrive password, TLS, inizializzazione e ritorno a SQLite.

L’amministratore prepara un database vuoto e un utente con i permessi necessari. L’inizializzazione dalla UI richiede una conferma e crea solo lo schema, senza copiare dati locali. Ogni installazione si collega allo stesso database con i parametri corretti. TLS, firewall, backup e ripristino del server restano responsabilità dell’amministratore.

Il provisioning e l’eventuale importazione di un archivio SQLite esistente restano disponibili come operazioni amministrative esplicite tramite CLI e variabili `LIBREPM_DB_*`, documentate nel `README.md` del progetto e in `deploy/README.md`. Il cambio di connessione dalla UI non esegue tale importazione.

---

## Cosa cambia per te

Quando il tuo LibrePM è collegato al database condiviso:

### Profili
La schermata **"Seleziona un profilo"** (Capitolo 1) mostra i profili di **tutte le persone** registrate nel database condiviso. Ognuno entra con la propria password. Evita l'accesso automatico sui computer usati da più persone.

### Progetti e ruoli
Vedi i progetti di cui sei **membro**. Il proprietario li condivide aggiungendo i colleghi dalla pagina **Team** (Capitolo 6), con uno di questi ruoli:
*   **OWNER** e **ADMIN**: possono fare tutto nel progetto.
*   **EDITOR**: può leggere e modificare.
*   **VIEWER**: può solo leggere.

### Cosa protegge LibrePM e cosa no
LibrePM controlla ogni richiesta: chi la fa, il suo ruolo nel progetto e se l'elemento appartiene davvero a quel progetto.
*   Chi non è membro non vede né modifica nulla del progetto: budget, spese, bandi, sponsor, donatori, fasi, revisioni di stato, pacchetti di evidenze, report.
*   Un **VIEWER** legge ma non modifica.
*   Un elemento di un altro progetto non si raggiunge passando da un progetto in cui sei membro.
*   Sponsor e donatori appartengono al progetto in cui li registri: non compaiono negli altri progetti.

Questi controlli evitano errori e accessi involontari dall'interfaccia. **Non sono una barriera contro chi ha le credenziali del database**: ogni computer collegato a MariaDB le possiede, e con un client SQL si leggono e si modificano i dati direttamente. Per questo:
*   collega al database condiviso solo computer e persone di fiducia, come per una cartella di rete;
*   usa un utente MariaDB dedicato a LibrePM, TLS e una rete protetta (Capitolo 13);
*   se servono confini più rigidi tra persone, l'amministratore può pubblicare LibrePM come server raggiungibile in HTTPS, con accesso autenticato (`deploy/README.md`): le credenziali del database restano solo sul server.

### Note condivise
Le note collegate a un **progetto** o a un **task** (Capitolo 5) sono visibili a tutti i membri del progetto:
*   Tutti i membri (OWNER, EDITOR, VIEWER…) possono **leggere** le note degli altri.
*   Tutti i membri, **VIEWER compresi**, possono anche **scrivere** note su task e progetti: a differenza dei Messaggi, le note non seguono il ruolo di sola lettura.
*   Solo **l'autore** può modificare o eliminare la propria nota; per gli altri è in sola lettura.
*   Il riquadro **Note collegate** di un task mostra solo le note dei progetti di cui sei membro, e solo l'autore di una nota può collegarla ad altri elementi.
*   Le note di un task o di un progetto compaiono in ordine cronologico, anche quando due colleghi scrivono nello stesso istante.
*   Quando qualcuno crea una nota, gli altri membri ricevono una notifica **"Nuovo commento"** nella campanella.
*   Nella pagina Note, gli ambiti **Tutti / in arrivo / inviate** ti aiutano a separare le note ricevute da quelle scritte da te.

### File e allegati condivisi
Gli allegati dei **task** (Capitolo 3) e i **File del progetto** della Dashboard sono salvati **nel database**, non solo sul disco di chi li carica. Per questo un collega su un altro PC li vede nell'elenco e li apre con un clic.
*   Tutti i membri del progetto (VIEWER compresi) possono **vedere e scaricare** i file.
*   **Caricare** file richiede il permesso di modifica (OWNER, ADMIN, EDITOR); i VIEWER non possono caricare.
*   Solo **chi ha caricato** un file può eliminarlo, e l'eliminazione vale per tutti.
*   Chi non è membro del progetto non vede i file e non può scaricarli né caricarne.
*   Quando qualcuno aggiunge un file, gli altri membri ricevono una notifica **"Nuovo file"** nella campanella: il pulsante **Apri i file** porta al task (nel Planner) o alla Dashboard del progetto.
*   Massimo **50 MB** per file. Sul tuo PC LibrePM tiene una copia dei file già aperti nella cartella dati (`assets`), così le aperture successive sono immediate.
*   I file caricati prima di questa versione erano solo sul PC di chi li aveva caricati: vengono copiati nel database automaticamente al successivo avvio di LibrePM **su quel PC**. Finché non succede, gli altri vedono il file in elenco ma il download risponde che il contenuto non è ancora disponibile.

Se un caricamento fallisce, il file resta in **File da caricare** con il motivo. **Riprova** recupera lo stesso tentativo senza aggiungere una seconda copia. **Scarta caricamento** rimuove soltanto il tentativo dalla coda locale: eventuali file già ricevuti restano sul server e nell’elenco, che viene ricaricato. Puoi così salvare le altre modifiche anche dopo un rifiuto definitivo del file. La coda dura fino alla chiusura del task o alla ricarica della pagina. **Ricarica allegati** aggiorna i file salvati.

> **Nota:** anche in modalità locale i file vengono salvati nel database SQLite: se la cartella `assets` va persa, LibrePM li ricrea alla prima apertura.

### Messaggi
La pagina **Messaggi** (Capitolo 19) mostra la stessa conversazione di progetto su tutti i computer.

### Quanto è "in tempo reale"?
LibrePM non usa una connessione in diretta: le pagine si aggiornano leggendo il database.
*   I **Messaggi** si aggiornano da soli ogni 10 secondi.
*   Il contatore della **campanella** si aggiorna ogni 30 secondi.
*   Le altre pagine mostrano le modifiche dei colleghi quando le riapri o usi il loro pulsante di aggiornamento.

---

## Conflitti di sincronizzazione

La pagina **Conflitti sincronizzazione** (titolo **"Revisione conflitti"**) serve a risolvere a mano i casi in cui la stessa informazione esiste in due versioni diverse, una **locale** e una **remota**, che LibrePM non riesce a unire da solo.

*   Se tutto è in ordine vedrai *"Nessun conflitto in sospeso"*: è la situazione normale.
*   Se ci sono conflitti, un badge giallo accanto al titolo ne mostra il numero. A sinistra c'è l'elenco: tipo di elemento, momento in cui il conflitto è stato rilevato e, per le attività, il titolo.
*   Clicca un conflitto per vedere le due versioni campo per campo, con **"Versione locale"** e **"Versione remota"** affiancate; le righe diverse sono evidenziate.
*   Scegli:
    *   **"Mantieni locale"**: riscrive la versione locale. Vale solo per le attività, e solo per i campi che un branch può proporre: titolo, descrizione, date pianificate, scadenza e stima. Se cambiano date o stime, LibrePM ricalcola il piano.
    *   **"Accetta remoto"**: mantiene la versione attuale senza cambiare nulla. Per gli altri tipi di elemento è l'unica scelta.
*   Un avviso conferma la risoluzione e il conflitto sparisce dall'elenco. Serve il permesso di modificare l'elemento.

> **Nota:** con il database condiviso tutti scrivono direttamente sugli stessi dati, quindi di norma questa pagina resta vuota.

---
