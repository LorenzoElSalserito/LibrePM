# MariaDB e multiutenza

Due configurazioni distinte:

- Desktop con DB condiviso: renderer → API loopback del proprio backend Java → MariaDB tramite JDBC. Impostazioni offre campi modificabili e prova read-only; Configura database all’avvio consente recupero prima dell’accesso. Credenziali digitate transitano su IPC ristretto, restano in memoria oppure cifrate dal portachiavi del sistema operativo. Il cambio non importa dati SQLite; inizializzazione di database vuoti e cambio con riavvio richiedono conferme separate. Limitare accesso MariaDB ai dispositivi autorizzati e verificare TLS.
- Servizio web: non disponibile in questa versione. Non c'è un accesso web; con `LIBREPM_AUTH_ENABLED=true` il backend rifiuta ogni richiesta alle API. Il provisioning qui sotto serve al database condiviso delle app desktop.

Il server deve consentire la verifica degli oggetti di schema prima dell’inizializzazione. Se `event_scheduler=DISABLED` impedisce lettura di `information_schema.EVENTS`, l’utenza amministrativa deve poter verificare `mysql.event`, altrimenti il controllo rifiuta l’inizializzazione. Nessun fallback che ignori oggetti esistenti.

## Provisioning esplicito

1. Creare database MariaDB vuoto e utenza amministrativa temporanea. Configurare CA/certificato e credenziali nelle variabili di `mariadb.env.example`. L'esempio non è una configurazione pronta per la produzione.
2. Eseguire `./gradlew bootJar`. Caricare le variabili tramite secret manager o servizio di sistema.
3. Eseguire `java -jar build/libs/LibrePM-0.2.2.jar --provision-mariadb`. Il comando costruisce uno schema SQLite temporaneo dalle migrazioni versionate e lo converte con indici, vincoli e dati iniziali. Non avvia HTTP. Rifiuta qualsiasi database destinazione non vuoto.
4. Per importare dati esistenti, impostare `LIBREPM_REMOTE_MIGRATION_SOURCE` sul backup SQLite aggiornato alla stessa versione, prima del comando. Il database sorgente non viene sostituito. Eseguire prima backup coerente con applicazione arrestata.
5. Sostituire utenza amministrativa con utenza applicativa a privilegi minimi; avviare normalmente il jar con `SPRING_PROFILES_ACTIVE=mariadb`.

`LIBREPM_DB_URL` permette parametri TLS completi. Il valore di default verifica certificato e hostname. Per MariaDB di test esclusivamente locale è possibile usare `sslMode=disable` esplicitamente.

## Repository di codice e webhook

- `LIBREPM_SECRET_KEY`: chiave dell'installazione per cifrare token di accesso e segreti dei webhook (AES-256-GCM), 32 byte in Base64, per esempio `openssl rand -base64 32`. Conservarla fuori dal database e insieme ai backup: senza la stessa chiave token e segreti salvati non si aprono più e vanno reinseriti o rigenerati. Senza chiave i repository funzionano, ma token e webhook non si possono salvare. Nell'app desktop la chiave è creata e custodita dal portachiavi del sistema.
- `LIBREPM_GIT_ROOTS`: elenco, separato da virgole, delle cartelle del server sotto cui si possono collegare repository Git locali. Vuoto, nessuna cartella locale è collegabile quando l'autenticazione è attiva. Le cartelle sono lette con il comando `git` del server, in sola lettura e senza rete.
- `LIBREPM_GITLAB_HOSTS`: elenco, separato da virgole, dei nomi host delle istanze GitLab che il server può contattare oltre a `gitlab.com` (per esempio `git.example.org`). Con l'autenticazione attiva un repository GitLab su un altro host è rifiutato, così chi modifica un progetto non può far chiamare al server indirizzi della rete interna.
- I webhook arrivano su `/api/webhooks/github/{id}` e `/api/webhooks/gitlab/{id}`, fuori dalla sessione utente: GitHub deve firmare il corpo con il segreto (`X-Hub-Signature-256`), GitLab deve inviarlo in `X-Gitlab-Token`; le chiamate senza firma valida sono rifiutate. Esporli soltanto tramite il proxy HTTPS.

## Limiti e gate di rilascio

- Migrazione iniziale verificata contro MariaDB reale dalla suite Java. Aggiornamenti incrementali usano `db/mariadb` e cronologia separata `flyway_mariadb_schema_history`; V1 aggiunge messaggi anche a database precedenti. Le modifiche future richiedono migrazioni in entrambe le famiglie. Non eseguire nuovamente provisioning.
- Messaggi: feed di 50 elementi, storico paginato, polling ogni 10 secondi, testo semplice di massimo 4000 caratteri. EDITOR/ADMIN/OWNER possono scrivere; VIEWER legge; estranei rifiutati. Nessuna promessa di WebSocket, consegna garantita, allegati o letture confermate.
- Selezione profili desktop non equivale ad autenticazione remota: non esporre il backend fuori dal computer.
- Il profilo MariaDB mantiene bind loopback di default. Abilitare accesso remoto solo dopo test identità, permessi, CSRF, CORS, backup/ripristino e TLS.
- Backup MariaDB e archivio allegati devono essere coordinati; verificare ripristino su ambiente separato.
