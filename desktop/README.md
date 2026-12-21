# LibrePM desktop

Renderer React/Vite e applicazione Electron. Backend Java 21/Spring Boot nella root del repository.

## Sviluppo

Installare dipendenze con `npm ci` in questa directory, poi eseguire `npm run dev`. Lo stesso comando funziona dalla root dopo `npm ci --prefix desktop`.

Il launcher compila il JAR backend, avvia Vite su `127.0.0.1:5173` e apre Electron. Electron avvia Java di sistema, legge la porta pubblicata dal backend e verifica `/api/health`. Alla chiusura dell'applicazione o del launcher vengono arrestati i processi di sviluppo.

Dati e profilo Electron usano `.librepm-dev/` nella root; `LIBREPM_DATA_PATH` permette un percorso diverso. Vite ricarica le modifiche al renderer; per modifiche Java riavviare il comando. Gli argomenti dopo `npm run dev --` vengono passati a Electron.

Per avviare Java separatamente, usare `LIBREPM_DEV_EXTERNAL_BACKEND=1 npm run dev:electron` con Vite e backend già attivi e lo stesso `LIBREPM_DATA_PATH` configurato per entrambi. Questa modalità richiede riavvio manuale di Java dopo un'importazione database.

## Verifiche e distribuzione

- `npm test`: controlli release e packaging.
- `npm run build`: renderer di produzione.
- `npm run test:e2e`: Chromium ed Electron; richiede backend isolato su `127.0.0.1:8080`, renderer compilato e display per Electron. Le prove MariaDB preparano un server reale isolato e usano anche porta 5173. Prima dell’esecuzione diretta preparare fixture/classpath con `./gradlew writeQaClasspath` dalla root; il certificatore lo fa automaticamente. Su Linux servono D-Bus e `gnome-keyring-daemon` per la verifica del portachiavi reale (`dbus-x11` e `gnome-keyring` su Debian/Ubuntu). La prova usa una sessione e directory temporanee, senza accedere al portachiavi personale.
- `npm run lint`: intero desktop con soglia zero warning.
- `npm run check`: lint, formato/typecheck nel perimetro bootstrap e test Node.
- `npm run certify`: qualità, Java, build e intera regressione E2E con report senza skip o flaky; evidenze separate per ogni certificazione.
- `npm run dev:reset`: conserva `.librepm-dev` in backup e prepara il prossimo avvio vuoto; rifiuta percorsi personalizzati e sessioni attive.

Il controllo tipi copre gli script bootstrap e il classificatore dello stato archivio elencati in `tsconfig.tools.json`; non certifica staticamente l'intera UI React legacy. L'hook `.githooks/pre-commit` esegue soltanto `npm run check`.

## Nuova versione

Una nuova versione si prepara dopo regressione completa ed E2E delle funzionalità nuove, e si chiude con la build della versione finale. Aggiornare `../CHANGELOG.md` sotto `Unreleased`, poi eseguire una sola volta `npm run version:bump` per avanzare la PATCH (`0.2.0` → `0.2.1`). Il comando allinea package, lock, backend e cronologia release. Build e verifiche finali devono usare questa versione.

Gli script di distribuzione verificano e sincronizzano la versione con `--no-bump`: ripetere una build non incrementa la PATCH. Il bump resta un comando esplicito, eseguito una sola volta per versione. Esempio Linux:

```bash
LIBREPM_NO_BUMP=1 USE_SYSTEM_FPM=true npm run build:linux -- --publish never
```

I target Linux sono AppImage, DEB e RPM; Snap è rimosso. Il target RPM richiede `rpm` e, con RPM >= 4.20, `fpm` di sistema >= 1.15 nel `PATH`; la finalizzazione DEB richiede `fakeroot`. Per ripetere le verifiche dalla root: `npm run certify`. Gli artefatti rimangono locali; commit e push sono riservati all'utente.

Prerequisiti, packaging e configurazione condivisa sono nel [README principale](../README.md).


Il controllo `npm run check` include il confronto SHA256 del modello privacy ODT e la rigenerazione tramite lo script Python standard della suite; per questa verifica serve anche Python 3. Python non è richiesto all’applicazione distribuita né al comando `npm run dev`.
