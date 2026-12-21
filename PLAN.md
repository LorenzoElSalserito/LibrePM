# PLAN.md

## Esecuzione degli sprint

Dal 2026-12-07 gli sprint vengono eseguiti uno alla volta. Prima di chiudere ogni sprint sono obbligatori revisione AI slop, rimozione del codice superfluo, E2E per ogni funzionalità dello sprint, regressione completa e aggiornamento di PRD, PLAN e dei quattro documenti interni. La chiusura richiede evidenze della revisione e delle prove, non la sola presenza di codice. Il successivo parte dopo la chiusura del precedente.

Ogni chiusura aggiorna il changelog e incrementa una sola volta la versione PATCH (`X.Y.Z` → `X.Y.(Z+1)`). Build e certificazione devono riferirsi alla nuova versione; ripetere la build non deve produrre altri bump. Artefatti locali, senza pubblicazione. Commit e push sono riservati all'utente.

La chiusura richiede approvazione esplicita del revisore dopo pulizia slop, test/E2E positivi e rigenerazione dei binari. Attendere questa approvazione, poi avviare autonomamente lo sprint successivo. Gli sprint futuri restano TODO durante le verifiche di quello corrente.

Il revisore indipendente controlla tutto lo sprint: requisiti, implementazione, rimozione delle aggiunte superflue, regressioni, documenti e binari finali. I test esistenti restano invariati; un fallimento richiede correzione del codice, senza ridurre le verifiche. Aggiungere copertura dei nuovi comportamenti. Difetti dello sprint o prove richieste mancanti impediscono la chiusura.

### Sprint 00 operativo — certificato, versione 0.2.1

Il bootstrap mantiene struttura e stack già adottati: backend Java/Spring Boot nella root e React/JavaScript/Electron in `desktop`. La riorganizzazione fisica `apps/*` del piano storico non viene eseguita: introdurrebbe una migrazione senza aggiungere capacità al bootstrap corrente. Il metamodel rimane oggetto dello Sprint 01.

Criteri di chiusura:

- Avvio completo da root e desktop con dati separati, gestione errori e arresto dei processi.
- ESLint sull'intero desktop con zero errori e warning, senza disattivare regole per nasconderli.
- Formatter e typecheck JavaScript/JSDoc eseguibili sul perimetro bootstrap dichiarato; verifica tipi della UI legacy rimandata al piano di evoluzione.
- Hook pre-commit che esegue soltanto verifiche, senza stage, commit o push.
- Reset reversibile del solo database di sviluppo, con backup e rifiuto di percorsi personalizzati, link simbolici, sessioni o backend attivi; recupero lock residui serializzato.
- Shell vuota con stato archivio, backend e rete distinto e verificato in IT/EN; recupero da rete assente, Java sospeso e Java riavviato.
- `npm run certify:sprint00` esegue qualità, Java, build ed E2E reali; rifiuta skip, flaky, test focalizzati, report incompleti e sorgenti eseguibili modificati durante le prove.
- Il certificatore possiede direttamente Java e Vite Preview, rifiuta le porte 8080/4173 occupate e attende il cleanup dei processi gestiti anche dopo errore o interruzione.
- CI usa il JAR scaricato esplicitamente per tutti gli E2E e applica gli stessi gate.
- Revisione slop e documenti interni aggiornati con matrice requisiti/prove e limiti di piattaforma.

Verifica finale 0.2.1 del 7 dicembre 2026: 34 test Java, 9 Node e 27 E2E superati, zero fallimenti, skip o flaky; ESLint zero warning. Avvio completo da root e desktop e main distribuito verificati con 25 pagine per percorso, creazione profilo/task e chiusura dei processi. AppImage/DEB/RPM rigenerati e metadati/checksum controllati; Snap assente. Porte 8080/4173 libere dopo il certificatore. Il revisore indipendente ha approvato esplicitamente la chiusura il 7 dicembre 2026. Evidenze e decisione conservate nell'archivio interno versionato `sprint-00-0.2.1`.

### Intervento 00A — certificato, versione 0.2.2, revisione 2

Intervento autorizzato dopo Sprint 00 e analisi del fork; precede gli sprint core. Versione 0.2.2: PATCH incrementata una sola volta. La precedente approvazione riguarda il perimetro storico; i quattro fix hanno ricevuto nuove prove e nuova approvazione indipendente. Le ricostruzioni conservano questa versione.

> **Stato corrente — 00A ricertificato.** I quattro fix e le correzioni emerse dalla revisione sono approvati esplicitamente dal nuovo revisore indipendente il 7 dicembre 2026 alle 19:28:53 UTC. Gate finale: 78 E2E, 54 Java, 24 Node, probe 34 e 976 input invariati. Nuovi binari Linux e prove native positivi. Versione 0.2.2 mantenuta senza secondo bump; archivio precedente immutato. [Approvazione](docs/internal/certification/sprint-00A-0.2.2-r2/REVIEW.md).

Bloccanti aggiunti dall’utente alla chiusura corrente:

- [x] FIX-01: ricerca note limitata al proprietario su entrambi i rami titolo/contenuto, soft-delete e ricerca letterale, con regressione reale multiutente.
- [x] FIX-02: salvataggio task e allegati senza falso successo o perdita bozza; riprova dopo esiti parziali o risposte perse senza duplicati; campi/tag/checklist/date preservati, cancellazioni esplicite corrette. UUID tag privati estranei rifiutati, tag condivisi correnti conservabili. Upload in corso con solo progresso; errore con Riprova o Scarta caricamento locale senza DELETE server né perdita delle altre modifiche.
- [x] FIX-03: API HTTPS configurabile raggiungibile dal renderer con CSP limitata alla sola origine dichiarata, senza wildcard HTTPS; E2E TLS reale.
- [x] FIX-04: merge branch effettivo e atomico sul sottoinsieme esplicitamente supportato, con guardie, anteprima, conflitti e prova di dati realmente applicati. Operazioni non supportate e storico non verificato conservati, mai dichiarati applicati.

Criteri di chiusura:

- Popup interno alla prima apertura autenticata di ogni mese di calendario locale, per profilo e dispositivo; memorizzare il mese dopo la comparsa effettiva, non all'avvio o prima dell'accesso. Nessuna preferenza di disattivazione dei mesi futuri.
- Chiusura del singolo richiamo, accesso permanente a “Sostieni LibrePM”, nessun blocco del lavoro o sovrapposizione ai dialoghi applicativi; tastiera, focus, IT/EN, temi e viewport compatti verificati.
- Tier 5/10/25/50 EUR e importo libero con testi richiesti; 10 EUR etichettato “Suggerito”. Riutilizzare il destinatario PayPal esistente, senza avviare pagamenti nell'app.
- Guida IT/EN professionale, priva di emoji, con istruzioni e limiti aderenti all'app; documentare supporto e avvio completo BE/FE.
- Configurazione e selezione SQLite/MariaDB dall'app desktop, aggiunte dall'utente al perimetro corrente. Campi di connessione correggibili, test su database reale isolato, gestione delle credenziali nel processo privilegiato e recupero della configurazione in caso di errore. Verificare passaggio SQLite ↔ MariaDB e persistenza condivisa senza perdere gli archivi esistenti.
- L'utente autorizza l'aggiornamento del solo contratto di `desktop/test/release-packaging.test.mjs` che imponeva UI MariaDB disabilitata: ora deve verificare la configurazione disponibile. Gli altri test già certificati restano invariati. Non usare questa eccezione per nascondere regressioni.
- GUI-01: applicare le direttive ricevute realmente da Claude AssociaGo mantenendo palette LibrePM: token centralizzati chiaro/scuro, font locali inclusi, raggi 6/8/12 e spaziature su base 4 px, card senza bordo e controlli Bootstrap coerenti. Nessuna nuova libreria UI.
- Navigazione in sette gruppi da un unico elenco di 25 destinazioni, collapse con stato accessibile, voce attiva e salto al contenuto. Verificare tastiera e temi.
- “Sostieni LibrePM” fisso in cima al pannello destro; contenuti dinamici in corpo scrollabile separato. A pannello chiuso, comando disponibile nella barra sinistra. Verificare stabilità durante cambio pagina e scroll.
- Splash con errore leggibile annunciato, “Configura database” primaria in errore e recupero preaccesso intatto. Editor prelogin e impostazioni condividono componenti/token; verificare errore → editor → prova → riavvio sul main reale e binario finale.
- PRIVACY-01: gate esplicito prima dei registri Team, Contatti e Stakeholder, senza mostrare dati prima dell’avviso obbligatorio. Presa d’atto ISO per profilo titolare (decisione utente), riapertura sempre disponibile; modal senza chiusura Esc/backdrop/shortcut finché manca checkbox. Nuovo avviso prima di OGNI salvataggio MariaDB, indipendente dall’ack del profilo.
- ODT comune AssociaGo/LibrePM con SHA256 vincolato, download locale fetch→blob e i18n; verificare byte scaricati anche nel binario finale. Modello adattabile dal titolare, nessuna attestazione automatica delle firme delle persone.
- Richiamo supporto anche una volta dopo aggiornamento di versione nota, marker soltanto dopo visibilità. Eccezione consentita da Claude: mantenere protezione anti-rollback dell’orologio e documentarne motivo nel TRD; segnalata all’utente. Record legacy con solo mese conservano cadenza mensile fino al primo marker versione.
- Splash normale senza pulsante DB, come AssociaGo; recupero solo dopo errore. Logo 128 px, titolo 36 px, stato 16 px e finestra 560 × 600 su richiesta utente. Preservare configurazione ordinaria in Impostazioni.
- Correggere le regressioni rilevate nel collaudo: avviso primo progetto non tardivo né obsoleto; invio messaggi confermato dal backend con recupero bozza; password/passphrase stabili nei render; ripristino con reload immediato e controlli occupati fino al nuovo documento; selezione profilo recuperabile su contesa DB secondo OPS-02. Conservare journal e test esistenti, aggiungere copertura dedicata.
- Test già certificati invariati, copertura nuova, regressione completa, revisione slop, quattro documenti aggiornati, changelog/PATCH singola, binari Linux rigenerati e approvazione esplicita del revisore.

Verifica storica precedente alla riapertura di 00A (0.2.2): 21 test Node, 38 Java e 46 E2E superati, zero fallimenti, skip o flaky; 954 input sorgente invariati. AppImage/DEB/RPM rigenerati senza Snap, tre E2E DB distribuiti positivi, avvio root e desktop e main distribuito su 25 pagine per percorso, JRE/HMR/cleanup verificati. [Decisione del revisore](docs/internal/certification/sprint-00A-0.2.2/REVIEW.md) e [registro di chiusura](docs/internal/certification/sprint-00A-0.2.2/closure.json). Non certifica tutti i CRUD legacy o gli sprint futuri.

Ricertificazione finale 0.2.2, revisione 2: 78 E2E, 54 Java, 24 Node e probe 34 positivi, zero fallimenti/errori/skip/flaky e 976 input invariati. Binari AppImage/DEB/RPM rigenerati senza Snap; DB distribuito 2 casi più portachiavi reale 1 caso, dev root/desktop 25 pagine ciascuno, main distribuito con JRE 25 pagine e cleanup verificati. Chiusura approvata da `review_reopen_all` dopo tutte le prove; [decisione](docs/internal/certification/sprint-00A-0.2.2-r2/REVIEW.md) e [registro](docs/internal/certification/sprint-00A-0.2.2-r2/closure.json). Restano TODO gli sprint core e i limiti di prodotto espliciti.

### Sprint 01 operativo — analisi ripresa dopo la chiusura certificata di 00A

Prerequisito ristabilito: la ricertificazione di 00A comprende i quattro fix bloccanti e l’approvazione esplicita del nuovo revisore. L’archivio precedente resta storico; lo Sprint 01 riprende dopo il congelamento del nuovo archivio. Avviato il confronto del piano storico con Java 21/Spring Boot, React/JavaScript, Electron e Flyway esistenti. Nessuna conversione implicita a Python/Pydantic/TypeScript.

Ripresa effettiva dopo il congelamento di `sprint-00A-0.2.2-r2`: confrontati gli obiettivi storici con `Task`, `TaskStatus`, `TaskPriority` e `CreateTaskRequest`. Il tipo del task è un enum Java; stati e priorità sono entità JPA; i vincoli del DTO usano Jakarta Validation. Non risultano directory `schemas/` o generatori `tools/codegen/`. Il primo lavoro è formalizzare il mapping WorkItem/Task e il contratto di generazione per Java/JavaScript, con migrazioni esplicite SQLite e MariaDB e metadata form deterministici. Nessun generatore o nuova funzionalità viene dichiarato implementato da questa analisi.

Prima dell’implementazione occorre formalizzare la decisione architetturale del metamodel e il suo rapporto con entità JPA, DTO e validazione già presenti. Il primo percorso deve dimostrare generazione deterministica di modello/tipi, metadata form e migrazioni per un dominio rappresentativo, chiarendo il mapping fra `WorkItem` del PRD e `Task` attuale. Le migrazioni già applicate restano immutate; gli eventuali nuovi script SQLite/MariaDB devono essere verificabili prima dell’applicazione. Le funzioni di importazione e recupero dati dello Sprint 16 restano separate.

Decisione dell’utente (10 dicembre 2026): metamodel **Java-native**. Schemi YAML in `schemas/**`, generatore Java nel source set Gradle `codegen` (task `generateMetamodel`, `checkMetamodel` collegato a `check`, `metamodelMigration`). Le voci storiche «TypeScript types» e «Pydantic models» sono sostituite da tipi JSDoc/metadata JavaScript e costanti di validazione Java.

Implementato (in certificazione):

- [x] Parser YAML schema rigoroso (`SchemaLoader`: chiavi ignote, duplicati, alias, traduzioni, limiti, relazioni).
- [x] Generatore tipi JavaScript (JSDoc) e costanti Java (`TaskSchema`), cablate in `CreateTaskRequest`/`UpdateTaskRequest` e nell’editor task.
- [x] Generatore migrazioni SQLite e MariaDB per schemi `create`, mai sovrascrittura di file esistenti; DDL verificate su SQLite e MariaDB reale.
- [x] Generatore metadata form (etichette IT/EN, controllo, sezione, privacy).
- [x] Generatore fixture deterministiche, round trip via API task.
- [x] Mappa WorkItem/Task: `schemas/work_items/task.yaml` (`migration: existing`), controllo di allineamento con le tabelle migrate.
- [x] TODO del codice chiusi: analytics su progetti condivisi (`PROJECT_READ`), stato iniziale dei task da template, ore delle eccezioni lavorative del calendario, task senza priorità esclusi dal Planner (bug `INNER JOIN`).
- [x] Pulizia slop: 186 metodi di repository senza chiamanti (verificati per tipo del destinatario), quattro file frontend morti, mappe etichette stato duplicate, token raggio/movimento del contratto di suite.

Restano TODO per sprint successivi: tipi WorkItem configurabili a runtime e workflow dichiarativo (rinviati dallo Sprint 03 allo Sprint 07), permessi da schema (Sprint 05), renderer di form generato completo (Sprint 19, rinviato dallo Sprint 17).

Stato: versione 0.2.3 (bump unico eseguito). Certificazione superata: qualità, Java, renderer e 82 E2E senza skip; binari Linux AppImage/deb/rpm rigenerati senza ulteriore bump e certificati, compreso il runtime incluso verificato in bwrap senza Java dell'host. Evidenze in `docs/internal/certification/sprint-01/` e nel registro MAINTENANCE. **Chiuso l'11 dicembre 2026 con approvazione esplicita del revisore indipendente.** Windows/macOS solo tramite CI, non dichiarati. Rifiniture non bloccanti trasferite al giro anti-slop dello Sprint 02.

### Sprint 02 operativo — progetti, sottoprogetti, stato e ciclo di vita (chiuso)

Riferimenti: PRD-01 (gerarchia, stato, archiviazione e ripristino) e PRD-02 (fasi del ciclo di vita). Base esistente: CRUD progetto, archiviazione, template e programmi (`Programme`, portfolio).

- [x] Sottoprogetti senza limite di profondità: `parent_project_id` (SQLite V67, MariaDB V6 idempotente). Creazione e spostamento richiedono OWNER, ADMIN o EDITOR sul nuovo padre; il salvataggio senza spostamento no. Cicli rifiutati con 400. All'eliminazione del padre i figli passano al primo livello.
- [x] Stato manuale (`ON_TRACK`, `AT_RISK`, `OFF_TRACK`, `PAUSED`, `CLOSED`) e fase (`CONCEPT` … `CLOSING`), entrambi nulli finché non impostati. Valori sconosciuti danno 400 prima di qualsiasi scrittura. «Archiviato» resta il flag esistente, non un valore duplicato.
- [x] Archiviazione e ripristino invariati, coperti end-to-end con la gerarchia. L'eliminazione dalla UI ora elimina davvero: prima archiviava in silenzio, in contrasto con la conferma e con la guida.
- [x] Export/import del workspace con gerarchia, stato e fase.
- [x] UI Progetti: albero in profondità, chip di stato e fase (testo + icona, contratto §4), «Nuovo sottoprogetto», selettori nel Dettaglio che escludono i cicli. Il dialogo di creazione passa a `PortalModal`; la vecchia `components/Modal.jsx` è rimossa. Il dialogo di conferma ha un nome accessibile e il pulsante con verbo.
- [x] Template minimo: già disponibile (galleria e istanziazione, Sprint 01); nessuna estensione.
- [ ] **CRUD Workspace — decisione del titolare richiesta.** Oggi il workspace è l'archivio dati dell'installazione: il database SQLite locale oppure il MariaDB remoto condiviso, con export/import completo. `WorkspaceProfile` è solo un profilo di moduli. Più contenitori nello stesso database cambierebbero il perimetro di ogni entità e di ogni query: resta TODO finché il titolare non decide. Anche la cifratura del contenitore (PRD-01) resta TODO, per lo sprint sicurezza.

**Chiuso l'11 dicembre 2026, versione 0.2.4 (bump unico).**
- **Certificazione.** 87 E2E senza skip né instabili, suite Java (100 JUnit), 32 test Node, renderer.
- **Binari.** Linux AppImage/deb/rpm certificati, compreso il runtime incluso in bwrap.
- **Revisione.** Il primo revisore ha respinto la chiusura per B1, poi corretto; il secondo ha dato approvazione esplicita (APPROVED).
- **Evidenze.** In `docs/internal/certification/sprint-02/`.
- **Rinvii allo Sprint 03.** I punti non bloccanti sono elencati nella sezione «Sprint 03 operativo».

### Sprint 03 operativo — WorkItem core, tipi, stati e activity (chiuso)

Riferimenti: sezione «Sprint 03 — WorkItem Core, tipi, stati e activity» più sotto e PRD-03.

Base esistente, verificata nel codice l'11 dicembre 2026:
- CRUD task;
- stati configurabili (`TaskStatus`, con storico);
- sottotask (`parent_task_id`);
- blocchi «blocca / bloccato da» (`task_blockers`);
- dipendenze di pianificazione (`Dependency`, FS/SS/FF/SF);
- note per task, che fanno da commenti;
- allegati reali (`AttachmentsPanel`);
- registro di audit append-only (`audit_events`), che oggi registra creazione, cambio stato, archiviazione ed eliminazione.

Piano dello sprint, che aggiunge solo ciò che manca:
- [x] **Tipi.** `BUG` e `FEATURE` nel metamodel (`schemas/work_items/task.yaml`), nell'entità e nell'editor; generati rigenerati. Gli altri tipi PRD-03 hanno già entità dedicate (rischio → `RiskRegisterEntry`, change request → `ChangeRequest`, obblighi di bando → `ObligationRecord`, voce di budget → `BudgetLine`): la loro unificazione come WorkItem tipizzati resta TODO, perché comporterebbe una migrazione di dati non richiesta dalla DoD.
- [x] **Relazioni.** `RELATES` (simmetrica) e `DUPLICATES` fra task: nuova tabella `task_relations` (SQLite V68, MariaDB V7). Rifiutate la relazione con se stessi, i duplicati e un target non leggibile. Padre/figlio e blocchi restano sulle strutture esistenti.
- [x] **Activity.** Ogni modifica rilevante del task produce un evento in `audit_events`: titolo, descrizione, tipo, stato, priorità, assegnatario, date, stime, padre, commento, relazione, blocco. Un endpoint `…/tasks/{id}/activity` restituisce eventi leggibili con autore e data. La scheda Cronologia dell'editor mostra l'activity completa, non solo gli stati.
- [x] **Commenti.** Le note del task sono i commenti; ogni nota aggiunta compare nell'activity.
- [x] **Allegati.** Già reali: nessun placeholder necessario.
- [ ] **Rinviato allo Sprint 07.** Tipi configurabili a runtime (abilitati per progetto) e workflow dichiarativo, cioè le transizioni di stato ammesse per tipo. Stato attuale: lo Sprint 03 aggiunge `BUG` e `FEATURE` come tipi dichiarati nel metamodel (configurazione a build); gli stati sono già configurabili a runtime.
- [x] **E2E.** Creare task, bug e milestone; aggiungere commento e relazione; vedere l'activity (`work-items.spec.js`).

Rilievi non bloccanti della revisione dello Sprint 03, da chiudere nello Sprint 04:
- [ ] Test API: tipo sconosciuto rifiutato anche dall'Inbox.
- [ ] Relazioni: errore 409, non 500, anche nella corsa sullo stesso verso (vincolo unico); RELATES concorrenti nei due versi; vietare A duplicato di B insieme a B duplicato di A.
- [ ] Activity: non mostrare titoli di task che il lettore non può più leggere.
- [ ] `addBlocker`/`removeBlocker`: nessun evento quando non cambia nulla.
- [ ] `COMMENTED` anche dal percorso generico `POST /notes?parentType=TASK`.
- [ ] `TaskRelationsPanel`: togliere le prop `disabled`/`onChange` non usate, badge leggibile in tema scuro, guardia contro risposte superate.
- [ ] Cronologia: un errore di caricamento va mostrato, non confuso con «Nessuna cronologia».

**Chiuso l'11 dicembre 2026, versione 0.2.5 (bump unico).**
- **Certificazione.** 90 E2E senza skip né instabili, 105 JUnit, 36 Node.
- **Binari.** Linux AppImage/deb/rpm certificati.
- **Revisione.** Il primo revisore ha respinto per B1 (rinvio non registrato), poi corretto nei documenti; il secondo ha dato approvazione esplicita (APPROVED).
- **Evidenze.** In `docs/internal/certification/sprint-03/`.

Rinvii non bloccanti dalla revisione dello Sprint 02:
- [x] `MenuPage` fonde la risposta del salvataggio solo se il Dettaglio è ancora aperto sullo stesso progetto (`prev?.id === projectId`).
- [ ] (Spostato allo Sprint 05, serve il ruolo in `ProjectResponse`) UI coerente con i ruoli: Archivia/Ripristina nascosti ai VIEWER; nel dialogo di creazione l'elenco dei padri esclude i progetti in sola lettura.
- [x] Token z-index: registrare `lp-confirm-layer` (10050) accanto a `privacy.css`, nel TODO dei token del DESIGN_BRIEF.
- [x] Bordo d'accento del sottoprogetto non sovrascritto da `.border-danger`/`.border-warning`.
- [x] Guide: un VIEWER non archivia né ripristina.
- [x] Decisione del titolare (11 dicembre 2026): chi modifica solo il sottoprogetto può sganciarlo dal padre e portarlo al primo livello, perché per un membro del team quel sottoprogetto può essere il progetto principale. Il comportamento attuale resta invariato. Idea futura, non pianificata: una vista personale «principale per me», che non tocchi la gerarchia condivisa.


### Sprint 04A operativo — Autorizzazione delle API di progetto e portabilità MariaDB (in corso)

- [x] Inventario completo delle rotte di progetto: identità, appartenenza della risorsa al progetto, permesso letto/scritto.
- [x] Finance, Grants, Stakeholder, StatusReview, Phase, Forecast, Report, Resource, ProjectAsset, AssetVersion, EvidencePack, ContextNote: identità obbligatoria, 404 per una risorsa di un altro progetto, 403 senza permesso.
- [x] Verifica di Note e NoteLink e dei controller che delegano ai service.
- [x] Ricerca globale portabile: FTS5 su SQLite, query con escape su MariaDB e H2.
- [x] Spese e consuntivi in transazione; validazione di importi e date.
- [x] Schema MariaDB: `lag`/`lead` e `file_path` verificati su MariaDB4j.
- [x] Guida del database condiviso: cosa protegge il backend e cosa no.
- [x] Test di integrazione per ogni rotta; E2E con secondo utente e con ricerca. (E2E di backend con MockMvc e MariaDB4j; Playwright invariato a 90 scenari, nessuna nuova schermata.)
- [x] Sicurezza degli aggiornamenti dei dati: verifica fatta (V65–V69 non distruttive); le lacune passano allo Sprint 04C.
- [x] Revisione anti-slop, regressione completa, documenti, CHANGELOG, bump 0.2.6, binari, revisore.

## Priorità del titolare — 11 dicembre 2026, sera: migrazione guidata e UI istituzionale

**Ordine di esecuzione** (effetto immediato, dopo lo sprint in corso): 04A (chiuso) → **04C** (chiuso) → **04D** (chiuso) → 04B (lingue europee, chiuso in 0.2.9) → 04 (viste WorkItem). Le due nuove attività valgono per LibrePM e AssociaGo, con una grammatica comune concordata con la sessione Claude di AssociaGo (le palette restano diverse).

### Sprint 04C — Migrazione guidata dei dati e certificazione dell'aggiornamento

- [x] **Seguiti della revisione del 04A** (non bloccanti, chiusi qui; test `DataReviewAndSystemRolesSqliteE2ETest`, `ProjectReferencesE2ETest`, `MariaDbUpgradeDataTest`):
  - i ruoli di sistema assegnati in TeamPage tolgono PROJECT_READ/WRITE e EVIDENCE_WRITE (`PermissionCheckerImpl`: il ruolo di sistema guarda solo il catalogo V37), con un test dedicato;
  - commenti superati in `StakeholderController` (sponsor e donatori «globali») e javadoc di `SponsorRepository`;
  - riferimenti salvati senza verificare il progetto (evidenceAssetId, phaseId/deliverableId, agreementAssetId, receiptAssetId); `PUT /finance/lines/{id}` non deve impostare `actualAmount` a mano;
  - test di aggiornamento con dati per MariaDB V8;
  - ricaricamento superfluo dei budget in `FinancePage.jsx`;
  - messaggi d'errore di `RequestValues` in inglese come il resto dell'API; alias e wrapper banali (`RequestValues.id`, `PhaseController.parseDate`);
  - ordine delle sezioni del CHANGELOG 0.2.6 (Added prima di Fixed) e voce non rivolta all'utente («The changelog is now in English»).

Obiettivo: chi aggiorna da una versione dalla 0.2.0 in poi non perde nessun dato. Uno strumento integrato lo guida in modo semplice.

- [x] **Copia prima dell'aggiornamento.** (`UpgradeGuard`; MariaDB: archivio ZIP JSON-lines per tabella) Copia automatica del database solo se ci sono migrazioni da applicare (SQLite: `VACUUM INTO backups/pre-migration_v<da>_<ts>.db`; MariaDB: snapshot esportato). Si conservano le ultime 5. Se la copia fallisce l'aggiornamento non parte. Stessa convenzione di AssociaGo (`FlywayConfig.backupBeforeUpgrade`).
- [x] **Errore durante l'aggiornamento.** (finestra nativa in `startup-recovery.cjs` + `main.cjs`) Il backend scrive `startup-failure.json` (fase, versione, copia). Electron mostra una schermata localizzata con quattro azioni:
  - ripristina la copia di prima dell'aggiornamento;
  - apri la cartella dei log;
  - esporta la diagnostica senza dati personali;
  - esci.
- [x] **Ricollocazione dei dati.** Esito: dalla 0.2.0 (V64) alla V71 le migrazioni sono tutte additive; l'unica ricollocazione incerta (sponsor e donatori della V69) va in `data_review_items`. `parked_rows` esiste per le migrazioni future: `UpgradeFromOldestReleaseTest` fallisce se una migrazione perde righe o campi senza parcheggiarli o metterli in revisione, quindi la mappa dichiarativa si scrive solo quando serve. Una mappa dichiarativa vecchio→nuovo schema per versione. Quando la mappa è nota, i dati vengono ricollocati in automatico. Quando non lo è, le righe vanno in `parked_rows` e i riferimenti orfani in `data_review_items`: mai eliminati.
- [x] **Assistente di revisione dati.** (`DataReviewPage.jsx`, pagina separata da `ConflictReviewPage` perché la coda è diversa; nessuna opzione distruttiva per il primo tipo di caso) Segue la GUI comune già concordata in `docs/internal/ALLINEAMENTO_ASSOCIAGO.md` §3 (AssociaGo `DataReview.jsx`, pagina «Completa i dati»):
  - un banner con il numero di casi e il pulsante «Inizia»;
  - un caso alla volta, con avanzamento e «Più tardi»;
  - a sinistra i dati del vecchio archivio, a destra un modulo precompilato con la destinazione proposta (progetto, task, voce), che l'utente può cambiare;
  - le opzioni distruttive solo in «Altre opzioni», con conferma;
  - i casi risolti storicizzati (chi, quando, come).
  - Punto d'aggancio in LibrePM: `ConflictReviewPage.jsx`, se la coda è la stessa.
- [x] **Copia SQLite → MariaDB.** (`preflight`, `shortenAssetPath`, `MariaDbPreflightTest`) Controllo preliminare delle righe che non entrano nelle colonne indicizzate VARCHAR(191). Correzione automatica dei percorsi degli allegati, rinominando anche il file. Negli altri casi elenco leggibile e passaggio all'assistente.
- [x] **Certificazione.** (`UpgradeFromOldestReleaseTest` V64…V69, `UpgradeGuardTest`, `MariaDbUpgradeDataTest`, e2e `upgrade-recovery.spec.js`) Test di aggiornamento da database reali 0.2.0 (e da ogni versione rilasciata dopo), con dati in ogni tabella generati da `PRAGMA table_info`. Regola: righe dopo + parcheggiate + in revisione ≥ righe prima, confronto campo per campo sulle colonne conservate. E2E dell'assistente e della schermata di errore. Entrano nella certificazione standard di ogni sprint futuro che aggiunge migrazioni.
- [ ] **Rinviati dalla revisione globale del 04C** (non bloccanti, da pianificare; i primi due nel prossimo sprint che tocca migrazioni):
  - sponsor e donatori che la V69 ha lasciato con `project_id` NULL (nessun progetto in quel momento) o il cui progetto più vecchio è stato eliminato: invisibili e senza caso di revisione;
  - MariaDB V9: `installed_on` (TIMESTAMP, fuso della sessione) confrontato con `created_at` (DATETIME, fuso della JVM);
  - con autenticazione attiva, l'intercettore chiede PROJECT_WRITE per ogni scrittura: Member, Planner, Finance Manager e Grant Manager non possono scrivere neppure ciò che il loro catalogo consente. Serve una decisione sul controllo d'ingresso (decisione del titolare per i ruoli esterni Sponsor Viewer e Auditor: quali letture ampie);
  - consuntivi inseriti a mano prima del 04C diversi dalla somma dei costi: restano, senza caso di revisione;
  - `UpgradeFromOldestReleaseTest` ricostruisce gli schemi rilasciati dai file di migrazione correnti: aggiungere database reali delle versioni rilasciate come fixture binarie;
  - `DataReviewService.move()`: lo spostamento di sponsor o donatori non ricontrolla impegni e donazioni registrati dopo la V70 nel progetto di partenza; aggiungere un controllo;
  - finestra di recupero: «I dati non sono stati modificati in modo definitivo» è impreciso quando una migrazione precedente era già stata applicata. La copia esiste sempre; va rivista solo la frase;
  - e2e Playwright della cella del consuntivo in sola lettura (oggi la copertura è solo API).
- [x] **Revisione globale con più sottoagenti indipendenti** (in LibrePM: integrità dei dati e sicurezza, UX, accessibilità e codice; esiti e correzioni in MAINTENANCE; AssociaGo svolge la propria) (integrità dei dati, sicurezza, UX e accessibilità, codice), in LibrePM e in AssociaGo, prima della chiusura.

### Sprint 10 — Budget, finanza di progetto e report dei costi (chiuso in 0.2.16, 13 dicembre 2026)

Riferimenti: PLAN «Sprint 10 — Budget, project finance e cost reporting» (Budget CRUD, budget lines, labor/unit planned costs, actual costs aggregation, variance, budget detail view; DoD: il budget mostra pianificato/speso/disponibile, report dei costi per periodo, revisione del budget tracciata), TODO dello Sprint 09 (tariffe con permessi, note del revisore). Stato di partenza rilevato (ricognizione del 13 dicembre): la nuova versione copia `actualAmount` sulle righe nuove mentre i costi restano sulle vecchie (consuntivo falsato, doppio conteggio spostando un costo, spesa fantasma eliminando la versione superata), parte da qualunque stato e non copia le allocazioni; nessun controllo di stato (budget approvati o superati modificabili, approvazione ripetibile, più budget approvati insieme); `analytics` sceglie un approvato senza ordine, somma finanziamenti annullati, nessun «disponibile»; nessuna traccia delle modifiche; `FinancialBaseline` mai creato; valute non validate né propagate; `RateCardService` senza chiamanti, periodi sovrapposti che rompono la risoluzione; nessun costo del lavoro dal tempo registrato; nessun report per periodo; export/import del workspace senza finanza; interfaccia senza gestione delle versioni, senza permessi sulle celle, eliminazione di riga senza conferma. Vincoli dei test esistenti: costi e allocazioni restano ammessi sul budget approvato (`ProjectApiAccessE2ETest`), `actualAmount` in PUT di riga ignorato (`ProjectReferencesE2ETest`), `/api/rate-cards` deve restare 404 (`TimeCostE2ETest`), etichette e opzioni della scheda Costi (`e2e/time.spec.js`).

- [x] **Versioni e blocchi.** Stati DRAFT → APPROVED → SUPERSEDED. Bozza: tutto modificabile. Approvato: intestazione e importi pianificati bloccati (409), impegnato e previsione aggiornabili, costi e allocazioni ammessi. Superato: sola lettura, niente costi. Approvazione solo da bozza. «Nuova revisione» solo da approvato: crea la bozza v+1 (una sola revisione aperta per budget, altrimenti 409) collegando ogni riga alla riga d'origine; il budget approvato resta valido finché la revisione non viene approvata. All'approvazione della revisione l'origine passa a superato e costi e allocazioni passano alle righe corrispondenti; il consuntivo si ricalcola dai costi. Righe d'origine con costi non eliminabili nella revisione. Operazioni transazionali.
- [x] **Traccia delle revisioni.** Eventi di audit per budget e righe (creazione, modifiche con valori prima/dopo, approvazione, revisione, eliminazione) e rotta di lettura con `BUDGET_READ`; pannello «Cronologia» nella scheda Budget.
- [x] **Costi pianificati a quantità e costo unitario.** Quantità e costo unitario facoltativi sulla riga: se presenti, il pianificato è il loro prodotto.
- [x] **Tariffe e costo del lavoro.** Tariffe del progetto con permessi finanziari su un nuovo percorso sotto `/finance` (tariffa del progetto e tariffa per membro, con validità; importo ≥ 0, periodo coerente, nessuna sovrapposizione 409). Costo del lavoro = minuti registrati × tariffa valida nel giorno della entry (membro, poi progetto); confronto con il pianificato delle righe Personale.
- [x] **Riepilogo e analisi.** Budget di riferimento deterministico (approvato di versione più alta, poi bozza più alta); pianificato, impegnato, speso, disponibile (= pianificato − speso − impegnato), costo del lavoro; finanziamenti annullati esclusi; valuta validata (tre lettere), righe e costi nella valuta del budget.
- [x] **Report dei costi per periodo.** Rotta con intervallo di date: costi registrati per mese e categoria più costo del lavoro; tabella nella scheda Analisi con scelta del periodo.
- [x] **Interfaccia.** Scheda Budget: riepilogo in testa, stato e blocchi leggibili, «Nuova revisione», «Approva», eliminazione del budget in bozza con conferma, conferma all'eliminazione delle righe, colonne quantità e costo unitario, celle in sola lettura senza `BUDGET_WRITE`; tariffe nella scheda Budget o in una sezione dedicata; scheda Costi solo con le righe dei budget non superati.
- [x] **Export/import.** Budget, righe, costi, finanziamenti, allocazioni e tariffe nell'export del workspace, import tollerante.
- [x] **Note del revisore dello Sprint 09.** Le sei voci TODO in fondo alla sezione Sprint 09.
- [x] **Lingue e Guida.** Chiavi nelle otto lingue; capitolo 14 nelle otto lingue (versioni e blocchi, cronologia, tariffe, costo del lavoro, report); mai «sprint» nei testi pubblici.
- [x] **Test.** Java (blocchi e revisioni con spostamento dei costi, audit, tariffe e sovrapposizioni, costo del lavoro, riepilogo, report, export/import), Node, e2e (revisione approvata con costi spostati, blocchi in interfaccia, cronologia, tariffe e costo del lavoro, report per periodo, viewer, axe nei due temi).
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.16 in inglese, bump unico, binari Linux certificati, revisore indipendente. Approvato al terzo giro il 13 dicembre 2026 (tentativo di certificazione 4: 168 e2e, Java 180, 1313 hash; binari Linux `native_checks_passed`).
- Note non bloccanti per lo Sprint 11 o successivi: la Guida, sul rifiuto dell'approvazione di una revisione, cita solo i costi e non i finanziamenti (allocazioni senza interfaccia); messaggi d'errore del server in inglese nei toast in tutte le lingue; interfaccia per le allocazioni dei finanziamenti; conversione fra valute.

### Sprint 09 — Tempo, avanzamento e costi (chiuso in 0.2.15, 13 dicembre 2026)

Riferimenti: PLAN «Sprint 09 — Time tracking, progress e cost entries» (TimeEntry CRUD, timer locale, activity types, progress fields, CostEntry CRUD; DoD: il time entry aggiorna le ore spese, il timer salva solo su conferma), PLAN:1157 (budget non collegati a tempo e costi). Stato di partenza rilevato (ricognizione del 12 dicembre): API dei time entry presente e protetta per progetto, ma senza regola di proprietà; due campi di ore spese concorrenti (`actual_effort` in minuti scritto dai time entry e dalle sessioni focus, `actual_effort_hours` modificato a mano nell'editor e usato dal forecast); tre timer, nessuno con conferma (Tempo salva subito allo stop, Kanban chiude la sessione senza time entry, IPC Electron morto); nessun tipo di attività; nessun avanzamento del task (il Gantt legge un `task.progress` inesistente: sempre 0%); nessuna interfaccia per i costi (API inutilizzate), costi solo su riga di budget e senza modifica; `RateCardController` senza identità né permessi; `FocusSessionController` e `AnalyticsController` si fidano del `{userId}` del percorso; `TIME_ENTRY_READ` seminato ma assente dal catalogo; time entry e righe di finanza orfani dopo l'eliminazione di task, progetto o budget (su MariaDB vincoli NO ACTION che bloccano l'eliminazione); export/import senza time entry; widget con `console.error` e unità non tradotte.

- [x] **Sicurezza.** Tariffe (`/api/rate-cards`): identità e permessi (lettura e scrittura con i permessi finanziari del progetto per l'ambito PROJECT, amministrazione per ROLE/USER), input non valido 400 e non 500. Sessioni focus e analytics: identità verificata (`@CurrentUser`, solo per sé stessi). Time entry: chi non è l'autore modifica o elimina solo con la gestione del progetto (OWNER o permesso di amministrazione); `TIME_ENTRY_READ` nel catalogo e usato per le letture. Fatto diversamente: rotta delle tariffe tolta (nessuna interfaccia la usava; ritorno con i permessi nello Sprint 10); sessioni e mappa del tempo con `@CurrentUser` e `requireSelf`; `/analytics/estimates` resta con l'identità del percorso perché `OpenCodeTodosE2ETest` (test esistente) la chiama senza header; modifica ed eliminazione delle entry all'autore o a `OWNER`/`ADMIN`; `TIME_ENTRY_READ` non aggiunto: il catalogo legge le entry con `PROJECT_READ` per scelta documentata.
- [x] **Ore spese da una sola fonte.** I time entry sono il registro: la loro somma aggiorna `actual_effort` e `actual_effort_hours`; l'editor mostra il tempo registrato accanto al campo; le sessioni focus non sommano più direttamente. Fatto: editor con «Ore effettive» in sola lettura e aiuto quando c'è tempo registrato; il server, quando il task ha tempo registrato, rimette la somma delle entry anche se la PUT porta ore scritte a mano (editor rimasto aperto). Deciso: nessuna regola sulle date future delle entry (si pianifica anche in anticipo; l'unico vincolo è la durata 1–1440 minuti).
- [x] **Timer unico con conferma.** Una sola sessione in corso per persona, persistente (sopravvive a riavvio e cambio pagina), avviabile da Tempo e da Kanban con il permesso di scrittura dei time entry (non solo il proprietario). Allo stop una finestra chiede durata (modificabile), attività e descrizione: «Salva» crea il time entry, «Scarta» chiude senza registrare. Timer dimenticato: oltre 12 ore la finestra lo segnala. Fatto: pulsante nella barra in alto; nessun limite di 12 ore sul server (la finestra avvisa e i minuti si correggono, massimo 24 ore). Il pulsante di Kanban segue `TIME_ENTRY_WRITE` (non `TASK_WRITE`); chi non scrive i task avvia il timer senza spostare il task. Un timer rimasto su un task non più leggibile (persona tolta dal progetto) viene scartato senza registrare al prossimo avvio, così non blocca il timer unico.
- [x] **Tipi di attività.** Catalogo fisso sul time entry (lavoro, riunione, revisione, trasferta, formazione, supporto, altro), filtro e totali per tipo nella pagina Tempo.
- [x] **Avanzamento del task.** Campo `progress` 0–100 (SQLite V77, MariaDB V16) e lavoro rimanente stimato derivato; editor, Gantt (lettura e trascinamento salvato), export/import; un task completato vale 100. Fatto: la rotta del Gantt calcolava già una stima da checklist ed effort (la ricognizione la credeva assente): l'avanzamento impostato ora prevale, la stima resta quando è vuoto; lavoro rimanente mostrato nell'editor, non salvato; maniglia di avanzamento del Gantt resa visibile e salvata.
- [x] **Costi (CRUD).** Scheda «Costi» in Finanza: elenco dei costi del progetto, registra, modifica (nuova rotta PUT con riallineamento del consuntivo della riga), elimina con conferma; data locale, valuta, riga di budget, task facoltativo. Fatto senza il task facoltativo (il costo resta sulla riga; collegamento al task rinviato allo Sprint 10 con le tariffe).
- [x] **Integrità.** Eliminazione di task, progetto, budget o riga: time entry, sessioni e costi rimossi (SQLite senza vincoli attivi, MariaDB con vincoli NO ACTION). Export/import del workspace con time entry e avanzamento.
- [x] **Pagina Tempo.** Modifica dei time entry, conferma di eliminazione, date locali (non UTC), unità tradotte, totali per tipo; widget senza `console.error`; codice morto rimosso (`electron/ipc/focus.cjs` e simili se non usati, query con tipi errati).
- [x] **Lingue e Guida.** Chiavi nelle otto lingue; capitoli Tempo, Kanban, Gantt, Finanza; mai «sprint» nei testi pubblici. Fatto: capitoli 3, 4, 14 e 20 nelle otto lingue.
- [x] **Test.** Java (proprietà dei time entry, tariffe, sessioni, somma delle ore, avanzamento, costi con modifica, pulizia), Node, e2e (timer con conferma e scarto, modifica e eliminazione, tipi, avanzamento nel Gantt, costi, viewer, axe nei due temi).
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.15 in inglese, bump unico, binari Linux certificati, revisore indipendente. Fatto: tentativo 3 di certificazione (161 e2e, 174 Java, 123 Node, 1298 input), binari AppImage/deb/rpm certificati senza secondo bump, revisore NON APPROVATO al giro 1 (Guida Finanza, permesso del timer in Kanban, timer bloccato dopo la rimozione dal progetto) e APPROVATO al giro 2.
- TODO per lo Sprint 10 (note non bloccanti del revisore, giro 2): svuotare «Ore effettive» in un editor aperto prima della registrazione di tempo fa fallire la PUT con 400 e messaggio «calcolato dalla pianificazione» (ignorare la cancellazione di `actualEffortHours` quando c'è tempo registrato); Guida capitolo 3, riga Automazione: il passaggio a «In corso» solo con permesso sui task e transizione ammessa; test e2e per un ruolo con `TIME_ENTRY_WRITE` senza `TASK_WRITE` in Kanban; entità `FocusSession` con Javadoc e metodi dello storico ormai morti; NBSP mancanti in `fr/03-task.md` (testi degli Sprint 07–08); lessico «regel/post» in `nl/14-finance.md`.
- [ ] **Fuori sprint, da pianificare (non in 0.2.15):** contratto PDF/export di suite proposto da AssociaGo il 12 dicembre (piè di pagina a tre righe con avvertenza e «Documento n. ANNO-NNNNNN», nome file dal backend `{tipo}_{dettaglio}_{YYYYMMDD}_{HHMMSS}`, SHA-256 in header `X-Document-Sha256` e registro `document_exports` con verifica locale, riga di registro creata prima del rendering in transazione, foglio «Avvertenza» negli XLSX). LibrePM oggi: report PDF di progetto senza registro né numero, nessun XLSX. Proposta, non vincolo: serve una decisione del titolare sullo sprint che la adotta.

### Sprint 08 — Roadmap, versioni, calendario e promemoria (chiuso in 0.2.14, 12 dicembre 2026)

Riferimenti: PLAN «Sprint 08 — Roadmap, versions, calendar e reminders», TODO dallo Sprint 07 (board per versione), PRD-05/PRD-08 per calendario e iCal. DoD: una milestone appare su roadmap e calendario; il token iCal è revocabile. Stato di partenza rilevato: nessuna entità versione; milestone solo come tipo di task (Gantt); calendario per un solo progetto e solo task; due sistemi iCal concorrenti (`calendar_feed_tokens` e `user_settings.calendar_token`), rigenerazione da Integrazioni rotta (rotta sbagliata in `librepm.js`), nessuna revoca; promemoria solo come campi `reminder_date`/`reminder_enabled` senza consegna, canale Electron `notification:show` esposto ma senza gestore.

- [x] **Versione (entità).** Tabella `versions` (SQLite V76, MariaDB V15): nome, descrizione, data di rilascio prevista, stato `PLANNED`/`RELEASED`/`ARCHIVED`, data di rilascio effettiva. `tasks.version_id` (nullo = nessuna). Rotte `…/projects/{p}/versions` (elenco, crea, modifica, elimina se non rilasciata, rilascia); scrittura con `TASK_WRITE`, lettura con accesso al progetto. Export/import del workspace, activity del task, pulizia all'eliminazione del progetto. Fatto: tabella `project_versions` (il nome `versions` era generico), `VersionService` e rotte; activity ed export/import.
- [x] **Board per versione.** Colonne «Versione» nella board Kanban (TODO dello Sprint 07).
- [x] **Roadmap.** Pagina «Roadmap» nel gruppo Pianificazione: linea del tempo per trimestre/mese con versioni (data prevista, avanzamento dei task), milestone (task `MILESTONE`), iterazioni; per il progetto corrente o per tutti i progetti leggibili. Sola lettura per chi legge soltanto. Fatto come vista «Roadmap» della pagina Calendario, non come pagina nuova: `e2e/support.spec.js` (test esistente) fissa 25 destinazioni nella navigazione. Elenco per mese al posto delle barre; gestione delle versioni con `TASK_WRITE`.
- [x] **Calendario progetto/globale.** Commutatore «Questo progetto / Tutti i progetti» (progetti leggibili), milestone e date di rilascio delle versioni come eventi distinti (forma e testo, non solo colore).
- [x] **Promemoria locale.** Campo promemoria nell'editor del task (data e ora, attivabile); il backend espone i promemoria dovuti dell'utente; Electron mostra una notifica di sistema (gestore `notification:show`) e una notifica in-app `DEADLINE_APPROACHING`/promemoria, una sola volta per promemoria; rispetto delle preferenze di notifica. Fatto: consegna su `POST …/reminders/due` chiamata dal client ogni minuto; preferenze IN_APP e DESKTOP per le scadenze rispettate. Limite: senza un client aperto nessun promemoria parte (registrato nel TRD).
- [x] **Token iCal revocabile.** Un solo sistema (`calendar_feed_tokens`); revoca (feed disattivato, 404) e rigenerazione da Impostazioni e Integrazioni; feed senza task archiviati, con milestone; il vecchio feed di `user_settings.calendar_token` ritirato senza perdita (decidere: rotta mantenuta che risponde 410 o reindirizzo documentato). Deciso: le rotte legacy restano (le usa `RbacE2ETest`, test esistente, e i calendari già iscritti continuano a funzionare); la revoca ruota anche il token legacy, così si spengono tutti i link. Corretto anche il link di Integrazioni, che puntava a un indirizzo inesistente.
- [x] **Lingue e Guida.** Chiavi nelle otto lingue; capitoli Calendario, Impostazioni/Integrazioni e nuovo testo per Roadmap e versioni; mai «sprint» nei testi pubblici.
- [x] **Test.** Java (versioni, permessi, roadmap, promemoria dovuti, token revocato), Node, e2e (versione e board, roadmap con milestone, calendario globale, promemoria, revoca iCal, viewer, axe nei due temi).
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.14 in inglese, bump unico, binari Linux certificati, revisore indipendente. Fatto: tentativo 3 (152/152 e2e, 1294 hash), binari 0.2.14 certificati senza secondo bump, revisore APPROVATO al giro 2 (giro 1: modifica delle versioni e documenti).

### Sprint 07 — Board agili, backlog e sprint (chiuso in 0.2.13, 12 dicembre 2026)

Riferimenti: PRD-06 (board, backlog, sprint, WIP, nessuno stato duplicato), Sprint 03 rinviato (tipi a runtime e workflow dichiarativo). DoD: il trascinamento di una card cambia il campo della colonna; uno sprint chiuso produce un riepilogo aggregato senza classifiche individuali; la board legge i task, non copia dati.

- [x] **Sprint (entità).** Tabella `sprints` (SQLite V75, MariaDB V14): nome, obiettivo, inizio e fine, capacità aggregata in ore, stato `PLANNED`/`ACTIVE`/`CLOSED`, note di retrospettiva, riepilogo congelato alla chiusura. Un solo sprint attivo per progetto. Rotte `…/projects/{p}/sprints` (elenco, crea, modifica, elimina se non chiuso, avvia, chiudi); modifiche con `TASK_WRITE`, lettura con accesso al progetto.
- [x] **Task nello sprint.** `tasks.sprint_id` (nullo = backlog), in richieste e risposte, export/import del workspace e activity; stringa vuota toglie dallo sprint; sprint chiuso o di un altro progetto rifiutato.
- [x] **Chiusura.** Riepilogo: task impegnati, completati, riportati al backlog, ore stimate impegnate e completate, capacità, giorni; i task non completati tornano al backlog. Nessun dato per persona.
- [x] **Backlog.** Vista «Backlog e sprint» nella pagina Kanban: backlog (task non completati senza sprint), sprint pianificati e attivo con impegno aggregato rispetto alla capacità, spostamento di un task nello sprint e ritorno al backlog da menu, avvio e chiusura con riepilogo, retrospettiva.
- [x] **Board per campo.** Colonne per stato (predefinito), assegnatario, priorità, sprint o tipo; corsie facoltative per assegnatario, priorità o tipo; filtro per sprint. Trascinamento e menu «Sposta in» cambiano il campo della colonna (e della corsia) del task.
- [x] **Limiti WIP.** Per progetto e stato (tabella `project_wip_limits`), non bloccanti: intestazione con conteggio e limite, colonna oltre il limite segnalata con testo e colore. Impostati dalla board con `TASK_WRITE`.
- [x] **Workflow dichiarativo.** Tabella `workflow_transitions` (tipo, stato di partenza, stato di arrivo); un tipo senza transizioni resta libero; con transizioni, un cambio di stato non previsto è rifiutato (409) da ogni percorso di modifica. Gestione in Impostazioni accanto agli stati; la board offre solo gli stati ammessi.
- [x] **Tipi per progetto.** `projects.enabled_task_types` (nullo = tutti): l'editor offre solo i tipi abilitati, creazione o cambio verso un tipo spento rifiutati (400).
- [x] **Lingue e Guida.** Chiavi nelle otto lingue; capitolo della Guida sul Kanban esteso a backlog, sprint, WIP e board per campo.
- [x] **Test.** Java (sprint, chiusura, backlog, transizioni, tipi, permessi), Node, e2e (board per campo con trascinamento, WIP, backlog e sprint, chiusura con riepilogo, transizione rifiutata, viewer, axe nei due temi).
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.13 in inglese, bump unico, binari Linux certificati, revisore indipendente.

Nei testi pubblici lo sprint si chiama «iterazione» (decisione del titolare). L'uscita dei task dall'iterazione alla chiusura resta nel riepilogo, non nell'activity del singolo task.

Fuori perimetro, TODO: board per versione (la versione arriva con lo Sprint 08), board per campo personalizzato (PRD-17), modelli di board Support, Grant Submission e Decision Board, limite WIP bloccante, burndown.

### Sprint 06 — Gantt, pianificazione e giorni lavorativi (chiuso in 0.2.12, 12 dicembre 2026)

Riferimenti: PRD-05; sezione «Sprint 06 — Gantt, scheduling e working days» più sotto. Rilievo iniziale (12 dicembre): Gantt in sola visualizzazione con frappe-gantt 0.6.1 (barre trascinabili ma nulla salvato, anche per i viewer; nessun giorno non lavorativo; frecce delle dipendenze senza tipo); backend con dipendenze FS/SS/FF/SF e controllo dei cicli, ricalcolo che spinge solo in avanti e ignora FF/SF, lag in minuti di calendario, nessuna modalità manuale/automatica; calendario di lavoro «Standard» con regole ed eccezioni, senza calendario di progetto; baseline con snapshot, confronto e varianza ma non mostrate nel Gantt; nessun export; bug WBS (codice nullo al primo salvataggio). Decisione: si resta su frappe-gantt 0.6.1 (nessuna dipendenza nuova); giorni non lavorativi, baseline e sola lettura si aggiungono intorno al grafico.

- [x] **Bug WBS.** Codice provvisorio prima del primo salvataggio, poi rinumerazione; test Java di creazione con e senza task.
- [x] **Modalità di pianificazione.** Campo `scheduling_mode` (AUTO/MANUAL, predefinito AUTO) su task, migrazioni SQLite e MariaDB non distruttive; un task MANUAL non viene spostato dal ricalcolo.
- [x] **Motore.** FS/SS/FF/SF rispettati; il successore spinto al primo giorno lavorativo valido del calendario; la durata in giorni lavorativi conservata quando manca la stima; lag in tempo lavorativo. Test unitari e d'integrazione del motore.
- [x] **Giorni non lavorativi.** Endpoint di progetto con i giorni non lavorativi dell'intervallo; evidenziati nel Gantt (vista Giorno e Settimana), legenda.
- [x] **Trascinamento salvato.** Spostare o allungare una barra salva le date (task completo caricato prima, TASK-02), con annullamento se il server rifiuta; i successori si aggiornano. Viewer: niente salvataggio, barre riportate indietro, avviso di sola lettura, «Aggiungi attività» nascosto.
- [x] **Dipendenze.** Nel dettaglio del task: predecessori con tipo e lag, aggiunta e rimozione (`DEPENDENCY_WRITE`); ciclo rifiutato con messaggio chiaro.
- [x] **Baseline nel Gantt.** Scelta di una baseline, barra del piano approvato sotto quella attuale, scostamento in giorni nel popup.
- [x] **Export.** PNG del grafico e PDF a una pagina generato nel renderer (non tramite stampa), nomi file con progetto e data.
- [x] **Lingue e Guida.** Otto lingue; capitolo della Guida sul Gantt aggiornato.
- [x] **Test.** Java (motore, modalità, WBS, giorni non lavorativi, permessi), unit Node, e2e per ogni funzione (trascinamento salvato, viewer, giorni non lavorativi, dipendenze, baseline, export), axe nei due temi.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.12 in inglese, bump unico, binari Linux certificati, revisore indipendente: approvato al primo giro il 12 dicembre 2026.

Avanzamento (12 dicembre): implementazione completa; `GanttSchedulingE2ETest` 3/3, Node `gantt.test.mjs` 6/6, `e2e/gantt.spec.js` 6/6, regressione mirata 76/76 (product, shell, task-save-recovery, metamodel-todos, permissions, work-items, workitem-views, branch-merge). CHANGELOG 0.2.12 (10 voci) e bump unico fatti. Trascinamento da tastiera non previsto (le date restano modificabili dall'editor): TODO.

Revisione indipendente, giro 1: **APPROVATO** (12 dicembre 2026). Certificazione tentativo 2 `checks_passed` (137 e2e), binari `native_checks_passed`, sonda dal vivo sul jar impacchettato. Rifiniture non bloccanti portate allo sprint successivo (TODO, non applicate dopo l'approvazione per non invalidare hash e binari): prop `onChange` di `TaskPredecessorsPanel` non collegata; `downloadBlob` duplicato in `api/librepm.js` e `utils/chart-export.js`; scostamento del popup calcolato sulla fine stimata per i task senza fine salvata (usare `savedFinish`); ombreggiatura dei giorni non lavorativi che sparisce senza avviso oltre 1100 giorni di intervallo; successore di un task riepilogativo mai pianificato (comportamento precedente); Guida italiana riga 17 «Planning & Gantt» invece di «Pianificazione e Gantt" (precedente).

Fuori da questo sprint, con motivo: Gantt multi-progetto aggregato (PRD-05) non è nei task dello Sprint 06 e resta TODO; calendari per progetto e per persona (oggi solo «Standard»): TODO; unificazione con il CPM di `RecalculationServiceImpl` (fasi): TODO, i due motori restano distinti e documentati.

### Sprint 05 — RBAC, report dei permessi e attivazione dei moduli (chiuso in 0.2.11, 12 dicembre 2026)

Rilievo iniziale (12 dicembre): catalogo ruoli e permessi già nel database (`roles`, `permission_policies`, 8 ruoli di catalogo più OWNER/ADMIN/EDITOR/VIEWER di progetto, circa 35 permessi), `PermissionChecker` usato solo per `PROJECT_*` e `TASK_WRITE`; API `/api/roles` **senza alcun controllo** (chiunque crea, cancella ruoli di sistema e aggiunge permessi a «Member»); moduli per profilo di lavoro (`workspace_profiles.modules_json`: planning, finance, grants, portfolio, branches) caricati dall'interfaccia ma **mai applicati** al menu; nessun report dei permessi.

- [x] **Registro dei ruoli.** Ruoli di sistema immutabili via API (nessuna cancellazione o modifica dei permessi); ruoli personalizzati con autore, modificabili solo da chi li ha creati; nomi validati.
- [x] **DSL dei permessi.** Catalogo dichiarativo in Java (`PermissionCatalog`: chiave, modulo, azione, ruoli base che la concedono): fonte unica per controllo, validazione delle chiavi aggiunte ai ruoli e report. Chiave sconosciuta rifiutata.
- [x] **Membership.** Un VIEWER (e ogni ruolo senza `TASK_WRITE`) non modifica i WorkItem: tutte le scritture sui task (stato, ordine, eliminazione, checklist, relazioni, allegati) verificate e coperte da test Java; l'interfaccia nasconde o disattiva le azioni di scrittura per chi non le ha.
- [x] **Attivazione dei moduli.** Pagine legate a un modulo (Finanza → finance, Bandi → grants, Portfolio → portfolio, Gantt e Risorse → planning) nascoste da menu, palette dei comandi e navigazione quando il modulo è spento; scelta dei moduli dalle Impostazioni; backend: le rotte del modulo spento rispondono 403.
- [x] **Report dei permessi.** Vista ruoli × permessi raggruppata per modulo (cosa può fare FinanceManager), permessi effettivi dei membri di un progetto, esportazione CSV e stampa.
- [x] **Lingue e Guida.** Otto lingue; capitolo della Guida su team e ruoli aggiornato.
- [x] **Test.** Java: matrice ruoli × scritture sui task, immutabilità dei ruoli di sistema, modulo spento → 403, catalogo coerente con il database. Unit e e2e per la DoD: viewer non modifica, Finanza nascosta se il modulo è spento, report esportabile; axe nei due temi.
- [x] **Rifiniture rinviate dallo Sprint 04.** Riga scelta della tabella non solo a colore; ripiego del focus quando nessuna riga resta o il task viene eliminato; misure della maniglia da token; NBSP prima di % nelle chiavi preesistenti de/es.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.11 in inglese, bump unico, binari Linux certificati, revisore indipendente: approvato al settimo giro il 12 dicembre 2026.

Esito delle voci spuntate (12 dicembre): `RbacE2ETest` 4/4 (registro, catalogo e membership, matrice delle scritture del viewer su stato, archivio, ordine, blocker, relazioni, allegati, eliminazione, checklist e note, modulo finanza, profili), `UpgradeFromOldestReleaseTest` 6/6 con la V73 non distruttiva, `DataReviewAndSystemRolesSqliteE2ETest` 2/2, unit 100/100, `e2e/permissions.spec.js` 5/5. Decisione presa nello sprint: `users.modules_json` NULL = tutti i moduli accesi, così l'aggiornamento non nasconde pagine a nessuno; i ruoli `role-owner/editor/viewer` sono ritirati (non cancellati) perché le loro marche toglievano anche la lettura.

Prima revisione indipendente (12 dicembre): **NON APPROVATO**. B1 stime, tempi, assegnazioni e dipendenze scrivibili da viewer ed estranei; B2 il report prometteva chiavi che nessuna rotta controllava e la modalità autenticata contraddiceva i ruoli di catalogo; B3 il vecchio ruolo «Viewer» su un Editor dava scrittura. Corretti tutti e tre (catalogo ridotto alle chiavi applicate, controlli su stime/tempi/assegnazioni/dipendenze, ruolo ritirato come tetto, `@ChecksOwnPermissions`), più le note non bloccanti 1, 2, 3, 4, 5, 6, 7, 8 (token; UserModulesController già protetto in modalità autenticata, vedi MAINTENANCE), 9. Nuovi test: `RbacE2ETest` esteso, `CatalogRoleAuthenticatedE2ETest` 2/2. Nuova certificazione e nuovo revisore.

Seconda revisione: **NON APPROVATO** (R2-B1 import CSV aperto a viewer ed estranei; R2-B2 rischi, deliverable, OKR, WBS, baseline, charter, dashboard e Gantt senza controlli in modalità desktop; R2-B3 note di progetto del ruolo Member con accesso autenticato). Corretti con il cancello generico delle rotte di progetto attivo anche in modalità desktop, controlli espliciti su import/export e allocazioni; nuovi casi in `RbacE2ETest` e `CatalogRoleAuthenticatedE2ETest`. Nuova certificazione e terzo revisore.

Terza revisione: **NON APPROVATO** (R3-B1 chi era stato abbassato a viewer cancellava ancora i propri allegati, e i collegamenti delle proprie note; R3-B2 ricerca, feed delle note, backlink ed export del workspace filtravano per membership, quindi l'Auditor vedeva task e note che le rotte di progetto gli negano; R3-B3 `/api/asset-links` senza identità né controlli; R3-B4 audit, conflitti di sincronizzazione e journal degli eventi leggibili da chiunque). Corretti: allegati con `TASK_WRITE`/`PROJECT_WRITE` anche per l'autore e pulsanti nascosti a chi legge soltanto; `PermissionChecker.readableProjects` usato da ricerca, note ed export; `asset-links` rimosso (nessun uso nell'interfaccia; la tabella resta); `AuditController` doppione rimosso, audit e conflitti di `/api/sync` ed eventi filtrati da `EntityAccess`, `POST /api/events/cleanup` tolto (la pulizia gira già ogni notte). Nuovo caso in `RbacE2ETest`. Nuova certificazione e quarto revisore.

Quarta revisione: **NON APPROVATO** (R4-B1 i flussi personali sceglievano per assegnazione o membership: feed ICS nuovo e storico, notifiche «nuovo file», elenchi propri di assegnazioni e tempi mostravano titoli e descrizioni a un Auditor e a un membro rimosso, anche dopo una modifica). Corretti con `readableProjects` (ICS) e `ProjectAccess.readableTasks` (elenchi propri), notifiche solo a chi ha `PROJECT_READ`. Inoltre: token del calendario leggibili e rinnovabili solo dalla persona stessa (prima chiunque, quindi anche il feed altrui); rotte inesistenti 404 invece di 500; link ICS di Integrazioni corretto (puntava a `/public/calendar/…`, inesistente). Non bloccanti registrati: risolutore dei conflitti (Sprint 18), visibilità delle note (Sprint 13), altri record senza proprietario ed export del database (Sprint 20). Nuovo caso in `RbacE2ETest`. Nuova certificazione e quinto revisore.

Quinta revisione: **NON APPROVATO** (R5-B1 il carico di lavoro personale `/api/users/{self}/workload` sceglieva per assegnazione: Auditor e membro rimosso vedevano i titoli). Corretto con `readableProjects` anche per le allocazioni proprie (che nominano il progetto). Per chiudere la classe, anche i non bloccanti dello stesso tipo: assegnatario, assegnazione e revisore devono leggere il progetto (409/400), notifiche di note e menzioni solo a chi legge, token ICS errato 401 invece di 500. Rimane TODO (Sprint 20): il selettore dell'assegnatario nell'interfaccia elenca ancora un membro che non legge il progetto (Auditor), che il server rifiuta. Nuova certificazione e sesto revisore.

Sesta revisione: **NON APPROVATO** (R6-B1 key result degli OKR raggiungibili tramite l'OKR di un altro progetto: `OkrServiceImpl` controllava l'OKR del percorso ma caricava la metrica per solo id; letta la cronologia, modificata, cancellata da un membro rimosso dal suo progetto). Corretto con `keyResult(…)` legato all'OKR (404 altrimenti); nella stessa passata padre e task della WBS legati al progetto (non sfruttabile oggi per il bug WBS, ma si aprirebbe con la correzione). Cercati gli altri servizi con id annidati: checklist, blocker, evidence pack erano già legati al padre. Nuovo caso in `RbacE2ETest`. Nuova certificazione e settimo revisore. Registrato (Sprint 20): l'activity di un task riporta il titolo del task collegato di un altro progetto, scritto da chi li leggeva entrambi.

Settima revisione: **APPROVATO** (12 dicembre 2026). Sprint 05 chiuso in 0.2.11. Note del revisore registrate: portfolio senza controlli (già nello Sprint 20; è l'ultima rotta che nomina progetti altrui, il titolare può anticiparla); id collegati non validati nei grants (`linkedDeliverableId`, `linkedBudgetLineId`, `submissionAssetId`) e nei task (`phaseId`, `deliverableId`, `stakeholderId`), solo ripetuti come id; nella risposta GET dell'OKR `records` resta vuoto dopo una registrazione (la cronologia è corretta).

TODO registrato: `role-auditor` e `role-sponsor-viewer` senza `PROJECT_READ` (oggi non leggono il progetto): decidere lettura o chiavi dedicate applicate dalle rotte; interfaccia per creare ruoli personalizzati.

Fuori da questo sprint, con motivo: link guest con scadenza (PRD-18) non è nei task dello Sprint 05 e resta TODO; I-07 (persone di AssociaGo come riferimento) richiede il canale LAN della suite, previsto più avanti: resta TODO.

### Sprint 04 — Viste WorkItem: tabella, filtri, raggruppamento, vista divisa, dettaglio, viste salvate (chiuso in 0.2.10, 12 dicembre 2026)

Riferimenti: sezione «Sprint 04 — Viste WorkItem» più sotto. Rilievo iniziale (12 dicembre): il backend delle viste salvate esiste già (`SavedView`, `/api/users/{userId}/views`, filtri/ordinamento/raggruppamento/colonne in JSON, privata per impostazione, `is_shared`), il client ha i metodi `savedViews*` ma nessuna pagina li usa; il tipo `MILESTONE` esiste in `Task.Type`; il Planner è un elenco con ricerca, senza tabella, ordinamento per colonna, raggruppamento né pannello di dettaglio.

- [x] **Tabella.** Modalità «Tabella» nel Planner accanto all'elenco: colonne codice, titolo, tipo, stato, priorità, assegnatario, scadenza, stima; scelta delle colonne; intestazioni ordinabili con `aria-sort`; righe navigabili da tastiera.
- [x] **Filtri.** Tipo, stato, priorità, assegnatario, «in ritardo» (stessa regola del backend: scadenza passata, non archiviato, stato diverso da completato), testo. Filtri attivi visibili come etichette rimovibili.
- [x] **Ordinamento e raggruppamento.** Ordinamento per colonna, raggruppamento per stato, tipo, priorità o assegnatario con intestazioni di gruppo e conteggio.
- [x] **Vista divisa e dettaglio.** Tabella e pannello di dettaglio affiancati; separatore trascinabile e regolabile da tastiera (`role=separator`), larghezza salvata in locale per utente; il dettaglio mostra il task selezionato, cambio rapido di stato e priorità, apertura dell'editor completo.
- [x] **Viste salvate.** Salva la combinazione corrente come vista privata (nome), elenco, applica, elimina; tipo vista `TABLE`. Rinomina rinviata (il backend la supporta, l'interfaccia no: una vista si risalva con un altro nome). Il rilievo sul backend ha trovato un difetto vero: `create` salvava l'entità ricevuta, `id` compreso, quindi una richiesta con l'id della vista di un altro utente la sovrascriveva e se ne appropriava; ora copia solo i campi ammessi, richiede la lettura del progetto per crearla e per elencare le viste di un progetto, valida nome (1–128) e JSON (≤ 8.000 caratteri). Test `SavedViewsE2ETest`.
- [x] **Lingue e Guida.** Tutte le stringhe nelle otto lingue (35 chiavi più i plurali); capitolo 3 della Guida con la sezione «Vista tabella» nelle otto lingue, nomi dei tipi allineati ai dizionari.
- [x] **Cronologia release completa.** Suggerimento di AssociaGo dopo la chiusura 04B: il `.deb` porta tutta la cronologia, quindi `verify-packaging-assets.cjs` deve confrontare ogni versione di `release-history.json` con la sua sezione del CHANGELOG, non solo la corrente. Controllo a mano del 12 dicembre: 14 versioni, un solo scarto, 0.2.0 voce 9 «colours» nella cronologia contro «colors» nel CHANGELOG (variante ortografica, nessun contenuto diverso). Allineare la cronologia al CHANGELOG ed estendere il controllo, più un test; fatto qui e non in 0.2.9 per non invalidare le prove chiuse della 04B.
- [x] **Etichette delle priorità** (rifinitura vicina): i nomi interni («MEDIUM») comparivano in Planner, Kanban e Posta in arrivo, e il Calendario aveva una sua tabella di traduzione; ora `priorityLabel` in `utils/status-labels.js`, accanto a `statusLabel`, usato ovunque.
- [x] **Test.** Unit per filtri, regola «in ritardo», ordinamento e raggruppamento; Java per viste salvate (proprietà, altrui non visibili); e2e per la DoD: salvare una vista privata, filtrare le milestone in ritardo, larghezza della vista divisa conservata dopo il riavvio; axe nei due temi; tastiera.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.10 in inglese, bump unico, binari Linux certificati, revisore indipendente.

### Sprint 04B — Lingue europee — chiuso in 0.2.9 (12 dicembre 2026)

Requisiti: sezione «Lingue europee — decisione del titolare dell'11 dicembre 2026» più sotto. Una lingua conta solo con interfaccia e guida complete.

- [x] **Infrastruttura** (12 dicembre: `src/languages.js` con nomi nativi, ordine di suite e tag di formato, dizionari caricati in automatico, lingua offerta solo con dizionario e 21 capitoli; `utils/format.js` `localeTag()` per tutte le date e i numeri, prima di sistema o fissi su it-IT; inglese in forma europea en-GB; calendario con le otto lingue date-fns; selettori in Impostazioni e Guida con nomi nativi e `lang`; test `european-languages.test.mjs`). Risorse i18n per it, en, de, es, fr, pt (pt-PT), nl, pl; selettore di lingua con il nome di ciascuna lingua scritto nella lingua stessa e `lang`; `<html lang>` (fatto in 04D); date, numeri e valute con `Intl` nella lingua dell'interfaccia; guida caricata per lingua con ricaduta sull'inglese finché un capitolo manca; lingua della guida separata come oggi.
- [x] **Difetto emerso dall'e2e delle lingue (12 dicembre), corretto:** leggere un progetto ricalcolava salute e scadute scrivendo sulla riga (`update projects` a ogni lettura, versione incrementata); al primo caricamento dopo l'accesso la scrittura urtava altre scritture SQLite e la shell mostrava «Database occupato». Ora `getOwned`/`listOwned` sono transazioni di sola lettura, la salute si calcola solo per la risposta (`Project.healthFor`), il portfolio la calcola con `TaskRepository.countOverdueTasks` (la stessa query del cruscotto direzionale). Test `ProjectReadsDoNotWriteE2ETest`.
- [x] **Chiavi mancanti (12 dicembre):** 18 testi dell'interfaccia non avevano voce nei dizionari e restavano in inglese in ogni lingua; aggiunti. Due frasi composte a pezzi («Rimuovi» + nome + «dal progetto», percentuale + «completato») diventano frasi intere con segnaposto; «Conferma eliminazione» usava una chiave italiana.
- [x] **Dizionari** (de, es, fr, nl, pl e pt fatti il 12 dicembre, 1.577 chiavi più le forme plurali polacche, lessico allineato ad AssociaGo): stesse chiavi di it/en, maiuscola solo a inizio frase (tranne de per i sostantivi ed en), segnaposto `{{…}}` invariati, plurali dove servono.
- [x] **Guida** (tutte e sei fatte il 12 dicembre; capitoli 1 e 13 aggiornati in it/en/de: elenco delle otto lingue, selettore con nomi nativi) completa nelle sei lingue (21 capitoli ciascuna), etichette di sistema di Windows e macOS localizzate (tabella sotto, controllata a campione dal revisore in de, fr, pl, nl, es e pt).
- [x] **Test** (12 dicembre: `european-languages.test.mjs`, `suite-peer.test.mjs`, `e2e/languages.spec.js` con accesso, cambio lingua, axe e layout; certificazione 0.2.9 con 121 e2e). Unit: parità delle chiavi e dei segnaposto per ogni lingua, maiuscole per lingua, 21 capitoli per lingua senza riferimenti interni. E2E: cambio lingua verso ciascuna lingua con controllo di `<html lang>`, di un'etichetta della shell, di una data formattata e del primo capitolo della guida; axe in una lingua per gruppo.
- [x] **Coordinamento con AssociaGo.** Stessi nomi delle lingue nel selettore e stesse etichette di sistema; loro aggiungono pt, nl e pl (fatto da loro, release 0.2.9 allineata). Menu delle lingue e `suite-peer.cjs` adottati da AssociaGo; il difetto del collegamento rimasto dopo la disinstallazione è stato segnalato loro con la correzione.
  - Concordato con AssociaGo (12 dicembre 2026): nomi nativi (Italiano, English, Deutsch, Español, Français, Nederlands, Polski, Português), ordine it, en, de, es, fr, nl, pl, pt; `lang` su ogni opzione del selettore in Impostazioni.
  - **Decisione riferita da AssociaGo come presa dal titolare nella sua sessione (12 dicembre 2026), da confermare in questa sessione prima di scrivere l'accesso:** all'accesso, da 6 lingue in su, un solo pulsante globo + codice («IT», aria-label «Lingua: Italiano», `aria-haspopup="menu"`) che apre un menu `menuitemradio` con i nomi nativi; con 5 o meno resta il gruppo segmentato. Motivo: 8 pulsanti non stanno nella scheda di accesso da 480 px.
- [x] **Decisioni del titolare confermate in questa sessione (12 dicembre 2026):** «Apri AssociaGo» solo se AssociaGo è installato, con rilevamento valido su Windows, macOS e Linux; menu delle lingue all'accesso.
  - Rilevamento (`electron/suite-peer.cjs`): conta solo un programma presente su disco (un collegamento `associago://` rimasto dopo la disinstallazione non basta, correzione del revisore), nei percorsi che gli installer di AssociaGo ricavano dal suo `package.json` secondo le regole di electron-builder (Windows: `InstallLocation` in `HKLM|HKCU\\Software\\<UUIDv5 dell'appId>` vista a 64 bit, collegamento del menu Start, cartelle predefinite; macOS: `AssociaGo.app`; Linux: voce `.desktop` XDG con eseguibile esistente, poi `/opt/AssociaGo`). AssociaGo non registrava `associago://`: lo fa nel suo sprint DL e ha portato `suite-peer.cjs` per «Apri LibrePM». Campi di installazione delle due app registrati come contratto di suite (lato AssociaGo, `SUITE_CONTRACTS.md` §Installation identity). Unit `suite-peer.test.mjs` 8/8.
  - Menu delle lingue (`components/LanguageMenu.jsx`): pulsante 40 px con globo SVG e codice, `role=menu` di `menuitemradio` con nomi nativi e `lang`, tastiera completa e ricerca per iniziale; fino a 5 lingue resta il gruppo di pulsanti. Nome accessibile «Lingua IT: Italiano» (WCAG 2.5.3: axe toglie le parentesi; il glifo del font di icone, sospettato all'inizio, non c'entrava — correzione annotata nello Sprint 04). Valori finali mandati ad AssociaGo, che lo usa come riferimento; loro hanno segnalato lo stesso problema sul gruppo ≤ 5, corretto anche qui.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.9 in inglese, bump unico, binari Linux certificati (`docs/internal/certification/sprint-04B`, tentativo 5), revisore indipendente APPROVATO al terzo giro (primo: collegamento `associago://` rimasto dopo la disinstallazione; secondo: cronologia release del `.deb` non allineata al CHANGELOG; entrambi corretti). Windows e macOS: solo dalla CI `build-desktop.yml`.

### Sprint 04D — UI istituzionale (glow up di suite) — chiuso in 0.2.8 (12 dicembre 2026)

- [x] **Richiesta del titolare (11 dicembre 2026, sessione LibrePM): zoom dell'app come impostazione di accessibilità (25, 50, 75, 100, 125, 150, 200%), con barre di scorrimento perché anche schermi minuscoli possano usare l'app; vale anche per AssociaGo.**
  - Fatto con la stessa lista di AssociaGo: IPC `ui:set-zoom` a lista chiusa, finestra minima 480×360, cornice minima 320×480 con scorrimento, scelta nelle Impostazioni e su questo dispositivo. Test: `zoom-levels.test.mjs`, `e2e/shell.spec.js`.
- [x] **Richiesta del titolare (11 dicembre 2026, sessione LibrePM): AssociaGo è ancora avanti nello stile; la Guida va rifatta sul modello della sua (ManualDashboard). Riferimento diretto: `AssociaGo/desktop/src/renderer/src/assets/styles/{tokens,layout}.css` e i suoi componenti di shell, con la palette LibrePM.**
- [x] **Richiesta del titolare (11 dicembre 2026, sessione LibrePM): pulsante tema chiaro/scuro nella barra e stile allineato ad AssociaGo (per esempio la selezione delle righe).**
  - Fatto: `styles/shell.css` sulla grammatica di AssociaGo (rail 248/64 px, cassetto sotto 600 px, barra con breadcrumb e un solo h1, azioni in gruppo con «…», tema Sole/Luna, `::selection`), logo su tessera chiara (contrasto segnalato dal titolare). In corso: revisione indipendente con impeccable, hallmark e anti-slop chiesta dal titolare.
- [x] **Richiesta del titolare (11 dicembre 2026, sessione LibrePM): proporre ad AssociaGo il pulsante «Sostieni».** Chiuso dall'audit di suite: AssociaGo adotta il modello LibrePM (pannello destro + gemello nel rail; AssociaGo, senza pannello destro, solo il gemello nel rail).
- [x] **Richiesta del titolare (11 dicembre 2026, sessione LibrePM): splash screen e log adeguati allo stile di AssociaGo in questo sprint.**
  - Fatto: splash sul colore del rail (finestra 480×480 con `backgroundColor`), logo 96 px su tessera chiara, nome come paragrafo, loader 24 px nascosto con movimento ridotto; log Electron giornalieri `logs/electron-main-AAAA-MM-GG.log` (`[ISO] [LIVELLO]`, FATAL), backend con `logback-spring.xml` (`librepm.log`, `librepm-errors.log`, `archived/`), conservazione 30 giorni e 300 MB (dati personali, GDPR). Test: `log-file.test.mjs`, `log-retention-config.test.mjs`.
- [x] **Errori da evitare (trovati dagli e2e di AssociaGo):** trabocco delle azioni con margine automatico, non `justify-content: flex-end`; pulsante con sola icona e `kbd` visibile con testo `visually-hidden`, non `aria-label` (WCAG 2.5.3).
- [x] **Aggiornamenti §Shell concordati con AssociaGo l'11 dicembre 2026:** riga delle azioni `role="group"` con menu «…» ed e2e a 800 px e zoom 200%; contesto nel rail; pannello laterale solo al primo uso reale; KPI della dashboard come paragrafi, non titoli. Dettaglio in `docs/internal/ALLINEAMENTO_ASSOCIAGO.md`.

Obiettivo: prima impressione di prodotto curato, solido, «premium corporate», degno di un'istituzione europea.

- [ ] **Riferimenti.** Ispirazione dai siti e dalle applicazioni delle istituzioni europee e dalla grammatica di Microsoft 365 / Fluent, senza copiare marchi, emblemi, layout o componenti riconoscibili.
- [ ] **Accessibilità vincolante (titolare, 11 dicembre 2026, confermato in questa sessione).** Requisito non aggirabile per ogni sprint da 04D in poi.
  - **Minimo:** WCAG 2.2 AA, con EN 301 549 come riferimento europeo.
  - **Test automatico axe** (`@axe-core/playwright`, solo dipendenza di sviluppo) obbligatorio sulle regole wcag2a/2aa/21a/21aa/22aa nei due temi, senza baseline, allowlist né esclusioni.
  - **AAA dove non ostacola il lavoro:**
    - testo del corpo, attenuato e link ≥ 7:1, altro testo ≥ 4,5:1, indicatori ≥ 3:1, con un test unitario nei due temi;
    - focus ≥ 2 px a ≥ 3:1, mai coperto da barre o pannelli;
    - movimento ridotto rispettato e nessun limite di tempo;
    - aiuto sempre nello stesso posto;
    - aree cliccabili di almeno 24 px, 44 dove possibile;
    - incolla e gestori di password ammessi al login;
    - ogni trascinamento (Gantt: spostare e ridimensionare le barre; Kanban: spostare le schede) ha un'alternativa da tastiera e con un solo puntatore.
- [ ] **Decisione del titolare (11 dicembre 2026, sera).** LibrePM mantiene una palette propria, l'attuale blu/teal portata a livello istituzionale. Con AssociaGo condivide la stessa grammatica di aspetto: shell, tipografia, densità, controlli, stati e forma. Le due app si distinguono per colori e funzioni; l'interoperabilità tra le due è la massima possibile.
- [ ] **Grammatica comune con AssociaGo** (palette esclusa). Va in un contratto di suite 0.6:
  - shell con barra superiore, navigazione laterale comprimibile, breadcrumb e barra dei comandi;
  - densità e griglia, tipografia e scale, elevazioni sobrie;
  - stati con tono + icona, mai il solo colore (StatusChip di AssociaGo);
  - moduli, tabelle, dialoghi, pannelli laterali e stati vuoti, con microtesti istituzionali.
- [ ] **Vincoli.** Token del design system, tema chiaro e scuro (WCAG AA), tastiera e focus visibili, `prefers-reduced-motion`, niente CDN, testi nei dizionari, font incorporato.
- [ ] **Strumenti.** Skill impeccable (audit e polish), ui-ux-pro-max (palette, tipografia, controlli UX), webapp-testing (prove headless/xvfb). Revisione visiva con sottoagenti indipendenti in entrambe le app.
- [x] **Audit GUI di suite con AssociaGo (titolare, 11 dicembre 2026, confermato in questa sessione).** Matrice di schermate 01–15 e metriche in `~/.cache/suite-audit/`. LibrePM si allinea alla shell di AssociaGo (barra 58 px, pulsanti pieni, «Cerca funzione», card con bordo, KPI come paragrafi, piede del rail con versione, stato nel pannello destro); AssociaGo si allinea all'accesso e ai dialoghi di LibrePM. Logo: originale a colori su tessera bianca (scelta del titolare). Finestra principale 1280×720 ridotta all'area di lavoro. Corretti anche: logo e sottotitolo della schermata di accesso, casella «Accedi automaticamente», invito «Crea il tuo primo progetto» mostrato con progetti presenti, «Varianza effort». E2E in `e2e/shell.spec.js`.
- [ ] **Rinviati allo sprint di ottimizzazione (dall'audit indipendente 04D):** blocco legacy `.jl-root.dark-theme` e globali `.card/.btn-sm/.badge` in `librepm-shell.css`; i18n dei testi fissi dello splash e di `main.cjs` (serve un'eccezione del titolare: `database-settings.spec` verifica il testo italiano); doppio h1 nella Guida (il test esistente cerca l'h1 del Markdown); h4 doppio in Impostazioni; copia mista it/en residua; «PostgreSQL/MySQL (prossimamente)»; pulsante di chiusura dei toast; alias `--sidebar-*`; duplicati `.text-truncate`/`fadeIn`/`.modal-backdrop`. Dalla revisione finale 04D: trascinamento delle barre del Gantt attivo ma non salvato (rendere il diagramma di sola lettura o salvare); numeri di registro su MariaDB condiviso con creazioni concorrenti (MAX+1 con indice unico: aggiungere un nuovo tentativo o un lock); ricerca di un task per id per i collegamenti diretti (oggi una richiesta per progetto); e2e del passaggio reale argv/second-instance di `main.cjs` sull'app impacchettata. Dal 04B (lingue): due punti scritti nel codice dopo etichette tradotte (`{t("Overdue")}: …`, «Total:», «Use template:»), da spostare nei dizionari per la tipografia francese; chiave «Review» condivisa fra stato del task e ambito dei collaboratori esterni (TeamPage), da separare; badge del Planner in maiuscolo con `toUpperCase()`; contatori montati nel codice come numero + etichetta singolare («3/10 Zadanie», «2 Opóźnione»), da trasformare in chiavi plurali.
- [x] **Firma visiva di LibrePM: decisa dal titolare l'11 dicembre 2026 (sessione LibrePM), «Registro di progetto».** Fatto: codice progetto in barra e PDF, codice task nell'editor, intestazione da fascicolo con fascia delle fasi in dashboard e nei PDF. Codice di riferimento per progetto e voce (chip e PDF) e intestazione da fascicolo con fascia delle fasi. Testo originale della proposta: Candidata (a): «Registro di progetto», con un codice di riferimento per progetto e voce (es. LPM-2026-014 · Fase 2 · Task 37) e un'intestazione da fascicolo con una fascia delle fasi. Alternativa (b): «Stato di avanzamento» a sezioni numerate; scartata per la suite perché somiglia all'«Ordine del giorno» di AssociaGo.
- [ ] **Nota sui test.** Passare dall'editor task modale a un pannello laterale non modale con `role="dialog"` mantiene il contratto di accessibilità. Eventuali cambi ai selettori degli E2E esistenti richiedono comunque un'eccezione esplicita del titolare.
- [ ] **Regole comuni comunicate ad AssociaGo:**
  - token di testo ≥ 4,5:1 nei due temi, verificati da un test (l'ambra #B7791F va usata solo come fondo);
  - densità compatta predefinita in tabelle e Gantt;
  - bersagli di almeno 24 px in compatta e 32 px in comoda;
  - rail comprimibile a icone sotto i 1024 px e drawer sotto i 720 px.
- [ ] **Certificazione.** E2E esistenti verdi (aggiornati solo se il titolare lo autorizza), confronto visivo prima/dopo con schermate, revisione di accessibilità.

## Piano dal fork Pswie/LibrePM — approvato in parte l'11 dicembre 2026

Analisi completa in `docs/internal/FORK_PSWIE_ANALISI.md`. Proposta: uno Sprint 04A di sicurezza e portabilità MariaDB prima dello Sprint 04. Contenuto: appartenenza e permessi su finanza, bandi e controllo modifiche; ricerca globale che oggi non funziona su MariaDB; consuntivi delle spese. Il resto va negli sprint previsti.

**Decisioni del titolare dell'11 dicembre 2026:**
- **Approvati.** Sprint 04A prima dello Sprint 04. Inoltre:
  - layout adattivo, Sprint 20;
  - forecast basato sul completamento, Sprint 09/10;
  - moduli bandi, Sprint 11;
  - note riservate per ruolo, Sprint 13–14.
- **Esclusi per ora.** Cloud e web: build web, hosting, MySQL/PostgreSQL, Clerk. Il tema e il marchio di Angeli del Futuro sono esclusi definitivamente.
- **Integrazione dati della suite: approvata l'11 dicembre 2026, Sprint 19.** Ambito: stesso PC o rete locale; al massimo i dati si salvano sul database remoto del contesto (MariaDB condiviso). Niente cloud. Contratto da concordare con AssociaGo.

## Integrazioni di suite — decisione del titolare dell'11 dicembre 2026

- **Riferimento:** `docs/internal/SUITE_INTEGRAZIONI.md`. Lato AssociaGo: `/home/lorenzo/IdeaProjects/AssociaGo/docs/internal/SUITE_INTEGRATIONS_ENGINEERING.md`.
- **Divisione approvata.** Denaro, persone e obblighi legali sono di AssociaGo; lavoro, tempo e avanzamento sono di LibrePM. **Vincolo:** entrambe funzionano da sole, con una versione essenziale di ciò che possiede l'altra. Il passaggio da dati locali a riferimenti è guidato e non perde dati.
- **Fondamenta nel restyling (04D):**
  - etichetta di riferimento di suite;
  - [x] collegamenti diretti `librepm://` (lato LibrePM fatto in 04D; `associago://` lato AssociaGo in coda) (solo navigazione, elenco chiuso, login prima; richiede la certificazione del packaging);
  - [x] l'altra app nel selettore del rail (solo se installata: regola riferita da AssociaGo come decisione del titolare presa nella sua sessione, da confermare in questa).
- **Canale:** API in rete locale con abbinamento e token revocabile, più il MariaDB condiviso del contesto.
- **Approvate tutte le integrazioni I-01…I-22,** ciascuna nello sprint della sua materia (S05–S19), dopo gli sprint di correzione in corso. Lo Sprint 19 porta l'abbinamento, l'API locale `/api/suite/v1`, la coda di eventi, la ricerca e l'agenda di suite.
- **Verifica comune:**
  - fixture JSON identiche nei due repository;
  - idempotenza;
  - degradazione con l'altra app spenta o assente;
  - test di privacy sui campi vietati (codice fiscale, data di nascita, certificati medici, IBAN, dati religiosi o sanitari).

## Versione comune e ottimizzazione finale — decisione del titolare dell'11 dicembre 2026

- **Stessa versione alla fine.** Finiti tutti gli sprint, LibrePM e AssociaGo escono con lo stesso numero di versione. L'app più indietro si allinea all'altra; nel suo CHANGELOG la versione di allineamento porta la voce «Optimizations».
- **Ultimo sprint di entrambe:** ottimizzazione generale delle app (prestazioni, peso, avvio, codice), senza alterare i test. In ogni sprint resta comunque un minimo di ottimizzazione durante la pulizia anti-slop prima della certificazione.

## Lingue europee — decisione del titolare dell'11 dicembre 2026

- **Lingue.** LibrePM e AssociaGo coprono le principali lingue europee: it, en, de, es, fr, pt, nl, pl.
- **Ambito.** Interfaccia e guida completa insieme; una lingua è supportata solo quando lo sono entrambe.
- **Collocazione.** Sprint dedicato subito dopo il 04A («Sprint 04B — Lingue europee»), prima delle viste dello Sprint 04.
- **Requisiti.**
  - Stesse chiavi in tutte le lingue.
  - Maiuscola solo a inizio frase in it, es, fr, pt, nl e pl. In tedesco i sostantivi restano maiuscoli; in inglese si segue la regola attuale.
  - Le etichette di sistema nei testi d'installazione usano i nomi localizzati di Windows e macOS.
  - Selettore di lingua, attributo `lang` e formati di data e valuta per ogni lingua.
  - Test di coerenza per ogni lingua ed E2E su almeno un cambio lingua per lingua.
- **Coordinamento.** AssociaGo ha già de, es e fr; mancano pt, nl e pl in entrambe le app. AssociaGo concorda sulle regole e aggiunge pt, nl e pl dopo il suo sprint di riorganizzazione delle chiavi.
- **Portoghese.** pt-PT, la variante europea, salvo diversa indicazione del titolare.
- **Etichette di sistema proposte da AssociaGo** (controllate a campione in sei lingue; la verifica su schermate reali di Windows e macOS resta alla CI):

| Lingua | Windows | macOS |
|---|---|---|
| pt-PT | «O Windows protegeu o seu PC» › **Mais informações** › **Executar mesmo assim** | **Definições do Sistema › Privacidade e segurança** › **Abrir mesmo assim**; cartella **Aplicações** |
| nl | «Windows heeft uw pc beschermd» › **Meer info** › **Toch uitvoeren** | **Systeeminstellingen › Privacy en beveiliging** › **Open toch**; cartella **Apps** o **Programma's** (varia con la versione) |
| pl | «System Windows ochronił ten komputer» › **Więcej informacji** › **Uruchom mimo to** | **Ustawienia systemowe › Prywatność i ochrona** › **Otwórz mimo to**; cartella **Aplikacje** |

## Decisioni del titolare dell'11 dicembre 2026 — da eseguire prima dello Sprint 04

Confermate dal titolare in questa sessione.
Verifica del 12 dicembre 2026, prima di aprire lo Sprint 04: tutte già eseguite negli sprint precedenti, mancava solo la spunta. Prove: `src/assets/fonts/outfit` e `tokens.css`; `app.disableHardwareAcceleration()` incondizionato in `main.cjs`; README e capitolo 1 della guida (SmartScreen «Esegui comunque», Gatekeeper «Apri comunque»); CHANGELOG in inglese, controllato dal revisore di ogni chiusura; maiuscola a inizio frase coperta da `european-languages.test.mjs` per it, es, fr, nl, pl e pt.
- [x] Font **Outfit** (OFL) incorporato nel build, come AssociaGo, senza CDN; contratto di suite §1.
- [x] Accelerazione hardware della GPU **sempre** disattivata in Electron, non solo con `LIBREPM_DISABLE_GPU=1`.
- [x] Pacchetti non firmati: la guida spiega come superare gli avvisi di Windows SmartScreen e macOS Gatekeeper, con testo allineato ad AssociaGo (in attesa del loro testo).
- [x] `PLAN.md`, `LibrePM_PRD.md`, `QUALITY_REPORT.md` e `reconstruction_ui.md` aggiunti a `.gitignore`; tolti i link dal README. Per toglierli dall'indice serve un `git rm --cached` e un commit del titolare.
- [x] CHANGELOG e cronologia delle release riscritti interamente in inglese, solo voci per l'utente e nessun riferimento interno.
- [x] Maiuscola solo a inizio frase in italiano, guida compresa, con l'eccezione sui test E2E esistenti e la certificazione dell'intera suite.

## Contratto di suite 0.5 — funzioni da adottare (ricevuto l'11 dicembre 2026)

- [ ] Importi: `Intl.NumberFormat` con valuta EUR nella lingua dell'interfaccia, 2 decimali, segno meno U+2212, icona euro (Sprint finanza).
- [ ] Lingua di Chromium dalla lingua scelta nell'app al lancio successivo: `--lang`, più `LANGUAGE` solo su Linux e solo durante l'avvio, poi ripristinata. Serve perché i campi data nativi seguano l'app; da coprire con E2E.
- [ ] Titoli dei dialoghi specifici di azione e oggetto, con la stessa parola del pulsante che li apre.
- [ ] Maiuscola solo a inizio frase in it, Guida inclusa; parità delle chiavi, nessun duplicato (anche le chiavi frase con punto finale, piatte e annidate); controllo sul numero di chiavi uniche. **Eccezione concessa dal titolare l'11 dicembre 2026:** i test E2E esistenti che cercano etichette in maiuscolo da titolo si aggiornano al nuovo testo, senza attenuare le verifiche, e poi si certifica l'intera suite. Da eseguire subito dopo la chiusura dello Sprint 03, come attività a sé, per non invalidare la certificazione in corso.
- [ ] Moduli: pattern §4 «Errori dei moduli», adozione nativa senza react-hook-form. Trappola segnalata da AssociaGo: se riepilogo o messaggi si accorciano al blur, il pulsante «Salva» si sposta fra mousedown e mouseup e il clic va perso. Regole: (a) il riepilogo conserva l'elenco dell'ultimo invio e cambia solo all'invio successivo; (b) un errore corretto sparisce durante la digitazione (`input`), mai al blur, e la digitazione non fa mai comparire errori nuovi. Implementazione senza dipendenze: `noValidate` + API `validity` con messaggi nostri. Altre tre trappole: (1) al primo blur si controllano solo i campi modificati, mai quando il focus passa a un pulsante dello stesso modulo; (2) un messaggio specifico per ogni vincolo violato (min, max, decimali da `step`, `badInput`), mai uno generico, e nessun `aria-describedby` verso uno span vuoto; (3) un modulo che si rimonta azzera il proprio stato quando lo si lascia, non in un effect all'ingresso.

## TODO verificati nel codice — 2026-12-06

### Intervento richiesto dopo la certificazione di Sprint 00

- [x] Analizzato il fork GitHub di `pswie`: `master` aggiunge solo un aggiornamento lock; `cloud/adf-bandi` contiene 17 commit di prodotto. Proposte registrate nel rapporto interno: isolamento note/risorse (05/14), consuntivi transazionali (10), Bandi completi (11), contesto progetto e responsive (02/04/20), rifiuto merge fittizio (18), forecast coerente (06/17), contratti web opzionali (19/20). Nessun codice importato, nessuna proposta dichiarata implementata.
- [x] Progettare e realizzare un richiamo interno di sostegno al progetto dopo l'accesso, alla prima apertura di ogni mese. Popup chiudibile, senza preferenza per disattivare i richiami dei mesi successivi; usare le modalità di donazione già disponibili e mantenere un accesso permanente a “Sostieni LibrePM”. Studiare gli appelli ufficiali Thunderbird per tono e presentazione. Definire persistenza, cambio mese, accesso automatico, profili, offline e assenza di sovrapposizioni con altri dialoghi. Donazione volontaria, nessun pagamento automatico o blocco del lavoro.
- [x] Tier del popup richiesti: **5 €** — “una sera di correzioni”; **10 €**, etichetta **Suggerito** — “una nuova funzione più vicina”; **25 €** — “un mese di manutenzione su tre sistemi”; **50 €** — “uno sprint di sviluppo sostenuto”; **Altro importo** — PayPal senza importo preimpostato. Verificare link EUR, selezione accessibile e traduzione EN; transazione confermata soltanto sul sito PayPal.
- [x] Rendere professionale la Guida interna utente in italiano e inglese: eliminare emoji e metafore superflue, mantenere istruzioni, limiti e nomi dei controlli aderenti all'app; documentare il richiamo mensile e aggiornare riferimenti e indice. Le guide sono asset runtime e richiedono nuova build ed E2E.

Il precedente perimetro è stato certificato come 00A 0.2.2; l’utente lo ha riaperto includendo i quattro fix bloccanti. Le prove storiche restano distinte dalla ricertificazione corrente e dallo Sprint 00 operativo 0.2.1.

### Funzionalità e difetti già rilevati

- [x] **FIX-02 certificato (TASK-01/02):** salvataggio centralizzato, bozza ed esiti confermati conservati, idempotenza task/checklist/file, campi completi e date locali. Regressione finale ed evidenze approvate nell’archivio di ricertificazione.

- [x] **FIX-01 certificato / NOTE-01:** sostituita la query derivata errata di `GET /api/notes?search=...` con owner AND soft-delete AND (titolo OR contenuto), ricerca letterale dei caratteri LIKE. Ricerca personale distinta dal feed condiviso. Test reali e regressione finale approvati dal revisore.
- [ ] Completare i promemoria: implementare backend, gestione scadenze e integrazione UI. I campi reminder esistono sui task; le tre API client fittizie, prive di chiamanti, sono state rimosse durante la pulizia del 2026-12-06.
- [ ] Completare il collegamento delle identità esterne in Impostazioni: i pulsanti Google, Microsoft e Keycloak sono disabilitati. Verificare flusso e permessi con un IdP reale.
- [x] **00A / DB-03, prova storica 0.2.2:** configurazione MariaDB dalla UI desktop e recupero preaccesso. Campi modificabili, controllo read-only, inizializzazione esplicita senza copia SQLite, credenziali protette, cambio SQLite ↔ MariaDB e collaborazione fra due istanze. E2E reali e approvazione sul vecchio codice archiviati; nuove prove native richieste per la ricertificazione.
- [x] **FIX-03 certificato (API-01):** CSP generata dalla sola origine HTTPS configurata, prova TLS positiva e negativa con backend reale. IdP, sessione e CSRF/CORS di produzione restano TODO 05/19/20.
- [ ] Verificare se analytics debba includere progetti condivisi: `AnalyticsServiceImpl` filtra per proprietario e segnala controllo membership da completare.
- [ ] Rendere configurabile lo stato iniziale dei task creati da template, se previsto dal prodotto: `TemplateInstantiationServiceImpl` usa uno stato predefinito.
- [x] Eliminato `components/planner/PlannerTable.jsx` non raggiungibile, insieme ai componenti legacy inutilizzati. Tabella, split view, navigazione tastiera e collegamento asset restano requisiti dello Sprint 04.

La lista registra riscontri mirati, non un inventario esaustivo. Prima di ogni intervento verificare requisiti, autorizzazioni e comportamento corrente. Le caselle del piano storico non rappresentano lo stato di avanzamento attuale.

## Revisione degli sprint — 2026-12-07

Tutti i 22 sprint storici sono stati confrontati con modelli, controller, servizi e pagine attuali. Nessuno è dichiarato concluso da questa revisione: la presenza di codice non dimostra l'intera Definition of Done. Le voci TODO indicano lavoro da pianificare in seguito, senza avviare gli sprint durante la pulizia.

| Sprint | Riscontro nel codice | TODO residuo o decisione |
| --- | --- | --- |
| 00 — Bootstrap | Avvio unico, lint senza warning, formatter/checkJs sul bootstrap, hook, reset reversibile, stato workspace e gate CI implementati. | Chiuso operativo 0.2.1: 34 Java, 9 Node, 27 E2E; binari rigenerati e approvazione esplicita del revisore. |
| 01 — Metamodel | Entità Java e migrazioni Flyway scritte direttamente; non risultano `schemas/` o `tools/codegen/`. | TODO: decidere se mantenere un metamodel e, in quel caso, progettarlo per lo stack attuale. Non avviare una migrazione Python/Pydantic implicita. |
| 02 — Workspace e progetti | `ProjectController`, archiviazione e template presenti; `WorkspaceProfile` è un profilo, non un contenitore Workspace. | TODO: gerarchia di sottoprogetti, lifecycle e CRUD Workspace, se confermati nel perimetro operativo. |
| 03 — WorkItem | Sprint 03 chiuso: tipi `BUG`/`FEATURE` nel metamodel, tipo sconosciuto rifiutato, relazioni «correlato a»/«duplicato di», activity completa su `audit_events`, stati configurabili a runtime. | TODO: tipi configurabili a runtime e workflow dichiarativo (Sprint 07); unificazione dei tipi PRD-03 con entità dedicate; menzioni. |
| 04 — Viste | Planner, editor e API `SavedViewController` presenti. Il vecchio `ViewSelector.jsx`, mai importato, è stato rimosso nello Sprint 01. | TODO: collegare viste salvate alla UI attiva; completare split view persistente e controlli di filtro/ordinamento/raggruppamento previsti. |
| 05 — Permessi | Ruoli, membership, `PermissionChecker` e campi di attivazione moduli presenti. | TODO: report permessi esportabile e verifica allow/deny di ogni endpoint; confermare applicazione effettiva dei toggle. Ricerca note coperta dal FIX-01 certificato; audit completo degli altri endpoint ancora necessario. |
| 06 — Gantt | `GanttChart`, `PlanningEngineImpl`, calendari, dipendenze e baseline presenti. | TODO: collegare e verificare persistenza drag/resize; confronto baseline sul grafico ed export Gantt. Il componente attuale riceve solo `onTaskClick`. |
| 07 — Agile | Kanban per stato presente; non risultano modello/CRUD Sprint o limiti WIP. | TODO: backlog, sprint, riepilogo di chiusura, limiti WIP e raggruppamenti alternativi delle board. |
| 08 — Roadmap e calendario | Calendario e feed ICS con token presenti. | TODO: roadmap e versioni di rilascio, distinte da versioni di asset/template; consegna promemoria. |
| 09 — Tempo e costi | `TimeEntryController`, focus session, progresso task e costi finanziari presenti. | TODO: attività configurabili; verificare collegamento tempo/costi e salvataggio timer rispetto ai criteri dello sprint. |
| 10 — Budget | `FinanceController` gestisce budget, righe, versioni, costi e aggregati. | TODO: verificare ricalcolo costi dalle registrazioni e dal tempo, report per periodo e audit delle revisioni. Gli aggregati leggono gli importi dalle righe budget. |
| 11 — Bandi e stakeholder | Bandi, requisiti, candidature, obblighi, finanziamenti e stakeholder presenti. | TODO: collegare obblighi e promemoria; verificare creazione progetto da bando e copertura finanziaria nell'intero flusso. |
| 12 — Riunioni | Tipo task `MEETING` e registro decisioni presenti; non risultano dominio e pagina di gestione riunioni. | TODO: riunioni, ricorrenze, agenda, verbali, azioni collegate ed export PDF. Un task `MEETING` non copre questi flussi. |
| 13 — Conoscenza | Note Markdown, revisioni, collegamenti e allegati presenti. | TODO: diff revisioni, macro con tabelle task, registro documentale e adapter Nextcloud/WebDAV. |
| 14 — Notifiche e ricerca | Notifiche, menzioni, ricerca e command palette presenti. | TODO: verificare permessi e creazione WorkItem dalla palette; distinguere ricerca globale da endpoint legacy. |
| 15 — Git | Non risultano browser repository, adapter PR/MR o endpoint webhook applicativi. | TODO: browser Git, parser riferimenti, adapter GitHub/GitLab, firme webhook e archivio segreti. La CI GitHub del repository non implementa queste funzioni di prodotto. |
| 16 — Import/export | CSV, JSON, profili mapping, trasferimento database e backup cifrati presenti. | TODO: import ODS/XLSX/OpenProject/Jira, import wiki Markdown/ZIP e dry run che non scriva dati; verificare manifest e checksum per ciascun formato. |
| 17 — Report | Dashboard, analytics e PDF `EXECUTIVE_SUMMARY`, `CHARTER`, `DELIVERABLE_STATUS`, `RISK_MATRIX` presenti. | TODO: registro metriche, report budget/tempo/costi/bandi/portfolio ed export ODS prioritario/XLSX alternativo; verificare personalizzazione dashboard. |
| 18 — Branch | CRUD e merge atomico TASK/MODIFY per titolo/descrizione, anteprima e conflitti implementati in 00A, in verifica. | TODO: snapshot effettivi, impatto, budget/scheduling e tipi ulteriori. Lo stato MERGED non è più impostabile manualmente; storico non verificato distinto. I conflitti di sync restano separati. |
| 19 — API ed estensioni | API REST e dipendenza springdoc/OpenAPI presenti. | TODO: SDK/plugin manifest, token con scope, webhook outbound firmati e MCP opzionale. L'API di loopback serve al desktop: un toggle per API esterne deve preservarla. |
| 20 — Hardening | Backup/ripristino, cifratura backup, navigazione tastiera e packaging presenti. | TODO: cifratura database locale a riposo, SBOM, test axe, canali aggiornamento e verifiche installatori per OS. La cifratura dei backup non equivale a SQLCipher. Restano i gate del rapporto qualità. |
| 21 — Estensioni opzionali | Non risultano companion PWA o dominio BIM/BCF/IFC. | TODO opzionale, dopo il core: companion, BCF/IFC e relativi template; verificare responsive su dispositivi supportati. |

I riferimenti principali sono in `src/main/java/com/lorenzodm/librepm/`, `desktop/src/`, `desktop/electron/`, `desktop/scripts/` e `.github/workflows/`. I punti che richiedono prova end-to-end restano aperti; non sono classificati come assenza certa di implementazione.

## Piano operativo prioritario — 2026-10-16

1. Stabilità prima del rilascio: navigazione integrale, lifecycle Gantt e risposte HTTP corrette.
2. Design system condiviso, temi, focus e verifiche sulla build distribuita.
3. Messaggistica persistente con permessi di progetto, validazione e polling limitato.
4. MariaDB: provisioning esplicito, collegamento API remoto, test database reale e runbook.
5. Gate qualità: test Java, E2E Chromium con backend SQLite reale, regressione packaging e rapporto riproducibile.
6. Gate ancora necessari per distribuzione pubblica: IdP reale e onboarding remoto, verifica degli aggiornamenti futuri MariaDB, tutte le operazioni CRUD dei moduli, installatori per ogni OS, accessibilità e carico.

Stato di esecuzione ed evidenze: `reconstruction_ui.md` e `QUALITY_REPORT.md`. Il piano storico seguente è materiale di riferimento, non una roadmap eseguibile: descrive anche uno stack Python/FastAPI e React/TypeScript diverso dal codice attuale Java/Spring Boot e React/JavaScript. Le sue attività vanno rivalutate rispetto a PRD e implementazione prima di essere pianificate.


**Prodotto:** LibrePM — European Project Governance Platform  
**Documento:** Piano evolutivo scrum-ready per team junior  
**Versione:** 3.0  
**Data:** 2026-05-18

---

## 1. Principio operativo

Questo piano è scritto per sviluppatori junior. Ogni sprint è verticale: deve produrre un pezzo funzionante attraversando schema, database, backend, API, UI, test e documentazione. Non sono ammessi sprint solo frontend o solo backend salvo refactoring tecnico esplicitamente approvato.

## 2. Stack target storico — non adottato

- Desktop: Electron.
- Frontend: React + TypeScript.
- Backend locale: Python FastAPI.
- Database: SQLite + SQLCipher o cifratura equivalente.
- ORM/query layer: SQLAlchemy o repository SQL esplicito, scelto una volta sola in Sprint 0.
- Validation: Pydantic generato da schema.
- UI state: Zustand o Redux Toolkit, scelto una volta sola in Sprint 0.
- Testing backend: pytest.
- Testing frontend: Vitest + Testing Library.
- E2E: Playwright.
- Packaging: electron-builder.
- Codegen: Python CLI in `tools/codegen`.

## 3. Regola di implementazione assoluta

Non copiare OpenProject. Implementare capability equivalenti reinterpretate per LibrePM. I nomi utente-facing possono ispirarsi agli standard di project management, ma il modello deve essere LibrePM-native.

## 4. Branching e workflow Git

- `main`: sempre stabile.
- `develop`: integrazione sprint.
- `feature/PRD-XX-short-name`: feature verticale.
- `fix/short-name`: bug fix.
- `docs/short-name`: sola documentazione.

Ogni pull request deve includere:

- link a PRD e sprint task;
- screenshot UI se c'è UI;
- lista migration;
- test eseguiti;
- nota privacy/security se la feature tocca dati personali, file, rete, token o analytics.

## 5. Definition of Ready

Una user story può iniziare solo se contiene:

- scopo utente;
- entità coinvolte;
- permessi;
- dati minimi;
- schermata prevista;
- casi di errore;
- acceptance criteria;
- eventuale export/import;
- nota privacy.

## 6. Definition of Done globale

Una storia è completa solo quando:

- schema aggiornato;
- migration applicata;
- backend repository/service implementato;
- endpoint locale implementato o motivazione se non serve;
- UI accessibile implementata;
- permessi applicati lato backend e UI;
- test unitari e integration test passano;
- test e2e happy path passa;
- nessuna chiamata rete nascosta;
- nessun secret in chiaro;
- documentazione aggiornata.

## 7. Struttura repository consigliata

```text
librepm/
  apps/
    desktop/                 # Electron shell
    backend/                 # Python FastAPI local service
  packages/
    ui/                      # componenti React condivisi
    shared/                  # tipi TS generati e utility
  schemas/                   # metamodel YAML/JSON
    entities/
    permissions/
    workflows/
    metrics/
    views/
  tools/
    codegen/                 # generatori
    migration/               # migration runner
    importers/               # OpenProject/Jira/CSV
  docs/
    adr/
    qa/
    security/
  tests/
    e2e/
```

## 8. Convenzioni UI/UX

- Ogni schermata deve essere chiara, ariosa, elegante, leggibile.
- Ogni tabella deve supportare density confortevole e compatta.
- Ogni azione primaria deve essere visibile ma non aggressiva.
- Ogni modulo avanzato deve essere disattivabile.
- Ogni messaggio di errore deve dire cosa è successo e come correggerlo.
- Ogni elemento interattivo deve essere raggiungibile da tastiera.
- Ogni vista deve avere empty state istruttivo.

## 9. Convenzioni privacy/security

- Network off by default.
- API locale off by default.
- Telemetry assente.
- Crash report solo export manuale.
- Token salvati solo in secret store.
- Webhook inbound solo con firma.
- Logs senza dati personali se non strettamente necessario.
- Export sempre esplicito.
- Delete/redact/anonymize tracciati in audit locale.

## 10. Piano sprint storico

Le istruzioni di consegna delle sezioni 5 e 6 valgono per tutti gli sprint. I task e i criteri seguenti conservano il perimetro del piano originale; la matrice di revisione sopra indica quali parti sono presenti e quali richiedono lavoro. Il codegen descritto nello Sprint 01 non esiste nel repository attuale.


## Sprint 00 — Bootstrap architetturale, repository e standard qualità

Per stato e criteri attuali vedere «Sprint 00 operativo» sopra. I task seguenti conservano il progetto storico; non richiedono una migrazione implicita dello stack.

**Obiettivo sprint:** Stabilire una base sviluppabile da junior senza ambiguità.

### Task verticali

- [ ] Creare monorepo `apps/desktop`, `apps/backend`, `packages/shared`, `schemas`, `tools/codegen`, `docs`.
- [ ] Configurare lint, formatter, typecheck, test runner, pre-commit.
- [ ] Creare design tokens base e layout shell.
- [ ] Definire SQLite dev database e script reset.

### Definition of Done dello sprint

- Repo avviabile con un comando.
- CI locale passa.
- Schermata desktop vuota mostra sidebar e status privacy/offline.


## Sprint 01 — Metamodel, codegen e migration engine

**Obiettivo sprint:** Rendere ogni dominio schema-driven.

### Task verticali

- [x] Parser YAML schema.
- [x] Generatore tipi JavaScript/JSDoc (al posto di TypeScript, decisione Java-native).
- [x] Costanti di validazione Java (al posto di Pydantic, decisione Java-native).
- [x] Generatore migration SQL (SQLite e MariaDB).
- [x] Generatore form metadata.
- [x] Fixture generator.

### Definition of Done dello sprint

- Da schema `WorkItem` vengono generati model, type, migration e form.
- Test snapshot codegen stabile.


## Sprint 02 — Workspace, project hierarchy e lifecycle base

**Obiettivo sprint:** Creare struttura base dati e UI per workspace/progetti.

### Task verticali

- [ ] CRUD Workspace.
- [ ] CRUD Project/subproject.
- [ ] Project status.
- [ ] Lifecycle state.
- [ ] Project template minimal.

### Definition of Done dello sprint

- Creare progetto e sottoprogetto.
- Archiviare/ripristinare progetto.
- Nessuna rete richiesta.


## Sprint 03 — WorkItem Core, tipi, stati e activity

**Obiettivo sprint:** Implementare WorkItem come nucleo centrale.

### Task verticali

- [x] CRUD WorkItem.
- [x] Tipi e status configurabili, nel perimetro consegnato: stati configurabili a runtime (già esistenti), tipi `BUG`/`FEATURE` dichiarati nel metamodel. Tipi a runtime e workflow dichiarativo rinviati allo Sprint 07.
- [x] Commenti e activity.
- [x] Relations parent/child and related.
- [x] Attachments metadata placeholder.

### Definition of Done dello sprint

- Creare task, bug, milestone.
- Aggiungere commento e relazione.
- Activity log visibile.


## Sprint 04 — Viste WorkItem: table, split, detail, saved queries

**Obiettivo sprint:** Costruire viste operative potenti.

### Task verticali

- [x] Table view.
- [x] Filters.
- [x] Sort/group.
- [x] Split view.
- [x] Detail panel.
- [x] Saved queries.

### Definition of Done dello sprint

- Salvare vista privata.
- Filtrare milestone overdue.
- Split width persistente locale.

**Chiuso in 0.2.10 il 12 dicembre 2026:** DoD provata da `workitem-views.spec.js` (vista privata salvata e riaperta, milestone in ritardo filtrate, larghezza 70 % conservata dopo il ricaricamento), certificazione `sprint-04` tentativo 2 (126/126 e2e, binari Linux certificati), revisore indipendente APPROVATO al secondo giro.


## Sprint 05 — RBAC, permission report e modulo activation

**Obiettivo sprint:** Proteggere funzioni e dati con RBAC.

### Task verticali

- [ ] Role registry.
- [ ] Permission DSL.
- [ ] Project membership.
- [ ] Module activation.
- [ ] Permission report UI.

### Definition of Done dello sprint

- Viewer non modifica WorkItem.
- Modulo finance nascosto se disattivato.
- Report permessi esportabile.


## Sprint 06 — Gantt, scheduling e working days

**Obiettivo sprint:** Raggiungere parità Gantt base.

### Task verticali

- [ ] Timeline component.
- [ ] Drag resize/move.
- [ ] Working days.
- [ ] Dependencies precedes/follows.
- [ ] Manual/auto scheduling.
- [ ] Baseline comparison.
- [ ] Bug preesistente WBS: `POST …/wbs` senza task restituisce 500 (`wbs_nodes.wbs_code` NOT NULL, `WbsNodeServiceImpl.regenerateCodes`), rilevato dal revisore dello Sprint 05; non riguarda i permessi.

### Definition of Done dello sprint

- Follower spostato automaticamente dopo predecessore.
- Non-working day evidenziato.
- Export PNG/PDF stub funzionante.


## Sprint 07 — Agile boards, backlogs e sprint

**Obiettivo sprint:** Implementare boards e sprint.

### Task verticali

- [ ] Kanban by status.
- [ ] Action boards by assignee/version/custom field.
- [ ] Backlog.
- [ ] Sprint CRUD.
- [ ] WIP limit.
- [ ] Tipi WorkItem configurabili a runtime e workflow dichiarativo (transizioni ammesse per tipo), rinviati dallo Sprint 03.

### Definition of Done dello sprint

- Drag card cambia status.
- Sprint chiuso produce summary.
- Board non duplica dati.


## Sprint 08 — Roadmap, versions, calendar e reminders

**Obiettivo sprint:** Costruire roadmap e calendario.

### Task verticali

- [ ] Version entity.
- [ ] Roadmap view.
- [ ] Calendar project/global.
- [ ] Reminder locale.
- [ ] iCal export token.

### Definition of Done dello sprint

- Milestone appare su roadmap e calendario.
- Token iCal revocabile.


## Sprint 09 — Time tracking, progress e cost entries

**Obiettivo sprint:** Tracciare tempo, progresso e costi base.

### Task verticali

- [ ] TimeEntry CRUD.
- [ ] Timer locale.
- [ ] Activity types.
- [ ] Progress fields.
- [ ] CostEntry CRUD.

### Definition of Done dello sprint

- Time entry aggiorna spent hours.
- Timer salva solo su conferma.


## Sprint 10 — Budget, project finance e cost reporting

**Obiettivo sprint:** Project finance solido.

### Task verticali

- [ ] Budget CRUD.
- [ ] Budget lines.
- [ ] Labor/unit planned costs.
- [ ] Actual costs aggregation.
- [ ] Variance calculation.
- [ ] Budget detail view.

### Definition of Done dello sprint

- Budget mostra planned/spent/available.
- Cost report per periodo.
- Budget revision auditata.


## Sprint 11 — Grants, funding, stakeholder e sponsor governance (chiuso in 0.2.17 il 13 dicembre 2026)

**Obiettivo sprint:** Differenziare LibrePM per mercato UE.

### Perimetro concordato (ricognizione del 13 dicembre 2026)

Gestione essenziale e autonoma di bandi, sponsor e stakeholder (vincolo «da sole» di SUITE_INTEGRAZIONI §4.6). Le integrazioni I-01, I-04, I-05, I-07 richiedono il canale di suite (Sprint 19): qui si preparano i dati in modo che le riusino, senza chiamare AssociaGo.

- [x] **Backend robusto.** Valori validati con 400 invece di 500 (testi, booleani, numeri, date vuote), stati e tipi da vocabolari chiusi (AWARDED resta valido), nomi e titoli obbligatori, riferimenti dello stesso progetto (responsabile, deliverable, linea di budget, allegato), `submittedBy` = chi invia, candidatura inviata non più modificabile salvo ritiro.
- [x] **Eliminazioni coerenti.** Bando → requisiti e candidature; sponsor → impegni; donatore → donazioni; eliminazione del progetto → le 11 tabelle di bandi e stakeholder (SQLite e MariaDB). Sponsor e donatori visibili solo nel proprio progetto per modifica ed elenco.
- [x] **Checklist di ammissibilità.** Requisiti obbligatori o facoltativi, evidenza, ordine; verdetto del server (ammissibile, mancano N obbligatori); interfaccia completa (modifica, eliminazione con conferma).
- [x] **Candidature.** Interfaccia per creare, inviare, ritirare ed eliminare le candidature di un bando.
- [x] **Progetto dal bando.** Da un bando aggiudicato: nuovo progetto da un modello (anche i modelli per bandi), con il bando e i suoi requisiti, i periodi di rendicontazione e una fonte di finanziamento dell'importo aggiudicato.
- [x] **Registro degli obblighi con promemoria.** Anticipo del promemoria, responsabile, scadenza; avviso nel centro notifiche e nei promemoria in scadenza; obblighi scaduti segnati.
- [x] **Widget di copertura dei finanziamenti** in dashboard (solo con BUDGET_READ), nella valuta del budget.
- [x] **Interfaccia di bandi e stakeholder.** Permessi rispettati, conferma su ogni eliminazione, errori mostrati, date e numeri azzerabili, date localizzate, schede accessibili (tablist), matrice degli stakeholder navigabile da tastiera, campi oggi irraggiungibili esposti dove servono.
- [x] **Export e import** del workspace con bandi, obblighi, periodi, stakeholder, sponsor, donatori e partner.
- [x] **Guida** (capitolo bandi e stakeholder) nelle otto lingue.
- [x] **Test.** Java E2E dei nuovi comportamenti, Playwright per ogni funzione, axe nei due temi; test esistenti invariati.
- [x] **Chiusura.** Chiuso in 0.2.17 il 13 dicembre 2026: slop, documenti, CHANGELOG in inglese, bump unico, quattro certificazioni complete (la prima fallita per disco pieno, problema d'ambiente; l'ultima 175 E2E dopo tutte le correzioni), binari Linux certificati senza secondo bump, primo revisore con un difetto bloccante corretto, secondo revisore approvato due volte (anche dopo la correzione delle sue quattro segnalazioni minori). Windows e macOS: solo CI `build-desktop.yml`.
- Decisioni registrate: schede con `nav-tabs` e `aria-current` come Finanza (modello di navigazione della suite) invece di `role="tablist"`; un sostenitore di un altro progetto nasce solo da dati di versioni precedenti (verificato in e2e simulando la risposta del server); notifica «Promemoria: …» generata in italiano dal server come per i task.

### Task verticali

- [ ] GrantCall.
- [ ] GrantSubmission.
- [ ] FundingSource.
- [ ] SponsorCommitment.
- [ ] Stakeholder.
- [ ] Obligation register.
- [ ] Eligibility checklist.

### Definition of Done dello sprint

- Da GrantCall creare progetto template.
- Obligation genera reminder.
- Funding coverage widget.


## Sprint 12 — Meetings, agenda, minutes e decision log (chiuso in 0.2.18 il 13 dicembre 2026)

**Obiettivo sprint:** Meeting management completo.

### Perimetro concordato (ricognizione del 13 dicembre 2026)

Nel codice non esiste nulla di specifico: solo il tipo di nota `MEETING_NOTE` e il registro decisioni del controllo modifiche (`DecisionLog`, legato a richieste di modifica). Confine di suite confermato con AssociaGo: riunioni e decisioni restano registri di lavoro del progetto; niente delibere, assemblee, numerazione da registro legale né verbali con valore statutario (proprietà di AssociaGo). Il riferimento facoltativo alla delibera (I-08) arriva con il canale di suite (Sprint 19).

- [x] **Riunioni del progetto.** Titolo, inizio e fine con ora, luogo o collegamento, descrizione, stato (pianificata, tenuta, annullata); permessi `MEETING_READ`/`MEETING_WRITE` nel modulo CORE (lettori in sola lettura); validazione 400, riferimenti dello stesso progetto 404.
- [x] **Serie ricorrenti.** Regola settimanale o mensile con intervallo e fine (data o numero di occorrenze); le occorrenze sono riunioni vere, modificabili e annullabili una per una; modifica di «questa» o «questa e le successive»; nessuna occorrenza duplicata.
- [x] **Agenda.** Sezioni ordinate con voci (titolo, durata, relatore, note), riordino, voce collegabile a un task del progetto.
- [x] **Partecipanti.** Persone del progetto e invitati esterni per nome; presenza (presente, assente, giustificato); nessun invito e-mail.
- [x] **Verbale e decisioni.** Note generali e per voce; decisioni nel registro decisioni del progetto collegate a riunione e voce; da una decisione nasce una richiesta di modifica collegata.
- [x] **Azioni.** Da una voce d'agenda nasce un task del progetto con responsabile e scadenza, collegato alla riunione; elenco delle azioni con stato.
- [x] **PDF della riunione.** Appunti di riunione del progetto: agenda, presenze, note, decisioni, azioni; nelle lingue dell'interfaccia.
- [x] **Calendario.** Riunioni nel calendario dell'app e nel feed iCal personale.
- [x] **Coerenza dei dati.** Eliminazione del progetto senza residui (SQLite e MariaDB); riunioni nell'export e nell'import del workspace.
- [x] **Interfaccia.** Vista Riunioni nella pagina Calendario (il test esistente della navigazione fissa 25 destinazioni, quindi nessuna voce di menu nuova) (elenco con prossime e passate, dettaglio con agenda, partecipanti, verbale e azioni), permessi, conferme, errori, otto lingue, temi chiaro e scuro, tastiera, axe.
- [x] **Guida.** Sezione «Riunioni» nel capitolo 7 (Calendario) nelle otto lingue: il test esistente della guida fissa 21 capitoli.
- [x] **Test.** Java E2E dei nuovi comportamenti, Playwright per ogni funzione, axe nei due temi; test esistenti invariati.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.18 in inglese, bump unico, binari Linux certificati, revisore indipendente (APPROVED al quarto giro, 13 dicembre 2026).

### Task verticali

- [x] Meeting CRUD.
- [x] Recurring series.
- [x] Agenda sections/items.
- [x] Minutes.
- [x] Decision log.
- [x] Action item creation.

### Definition of Done dello sprint

- Da agenda item creare WorkItem.
- PDF meeting export.
- Occurrence modificabile.


## Sprint 13 — Wiki, documents, file vault e knowledge macros (chiuso in 0.2.19 il 14 dicembre 2026)

**Obiettivo sprint:** Knowledge e file governance.

### Perimetro concordato (ricognizione del 13 dicembre 2026)

Esistono: note con tipi, revisioni (`NoteRevision`), collegamenti e backlink; `Note.visibility`/`restrictedRoles` salvati ma non applicati; allegati (`Asset`, `AssetVersion`, checksum SHA-256, file in `data/assets/`), deliverable, requisiti dei bandi con evidenza; editor Markdown `@uiw/react-md-editor` già fra le dipendenze (nessuna dipendenza nuova). Nessuna wiki, nessun registro documenti, nessuna astrazione di archiviazione. Confine di suite concordato con AssociaGo (13 dicembre 2026): in LibrePM i documenti di lavoro del progetto (deliverable, documenti richiesti da un bando, wiki, allegati); l'archivio dell'associazione (statuto, verbali, libri sociali, documenti dei soci, ricevute) resta ad AssociaGo; niente scambio di documenti prima del canale di suite (Sprint 19). Nel vocabolario di suite `document` è di AssociaGo: i documenti del registro LibrePM usano il tipo `project_document`. WebDAV solo in LibrePM con credenziali proprie, nel portachiavi del sistema (`safeStorage`, come il pairing), mai in JSON in chiaro. Suggerimento non vincolante di AssociaGo per un eventuale registro dei file *generati*: numero `YYYY-NNNNNN`, intestazione `X-Document-Sha256`, nome file `{tipo}_{soggetto}_{yyyyMMdd_HHmmss}.{ext}` con slug ASCII; fuori perimetro in questo sprint.

- [x] **Permessi.** `KNOWLEDGE_READ`/`KNOWLEDGE_WRITE` nel modulo CORE con le policy dei ruoli di catalogo nella stessa migrazione (lezione dello Sprint 12); controller con controllo proprio; viewer in sola lettura.
- [x] **Wiki del progetto.** Pagine ad albero (genitore, ordine), titolo, contenuto Markdown con anteprima, collegamenti fra pagine; validazione 400, riferimenti dello stesso progetto 404.
- [x] **Cronologia e confronto.** Ogni salvataggio è una revisione (numero, autore, data); confronto riga per riga fra due revisioni; ripristino come nuova revisione; salvataggi concorrenti → 409 invece di sovrascrivere.
- [x] **Macro.** Tabella dei task del progetto incorporata nella pagina con filtri (stato, tipo, assegnatario) e collegamento a un'altra pagina; resa nell'anteprima, nessun codice eseguito.
- [x] **Registro documenti.** Documenti del progetto con tipo, stato (bozza, in revisione, approvato, superato), versione, responsabile, scadenza, file allegato; un documento collegato a un requisito di un bando lo soddisfa quando è approvato (DoD).
- [x] **Archivio allegati.** Vista unica degli allegati del progetto con versioni, dimensione, controllo d'integrità (checksum); i file restano locali (DoD).
- [x] **Archiviazione WebDAV/Nextcloud (contratto di suite «Suite remote storage v1», concordato con AssociaGo il 13 dicembre 2026).** WebDAV semplice (PROPFIND, MKCOL, PUT, MOVE, DELETE; niente API proprietarie Nextcloud), aiuto per l'URL Nextcloud, HTTPS (http solo su loopback e reti private con avviso), Basic con password per app, impronta `sha256:` del certificato per i server con certificato proprio (mai «accetta tutto»), cartella base `Suite` e sola scrittura sotto `<base>/LibrePM/<id progetto>_<slug>/documents/<YYYY>/`, caricamento in `.uploading` + MOVE senza sovrascrittura, `OC-Checksum` e file `.sha256` accanto, nomi con slug ASCII e ora UTC, verifica della dimensione, prova di connessione con codici d'errore stabili, copia mai bloccante con stato dell'ultimo esito. Impostazioni dell'installazione nel processo principale di Electron, password in `safeStorage`, mai al backend né al renderer; test con un server WebDAV finto. Emendamento dello stesso giorno: provider `folder` (cartella cloud sincronizzata: Google Drive, OneDrive, Dropbox, iCloud…, solo file locali), cartelle suggerite per sistema operativo, preimpostazioni WebDAV (nextcloud, owncloud, pcloud, koofr, kdrive, yandex, magentacloud, storagebox, nas, custom). OAuth e S3 fuori (decisione del titolare). Chiusa e certificata questa iterazione ci si ferma (istruzione del titolare riferita da AssociaGo).
- [x] **Visibilità delle note.** `PROJECT_MEMBERS` e `ROLE_RESTRICTED` applicati in elenchi, lettura, ricerca e feed; mostrati e modificabili nell'editor; le proprie note restano visibili all'autore (decisione già presa).
- [x] **Coerenza dei dati.** Eliminazione del progetto senza residui (SQLite e MariaDB); wiki e registro documenti nell'export/import del workspace.
- [x] **Interfaccia.** Pagine wiki e documenti con permessi, conferme, errori, otto lingue, temi chiaro e scuro, tastiera, axe; nessuna voce di menu nuova se i test esistenti la vietano (vedi Sprint 12).
- [x] **Guida.** Sezioni nei capitoli esistenti nelle otto lingue (il test della guida fissa 21 capitoli).
- [x] **Test.** Java E2E (anche MariaDB), Node, Playwright per ogni funzione, axe nei due temi; test esistenti invariati.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.19 in inglese, bump unico, binari Linux certificati, revisore indipendente: APPROVED al quarto giro il 14 dicembre 2026 (tentativo di certificazione 4: 188 E2E, 1419 hash, 137 test esistenti identici; binari Linux `native_checks_passed`). Windows e macOS: solo CI `build-desktop.yml`. Dopo la chiusura: pausa su istruzione del titolare riferita da AssociaGo, Sprint 14 non avviato.

### Task verticali

- [x] Wiki Markdown editor.
- [x] Wiki history/diff.
- [x] Macros.
- [x] Document register.
- [x] Attachment vault.
- [x] Nextcloud/WebDAV abstraction.
- [x] Visibilità delle note: `Note.visibility`/`restrictedRoles` (`ROLE_RESTRICTED`) salvati ma mai applicati né mostrati (revisore dello Sprint 05). Decisione presa: le proprie note restano elencate all'autore anche dopo la perdita della lettura del progetto (contenuto suo).

### Definition of Done dello sprint

- Wiki embed WorkItem table.
- Document required da grant passa stato.
- File resta locale.


## Sprint 14 — Notifications, search, command palette e global modules (chiuso in 0.2.20 il 16 dicembre 2026)

**Obiettivo sprint:** Ridurre attrito operativo.

### Task verticali

- [x] Notification center.
- [x] Watchers.
- [x] Mentions.
- [x] Global search.
- [x] Command palette.
- [x] Global modules.

### Perimetro (ricognizione del 15 dicembre 2026, PRD-19 e PRD-20)

Esistente: `notifications` senza progetto né filtri, solo non lette, testo fisso sul server in italiano o inglese; campanella con apertura solo per tre tipi; `MentionService.processMentions` mai chiamato; nessun osservatore; ricerca solo note e task; palette con 7 destinazioni, ricerca e «Nuovo progetto», senza ruoli ARIA da combobox; moduli per utente (CORE, PLANNING, FINANCE, GRANTS, PORTFOLIO).

- [x] **Dati (SQLite V83, MariaDB V22).** `notifications.project_id` e `notifications.subject` (titolo dell'elemento al momento dell'evento), indice per destinatario; tabella `watchers` (utente, progetto, tipo TASK/WIKI_PAGE/DOCUMENT/BUDGET/GRANT_CALL, id, data; unica per utente+elemento). Pulizia all'eliminazione dell'elemento e del progetto. Fatto: V83/V22 con riempimento di `project_id` da task, progetti e obblighi; provato su SQLite e MariaDB.
- [x] **Centro notifiche.** Pagina fuori dalla navigazione (le 25 destinazioni restano), aperta dalla campanella e dalla palette: tutte le notifiche, filtri per motivo, progetto e non lette; letta/non letta, elimina, segna tutte come lette; link a ogni elemento. Testo tradotto nel renderer da tipo + persona + titolo (le righe vecchie mostrano il testo salvato). Le notifiche di un progetto che la persona non legge più non si mostrano. Campanella: stesso testo tradotto, «Apri» per ogni tipo con destinazione, «Tutte le notifiche». Fatto: pagina Notifiche fuori dal menu, filtri, letto/da leggere, eliminazione con conferma, «Segna tutte lette», «Mostra altre»; campanella con frasi tradotte, «Apri» per ogni destinazione e «Tutte le notifiche»; notifiche di progetti non più leggibili nascoste.
- [x] **Osservatori.** «Segui»/«Non seguire» su task, pagina wiki, documento, budget e bando, con il permesso di lettura del tipo (`PROJECT_READ`, `KNOWLEDGE_READ`, `BUDGET_READ`, `GRANT_READ`, modulo aperto). Una modifica avvisa chi segue (motivo «seguito»), mai chi l'ha fatta, solo se legge ancora l'elemento. Fatto: task, wiki, documento, budget, bando; preferenza «Elemento seguito modificato».
- [x] **Menzioni.** `@nomeutente` in note (anche commenti dei task) e pagine wiki avvisa le persone menzionate che leggono l'elemento (nota privata o riservata: solo chi la legge); alla modifica solo le menzioni nuove. Link diretto alla nota o alla pagina. Pulsante «Menziona» nell'editor con l'elenco di chi legge il progetto. Fatto: note, commenti dei task e wiki; pulsante «Menziona» negli editor di note e wiki.
- [x] **Ricerca globale.** Oltre a note e task: pagine wiki e documenti (`KNOWLEDGE_READ`), riunioni (`MEETING_READ`), bandi (`GRANT_READ`, modulo GRANTS), stakeholder (`STAKEHOLDER_READ`), progetto per progetto; nessun campo nuovo indicizzato oltre titolo e testo. Risultati raggruppati nella palette con link. Fatto: wiki, documenti, riunioni, bandi, stakeholder per permesso, con LIKE su entrambi i database.
- [x] **Palette dei comandi.** Combobox ARIA con elenco e opzione attiva, tastiera completa; azioni: crea task nel progetto corrente dal testo digitato (meno di 5 secondi), nuova riunione, registra tempo, esporta, apri risultati, elementi recenti (locali, per persona). Fatto: combobox con gruppi, Tab tra campo e risultati; crea attività (meno di 5 s, misurato nell'e2e), nuova riunione, registra tempo, esporta, recenti.
- [x] **Moduli globali.** «Vai a» nella palette per Progetti, Gantt, Board, Riunioni, Calendario, Notifiche, Portfolio, Report, secondo i moduli e i permessi della persona (le stesse regole della navigazione). Fatto: «Vai a» per ogni pagina disponibile (Report = Analytics) più Riunioni (vista del Calendario) e Notifiche.
- [x] Rinviati e registrati: motivo «accountable» e soglia del budget (Sprint 17, KPI), azione «assegna» della palette, filtri salvati e preferiti (Sprint 17), activity stream di progetto e audit redigibile (Sprint 20), indice cifrato offline (non applicabile: la ricerca interroga il database). Registrati nel TRD, sezione Sprint 14.
- [x] Unit, Java E2E (SQLite e MariaDB), e2e con axe nei due temi, guida nelle otto lingue, documenti interni. Fatto: `NotificationCenterE2ETest` (5), `NotificationCenterMariaDbE2ETest` (1), `test/notification-center.test.mjs` (8), `e2e/notification-center.spec.js` (6), guida cap. 1 nelle otto lingue, quattro documenti interni.

### Definition of Done dello sprint

- Mention genera notifica.
- Search rispetta permessi.
- Command palette crea WorkItem.
- [x] **Chiusura.** Slop, regressione completa, documenti, CHANGELOG 0.2.20 in inglese, bump unico, binari Linux certificati, revisore indipendente. Fatto il 16 dicembre 2026: certificazione 4 (194 E2E, 213 JUnit, 155 Node, 1441 hash), binari Linux 0.2.20 certificati, revisore indipendente APPROVATO al terzo giro dopo i bloccanti B1 (ricerca su SQLite senza maiuscole non ASCII), B2 (`<mark>` nella palette), B3 (menzioni solo ASCII); non bloccanti rinviati nel TRD.


## Sprint 15 — Repository Git, GitHub/GitLab adapters e secure webhooks (chiuso in 0.2.21 il 16 dicembre 2026)

**Obiettivo sprint:** Sviluppo software integrato.

### Task verticali

- [x] Local Git browser.
- [x] Commit reference parser.
- [x] GitHub PR adapter.
- [x] GitLab MR adapter.
- [x] Webhook signature verification.
- [x] Secret storage.

### Definition of Done dello sprint

- Branch name generato.
- Webhook non firmato rifiutato.
- PR merged aggiunge activity.

### Perimetro (ricognizione del 16 dicembre 2026, PRD-16 e PRD-24)

Esistente: nessun codice Git, GitHub o GitLab (i «branch» esistenti sono quelli di governance del controllo modifiche, PRD-22, da non confondere); i task hanno già il numero di registro per progetto (`reference_number`, chip «LPM-… · task 37»); attività del task nel registro di audit (`TaskActivityService`); `EncryptionService` solo a passphrase; segreti WebDAV nel portachiavi del sistema tramite `safeStorage` di Electron; backend legato a 127.0.0.1 nel desktop, indirizzo configurabile nel deployment server. Vincoli: nessuna dipendenza nuova (Git tramite il comando `git` se installato, HTTP con `java.net.http`), nessuna rete senza scelta esplicita, nessun webhook non firmato, nessun segreto in chiaro.

- [x] **Dati (SQLite V84, MariaDB V23).** `code_repositories` (progetto, nome, tipo LOCAL/GITHUB/GITLAB, percorso locale o `owner/repo` / percorso GitLab, URL base GitLab https, ricezione webhook sì/no, segreto webhook e token cifrati, ultimo aggiornamento); `code_links` (task, repository, tipo COMMIT/BRANCH/PULL_REQUEST/MERGE_REQUEST, identificativo esterno, titolo, URL, stato OPEN/MERGED/CLOSED, autore, data; unico per repository+tipo+identificativo+task). Pulizia all'eliminazione di task, repository e progetto; nell'export il repository senza segreti.
- [x] **Archivio dei segreti.** `SecretStore`: AES-256-GCM con chiave dell'installazione (`LIBREPM_SECRET_KEY`); nel desktop la chiave nasce una volta, è protetta dal portachiavi del sistema (`safeStorage`) e passata al backend all'avvio; senza portachiavi o chiave i segreti non si salvano (409 chiaro), il resto funziona. Il segreto del webhook si mostra una sola volta; il token non torna mai al renderer.
- [x] **Repository Git locale in sola lettura.** Collegare una cartella scelta dall'utente (deve essere un repository Git); rami, ultimi commit (autore, data, messaggio), albero e contenuto dei file di testo a un riferimento; `git` eseguito senza shell, con configurazione di sistema e globale ignorate, `core.fsmonitor` e hook spenti, nessuna rete, tempo massimo; senza `git` installato il repository si mostra come non disponibile.
- [x] **Riferimenti nei commit.** `#123` e `LP#123` (anche `LP-123`) nel messaggio collegano il commit al task 123 del progetto del repository; «Analizza» legge gli ultimi commit di tutti i rami e registra i collegamenti senza duplicati, con una voce nell'attività del task. Nome del ramo dal task: `lp-123-titolo-breve` (minuscole ASCII, accenti tolti, al massimo 50 caratteri), copiabile dall'editor del task; un ramo con quel nome si collega al task.
- [x] **Adattatore GitHub.** Webhook `POST /api/webhooks/github/{repositoryId}` con firma `X-Hub-Signature-256` (HMAC-SHA256 del corpo) obbligatoria e confrontata a tempo costante: senza firma o con firma errata 401, ricezione spenta 404; eventi `pull_request` (aperta, modificata, chiusa, unita, riaperta) e `ping`. Aggiornamento su richiesta dall'API (`https://api.github.com`, token facoltativo per i repository privati). PR collegata ai task citati in titolo, descrizione o ramo; stato e attività.
- [x] **Adattatore GitLab.** Webhook `POST /api/webhooks/gitlab/{repositoryId}` con `X-Gitlab-Token` obbligatorio confrontato a tempo costante; eventi `Merge Request Hook`; aggiornamento su richiesta dall'API v4 dell'istanza (https, token facoltativo). MR collegata come per GitHub; `Closes #123` nella descrizione collega anche la issue omonima solo come riferimento al task.
- [x] **PR o MR unita.** Attività del task «PR unita» e proposta di cambio di stato: notifica all'assegnatario (o al proprietario) e pulsante «Segna completata» nel pannello Sviluppo del task; nessun cambio di stato automatico.
- [x] **Interfaccia.** In Integrazioni la sezione «Repository» del progetto corrente (aggiungi, modifica, elimina, analizza, aggiorna, segreto del webhook con copia e rigenerazione, URL da configurare); il browser del repository locale (rami, commit, file) senza nuove destinazioni di navigazione; nell'editor del task la sezione «Sviluppo» (nome del ramo da copiare, commit, PR/MR con stato e collegamento). Permessi: lettura `PROJECT_READ`; gestione dei repository, analisi e aggiornamento `PROJECT_WRITE` (non `TASK_WRITE`: scrivono collegamenti su tutti i task del progetto e usano il token del repository).
- [x] Unit, Java E2E (SQLite e MariaDB), e2e con axe nei due temi, guida nelle otto lingue, documenti interni.
- [x] **Emersi durante lo sprint.** La cartella locale deve essere la radice del proprio repository (una sottocartella di un altro repository lo esporrebbe tutto); i collegamenti di un task eliminato o spostato in un altro progetto vengono tolti.
- [x] Chiusura: revisione anti-slop, bump unico a 0.2.21, certificazione completa, binari Linux, revisore indipendente (approvato al secondo giro).


## Sprint 16 — Import/export, migration OpenProject/Jira/CSV/ODS/XLSX (chiuso in 0.2.22 il 18 dicembre 2026)

**Obiettivo sprint:** Migrazione e portabilità.

### Task verticali

- [x] CSV/ODS/XLSX importer: ODS proposto per primo, XLSX alternativo.
- [x] **IMPORT-01 — utenti associazione:** importare foglio members da modello ODS prioritario o XLSX alternativo versionato, saltando seconda riga di etichette; validare username/displayName/email/active/accountType, mostrare anteprima modificabile e produrre report per riga. Modelli ODS e XLSX scaricabili dall'app; caricamento massivo implementato (vedi Perimetro).
- [x] **Formati OpenDocument:** ODS primario e XLSX alternativo, fogli members/examples/instructions, parser ZIP/XML limitato senza DTD/entità esterne e con celle tipizzate/ripetizioni gestite senza espansione vuota; test con fixture salvata da LibreOffice e roundtrip. Identità umana automatica solo da identificativo forte; non introdurre CF o sesso nel modello User se non previsti dal dominio.
- [x] **IMPORT-02 — recupero guidato, solo fallback di migrazione:** il percorso normale trasferisce e preserva i dati senza merge predefinito. Confrontare manifest/identificatori/campi/relazioni attesi con destinazione; se emergono dati mancanti o alterati, conservare sorgente/backup e guidare reinserimento o correzione uno alla volta, con permessi, conferma e nuova verifica. Saltare non risolve l’anomalia. Il cambio DB non è una migrazione e non attiva il recupero.
- [x] Definire attivazione sicura degli account importati: nessuna password nel file; PLACEHOLDER oppure UTENTE_DA_ATTIVARE con procedura futura. Non modificare credenziali, ruoli, ID o appartenenze implicitamente.
- [x] Coprire E2E: file valido, righe errate, duplicati nel file/DB, email condivisa erroneamente, modifica manuale, annullamento senza scritture, retry idempotente, conflitto concorrente e report.

- [x] OpenProject mapper.
- [x] Jira mapper.
- [x] Markdown/ZIP wiki import.
- [x] Dry run report.
- [x] Workspace export package.

### Definition of Done dello sprint

- Dry run non scrive dati.
- Mapper work packages→WorkItems testato.
- Import utenti: modello, esempi e Guida coerenti; percorso normale senza merge predefinito. Fallback attivo solo dopo anomalie di migrazione verificate; recupero e permessi certificati con E2E, nessun accesso abilitato implicitamente.
- Export contiene manifest e checksum.

### Perimetro (ricognizione del 16 dicembre 2026, PRD-14 e IMPORT-01/02)

Esistente: import CSV dei task riga per riga (parser senza campi su più righe), import/export JSON del workspace con avvisi per ciò che salta, profili di mappatura, migrazione SQLite→MariaDB tutto-o-niente con verifica dei conteggi e preflight dei troncamenti, utenti segnaposto (`isGhost`, senza password), modelli utenti ODS/XLSX versione 2 solo interni (`docs/internal/templates`), guida con «Utenti da ODS e XLSX — pianificato». Vincoli: nessuna dipendenza nuova (ZIP e XML del JDK, XML senza DTD né entità esterne), nessuna scrittura senza conferma, nessun merge predefinito, nessuna password nei file.

- [x] **Lettore di tabelle.** CSV RFC 4180 (campi su più righe, `,` o `;`, BOM), ODS e XLSX: ZIP con limiti (voci, dimensione decompressa), XML con DTD ed entità esterne disattivate, celle tipizzate (testo, numero, booleano, data), ripetizioni di righe e colonne senza espansione oltre l'ultima cella piena, stringhe condivise e in linea XLSX. Test con i modelli salvati da LibreOffice.
- [x] **Import utenti (IMPORT-01).** Modelli ODS (proposto per primo) e XLSX scaricabili dall'app; analisi senza scritture del foglio `members` (riga 2 di etichette e righe vuote ignorate, `examples` e `instructions` mai importati); validazione per riga e colonna (username 3–50 e unico, displayName ≤ 100, email facoltativa valida ≤ 100 e unica, `active` SI/NO, `accountType` PLACEHOLDER o UTENTE_DA_ATTIVARE), duplicati nel file e nel database bloccanti, nessun aggiornamento o fusione di profili esistenti; anteprima modificabile; conferma con chiave d'idempotenza (ripetere non crea doppioni) e nuova validazione al momento della scrittura (conflitti concorrenti segnalati per riga); report per riga. PLACEHOLDER = utente segnaposto; UTENTE_DA_ATTIVARE = profilo senza credenziali che non può accedere finché un'attivazione futura non lo abilita. `createdBy` dall'identità che importa.
- [x] **OpenProject e Jira.** Mapper dei loro export CSV (pacchetti di lavoro e issue) verso i task: tipo, stato e priorità per nome con ripiego, genitore, date, stima, assegnatario per nome utente solo se membro; prova senza scritture con report (create, saltate, avvisi) e poi importazione.
- [x] **Wiki da Markdown/ZIP.** ZIP di file `.md` (cartelle → albero di pagine, titolo dal primo `#` o dal nome), limiti di dimensione e di voci, percorsi sicuri; prova senza scritture e importazione nel progetto.
- [x] **Pacchetto di export del workspace.** ZIP con `workspace.json`, `manifest.json` (formato, versione dell'app, conteggi, SHA-256 di ogni voce) e import che verifica manifest e checksum prima di scrivere.
- [x] **Recupero guidato (IMPORT-02), solo fallback.** Dopo un'importazione del workspace, confronto tra il manifest (atteso) e ciò che è stato creato; gli elementi non collocati diventano casi DA_VERIFICARE conservati con i dati di origine, mostrati uno alla volta con modulo precompilato, conferma, nuova verifica e stato RISOLTO solo dopo esito positivo; «Più tardi» lascia il caso aperto. Il cambio di database non attiva il recupero.
- [x] Interfaccia in Integrazioni (nessuna nuova destinazione di navigazione), otto lingue, guida capitolo 12 nelle otto lingue, unit, Java E2E (SQLite e MariaDB), e2e con axe nei due temi, documenti interni.
- [x] **Emersi durante lo sprint.** L'importazione del workspace è tutto-o-niente (un elemento non valido annulla tutto), quindi nessun elemento resta «non collocato»: il recupero confronta i valori salvati con il file (testi accorciati ai limiti, etichette non applicate perché il nome appartiene a un altro profilo) e ogni differenza è un caso aperto; la correzione si applica solo se il valore salvato è ancora quello mostrato (409 altrimenti). Lo stesso confronto segue anche l'import JSON esistente. Il pacchetto importato usa la chiave d'idempotenza come gli altri import. Un archivio ZIP fatto da una sola cartella con il proprio README la conserva come pagina madre. Account `UTENTE_DA_ATTIVARE` esclusi da selezione profilo e accesso OAuth2 finché non attivati.
- [ ] **Rinviati (TODO, registrati nel TRD).** Procedura di attivazione degli account `UTENTE_DA_ATTIVARE`; foglio `instructions` del modello tradotto nelle altre lingue; riscrittura dei collegamenti fra file Markdown importati; permesso amministrativo globale per l'import utenti (oggi come la creazione di segnaposto: qualunque identità); recupero di utenti, appartenenze ai progetti ed email dopo una migrazione del database.
- [x] Chiusura: revisione anti-slop, bump unico a 0.2.22, certificazione completa, binari Linux, revisore indipendente (approvato al dodicesimo giro, certificazione 16).


## Sprint 17 — Analytics avanzate, dashboards e reports PDF/ODS/XLSX (chiuso in 0.2.23 il 18 dicembre 2026)

**Obiettivo sprint:** Analytics e report.

### Task verticali

- [ ] Metric registry.
- [ ] Dashboard widgets.
- [ ] Budget report.
- [ ] Time/cost report.
- [ ] Grant health report.
- [ ] Portfolio light report.
- [ ] PDF/ODS/XLSX export, con formato OpenDocument prioritario per i fogli.

### Definition of Done dello sprint

- Nessuna metrica people scoring.
- Report esportato offline.
- Dashboard personalizzabile.

### Piano di esecuzione (18 dicembre 2026)

Stato di partenza (mappa del codice): dashboard principale fissa in `Dashboard.jsx` con KPI calcolati nel client (un `tasksList` per progetto) e una «salute» con regola propria e classifica dei progetti; widget sparsi (stime, varianza, finanziamento, focus personale); `ExecutiveDashboardService`, `FinanceReportService.summary/report`, `ForecastService` (EVM), varianza delle baseline; PDF solo via openhtmltopdf (`ReportGenerationServiceImpl`, rotta senza UI) e verbali delle riunioni; nessun writer ODS/XLSX; portfolio `/api/programmes` senza controllo d'accesso; `Notification.Type.BUDGET_THRESHOLD` senza produttore. Ordine dei passi, ognuno con unit + E2E:

- [x] **17.1 Registro delle metriche.** `MetricRegistry` Java-native: ogni metrica ha id stabile, chiave di traduzione, unità (numero, percentuale, valuta, giorni, ore), ambito (progetto o portfolio), direzione buona/cattiva e soglie; solo aggregati, nessuna dimensione per persona (regola verificata da test). Metriche iniziali: completamento, task scaduti, milestone in ritardo e giorni di slittamento, budget pianificato/effettivo/varianza, copertura del finanziamento, obblighi in scadenza e scaduti, rischi alti, SPI/CPI, ore e costo del lavoro registrati. Rotte `GET /api/projects/{id}/metrics` e `GET /api/users/{userId}/portfolio/metrics` con controllo PROJECT_READ; il portfolio aggrega solo i progetti leggibili. *Fatto il 18 dicembre 2026:* quindici metriche (aggiunta la varianza di budget), SPI/CPI esclusi perché l'attuale calcolo EVM usa il rapporto fra ore e non un piano nel tempo (decisione registrata nel TRD); in più `GET /api/users/{userId}/portfolio/late` per gli elenchi della dashboard.
- [x] **17.2 Dashboard personalizzabile.** Layout per utente salvato nel backend (nuova tabella con migrazione SQLite/MariaDB, JSON validato e limitato), widget da registro: tessera KPI, barre budget effettivo vs pianificato, elenco milestone in ritardo, copertura del finanziamento, obblighi; aggiungi, togli, riordina (anche da tastiera), ripristina predefinito. La dashboard principale usa le metriche del backend al posto dei calcoli nel client; la salute dei progetti usa `Project.healthFor`; tolta la classifica con trofeo. *Fatto il 18 dicembre 2026:* widget anche per approvazioni, note, concentrazione, stime e scostamento; E2E 4/4 (`e2e/dashboard.spec.js`).
- [x] **17.3 Writer di report.** Un modello di report (titolo, metadati, sezioni con tabelle tipizzate) e quattro uscite offline senza nuove dipendenze: ODS (OpenDocument, prioritario), XLSX, PDF (openhtmltopdf con `PdfFonts`), CSV e Markdown. Numeri e date come celle tipizzate, non testo; caratteri di controllo e formule neutralizzati (`=`, `+`, `-`, `@` all'inizio); limiti su righe e dimensione. *Fatto il 18 dicembre 2026:* nel PDF al massimo 5 000 righe; nei fogli il testo è sempre stringa, apostrofo solo nel CSV.
- [x] **17.4 Report di budget** (pianificato, effettivo, impegnato, previsione, varianza per categoria) e **report tempo/costi** per periodo (ore e costo per mese e tipo di lavoro, nessuna riga per persona). *Fatto il 18 dicembre 2026* (`ProjectReportsE2ETest`).
- [x] **17.5 Report salute dei bandi** (copertura del finanziamento, obblighi per stato, periodi di rendicontazione, scadenze) e **report portfolio leggero** (salute, budget, finanziamento, rischi e milestone per progetto leggibile; capacità solo aggregata). *Fatto il 18 dicembre 2026:* stesse regole di ritardo del registro; finanziamento solo con BUDGET_READ.
- [x] **17.6 Pagina Report** dentro una destinazione esistente (Analytics), senza aggiungere voci alla navigazione (restano 25): scelta del report, progetto o portfolio, periodo, formato; scaricamento offline; filtri salvati e preferiti per i report (riuso di `SavedView` con un tipo dedicato). *Fatto il 18 dicembre 2026:* scheda «Report» in Analytics, viste `REPORT` validate dal server; E2E `e2e/reports.spec.js`.
- [x] **17.7 Rinvii destinati a questo sprint.** Soglia di budget del progetto e notifica `BUDGET_THRESHOLD` prodotta al superamento (una volta per soglia), motivo «responsabile» nelle notifiche e nei KPI; azione «assegna» nella palette dei comandi; filtri salvati e preferiti (17.6). Il renderer di form generato completo non è analytics: da rivalutare e, se rinviato, registrato con motivo. *Fatto il 18 dicembre 2026:* soglia sul budget in vigore (V88/V27) con notifica al responsabile una volta per quota (soglia e 100 %), motivo «Sei responsabile», «Assegna a me» nella palette; renderer di form rinviato allo Sprint 19 (motivo nel TRD).
- [x] **17.8 Etica delle metriche.** Rilettura di ciò che esiste: conteggi di persone sovraccariche e problemi di risorse per persona restano solo dove PRD-08 li consente (ruoli autorizzati), mai nei report direzionali né nel portfolio; test che lo verificano. *Fatto il 18 dicembre 2026:* `resource-issues` e carico per membro solo a chi gestisce il progetto (proprietario o amministratore, `ProjectAccess.requireManager`), tolto il conteggio dei sovraccarichi dalla dashboard esecutiva, colori di sovraccarico in Risorse solo a chi gestisce il gruppo, portfolio con carico sommato da tre persone in su.
- [x] Chiusura: revisione anti-slop, bump unico a 0.2.23, CHANGELOG in inglese, guida nelle otto lingue, certificazione completa (tentativo 5: 216 E2E, 249 Java), binari Linux, revisore indipendente (approvato al terzo giro).


## Sprint 18 — Branch evolutivi, change control e scenario merge (chiuso in 0.2.24 il 19 dicembre 2026)

**Obiettivo sprint:** Branch e change governance.

Stato di partenza (mappa del codice, 18 dicembre 2026): `ChangeControlController`/`ChangeControlService` con richieste, rami, proposte e decisioni (V59); unione verificata e atomica solo per titolo e descrizione dei task (proprietario o amministratore, decisione immutabile con prima/dopo, audit, CAS sul ramo); anteprima solo nel client (`BranchMergePanel`); stati della richiesta liberi e approvazione con il solo PROJECT_WRITE; `snapshot_json` del ramo mai usato; confronto con baseline solo per date e stime e senza chiamanti nell'interfaccia; risolutore dei conflitti di sincronizzazione rotto (contratto `strategy`/`resolution`, campi `localPayload`/`localState`, `resolve` che non applica, `applyMerge` senza chiamanti). Test esistenti che fissano il comportamento: `BranchMergeE2ETest`, `BranchMergeDatabaseE2ETest`, `branch-merge.spec.js`, `MeetingsE2ETest`, `meetings.spec.js`, `RbacE2ETest`.

### Task verticali

- [x] **18.1 Ciclo della richiesta di modifica (ChangeRequest).** Transizioni ammesse e verificate dal server (bozza → inviata → in revisione → approvata o respinta; implementata solo con l'unione di un ramo collegato; respinta e implementata finali); approvazione e rifiuto solo da chi gestisce il progetto (proprietario o amministratore), con autore dell'approvazione e data; la richiesta mostra i rami e le decisioni collegati. *Fatto il 18 dicembre 2026:* `ChangeControlService.move` (flusso `REQUEST_FLOW`, revisione/approvazione/rifiuto e riapertura solo da proprietario o amministratore, `approvedBy` e `resolvedAt` azzerati alla riapertura), stato iniziale solo bozza o inviata, contenuto bloccato da approvata in poi, eliminazione solo di bozze e respinte; `nextStatuses`, rami e decisioni collegati in `crToMap`. Le proposte di un ramo cambiano solo finché la richiesta collegata è in bozza (`requireProposalsOpen`), un ramo si collega solo a una richiesta in bozza (`requireLinkable`): l'approvazione copre esattamente ciò che si unirà.
- [x] **18.2 Rami su più domini (ProjectBranch).** Oltre a titolo e descrizione: date pianificate, scadenza e stima dei task, e importo pianificato delle voci di budget, sempre come modifica con valori di partenza catturati dal server. Un ramo collegato a una richiesta si unisce solo con la richiesta approvata, che diventa implementata. *Fatto il 18 dicembre 2026:* `BranchDomains` (forma normale dei valori, limiti, `apply`, fine non prima dell'inizio), unione con ricalcolo del piano se cambiano date o stime. La priorità resta fuori: è un'entità con identità propria (`TaskPriority`) e la sua proposta richiederebbe un riferimento validato; non serve ai criteri di fatto dello sprint.
- [x] **18.3 Analisi d'impatto e confronto (Impact analysis, Compare branch/baseline).** Rotta di confronto del ramo: per ogni proposta valore di partenza, proposto e attuale con stato (applicabile, cambiato nel frattempo); totali d'impatto (fine del progetto in giorni, ore stimate, budget pianificato per valuta e categoria) e confronto con una baseline scelta per le attività toccate. L'anteprima dell'interfaccia usa questa rotta, non un calcolo nel client. *Fatto il 18 dicembre 2026:* `BranchComparison`, `GET …/branches/{id}/compare?baselineId=`; le proposte di budget e l'impatto sul budget si vedono solo con BUDGET_READ; `mergeBlockers` (ramo chiuso, non gestore, ruolo budget, richiesta non approvata, cambiato dopo la proposta).
- [x] **18.4 Proposta di unione (Merge proposal).** Dal ramo si propone l'unione: nasce (o si aggiorna) la richiesta collegata, inviata, con l'impatto calcolato; chi gestisce la approva e unisce. Il budget non cambia mai in un bilancio approvato: le voci di un budget in vigore passano da una revisione in bozza creata dall'unione, che segue poi l'approvazione del budget. Unire modifiche di budget richiede anche BUDGET_WRITE (DoD «Merge budget richiede ruolo»). *Fatto il 18 dicembre 2026:* `POST …/branches/{id}/propose` (richiesta creata e collegata se manca, ambito dalle proposte, impatto scritto, inviata); unione delle voci: bozza diretta, budget in vigore nella revisione in corso o creata con `FinanceBudgetService.revise`, con controllo del valore di partenza anche sulla copia della revisione; budget superato e voci calcolate da quantità × costo unitario rifiutati; soglia di spesa ricontrollata dopo l'unione.
- [x] **18.5 Registro decisioni collegato.** Decisioni, richieste e rami si mostrano per titolo con i collegamenti nei due sensi; la decisione d'unione resta immutabile e porta la richiesta. *Fatto il 18 dicembre 2026:* titoli della richiesta e del ramo in `decisionToMap` e `branchToMap`, rami e decisioni nella richiesta; nella pagina come testo (le righe immutabili restano senza controlli).
- [x] **18.6 Risolutore dei conflitti (Conflict resolver).** Preesistente, rilevato dal revisore dello Sprint 05: `ConflictReviewPage` invia `{strategy: KEEP_LOCAL|ACCEPT_REMOTE}` ma `ResolveConflictRequest` vuole `resolution` fra `LOCAL|REMOTE|MANUAL|MERGE` (400); oggi nessun conflitto viene creato (`applyMerge` senza chiamanti). Allineare contratto e campi, applicare davvero la scelta dove il dominio lo consente, togliere il codice morto. *Fatto il 18 dicembre 2026:* pagina con `resolution` e `localState`/`remoteState`, confronto per campo; `LOCAL`/`MANUAL` riscrivono i campi di un'attività che un ramo può proporre (`BranchDomains.known`), `REMOTE` mantiene la versione attuale, altri tipi solo `REMOTE` (409), `MERGE` tolto; `writable` nella risposta. Tolti `applyMerge`, `markEntitySynced`, `getConflictsFor` (senza chiamanti) e `baselineCompare` del client (rotta inesistente). Nessuna funzione registra conflitti oggi: con il database condiviso le scritture vanno sugli stessi dati; la pagina gestisce i record esistenti.
- [x] Interfaccia nella destinazione esistente Controllo modifiche (restano 25), otto lingue, guida capitolo 16 nelle otto lingue, unit, Java E2E (SQLite e MariaDB), e2e con axe nei due temi, documenti interni. *Fatto il 18 dicembre 2026:* `BranchMergePanel` (date, scadenza, stima, voci di budget, impatto, baseline, proposta d'unione, blocchi), `ChangeControlPage` (stati ammessi, contenuto bloccato, collegamenti), `ConflictReviewPage`; guida capitoli 16 e 21; `BranchDomainsTest`, `ChangeControlE2ETest` e `ChangeControlMariaDbE2ETest` (9+9), `change-control.spec.js` (6).
- [x] Chiusura: revisione anti-slop, bump unico a 0.2.24, CHANGELOG in inglese, certificazione completa, binari Linux, revisore indipendente. *Fatto il 19 dicembre 2026:* APPROVATO al secondo giro dopo un giro di correzioni (confronto uguale all'unione con `mergeTarget` e stato LOCKED, 409 sulle copie di revisione calcolate, 400 sui valori nulli, un ramo per richiesta). Certificazione tentativo 5: `checks_passed`, 222 E2E, Java 271, 1562 hash, 183 test esistenti invariati e 4 nuovi (i tentativi 3 e 4 fermati da cause d'ambiente, registrate in MAINTENANCE); binari Linux `native_checks_passed`. Windows e macOS: solo CI `build-desktop.yml`.

### Definition of Done dello sprint

- Branch scenario mostra differenze.
- Merge budget richiede ruolo.
- Decision log collegato.


## Sprint 19 — API locale, plugin SDK, MCP e automation (chiuso in 0.2.25 il 19 dicembre 2026)

**Obiettivo sprint:** Automation sicura.

Stato di partenza (mappa del codice, 19 dicembre 2026): requisiti PRD-24 (API locale spenta per default, OpenAPI, webhook in uscita con allowlist e firma, plugin SDK isolato, MCP locale opzionale con capability discovery, token personali con scope e scadenza, rate limiting; avviso di sicurezza all'attivazione; un token `reports:read` non modifica WorkItem) e canale di suite approvato dal titolare l'11 dicembre (abbinamento, `/api/suite/v1`, coda di eventi, ricerca, agenda). Esistono: springdoc (`/api/docs/openapi`, dipendenza già presente, nessuna nuova), webhook in entrata firmati di GitHub/GitLab (`CodeWebhookController`), `SecretStore` (portachiavi), «Completa i dati» (`DataReviewService`), link `librepm://`. Il backend desktop ascolta solo su 127.0.0.1 e si fida di `X-User-Id` (sicurezza spenta in modalità desktop): i test esistenti chiamano così il backend, quindi un token per avvio dell'app non si può imporre senza cambiarli; l'API locale per terzi usa un'autenticazione propria. Contratto della suite congelato da AssociaGo il 17 dicembre (INT1, solo loopback): `/home/lorenzo/IdeaProjects/AssociaGo/docs/internal/INT_PLAN.md`, fixture in `src/test/resources/contracts/` da copiare invariate.

### Task verticali

- [x] **19.0 Residui non bloccanti del revisore dello Sprint 18.** (1) `merge.proposalsLocked` (otto lingue) dice che solo chi gestisce riapre una richiesta in revisione, ma `REQUEST_FLOW` permette `IN_REVIEW → SUBMITTED` a chiunque abbia PROJECT_WRITE: riservare l'uscita da IN_REVIEW a proprietario o amministratore, oppure allineare il testo (in polacco «Autor» è più stretto del codice). (2) Totali d'impatto del confronto calcolati sulle voci del budget in vigore anche quando l'unione scrive nella revisione in corso: calcolarli sul budget che l'unione modifica. (3) `requireLinkable` controlla e scrive senza lock: due rami concorrenti sulla stessa bozza possono collegarsi entrambi su MariaDB; serve un vincolo o un lock. *Fatto il 19 dicembre 2026:* (1) ogni uscita da in revisione o approvata solo per proprietario o amministratore (`move`, `nextStatuses` vuoto per gli altri), testo polacco allineato, guida capitolo 16 nelle otto lingue; (2) `BranchComparison` somma il budget della voce che l'unione scrive (revisione in corso se c'è); (3) `requireLinkable` con blocco di riga su richiesta e rami (`lockInProject`, `lockByChangeRequestId`), senza migrazione. `ChangeRequestGuardsE2ETest` (3) e `ChangeRequestGuardsMariaDbE2ETest` (3+1 concorrente, che senza il blocco fallisce: verificato).
- [x] **19.1 Canale di suite INT1, lato LibrePM (stesso PC).** File di scoperta `<appData>/associago-librepm-suite/librepm.json` (0600, senza token, tolto all'uscita); codice di abbinamento (8 caratteri, 5 minuti, un uso, SHA-256, blocco dopo 5 errori) e `POST /api/suite/v1/pair` nei due versi, token in entrata come hash e in uscita nel portachiavi; `Authorization: Suite <token>` unica autenticazione di `/api/suite/v1/**`; `GET /refs/{type}/{id}`, `/search`, `/export/refs` (keyset), `/agenda`; `POST /events` con inbox idempotente (`event_key`) e outbox con ritentativi (1 min → 6 h, dopo 10 un elemento in «Completa i dati»); eventi `project.created`, `report.published`, `deliverable.completed`; revoca. Tipi esportati: progetto, task, milestone, deliverable; mai dati personali oltre il nome visibile. Fixture di AssociaGo replicate invariate; degradazione con AssociaGo spento.
  - *Stato (19 dicembre 2026):* backend (V89/V28, `SuitePairing`, `SuiteRefs`, `SuiteEvents`, `SuiteClient`, `SuiteTokenFilter`, `SuiteApiController`, `SuiteSettingsController`), file di scoperta in Electron (`suite-discovery.cjs`, `suite:discover-peer`), eventi `project.created`, `deliverable.completed` e `report.published` (periodo di rendicontazione inviato o accettato, con il riferimento del progetto). **Scostamento voluto:** dopo 10 tentativi l'evento non va in «Completa i dati» (i casi di quella coda sono per progetto, l'evento è dell'installazione) ma resta «Non consegnato» in Impostazioni › Suite con **Riprova ora**. Prove: `SuiteChannelE2ETest`, `SuiteChannelMariaDbE2ETest`, `test/suite-discovery.test.mjs`, `e2e/suite-settings.spec.js`.
- [x] **19.2 Scheda Impostazioni › Suite e procedura d'adozione.** Stato dell'abbinamento, codice, revoca, coda degli eventi. Procedura guidata d'adozione (riferimenti dell'altra app come proposte in «Completa i dati», nulla si unisce da solo): requisito riferito da AssociaGo il 17 dicembre, **da confermare con il titolare** prima di costruirlo (domanda aperta). Confermata dal titolare il 19 dicembre 2026. **Fatto il 19 dicembre 2026:** sezione «Adozione» per il profilo che ha abbinato (lettura paginata di `/export/refs`, scelta per tipo fra progetti, persone e riferimenti), proposte `SUITE_LINK_PROPOSAL` del solo profilo in «Completa i dati» con corrispondenza per nome unica, azioni Collega / Tieni come riferimento, «Collegato in AssociaGo» nel dettaglio del progetto; V93 / MariaDB V32. Prove: `SuiteAdoptionE2ETest` + MariaDB (2+2), `e2e/suite-adoption.spec.js` (due temi, axe), regressione di suite, aggiornamento, guide, lingue e accessibilità verde.
  - *Stato (19 dicembre 2026):* scheda «Suite con AssociaGo» fatta (stato, codice, abbinamento con il codice di AssociaGo e indirizzo precompilato, fine dell'abbinamento solo per chi l'ha fatto, eventi dell'abbinamento attivo con **Riprova ora**, otto lingue, guida capitolo 13). La procedura d'adozione resta in attesa della conferma del titolare.
  - *Decisione del titolare (19 dicembre 2026):* la procedura d'adozione si costruisce nello Sprint 19.
  - *Allineamento con AssociaGo (19 dicembre 2026):* casi `SUITE_LINK_PROPOSAL` in «Completa i dati» (`entity_type` `SuiteLink`, `entity_id` = riga di `suite_links`, `related_id` = elemento LibrePM proposto o nullo, `source` `suite`), azioni LINK (all'elemento proposto o scelto a mano) e REFERENCE (resta solo riferimento). Corrispondenza solo per nome, normalizzato come in AssociaGo (`Normalizer` NFD, tolto `\p{M}`, minuscole `ROOT`, `[^\p{L}\p{N}]+` → spazio, trim), proposta solo se unica; l'utente sceglie nel wizard i tipi da trasformare in proposte. Mappa lato LibrePM da definire: `event`/`activity` → progetto, `member`/`volunteer` → profilo o membro del team, `assembly` → riferimento della decisione (I-08). Riscontro: `AssociaGo` `SuiteAdoption.normalize`/`propose`.
- [x] **19.3 API locale per terzi e token personali.** Spenta per default; attivazione con avviso di sicurezza; token personali (`lpm_…`, mostrato una volta, salvato come hash) con scope (`workitems:read`, `workitems:write`, `reports:read`, …) e scadenza, revocabili; `Authorization: Bearer` accettato solo ad API accesa; uno scope di sola lettura non scrive (DoD); rate limiting per token; solo 127.0.0.1.
  - *Fatto il 19 dicembre 2026:* rotte proprie `/api/local/v1` (`LocalApiController`: `/me`, progetti, work item in lettura e scrittura, opzioni, metriche, report) dietro `LocalApiFilter` (loopback → interruttore → token → 120 richieste al minuto) e `@RequiresScope` (rotte senza scope chiuse, scritture solo con uno scope `:write`); permessi del profilo del token invariati; token `lpm_` come SHA-256 con scadenza 7/30/90/365 giorni, 20 per profilo, revoca, tolti con il profilo (V90/V29); scheda «API locale» con avviso, otto lingue, guida capitolo 13. Prove: `LocalApiE2ETest` e `LocalApiMariaDbE2ETest` (6+6), `LocalApiFilterTest` (4), `LocalApiScopeCheckTest` (3), `e2e/local-api.spec.js` (2). Le rotte dell'app continuano a fidarsi di `X-User-Id` su loopback (limite noto, TRD).
- [x] **19.4 OpenAPI generato.** Documento OpenAPI delle rotte dell'API locale con gli scope richiesti, servito solo ad API accesa, coerente con i tipi del metamodel.
  - *Fatto il 19 dicembre 2026:* `GET /api/local/v1/openapi.json` (qualunque token, solo ad API accesa) generato da `LocalApiOpenApi` sulle rotte mappate di `LocalApiController`: scope di `@RequiresScope` in `security` e `x-librepm-scopes`, errori del filtro, schemi dei work item con limiti e valori di `TaskSchema`, corpi limitati a `WRITABLE`; una rotta senza risposta descritta fa fallire la generazione. Indirizzo mostrato nella scheda e nella guida (otto lingue). Prove: `LocalApiE2ETest` e `LocalApiMariaDbE2ETest` (7+7), `e2e/local-api.spec.js`.
- [x] **19.5 Webhook in uscita firmati.** Destinazioni in allowlist (http/https, niente indirizzi interni non autorizzati), firma HMAC-SHA256 con segreto nel portachiavi, eventi scelti, consegna con ritentativi e registro, prova d'invio.
  - *Fatto il 19 dicembre 2026:* Integrazioni › Webhook in uscita, fino a 10 destinazioni per profilo; regole dell'indirizzo in `WebhookTargets` (pubblici solo https, interni solo con «rete privata», ricontrollo a ogni invio, niente redirect); segreto `whsec_` mostrato una volta e sigillato con la chiave d'installazione (portachiavi via `safeStorage`); firma `X-LibrePM-Signature` HMAC-SHA256 di `<timestamp>.<corpo>`; eventi da `ActivityEvent` (condiviso con la suite) filtrati sui progetti che il profilo legge, solo riferimenti; coda con `RetrySchedule` (condiviso con la suite), consegna fuori transazione, prova, riprova, rimozione col profilo. Migrazioni V91 / MariaDB V30. Prove: `WebhooksE2ETest` e `WebhooksMariaDbE2ETest` (4+4), `WebhookTargetsTest` (3), `RetryScheduleTest` (1), `e2e/webhooks.spec.js` (2 temi, axe).
- [x] **19.6 Plugin manifest.** Manifest dichiarativo (nome, versione, tipi e campi del metamodel, viste) validato e isolato: nessun codice eseguito, permessi dichiarati e mostrati prima dell'installazione, rimozione pulita.
  - *Fatto il 19 dicembre 2026:* manifest JSON schema 1 letto da `PluginManifests` (solo dati, proprietà fuori schema e chiavi duplicate rifiutate, 64 KiB, problemi con il percorso, permessi `task_fields`/`task_types`/`task_views` pari a ciò che usa); campi (text, number, date, boolean, choice), tipi su un tipo base di `TaskSchema`, viste filtrate e ordinate. `Plugins`: anteprima con revisione, installazione con conferma, aggiornamento che elimina i valori non più accettati, attivazione per progetto da chi lo gestisce, valori separati dalle colonne del task con controllo per campo e tipo, viste, rimozione con tutti i valori, pulizia alla cancellazione di task e progetto. UI: Impostazioni › Plugin e Dettaglio progetto › Moduli › Plugin; otto lingue, guida capitoli 2 e 13. Migrazioni V92 / MariaDB V31. Prove: `PluginManifestsTest` (5), `PluginsE2ETest` e `PluginsMariaDbE2ETest` (4+4), `e2e/plugins.spec.js` (2). Modulo del task con i campi dei plugin e viste nell'interfaccia: 19.8.
- [x] **19.7 Server MCP opzionale.** Server MCP locale (stdio, senza nuove dipendenze) spento per default, che usa un token personale: capability discovery limitata agli scope del token (DoD «MCP mostra capability limitate»).
  - *Fatto il 19 dicembre 2026:* `desktop/electron/mcp-tools.cjs` + `mcp-server.cjs` (stdio JSON-RPC 2.0, Node puro, nessuna dipendenza), avviato dall'assistente con l'app installata in modalità Node (`ELECTRON_RUN_AS_NODE=1`), `LIBREPM_API_URL` e `LIBREPM_TOKEN`; mai avviato da LibrePM. A `initialize` legge `/me`: `tools/list` offre solo gli strumenti degli scope del token (10 in tutto), quelli fuori scope sono rifiutati prima di LibrePM, argomenti controllati sullo schema. `mcp-launch.cjs` copia il server in `<userData>/mcp/`; IPC `mcp:launch`; sezione «Assistenti IA (MCP)» nell'API locale con la configurazione da copiare. Otto lingue, guida capitolo 13. Prove: `test/mcp-server.test.mjs` (7), `e2e/local-api.spec.js` (server reale contro il backend con token di lettura). Avvio dai pacchetti in modalità Node: nella certificazione di chiusura.
- [x] **19.8 Renderer di form generato completo dal metamodel** (rinviato dallo Sprint 17): tipi e campi dichiarati da plugin e OpenAPI.
  - *Fatto il 19 dicembre 2026:* descrittore unico di campo (`utils/form-fields.js`: `fromMetamodel`, `fromPlugin`, `validateFields` con gli stessi limiti del server, `changedValues`) e `SchemaForm.jsx`, che disegna ogni componente dichiarato dal metamodel (contratto nel test: emerso e aggiunto `DatePicker`). Editor del task › **Plugin** (`TaskPluginsPanel`): tipo del plugin sul tipo base salvato, campi che valgono, errori al campo senza invio, salvataggio separato. Dettaglio progetto › **Elenchi** (`PluginListsPanel`): viste dei plugin attivi in tabella. Perimetro: i campi propri del task restano nell'editor fatto a mano con validazione dai metadati; l'OpenAPI dell'API locale è già generata dallo stesso metamodel; nessuna fonte OpenAPI esterna di tipi (motivo nel TRD). Otto lingue, guida capitolo 13. Prove: `test/form-fields.test.mjs` (4), `e2e/plugin-forms.spec.js` (2).
- [x] **19.9 Canale di suite INT2, rete locale con TLS** (decisione del titolare del 19 dicembre 2026: dentro lo Sprint 19). Contratto concordato con AssociaGo il 19 dicembre (testo in `AssociaGo/docs/internal/INT_PLAN.md`): spento di default, interruttore d'installazione per un amministratore del workspace; certificato autofirmato EC P-256 (CN `librepm-<id installazione>`, 5 anni, PKCS12 con password nel `SecretStore`, avviso 30 giorni prima, «Rigenera» unico rinnovo che annulla gli abbinamenti LAN); secondo connettore HTTPS solo TLS 1.3 sull'indirizzo LAN scelto (porta 47812, mai 0.0.0.0 di default) che risponde solo a `/api/suite/v1/**`, deciso per porta locale come primo filtro della catena; indirizzi solo privati (10/8, 172.16/12, 192.168/16, 169.254/16, fc00::/7, fe80::/10) o `.local` risolto a ogni connessione, 100.64/10 escluso; `/pair` LAN solo nei 5 minuti dopo «Mostra codice»; impronta SHA-256 del certificato mostrata, confermata e fissata nei due versi (`certFingerprint`), certificato cambiato = chiamata rifiutata e nuovo abbinamento; nessuna scoperta in rete; fixture `suite-pairing-lan.json`. Test: percorsi non di suite e `X-User-Id` sul connettore LAN → 404, connettore spento non in ascolto, TLS 1.2 rifiutato, indirizzi pubblici e `.local` pubblici rifiutati, impronta errata rifiutata in abbinamento e dopo, `/pair` LAN senza codice aperto → 404, «Rigenera» revoca. **Fatto il 19 dicembre 2026:** `service/suite/lan` (certificato EC P-256 col solo JDK, connettore Tomcat TLS 1.3 a caldo, indirizzi privati, impostazioni e PKCS12 nella cartella dati), `LanPortFilter` primo della catena, impronta fissata nei due versi in `SuitePairing`/`SuiteClient`, «Rigenera», V94 / MariaDB V33, sezione «Rete locale» e passo «Leggi l'impronta» in Impostazioni › Suite, guida in otto lingue. Interruttore: un profilo di questo computer dopo l'avviso (LibrePM non ha amministratore del workspace), da riferire al titolare. Prove: `LanAddressesTest` 5, `SuiteLanE2ETest` + MariaDB 3+3, `e2e/suite-lan.spec.js` (due temi, axe), regressione suite, adozione, guide, lingue, accessibilità e Node verde.
- [x] **19.10 Rimozione del login web OIDC** (decisione del titolare del 19 dicembre 2026: servizio web non previsto per ora, eventualmente si riprende dopo). Tolti `spring-boot-starter-oauth2-client`, classi OAuth2/OIDC, identità remote collegate (rotte, UI «Identità collegate», guida, testi) senza perdere dati esistenti (tabella `remote_identities` lasciata o svuotata con migrazione documentata). Eccezione sui test autorizzata in AGENTS.md: `AuthenticatedIdentityE2ETest` e `CatalogRoleAuthenticatedE2ETest` passano a una sessione autenticata senza OIDC, a parità di verifiche; certificazione dell'intera suite. **Fatto il 19 dicembre 2026:** tolti starter OAuth2 Client, classi OAuth2/OIDC, `/api/auth/login-url` e `/api/auth/me`, identità collegate (backend, client, scheda, guida in otto lingue); tabella `remote_identities` lasciata; i due test autorizzati passano a una sessione autenticata senza OIDC; nuovo `WebSignInRemovedE2ETest`.
- [x] Interfaccia nelle destinazioni esistenti (Impostazioni, Integrazioni: restano 25), otto lingue, guida nelle otto lingue, unit, Java E2E (SQLite e MariaDB), e2e con axe nei due temi, documenti interni. Fatto per ogni task 19.0–19.10 (vedi le note dei task e MAINTENANCE).
- [x] Chiusura: revisione anti-slop, bump unico a 0.2.25, CHANGELOG in inglese, certificazione completa, binari Linux, revisore indipendente. *Fatto il 19 dicembre 2026:* APPROVATO al secondo giro dopo la correzione di un difetto (configurazione MCP e indirizzo dell'API locale legati alla porta di una sola sessione: ora il server MCP legge `config/backend.port` a ogni chiamata; filtro della rete locale per porta e indirizzo). Certificazione tentativo 4: `checks_passed`, 236 E2E, Java 350, 1681 hash, 187 test esistenti invariati tranne i due dell'eccezione autorizzata, 38 file di test nuovi (tentativi 1 e 3 fermati da cause d'ambiente, registrate in MAINTENANCE); binari Linux `native_checks_passed` con il server MCP avviato in modalità Node da AppImage, deb e rpm. Windows e macOS: solo CI `build-desktop.yml`.

### Definition of Done dello sprint

- API off by default.
- Token read-only non scrive.
- MCP mostra capability limitate.


## Sprint 20 — Privacy, security, accessibility hardening e packaging (chiuso in 0.2.26 il 20 dicembre 2026)

**Obiettivo sprint:** Rendere prodotto pronto per utenti reali.

### Task verticali

- [ ] SQLCipher integration. → backlog (D1, decisione del titolare).
- [x] Backup/restore. (→ 20.1)
- [x] SBOM. (→ 20.2)
- [x] Axe accessibility tests. (gate axe esistente su tutte le destinazioni; nuove sezioni con axe nei due temi)
- [x] Keyboard navigation. (→ 20.3)
- [x] Packaging .deb/.exe/.dmg. (→ 20.6; exe e dmg dalla CI)
- [ ] Update channels. → backlog (D3, decisione del titolare).
- [ ] Accesso ai record del workspace senza proprietario (rilevato dal revisore dello Sprint 05, non bloccante): programmi del portfolio (chiunque aggiunge un progetto e ne legge nome e salute nella panoramica), collaboratori esterni e approvazioni accettano qualsiasi `projectId`; `/api/rate-cards` (anche di progetto, client senza uso), `/api/calendars`, `/api/teams`, `/api/templates`, eliminazione per id di profili di capacità e assenze senza controllo dell'autore; vista salvata condivisa pubblicabile anche da un viewer. Non concedono permessi, ma servono un proprietario e la lettura del progetto per aggiungerlo o mostrarlo. → backlog (D2).
- [ ] Impostazioni globali dei task modificabili senza identità né ruolo: `PUT /api/workflow/transitions/{type}` (Sprint 07) e `/api/task-statuses`; un viewer o un estraneo può cambiare il workflow di tutti e far rifiutare con 409 i cambi di stato degli altri. Chiedere almeno l'utente corrente e un ruolo di amministrazione (revisore dello Sprint 07, non bloccante). → backlog (D2).
- [x] Export XLSX (→ 20.5, come blocco in fondo al primo foglio; quando uno sprint li introduce): foglio finale «Avvertenza» con organizzazione, data e clausola, come AssociaGo (fastexcel, senza POI), per coerenza della suite. Oggi LibrePM esporta solo CSV, PDF e PNG.
- [x] Activity del task (→ 20.4): relazioni e blocker scrivono il titolo dell'altro task, anche di un altro progetto; chi legge solo questo progetto lo vede nell'activity (rilevato dal revisore dello Sprint 05, minore).
- [x] Id collegati salvati (→ 20.4) senza verifica di appartenenza al progetto: grants (`linkedDeliverableId`, `linkedBudgetLineId`, `submissionAssetId`) e task (`phaseId`, `deliverableId`, `stakeholderId`). Oggi solo ripetuti come id; validarli come fa la finanza (revisore dello Sprint 05).
- [x] Selettore dell'assegnatario (→ 20.4): mostrare solo i membri che leggono il progetto (oggi un Auditor compare e il server rifiuta con 409).
- [ ] Priorità per la modalità con accesso: `/api/db/export|import|export-encrypted|restore` (l'intero database) senza identità; con l'accesso attivo basta essere autenticati. Serve un ruolo di amministrazione dell'istanza. → backlog (D2).
- [x] Note dal revisore dello Sprint 19 (→ 20.0) (non bloccanti): webhook senza nuova risoluzione DNS fra controllo e connessione (connettersi all'IP controllato); `config/backend.port` con porta vecchia a LibrePM chiuso (togliere il file all'uscita o verificare il PID prima di mandare il token); smoke MCP dei pacchetti con lettura di `backend.port` invece di `LIBREPM_API_URL`; «Rigenera» della rete locale con MariaDB condiviso limitato agli abbinamenti del certificato di questo computer.
- [ ] Da riferire al titolare (decisioni, non lavoro autonomo): interruttore della rete locale acceso da qualunque profilo dopo l'avviso (il contratto INT2 dice «amministratore del workspace», ruolo che LibrePM non ha); consegne fallite verso AssociaGo che restano in Impostazioni › Suite invece di «Completa i dati» (scostamento concordato con AssociaGo). → backlog (domande al titolare).

### Scomposizione (19 dicembre 2026, all'avvio)

Le voci storiche qui sopra restano il riferimento; i task numerati dicono cosa si fa ora e cosa aspetta una decisione.

- [x] **20.0 Note del revisore dello Sprint 19.** `config/backend.port` tolto all'arresto ordinato (`PortManager.cleanupPortFile` oggi non è chiamato da nessuno) e server MCP che manda il token solo se il PID del file è vivo; smoke MCP dei pacchetti con `LIBREPM_DATA_PATH` e `backend.port`; «Rigenera» della rete locale che revoca solo gli abbinamenti fatti con il certificato di questo computer (impronta locale salvata sull'abbinamento); webhook senza seconda risoluzione DNS fra controllo e connessione. **Fatto il 19 dicembre 2026:** file della porta tolto all'arresto e PID controllato dal server MCP; smoke MCP dei pacchetti con `LIBREPM_DATA_PATH` e verifica del file tolto (script di `sprint-20/qa`); `local_cert_fingerprint` (V95 / MariaDB V34) e «Rigenera» limitato; webhook verso l'IP controllato (`PinnedPost`). Prove: Java mirati verdi (Regenerate SQLite+MariaDB, PinnedPost, PortFileCleanup, webhook, rete locale, API locale), Node 9/9 MCP.
- [x] **20.1 Backup completo e ripristino verificato.** Oggi l'export ZIP (database e allegati) scrive `manifest.json` con lo SHA-256 del solo database e non si può ripristinare. Manifest con lo SHA-256 di ogni file; ripristino dello ZIP che verifica ogni hash prima di toccare qualcosa, rifiuta archivi alterati o incompleti, mette da parte database e allegati correnti e li sostituisce al riavvio come l'import del database; dopo il ripristino gli hash coincidono (DoD «Backup ripristina checksum»). Solo SQLite locale, come l'import attuale. Interfaccia in Impostazioni › Dati, otto lingue, guida, Java E2E, e2e con axe nei due temi. **Fatto il 19 dicembre 2026:** `FullBackupService`, `POST /api/db/restore`, allegati applicati all'avvio, sezione in Impostazioni (namespace `fullBackup` del preload: `dataTransfer` invariato), otto lingue, guida capitoli 5 e 13. Prove: `FullBackupE2ETest` 2/2, `FullBackupMariaDbE2ETest` 1/1, `e2e/full-backup.spec.js`. Dopo la pre-revisione: nessuna copia lasciata in `config/exports`, allegati applicati prima del database al riavvio, nomi non ripristinabili rifiutati all'export (`FullBackupLeftoversE2ETest`).
- [x] **20.2 SBOM.** CycloneDX JSON dei componenti Java (classpath di runtime, task Gradle senza plugin nuovi) e npm (`npm sbom`, incluso in npm), prodotto dalla build dei pacchetti accanto agli artefatti e dalla CI; certificazione locale che verifica formato, versione e presenza dei componenti principali. Nessuna dipendenza nuova. **Fatto il 19 dicembre 2026:** task Gradle `writeSbomComponents` (senza plugin) + `desktop/scripts/sbom.cjs` → CycloneDX 1.5 con backend, pacchetti npm spediti, Electron e JRE; in `resources/sbom` dei pacchetti e accanto come `librepm_v<versione>.cdx.json` (anche artefatto CI); `verify-packaging` e la certificazione nativa di `sprint-20/qa` lo controllano. Prove: `test/sbom.test.mjs` 2/2, `release-packaging` e `fonts` verdi; prova sui pacchetti alla build di chiusura.
- [x] **20.3 Navigazione da tastiera delle schermate principali.** E2E solo tastiera: link per saltare al contenuto, ordine del Tab nella barra di navigazione e nelle 25 destinazioni, focus visibile, Esc che chiude dialoghi e palette dei comandi con ritorno del focus, creazione di progetto e task senza mouse. axe resta su tutte le pagine nei due temi; correzione di quello che il test trova. **Fatto il 19 dicembre 2026:** `e2e/keyboard.spec.js` (3 test, due temi): link «salta al contenuto», 25 destinazioni da tastiera con fuoco visibile sui primi controlli, creazione progetto da tastiera ed Esc con ritorno del fuoco. Al primo giro nessun difetto d'interfaccia; dopo la pre-revisione il nuovo test del task da tastiera ha trovato la trappola del Tab negli editor Markdown (`defaultTabEnable` sui quattro `MDEditor`). Dopo la pre-revisione: rail raggiunta solo con Shift+Tab (nessun `focus()` programmatico) e creazione di un task da tastiera dal Planner.
- [x] **20.4 Integrità dei riferimenti di progetto.** Id collegati verificati come appartenenti al progetto (grants: `linkedDeliverableId`, `linkedBudgetLineId`, `submissionAssetId`; task: `phaseId`, `deliverableId`, `stakeholderId`); selettore dell'assegnatario con i soli membri che leggono il progetto; activity del task che non mostra il titolo di un task di un progetto che il lettore non può aprire. **Fatto il 19 dicembre 2026:** grant già verificati; task: fase/deliverable/stakeholder di un altro progetto rifiutati (404), testo che non indica un record conservato (vincolo dell'e2e esistente `task-save-recovery`), controllo in modifica solo se cambia; `readsProject` nei membri, selettore dell'editor e colonne del Kanban solo con chi legge; attività senza titolo dei task non apribili (i blocchi restano nello stesso progetto). Prove: `TaskReferenceIntegrityE2ETest` 2/2 (SQLite reale, ruolo Auditor), regressioni Java ed e2e verdi.
- [x] **20.5 Foglio «Avvertenza» negli export ODS e XLSX**, come AssociaGo: organizzazione, data e clausola, nelle otto lingue. **Fatto il 19 dicembre 2026, con scostamento:** blocco «Avvertenza» (organizzazione = partner coordinatore, documento, data e ora, clausola come AssociaGo) in fondo al primo foglio di ogni report ODS/XLSX, otto lingue, guida cap. 11. Foglio separato non fatto: `ProjectReportsE2ETest` (esistente) fissa l'elenco dei fogli; serve un'eccezione del titolare. Prove: `ReportNoticeE2ETest` 2/2, `ReportWriterTest`, `ProjectReportsE2ETest`, `e2e/reports.spec.js` verdi.
- [x] **20.6 Packaging e installer.** Verificare che AppImage, deb e rpm (locale) ed exe e dmg (CI) siano generati e certificati, con SBOM; documentare. DoD «Installer generati». **Fatto il 20 dicembre 2026 (chiusura):** AppImage, deb e rpm 0.2.26 certificati in locale (`sprint-20/qa`); la prima build ha trovato lo SBOM cancellato dallo staging (ordine corretto in `package-prepare`, test `package-prepare-order.test.mjs`). exe e dmg: dal job CI `build-desktop.yml`, da guardare nella sua esecuzione.
- [x] **Decisioni del titolare (in attesa; non avviate; spostate nel backlog §11 alla chiusura):** D1 SQLCipher (sostituisce il driver SQLite con una variante cifrata: dipendenza nuova, migrazione del database esistente, chiave nel portachiavi); D2 ruolo di amministrazione dell'istanza (serve a impostazioni globali dei task, record del workspace senza proprietario, `/api/db/*` con l'accesso attivo, interruttore della rete locale); D3 canali di aggiornamento (dove sta il feed, se l'app controlla da sola, canali stabile/anteprima: oggi gli artefatti non si pubblicano).

### Definition of Done dello sprint

- Backup ripristina checksum.
- Core screens pass accessibility.
- Installer generati.


## Sprint 21 — Mobile companion e BIM/BCF opzionali

> **Rimandato** su decisione del titolare (13 dicembre 2026): l'app mobile non si fa per ora. Lo sprint resta in coda solo come riferimento; non va avviato senza nuova indicazione.

**Obiettivo sprint:** Estensioni post-core.

### Task verticali

- [ ] Responsive mode.
- [ ] Companion PWA prototype.
- [ ] BCF issue model.
- [ ] IFC adapter placeholder.
- [ ] PM² and BIM templates.

### Definition of Done dello sprint

- Core non dipende da mobile/BIM.
- BCF issue crea WorkItem.
- PWA read-mostly.


## Sprint finale — Ottimizzazione generale (in corso dal 20 dicembre 2026; lo Sprint 21 è rimandato)

Decisione del titolare dell'11 dicembre 2026: l'ultimo sprint di LibrePM e AssociaGo è un'ottimizzazione generale senza modificare i test; alla fine le due app hanno lo stesso numero di versione (da concordare con AssociaGo). Il 19 dicembre 2026 il titolare ha chiesto di ripresentargli le domande aperte (D1–D3 e le altre in sospeso) solo alla fine dello Sprint 20 e di questo sprint: fino ad allora non si chiedono.

- [x] Scomposizione all'avvio (dopo la chiusura dello Sprint 20). **Fatta il 20 dicembre 2026, 02:38.** Le voci rinviate «allo sprint di ottimizzazione» negli sprint precedenti (PLAN 04D, TRD Sprint 14 e 15, MAINTENANCE 04B) confluiscono nei task numerati qui sotto. Si chiude con un bump PATCH unico (0.2.27) come gli altri sprint; il numero comune con AssociaGo resta una domanda aperta per il titolare.
- [x] **F.0 Note del revisore della chiusura dello Sprint 20** (voce qui sotto, N1–N11), prima di tutto la N1 (webhook verso un host con il punto finale che ferma la coda). **In corso (20 dicembre 2026, 02:38–02:47):** N1 punto finale tolto prima di SNI e controllo del certificato, ogni `IllegalArgumentException` di una consegna diventa `UNREACHABLE` invece di fermare la coda; N2 scadenza complessiva della riga di stato pari al tempo di lettura; N3 SBOM pubblicato come `librepm_v<versione>-<linux|windows|macos>.cdx.json`; N7 `moveTree` segnala la sorgente non svuotata e lo scambio degli allegati non mescola mai vecchi e nuovi (`copyMissing`); N8 `checkpointLiveDatabase` condiviso fra import del database e ripristino completo; N9 `version-bump.cjs` rifiuta le opzioni sconosciute; N10 script `certify` nel desktop e README senza i nomi interni, import inutilizzato tolto; N11 nel TRD. Prove: `PinnedPostLimitsTest` 2, `FullBackupTreeMoveTest` 2, `sbom-release-name`, `version-bump-options` 2, regressioni mirate (PinnedPost, Webhooks, FullBackup ×3, DatabaseTransferRoundTrip, release-packaging) verdi. N4 confluisce nella F.3. N6 fatta: `e2e/markdown-tab.spec.js` (Tab da note in tema scuro, wiki e sezioni della carta di progetto, con ritorno con Shift+Tab) 3/3 e `e2e/project-readers.spec.js` (selettore del proprietario senza l'Auditor, attività con «un task che non puoi aprire») 2/2; nessun difetto nuovo.
- [x] **F.1 Robustezza dei servizi esterni e delle creazioni concorrenti.** Dal revisore dello Sprint 15: host GitLab consentiti contro indirizzi interni, chiamate HTTP e git fuori dalla transazione, consegne concorrenti della stessa richiesta (UNIQUE → 500), scadenza complessiva del corpo dal provider, 404 invece di 409 per il segreto che non si apre, 500 se il repository sparisce fra firma e registrazione, `GIT_TIMEOUT` e repository senza commit con il codice giusto. Dal 04D: numeri di registro su MariaDB condiviso con creazioni concorrenti (MAX+1 con indice unico: nuovo tentativo); trascinamento delle barre del Gantt attivo ma non salvato. **Fatta (20 dicembre 2026, 02:55–03:50):** host GitLab limitati a gitlab.com e a `LIBREPM_GITLAB_HOSTS` quando l'accesso è autenticato (`CODE_HOST_NOT_ALLOWED`, 8 lingue); `scan`, `refresh` e `ingestWebhook` fanno git e HTTP fuori dalla transazione e scrivono dopo con `TransactionTemplate`; consegne concorrenti dello stesso evento: fino a 3 tentativi su `DataIntegrityViolationException`/`ConcurrencyFailureException`, un solo collegamento; corpo del provider con scadenza complessiva `librepm.code.body-timeout-ms` (30 s) → 409 `CODE_PROVIDER_UNREACHABLE`; segreto illeggibile → 404; repository eliminato fra firma e registrazione → 404; `GIT_TIMEOUT` non più mascherato da `GIT_NOT_A_REPOSITORY`; repository senza commit → liste vuote invece di `GIT_REF_INVALID`. Numeri di registro: tabella `reference_counters` (SQLite V96, MariaDB V35) con la riga `lock:projects`; ogni creazione blocca prima una riga che esiste (quella del progetto per i suoi task, `lock:projects` per i progetti) e poi alza il contatore con un UPDATE, così su MariaDB condiviso le creazioni simultanee si mettono in fila invece di prendere lo stesso numero (nessun nuovo tentativo, nessun buco). Gantt: già risolto nello Sprint 06 (grafico fermo per chi non scrive, date e avanzamento salvati), confermato da `e2e/gantt.spec.js`. Prove: `CodeRepositoryRobustnessE2ETest` 5, `CodeRepositoryGitlabHostsTest` 2, `GitReaderTimeoutCodeTest` 1, `RegisterNumbersConcurrencyMariaDbE2ETest` 1 (8 progetti e 16 task insieme), regressioni Java mirate 26 + 13 + 7 verdi, e2e `code-repositories`, `webhooks` 4/4, `gantt`, `product` 14/14.
- [x] **F.2 Menzioni, ricerca e notifiche (revisore dello Sprint 14).** Chiave delle menzioni con case folding Unicode e forma normalizzata, `_@anna_` e `@anna@x.org`, `ł`/`l` nella ricerca, recenti della palette nella lingua corrente, osservatori dei task nel cestino, paginazione del centro notifiche dopo eliminazioni, notifiche di elementi eliminati, N+1, spazio di «Segui» al caricamento, fuoco degli stakeholder aperti. **Fatta (20 dicembre 2026, 03:52–04:19):** chiave delle menzioni con case folding completo (maiuscole e poi minuscole, NFC: `ß`/`SS`, `İ`); nomi che condividono una chiave: avvisato chi è scritto esattamente, altrimenti tutti; `_@anna_` e `__@anna__` nominano, `@anna@x.org` no. Ricerca: `TextFold` scrive in lettere latine `ł đ ð ø ħ ŧ ı ß æ œ þ` e MariaDB applica la stessa mappa con `replace()` (sonda: `utf8mb4_unicode_ci` tiene distinti `ł`/`l`, `ø`/`o`, `đ`/`d`, `æ`/`ae`); su SQLite i risultati FTS5 di note e task sono completati dalla ricerca per sottostringa piegata. Palette: i recenti di pagine e azioni si mostrano nella lingua corrente; uno stakeholder trovato apre la mappa con il fuoco sulla sua riga. «Segui» tiene il posto mentre carica (segnaposto invisibile). Centro notifiche: «Mostra altre» continua dopo l'ultima mostrata (`after`/`afterId`), il mittente arriva nella stessa query (niente N+1), un elemento eliminato (task, nota, pagina wiki, documento, budget, bando) porta via le sue notifiche. Osservatori dei task nel cestino: nessun cestino né ripristino per i task (eliminazione logica definitiva), un test esistente verifica che gli osservatori se ne vadano: nessuna modifica. Prove: `MentionFoldingTest` 4, `SearchLettersE2ETest` 3 (SQLite e MariaDB), `NotificationCenterContinuationE2ETest` 2, e2e `palette-center-followups.spec.js` 4/4; regressioni Java 36 verdi (NotificationCenter ×2, Knowledge ×2, Grants, Finance, Deletion, GlobalSearch, NoteSearchSqlite, CodeReferences), e2e notification-center, budget-alert, deep-link, finance, grants, knowledge, privacy, keyboard verdi, Node palette 8.
- [x] **F.3 Pulizia dell'interfaccia e dei testi (04D, 04B).** Blocco legacy `.jl-root.dark-theme` e globali `.card/.btn-sm/.badge` in `librepm-shell.css`, alias `--sidebar-*`, duplicati `.text-truncate`/`fadeIn`/`.modal-backdrop`; h4 doppio in Impostazioni; copia mista it/en; «PostgreSQL/MySQL (prossimamente)»; pulsante di chiusura dei toast; due punti scritti nel codice dopo etichette tradotte (nei dizionari, tipografia francese uniforme con la N4); chiave «Review» condivisa da separare; badge del Planner con `toUpperCase()`; contatori con chiavi plurali. Senza eccezione del titolare restano fuori: testi fissi dello splash e di `main.cjs` (`database-settings.spec` verifica l'italiano) e doppio h1 della Guida (il test esistente cerca l'h1 del Markdown): vanno nelle domande aperte. **Fatta (20 dicembre 2026, 04:20–04:45):** francese uniforme con lo spazio non separabile U+00A0 prima di `: ; ? ! »` e dopo `«` (convenzione già di `labels_fr.properties` e del test della clausola); i due punti scritti nel codice dopo un'etichetta tradotta (oltre 170 punti in 63 file) passano per `labelled(label, value)` e `labelOnly(label)` di `utils/format.js` con le chiavi `format.labelled`/`format.label` (francese con U+00A0, le altre lingue invariate); «Status not found» del Planner tradotto; chiave `scope.review` separata da «Review» (il francese diceva «En revue»); badge «In ritardo» del Planner con `text-uppercase` invece di `toUpperCase()`; contatori con chiavi plurali (progetti nel Menu, modelli e loro contenuto, ore stimate nelle risorse, giorni stimati nel task; polacco con `_few`/`_many`); riquadro d'errore delle pagine tradotto; chiavi «(Coming Soon)» mai usate tolte dalle otto lingue; titolo h4 doppio di Impostazioni tolto (l'h1 è nella testata); X dei toast con nome tradotto e fuoco visibile; CSS: definizioni doppie di `.text-truncate` (uguale a Bootstrap), `fadeIn`, `.fade-in` e `.modal-backdrop` ridotte a una (vincevano già quelle di `librepm-shell.css`, ordine verificato in `main.jsx`), alias `--jl-sidebar-bg` tolto. Non modificati, con motivo: la coppia `[data-theme="dark"]`/`.jl-root.dark-theme` è il contratto letto dai test di contrasto esistenti; `.card`, `.btn-sm`, `.badge` globali sono lo stile di base dell'app, non residui; i token `--sidebar-*` sono letti dai test di contrasto. Splash, `main.cjs` e doppio h1 della Guida restano alle domande aperte. **Completata dopo il revisore (20 dicembre 2026):** 13 due punti rimasti (apici singoli, toast d'errore, popup del Gantt) portati su `labelled`/`labelOnly`; nuovo `e2e/interface-text.spec.js` (tipografia francese, plurali fr/pl, ambito «Révision», X degli avvisi tradotta e con fuoco visibile); trovato e corretto il salvataggio delle Impostazioni nelle lingue diverse da italiano e inglese (validazione `it|en` nel backend).
- [x] **F.4 Prestazioni, peso e avvio.** Misure prima/dopo registrate: avvio a freddo (backend pronto, primo disegno), pesi dei chunk del renderer (oggi `index` 1,9 MB e `editor-vendor` 1 MB minificati), dimensione di AppImage/deb/rpm e del JAR; suddivisione del codice per rotta, caricamento differito degli editor e del calendario, avvio del backend (lazy init dove sicuro). Ricerca di un task per id per i collegamenti diretti (oggi una richiesta per progetto). Nessun test modificato. **Fatta (20 dicembre 2026, 04:30–06:10).** Dizionari a richiesta (lingua in uso + inglese; `i18nReady` prima del montaggio); `manualChunks` solo per React e componenti di base (la forma a oggetto portava React nel chunk dell'editor e gli helper Babel in quello del calendario, entrambi precaricati da `index.html`); pagine in `layout/pages.js` con `preloadPages()` dopo il primo disegno. JS richiesto prima del primo disegno: 3 322 729 → ~996 000 byte (gzip ~1 070 000 → ~305 000); chunk d'ingresso 1 918 858 → 415 431. Impostazioni senza spinner (modulo bloccato con `aria-busy` finché arrivano i dati). Collegamenti diretti ai task: `GET /api/users/{userId}/tasks/{taskId}/project`, una richiesta invece di una per progetto. Misure sulla build nativa (mediane di 3 avvii sotto heavy-guard, nice 10 e ionice idle, stessi passi sulla 0.2.26 e sulla 0.2.27): caricamento del renderer (DOMContentLoaded) 786 → 337 ms (341 nella build rifatta dopo il revisore); comparsa della finestra invariata (~18,2 s, quasi tutta avvio del backend); dalla finestra alla shell disegnata 1,30 → 1,44 s (+0,14 s: il precaricamento delle pagine occupa il thread mentre corre l'accesso; è il prezzo della correzione delle due gare con gli e2e esistenti). Pesi (build finale rifatta dopo il revisore): AppImage 266 724 256 → 266 735 294, deb 214 681 472 → 214 732 568, rpm 209 676 405 → 209 818 537 (invariati: il codice del renderer è lo stesso, cambia quando si carica). L'avvio del backend (~18 s sotto carico ridotto) è la leva vera e resta una proposta fuori da questo sprint. Avvio lazy del backend non applicato: con `lazy-initialization` gli errori di configurazione passerebbero dall'avvio alla prima richiesta, e Flyway, scheduler e listener d'avvio devono comunque partire subito. Test nuovi: `TaskLocationE2ETest`, `e2e/startup-weight.spec.js`.
- [x] **F.5 Pulizia del codice.** Passata anti-slop su tutto il repository: codice morto, import inutilizzati, duplicati, commenti ridondanti, helper ripetuti fra servizi; nessun cambiamento di comportamento. **Fatta (20 dicembre 2026, 04:35–05:55).** 6 import Java inutilizzati; `TransferValues` al posto di 9 copie private di `instant`/`date` in 5 classi; `shortDay` al posto di `formatDay` doppio; 137 chiavi i18n senza uso tolte dalle otto lingue (escluse le chiavi citate da backend e test e le famiglie per prefisso); commenti italiani o ridondanti nel frontend (7 file) e nel Java (53 file, subagente, verifica meccanica che il codice senza commenti sia identico). Nessun export o modulo frontend inutilizzato trovato. Coppie di helper piccoli in pacchetti diversi (`failJob`, `requireSecrets`, `blankToNull`) lasciate dove sono.
- [ ] **F.6 Electron con Node 22** (decisione del titolare del 13 dicembre 2026, insieme ad AssociaGo, alla fine della coda): aggiornamento di Electron, rebuild dei moduli nativi, certificazione completa e binari; da coordinare con la sessione di AssociaGo. **Sospesa (20 dicembre 2026):** l'ultimo Electron su Node 22 è il 39 (maggio 2026), già fuori supporto; le linee supportate (43–45) usano Node 24. Domanda al titolare nelle domande aperte di fine sprint (stesso major supportato nelle due app, per esempio 45.x); AssociaGo avvisata (oggi Electron 28, LibrePM 32): condivide la preferenza e ha posto la stessa domanda al titolare; nessuna approvazione.
- [x] **F.7 e2e del passaggio reale argv/second-instance di `main.cjs` sull'app impacchettata** (04D), nella certificazione nativa. **Fatta (20 dicembre 2026, 06:00).** `certification/sprint-20F/qa/librepm-final-deeplink-packaged.cjs` sul `main.cjs` impacchettato vero: link nella riga di comando al primo avvio (progetto aperto dopo l'accesso automatico), secondo avvio con link al task (esce con 0, la finestra apre il task), link fuori dall'elenco (esce con 0, finestra ferma, riga «Ignored» nel log). Provato sul pacchetto 0.2.26: superato; entra nella certificazione nativa della chiusura.
- [x] **F.8 Proporzioni a ogni dimensione della finestra** (richiesta del titolare del 20 dicembre 2026: «se la schermata si rimpicciolisce o si allarga, i font, i pulsanti e tutti gli elementi grafici siano armoniosamente e correttamente rappresentati»). **Fatta (20 dicembre 2026, 10:20–11:00):** misure di interfaccia in rem (token `--space-*`, `--radius-*`, testata, barra laterale e pannello destro; 130 dichiarazioni dei CSS, 114 stili inline dei componenti, blocco di stile dell'onboarding); bordi, anelli di fuoco e ombre restano in px. Dimensione di base `clamp(16px, 16px + (larghezza − 1440px) × 0,0018, 20px)`: fino a 1440 px l'interfaccia resta quella disegnata (contratto della shell di suite, test esistenti a 1280 e 1440 invariati), più larga cresce tutta insieme fino a 20 px (circa 3800 px); le finestre strette cambiano disposizione con le media query esistenti e non rimpiccioliscono il testo. Lo zoom delle Impostazioni nell'app desktop passa `--ui-zoom` perché la crescita parta dalla larghezza reale della finestra. Testo dei grafici Chart.js legato alla dimensione di base (`utils/chart-scale.js`, ridisegno al ridimensionamento). Testi inline da 0,6–0,7 rem (9,6–11,2 px) portati a 0,75 rem. Pannello destro: a 768 px e meno galleggiava sopra la pagina e partiva aperto, coprendone metà (visto negli screenshot a 390 px); ora parte chiuso, si chiude quando la finestra si stringe a quella misura e si riapre allargandola, salvo se l'ha chiuso la persona. Test nuovo: `e2e/fluid-scaling.spec.js` (proporzioni a 1280, 1440, 1920, 2560, 3840 px; niente scorrimento orizzontale e testo invariato a 1024, 800, 600, 390 px su Dashboard, Kanban, Calendario, Impostazioni; pannello destro alle finestre strette).
- [ ] **Note del revisore della chiusura dello Sprint 20 (non bloccanti).** N1 webhook verso un host con il punto finale (`hooks.example.com.`): `new SNIHostName` in `PinnedPost` lancia `IllegalArgumentException`, che esce da `Webhooks.deliverDue` e ferma la coda (e «Prova» risponde 500): togliere il punto finale o saltare la SNI, e trattare ogni eccezione di una consegna come irraggiungibile. N2 scadenza complessiva per la risposta del destinatario in `PinnedPost` (oggi 15 s per ogni lettura). N3 SBOM della CI con nome per piattaforma (`release-files/` oggi tiene solo quello di macOS). N4 tipografia francese: spazio non separabile prima di : ; ? « » nelle stringhe dell'interfaccia e in `labels_fr.properties`, in modo uniforme. N6 e2e leggero per l'uscita con Tab dagli editor di note, wiki e grafico, per il filtro dell'assegnatario e per l'etichetta del task che non si può aprire. N7 `applyAssets`: se la copia di ripiego lascia la sorgente, non mescolare vecchio e nuovo. N8 `wal_checkpoint(TRUNCATE)` anche nel ripristino del backup completo. N9 `version-bump.cjs` che rifiuta le opzioni sconosciute (oggi `--help` fa un bump). N10 `desktop/README.md` con `certify:sprint00` (usare `npm run certify`), import inutilizzato `ByteArrayResource` in `DatabaseTransferController`. N11 documentare che il backup salta i collegamenti simbolici negli allegati.
- [ ] Chiusura: revisione anti-slop, bump unico, CHANGELOG in inglese, certificazione completa, binari Linux, revisore indipendente; poi elenco delle domande aperte al titolare.

## 11. Backlog tecnico trasversale

### Rimandato alla chiusura dello Sprint 20 (in attesa di decisione del titolare)

Voci dello Sprint 20 non fatte perché chiedono una decisione del titolare; da ripresentare insieme alle altre domande aperte alla fine dello sprint finale di ottimizzazione.

- [ ] **D1 SQLCipher.** Database SQLite cifrato: driver nuovo (dipendenza runtime nuova), migrazione del database esistente, chiave nel portachiavi di sistema.
- [ ] **D2 Ruolo di amministrazione dell'istanza.** Serve a: impostazioni globali dei task (`PUT /api/workflow/transitions/{type}`, `/api/task-statuses`); record del workspace senza proprietario (programmi del portfolio, collaboratori esterni, approvazioni, `/api/rate-cards`, `/api/calendars`, `/api/teams`, `/api/templates`, profili di capacità e assenze, viste salvate condivise); `/api/db/export|import|export-encrypted|restore` con l'accesso attivo; interruttore della rete locale (il contratto INT2 dice «amministratore del workspace»).
- [ ] **D3 Canali di aggiornamento.** Dove sta il feed, se l'app controlla da sola, canali stabile/anteprima; oggi gli artefatti non si pubblicano.
- [ ] **Consegne fallite verso AssociaGo** che restano in Impostazioni › Suite invece di «Completa i dati» (scostamento concordato con AssociaGo, da confermare).
- [ ] **Foglio «Avvertenza» separato** negli export ODS/XLSX: oggi è un blocco in fondo al primo foglio, perché `ProjectReportsE2ETest` (test esistente) fissa l'elenco dei fogli; serve un'eccezione del titolare.
- [ ] **Versione finale comune con AssociaGo** (decisione dell'11 dicembre 2026), da concordare.

### Testing

- Creare factory fixture da schema.
- Testare ogni permission con almeno allow e deny.
- Testare import/export roundtrip per ogni entità persistente.
- Testare migration up/down quando possibile.

### Accessibilità

- Aggiungere test axe su schermate core.
- Garantire focus ring visibile.
- Non usare solo colore per stato.
- Supportare contrast mode.

### Performance

- Tabelle WorkItem fino a 10.000 righe devono restare utilizzabili con virtualizzazione.
- Search locale deve rispondere sotto 300 ms su dataset medio.
- Gantt deve virtualizzare righe e timeline.

### Sicurezza

- SQL parametrico sempre.
- Validazione Pydantic su input backend.
- Sanitizzazione Markdown/HTML.
- CSP stretta in Electron.
- Disabilitare Node integration nella renderer window salvo eccezione documentata.
- IPC whitelistata.

### Decisioni del titolare del 13 dicembre 2026 (riferite da AssociaGo, valide per la suite)

- [x] PDF con greco e cirillico (richiesta del titolare del 13 dicembre 2026, dentro la 0.2.19): `PdfFonts` registra Outfit 400/600 e Noto Sans 400/700 ridotto a latino, greco e cirillico (`fonts/NotoSans-*.ttf`, licenza `NotoSans-OFL.txt`) per il report di progetto e il verbale delle riunioni; prova `PdfAlphabetsE2ETest`.
- [ ] TODO — Aggiornamento Electron a una versione con Node 22, insieme ad AssociaGo, a fine coda degli sprint e prima del rilascio; da coordinare.
- [ ] TODO — Utenti nominativi e ruoli (dalla password agli utenti): sì, con tempi decisi dal titolare.
- [ ] TODO — Dati personali scaduti: conservazione 15 anni, poi anonimizzazione (non cancellazione); in Sprint 20 (privacy).
- [ ] TODO — `alien` in CI per costruire l'rpm: approvato.
- Archivio remoto: niente cloud OAuth (Google Drive, OneDrive, Dropbox, Box) né S3; restano WebDAV e cartella sincronizzata (punto 15 di «Suite remote storage v1» chiuso).
- Portoghese: stessa variante europea (pt-PT) nelle due app; LibrePM la usa già (ficheiro, utilizador, registo, definições).

## 12. Milestone di prodotto

| Milestone | Contenuto | Sprint |
|---|---|---|
| M0 Developer Preview | Shell, metamodel, workspace, project, WorkItem base | 0-4 |
| M1 Planning Alpha | RBAC, Gantt, boards, roadmap, calendar | 5-8 |
| M2 Governance Alpha | Time, costs, budget, grants, meetings | 9-12 |
| M3 Collaboration Alpha | Wiki, docs, notifications, search | 13-14 |
| M4 Integration Beta | Git, GitHub/GitLab, import/export, API | 15-16, 19 |
| M5 Executive Beta | Analytics, branch, reports, compliance hardening | 17-20 |
| M6 European Release Candidate | Packaging, accessibility, backup/restore, templates EU | 20-21 |

## 13. Errori da evitare

- Implementare board come entità separata dal WorkItem.
- Implementare budget senza collegamento a time/cost entries.
- Implementare grants come semplici note testuali.
- Implementare analytics per-persona invasive.
- Implementare integrazioni cloud come default.
- Implementare permission solo lato UI.
- Creare form hardcoded per ogni modulo ignorando il metamodel.
- Accumulare feature senza import/export.
- Rimandare accessibilità e privacy alla fine.

## 14. Regola finale per il team

Ogni sviluppatore deve poter rispondere a questa domanda prima di aprire una PR:

> Quale problema di governance di progetto sto risolvendo, quale dato sto creando, chi può vederlo, come viene esportato, come viene cancellato o redatto, e quale test prova che funziona?

Se la risposta non è chiara, la story non è pronta.
