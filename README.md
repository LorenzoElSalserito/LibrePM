# LibrePM
![LibrePM](desktop/src/assets/icon.png)
LibrePM is a desktop application for managing projects, tasks, planning, finances and grants. It uses a local SQLite database and can connect to an administrator-managed MariaDB deployment.

## Features

- Tasks, checklists, dependencies, tags and Markdown notes
- List, Kanban, timeline, Gantt, workload, calendar and planner views
- Work calendars, resource allocation, baselines, forecasts and variance tracking
- Budgets, funding sources, grant calls, submissions and reporting obligations
- Project charters, risks, OKRs, deliverables and dashboards
- Team roles, notifications, focus sessions and time tracking
- Import and export, evidence packs, change requests and scenario records
- Interface and user manual in Italian, English, German, Spanish, French, Dutch, Polish and Portuguese; light and dark themes

Some areas have limited test coverage.

## Architecture

### Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3, Hibernate / Spring Data JPA, SQLite (JDBC), Flyway, Gradle |
| Frontend | Electron, React, Bootstrap / Custom CSS |

### Design

Electron runs the React interface and starts the Java backend locally. A renderer configured with a remote API URL can use a shared backend instead.

Local data uses SQLite and Flyway migrations in `src/main/resources/db/migration`. MariaDB uses separate incremental migrations in `src/main/java/db/mariadb`.

## Installation

Download LibrePM from the [releases page](https://github.com/LorenzoElSalserito/LibrePM/releases). Packages are available for Windows (`.exe`), macOS (`.dmg`) and Linux (AppImage, `.deb`, `.rpm`).

The Windows and macOS packages are not digitally signed yet, so the first time you open them the operating system shows a warning about an unknown publisher:

- **Windows**: in **Windows protected your PC**, select **More info**, then **Run anyway**.
- **macOS**: drag LibrePM into **Applications** and open it. When macOS says it cannot verify the developer, close the message, open **System Settings › Privacy & Security**, select **Open Anyway** next to the message about LibrePM and confirm with your password. The `.dmg` is for Macs with Apple silicon (M1 or later); Intel Macs are not supported. If macOS says the app is damaged, run `xattr -cr /Applications/LibrePM.app` in Terminal and open it again.
- **Linux**: make the AppImage executable (`chmod +x librepm_v<version>.AppImage`), or install the package with `sudo apt install ./librepm_v<version>.deb`, `sudo dnf install ./librepm_v<version>.rpm` or `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm`. The `.rpm` downloaded here is not signed, and Fedora 45 and later refuse it: on those systems install LibrePM from the [signed package repository](https://lorenzoelsalserito.github.io/AppRelease/), which also delivers the updates of the `.deb` and `.rpm`.

You only need to do this once. To update, install the new version over the existing one: your data and settings are kept.

Each release also lists the software it contains in `librepm_v<version>.cdx.json`, a CycloneDX software bill of materials (Java libraries, desktop packages, Electron and the Java runtime). The same file is inside the installed app, in the `sbom` folder of its resources.

## Getting Started

### Prerequisites
- Java Development Kit (JDK) 21 or higher
- Node.js and npm

### Running the Backend

```bash
./gradlew bootRun
```

By default the application runs with the `desktop` profile, using a local SQLite database in the user's home directory.

### Building the Desktop App

```bash
cd desktop
npm install
npm run dist
```

This builds the backend JAR, the frontend, and packages everything into distributable
artifacts (Linux: AppImage, deb, rpm; Windows: NSIS installer; macOS: DMG).
Release artifacts use the `librepm_vX.Y.Z` naming scheme. `desktop/package.json`
is the version source of truth; the release pipeline synchronizes Gradle,
`package-lock.json`, changelog metadata, and Debian package metadata.

The packages include a Java runtime taken from the JDK in use. On Linux it must be a
portable build, such as Eclipse Temurin 21: the JDK of a distribution needs the
libraries of that distribution, and the build stops when it finds one.

On Linux the build checks the finished packages and needs `rpm`, `cpio`, `lintian`,
`appstream` and `desktop-file-utils`. Distributions shipping rpm 4.20 or newer
(Debian 13, Fedora 41+) are incompatible with the fpm version bundled in
electron-builder, so a system fpm >= 1.15 must be used:

```bash
USE_SYSTEM_FPM=true npm run dist        # with fpm >= 1.15 available in PATH
```

`npm run verify:packaging` fails early with an explicit message when this toolchain
requirement is not met.

### Development Mode

```bash
npm ci --prefix desktop
npm run dev
```

Run from the repository root or from `desktop`. The launcher builds the backend
JAR with Gradle, starts Vite on `127.0.0.1:5173`, then opens Electron. Electron
starts Java and waits for the backend before loading the interface. Closing
Electron or interrupting the launcher stops the development processes.

Development data and the Electron profile use `.librepm-dev/` in the repository,
separate from the packaged application's `~/.librepm`. Set `LIBREPM_DATA_PATH`
to use another directory. Backend code changes require restarting `npm run dev`;
Vite reloads renderer changes. The command needs JDK 21, desktop dependencies
and a graphical session. Electron arguments can be passed after `--`.

To manage Java separately, use the same `LIBREPM_DATA_PATH` for Java and Electron,
start `./gradlew bootRun` and `npm run dev:renderer` in separate terminals, then
run `LIBREPM_DEV_EXTERNAL_BACKEND=1 npm run dev:electron` from `desktop`.

### Development checks

`npm run check` runs lint for the desktop sources, Prettier and JavaScript type
checks for the declared bootstrap tools, and Node tests. The legacy React UI is
not fully type checked. `npm run certify` also builds and tests Java,
builds the renderer and runs the full E2E suite against an isolated backend.
The report must contain no skipped, failed or flaky tests. Linux verification
needs Chromium/Playwright and a display; Xvfb can provide the display.

`npm run dev:reset` moves only the repository's `.librepm-dev/` to a timestamped
backup. It refuses custom paths, symlinks and active development sessions or
backends. The next development start creates an empty database. Backups are
preserved. Session locks coordinate reset and launch.

The repository hook runs checks before a user commit. Enable it on another
checkout with `git config --local core.hooksPath .githooks`. It never stages,
commits or pushes files.

Ogni nuova versione richiede changelog, un solo incremento PATCH, build e
verifiche sulla versione finale. Gli script di build preservano la versione:
il bump è un passaggio esplicito. Procedura e prerequisiti nel
[README desktop](desktop/README.md#nuova-versione). Gli artefatti
restano locali; commit e push sono riservati all'utente.

## Configuration

The application is configured via `application.yml`:

- `librepm.data.path` — root directory for database and asset storage
- `librepm.assets.allowed-extensions` — whitelist of file types allowed for upload
- `spring.profiles.active` — execution mode (`desktop`, `web`, `production`)

The Linux end-to-end suite also requires `dbus-run-session` and
`gnome-keyring-daemon` (Debian/Ubuntu packages `dbus-x11` and `gnome-keyring`).
It tests password persistence in an isolated Secret Service session; it does not
use your personal keyring. The certification runner prepares Java fixtures with
`writeQaClasspath` and requires ports 8080, 4173 and 5173 to be free.

### External MariaDB

Desktop settings now provide **Database connection**: editable SQLite/MariaDB settings,
read-only connection testing, explicit initialization of an empty database and switching
with a local backend restart. **Configura database** in the startup window provides
recovery before sign-in. Switching preserves local SQLite and never copies its data.
Passwords stay in session memory unless the operating system offers protected encryption;
Linux `basic_text` storage is refused. Re-enter session-only credentials at the next startup.

The desktop renderer calls its local Java backend, which connects to MariaDB through JDBC.
For a separately hosted HTTPS API, configure the deployment environment instead; this
public deployment still requires the security gates in the runbook. Administrative
provisioning remains available:

```bash
SPRING_PROFILES_ACTIVE=mariadb \
LIBREPM_DB_URL='jdbc:mariadb://db.example.net:3306/librepm?sslMode=verify-full' \
LIBREPM_DB_USERNAME=librepm \
LIBREPM_DB_PASSWORD='replace-me' \
java -jar build/libs/LibrePM-0.2.2.jar --provision-mariadb
```

Provisioning builds a temporary SQLite schema from the versioned migrations and
converts it to MariaDB. To import an existing SQLite backup, set
`LIBREPM_REMOTE_MIGRATION_SOURCE` before provisioning. The target must be empty;
the source is not modified. The command exits without starting HTTP.

For subsequent starts, omit `--provision-mariadb` and keep the MariaDB profile
and database credentials configured. Flyway applies the separate MariaDB
migrations using `flyway_mariadb_schema_history`. Remote access requires TLS,
authentication and an explicit server bind address. Follow the
[deployment runbook](deploy/README.md) for credentials, CORS and release gates.

## License

Copyright (C) Lorenzo De Marco 2026 (Lorenzo DM)

This program is free software: you can redistribute it and/or modify it under the terms of the GNU Affero General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Affero General Public License for more details.

You should have received a copy of the GNU Affero General Public License along with this program. If not, see <https://www.gnu.org/licenses/>.

See the [LICENSE](LICENSE) file for details.

## UI, messaggistica e MariaDB

Messaggi di progetto disponibili dalla navigazione, con storico paginato e ruoli.
Per provisioning e distribuzione MariaDB consultare [runbook](deploy/README.md).

Test browser: avviare backend isolato su `127.0.0.1:8080`, poi eseguire da `desktop`
`npm run build` e `xvfb-run -a npm run test:e2e`. La suite crea dati di test: usare un percorso dati dedicato.
Richiede browser Playwright (`npx playwright install --with-deps chromium`) e Xvfb su Linux; `CHROMIUM_PATH` opzionale per Chromium di sistema. I test usano il renderer compilato, senza mock delle API.
