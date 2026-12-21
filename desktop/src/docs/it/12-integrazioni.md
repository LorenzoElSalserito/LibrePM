# Capitolo 12: Importazione, esportazione e integrazioni

La pagina **Integrazioni**, intitolata **Integrazioni & dati**, gestisce feed calendario, repository di codice, importazione, esportazione e profili di mappatura.

Il pulsante **Aggiorna** nell'intestazione ricarica i profili di mappatura.

---

## Calendario esterno (iCal)

LibrePM genera un **feed iCal** (standard ICS) personale: un link che un'app calendario, come Microsoft Outlook o Apple Calendar, legge per mostrare le tue attività e le milestone dei tuoi progetti.

La card **"Calendario esterno (iCal)"** è la stessa delle **Impostazioni** (Capitolo 13): ciò che cambi qui vale anche lì.
*   Il campo in sola lettura con il link e il pulsante **Copia**.
*   **Rigenera token**: crea un nuovo link, dopo conferma. Il link precedente smette subito di funzionare e va aggiornato nei calendari dove l'avevi aggiunto.
*   **Disattiva il feed**: spegne il feed, dopo conferma. Nessun link funziona finché non scegli **Attiva con un nuovo link**.

---

## Webhook in uscita

Nella scheda **Webhook in uscita** scegli un programma che deve sapere cosa succede nei tuoi progetti: una chat di gruppo, un foglio di calcolo, uno script. Per ogni destinazione indichi un nome, l'indirizzo e gli eventi: progetto creato, task creato, task completato, deliverable completato, rendiconto inviato. Arrivano solo gli eventi dei progetti che il tuo profilo può leggere.

*   Gli indirizzi pubblici devono usare `https://`. Un indirizzo di questo computer o della rete privata è accettato solo se spunti **Consenti questo computer e la rete privata**.
*   Quando aggiungi la destinazione, LibrePM mostra **una sola volta** il **segreto di firma**: copialo nel programma che riceve.
*   Ogni richiesta porta l'intestazione `X-LibrePM-Signature`: `sha256=` seguito dall'HMAC-SHA256, calcolato con il segreto, del valore di `X-LibrePM-Timestamp`, di un punto e del corpo della richiesta. Il programma ricalcola la firma e scarta le richieste che non corrispondono. L'intestazione `X-LibrePM-Event` dice di quale evento si tratta.
*   Viaggiano solo codice, nome e stato del progetto e del task, mai descrizioni, persone o importi.
*   **Invia una prova** controlla subito la destinazione. Sotto **Ultime consegne** vedi l'esito di ogni invio: una consegna non riuscita viene ritentata da sola, con un'attesa che va da un minuto a sei ore, e si ferma dopo dieci tentativi. **Riprova ora** la rimanda subito.

---

## Repository di codice

La card **Repository di codice** collega al progetto selezionato una cartella di questo computer gestita con git, un repository GitHub o un progetto GitLab. Serve il permesso di modificare il progetto; chi legge il progetto vede l'elenco e il codice collegato alle attività.

### Collegare un repository

1. Premi **Aggiungi repository** e scegli **Cartella locale**, **GitHub** o **GitLab**.
2. Per una cartella locale indica il percorso o premi **Scegli…**: LibrePM la legge soltanto, con il comando `git` installato sul computer, e non la modifica mai. Su un'installazione server si possono collegare solo le cartelle consentite dall'amministratore.
3. Per GitHub scrivi `proprietario/repository`, per GitLab l'indirizzo dell'istanza (https) e `gruppo/progetto`. Il **token di accesso** è facoltativo e serve per i repository privati: resta cifrato e non viene più mostrato.

### Citare un'attività nel codice

Ogni attività ha un numero di registro. Scrivi `#12`, `LP#12` o `LP-12` nel messaggio di un commit, nel titolo o nella descrizione di una richiesta di unione, oppure usa il ramo che LibrePM propone: la scheda **Sviluppo** dell'attività mostra il **nome del ramo** (per esempio `lp-12-preparare-la-sala`) da copiare. Con **Analizza** LibrePM legge gli ultimi commit e i rami della cartella locale; con **Aggiorna** chiede a GitHub o GitLab le ultime richieste di unione. Ogni nuovo collegamento compare nella **Cronologia** dell'attività.

### Webhook firmati

Su un'installazione raggiungibile da GitHub o GitLab puoi attivare **Ricevi i webhook**. LibrePM mostra una sola volta l'indirizzo e il segreto da copiare nelle impostazioni dei webhook del repository; ogni chiamata deve essere firmata con quel segreto, altrimenti viene rifiutata. Se il segreto va perso, generane uno nuovo dalla modifica del repository. Token e segreti richiedono il portachiavi del sistema.

### Quando una richiesta viene unita

Quando una richiesta di unione collegata viene unita, la cronologia dell'attività lo registra e chi porta l'attività (l'assegnatario o, se manca, il proprietario del progetto) riceve la notifica **Codice**: la scheda **Sviluppo** propone **Segna come completata**. Lo stato non cambia mai da solo.

## Esportare i dati

Nella card **"Importa / esporta dati"** trovi due gruppi di pulsanti. Nell'app desktop ogni pulsante apre la finestra di sistema per scegliere il file; durante l'operazione compare un indicatore di avanzamento e al termine un messaggio con l'esito e il percorso del file.

### Workspace (JSON) → esporta JSON
Il pulsante **"Esporta JSON"** (blu) salva in un file `LibrePM-export-….json` **tutti i progetti del profilo corrente** con task, sotto-task, stato, priorità, date, tag e checklist. Funziona sia con il database locale sia con un **database condiviso** (MariaDB). Lo stesso export è disponibile dal menu del profilo, voce **"Esporta dati (JSON)"**.

### Task del progetto (CSV) → esporta CSV (progetto)
Il pulsante **"Esporta CSV (progetto)"** (grigio, icona foglio di calcolo) esporta i task del **progetto corrente** in un file CSV, apribile con Excel, LibreOffice o Google Sheets.
*   Il pulsante è **disabilitato** se nessun progetto è selezionato.
*   Le descrizioni su più righe vengono racchiuse tra virgolette, così il file si può reimportare senza perdite.

---

## Importare i dati

### Importa JSON
Il pulsante **"Importa JSON"** apre un file creato con **"Esporta JSON"** e **aggiunge** i progetti che contiene come **nuovi progetti** del profilo corrente (con i loro task, sotto-task, tag e checklist). I dati già presenti **non vengono modificati né cancellati**: importare due volte lo stesso file crea due copie. Se il file non è valido non viene importato nulla. Al termine la pagina si ricarica per mostrare i nuovi progetti.
*   I tag vengono riutilizzati se ne hai già uno con lo stesso nome. Se il nome è già usato da **un altro profilo** il tag non viene applicato e un avviso te lo segnala.
*   Un file di **backup cifrato** (`.enc.json`) non si importa da qui: usa **"Importa backup cifrato"** nelle Impostazioni (Capitolo 13).

### Importa CSV (progetto)
Il pulsante **"Importa CSV (progetto)"** aggiunge al **progetto corrente** i task di un file CSV, per esempio uno creato con **"Esporta CSV (progetto)"**. Colonne riconosciute: `title` (obbligatoria), `description`, `status`, `priority`, `deadline` (AAAA-MM-GG), `estimatedEffort`. Le righe senza titolo vengono saltate e segnalate.

---

### Utenti da un foglio ODS o XLSX

La card **Utenti da foglio di calcolo** crea in una volta i profili delle persone di un'associazione o di un gruppo di lavoro. ODS è il formato principale e si apre con LibreOffice; XLSX è l'alternativa per altri programmi; è accettato anche un CSV con le stesse colonne. I pulsanti **Importa CSV** e **Importa JSON** della card «Importa / esporta dati» non caricano questo formato utenti: usa questa card.

1. Scarica il **Modello ODS** o il **Modello XLSX**.
2. Compila una persona per riga nel foglio **members**, dalla terza riga. Prima riga: nomi tecnici; seconda riga: etichette leggibili, che non vengono importate. Il foglio **examples** contiene esempi fittizi e non viene importato; **instructions** raccoglie istruzioni e dizionario dei campi (per ora solo in italiano).
3. **Carica il file compilato**: LibrePM lo legge senza salvare nulla e mostra ogni riga con i suoi problemi. Puoi correggere i valori nella tabella, escludere una riga o mostrare solo quelle da sistemare; dopo una modifica premi **Ricontrolla le righe**.
4. Quando tutte le righe sono corrette, il pulsante **Importa** crea i profili tutti insieme. Se nel frattempo una riga non è più valida, per esempio perché un nome utente è appena stato preso, non viene creato nessun profilo e le righe da correggere vengono indicate.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Socio Esempio 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Volontario Esempio 02 | | SI | PLACEHOLDER |

Gli esempi sono fittizi. `username` richiede da 3 a 50 caratteri senza spazi; `displayName` al massimo 100; l'email è facoltativa, al massimo 100. `active` accetta SI o NO (vuoto vale SI). `PLACEHOLDER` crea un segnaposto senza credenziali, assegnabile ai team; `UTENTE_DA_ATTIVARE` crea un profilo che non può accedere finché non viene attivato. L'attivazione non è ancora disponibile nell'app. Nel file non vanno mai password, token o codici di recupero. Nomi utente ed email già usati vengono segnalati: l'importazione non aggiorna né fonde profili esistenti.

### Attività da OpenProject o Jira

La card **Da OpenProject o Jira** porta nel progetto selezionato i pacchetti di lavoro esportati da OpenProject o i ticket esportati da Jira, in CSV o XLSX. L'origine si riconosce dalle intestazioni delle colonne. Serve il permesso di modificare le attività del progetto.

*   Il caricamento è una **prova senza scritture**: per ogni riga vedi tipo, stato, priorità, date, ore stimate, assegnatario e attività madre, con gli avvisi (stato o tipo non riconosciuto, data non valida, assegnatario che non è membro del progetto, attività madre mancante).
*   Le righe senza titolo o con un identificativo ripetuto vengono saltate; le attività madri vengono create prima delle figlie e un ciclo fra attività madri viene interrotto.
*   **Importa** crea le attività tutte insieme; ripetere la stessa richiesta non le crea due volte.

### Pagine wiki da Markdown

La card **Pagine wiki da Markdown** porta nel wiki del progetto un file `.md` oppure un archivio `.zip` di cartelle e file Markdown. Serve il permesso di modificare la conoscenza del progetto.

*   Le cartelle diventano l'albero delle pagine; il `README.md` o l'`index.md` di una cartella è la pagina della cartella; il primo titolo `#` dà il nome alla pagina.
*   Vengono esclusi e segnalati i file che non sono Markdown, quelli nascosti, quelli non in UTF-8, quelli oltre 1 MB e i percorsi che escono dall'archivio.
*   Anche qui il caricamento non scrive nulla; **Importa** crea tutte le pagine insieme. I collegamenti fra i file Markdown restano come sono e non vengono riscritti.

### Pacchetto del workspace

La card **Pacchetto del workspace** salva tutti i progetti del profilo in un file `LibrePM-workspace-….zip` che contiene i dati (`workspace.json`) e un elenco di controllo (`manifest.json`): formato, versione di LibrePM, numero di progetti e di attività e impronta SHA-256 di ogni file.

*   **Esporta il pacchetto** scarica il file.
*   **Importa un pacchetto** lo controlla per intero prima di scrivere qualcosa. Se manca l'elenco di controllo, se un file è stato modificato dopo l'esportazione, se ci sono file in più o in meno o se i conteggi non corrispondono, il pacchetto viene rifiutato e non cambia nulla. Se è valido, i progetti vengono aggiunti come nuovi, come con **Importa JSON**. Ripetere la stessa richiesta, per esempio dopo un'interruzione di rete, non importa il pacchetto una seconda volta.

Al termine LibrePM rilegge ciò che ha salvato e lo confronta con il file; lo stesso confronto avviene dopo **Importa JSON**. Le differenze compaiono nel riquadro descritto qui sotto.

### Recupero guidato dopo un'importazione — solo fallback

Il recupero guidato serve **solo come ripiego**, quando il confronto dopo un'importazione trova differenze fra il file e i dati salvati: per esempio un nome accorciato perché più lungo del consentito, oppure un'etichetta non applicata perché il nome è già usato da un altro profilo. Il file resta com'è. Il semplice cambio fra SQLite e MariaDB non è una migrazione e non attiva questo recupero.

Nel riquadro **Da verificare dopo l'importazione** le differenze compaiono **una alla volta**:

1. LibrePM mostra il valore **nel file** e quello **salvato ora**, con il campo già compilato con il valore del file.
2. Correggi il valore (il contatore indica il limite di caratteri) e premi **Conferma e ricontrolla**. La correzione si applica solo se nel frattempo nessuno ha cambiato il valore; poi LibrePM lo rilegge e la differenza si chiude solo se il nuovo controllo riesce.
3. **Più tardi** passa alla differenza successiva e lascia aperta quella corrente: saltarla non equivale a risolverla. Le differenze aperte restano nel riquadro, anche alla prossima apertura della pagina.

Nessun altro campo viene sovrascritto. Se il progetto o l'attività viene eliminato, la differenza si chiude da sola. Altri casi di recupero, come un utente mancante dopo una migrazione del database, l'appartenenza a un progetto perduta o un'email già occupata da un altro profilo, non sono ancora disponibili.

---

## Profili di mappatura import

L'ultima card, **"Profili di mappatura import"**, elenca i profili di mappatura colonne salvati per gli import CSV, con **Nome**, **Tipo entità** e data di creazione (**Creato**). Puoi eliminare un profilo con l'icona cestino (con conferma).

Se non ci sono profili vedrai *"Nessun profilo di mappatura salvato."* L'app al momento non offre una procedura per crearne di nuovi da questa pagina.

---

## Disponibile anche nelle Impostazioni

Il feed calendario, l'export/import del file di database (.db) e il **backup cifrato** (export e import) si trovano in **Impostazioni → backup e sincronizzazione** (Capitolo 13). Se usi un **database condiviso** (MariaDB), vedi il Capitolo 21.

---

## Capitolo successivo

Vedi il Capitolo 13: **Impostazioni e preferenze**.
