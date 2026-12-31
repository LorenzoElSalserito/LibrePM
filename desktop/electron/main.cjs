/**
 * LibrePM Electron Main Process
 *
 * @author Lorenzo DM
 * @since 0.2.0
 * @updated 0.6.2 - Added Splash Screen & Custom Logo
 */

const { app, BrowserWindow, ipcMain, dialog, shell, Menu, Notification, safeStorage, screen } = require("electron");
const path = require("path");
const fs = require("fs");
const http = require("http");
const os = require("os");
const { spawn, spawnSync } = require("child_process");
const { createDataTransfer } = require("./data-transfer.cjs");
const { createDatabaseConnection } = require("./database-connection.cjs");
const recovery = require("./startup-recovery.cjs");
const { installFileLogging } = require("./log-file.cjs");
const { initialWindowSize } = require("./window-size.cjs");
const { saveBeforeClose } = require("./close-guard.cjs");
const { SCHEME, parseDeepLink, findDeepLink } = require("./deep-link.cjs");
const { locatePeer, launchPeer, readRegistry } = require("./suite-peer.cjs");
const { assistantLaunch, ownAppImage, refreshMcpServer } = require("./mcp-launch.cjs");
const { writeDiscovery, removeDiscovery, readDiscovery } = require("./suite-discovery.cjs");
const { registerRemoteStorage } = require("./remote-storage.cjs");
const { installationSecretKey } = require("./secret-key.cjs");

const isDev = process.env.NODE_ENV === "development" || !app.isPackaged;

// Hardware acceleration is always off, as in AssociaGo: the interface needs no GPU, and GPU/ANGLE
// drivers have frozen shared machines. Must run before the app is ready.
app.disableHardwareAcceleration();
app.commandLine.appendSwitch("disable-gpu");

const BACKEND_DEFAULT_PORT = 8080;
const BUG_REPORT_RECIPIENT = "commercial.lorenzodm@gmail.com";
const LOG_BUFFER_LIMIT = 200;
const LOG_TEXT_LIMIT = 12000;

let mainWindow = null;
let splashWindow = null;

// Suite deep links (librepm://open/<type>/<id>). The installed app runs once: a second launch, or a link opened
// while LibrePM runs, reaches the open window. The link waits here until the signed-in shell takes it, so the
// sign-in always comes first. Development runs register nothing, so they never take over the installed app.
let pendingDeepLink = null;
function receiveDeepLink(raw) {
    if (!raw) return;
    const link = parseDeepLink(raw);
    if (!link) {
        console.warn("[DeepLink] Ignored a link outside the allowed list");
        return;
    }
    console.log(`[DeepLink] ${link.type}`);
    pendingDeepLink = link;
    if (mainWindow && !mainWindow.isDestroyed()) {
        try { mainWindow.webContents.send("app:deep-link"); } catch { /* The window may be closing. */ }
        hardFocus(mainWindow, "deep-link", true);
    }
}
if (app.isPackaged) {
    if (!app.requestSingleInstanceLock()) app.exit(0);
    app.on("second-instance", (_event, argv) => {
        receiveDeepLink(findDeepLink(argv));
        if (mainWindow && !mainWindow.isDestroyed()) hardFocus(mainWindow, "second-instance", true);
    });
    app.setAsDefaultProtocolClient(SCHEME);
}
app.on("open-url", (event, url) => { event.preventDefault(); receiveDeepLink(url); });
receiveDeepLink(findDeepLink(process.argv));
// Only the application's own main frame may take links or open the other app.
function fromMainFrame(event) {
    return event.sender === mainWindow?.webContents && event.senderFrame === mainWindow?.webContents.mainFrame
        && trustedRenderer(event.senderFrame.url);
}
ipcMain.handle("deep-link:take", (event) => {
    if (!fromMainFrame(event)) return null;
    const link = pendingDeepLink;
    pendingDeepLink = null;
    return link;
});
// The rail offers "Open AssociaGo" only when AssociaGo is installed, so people who use one app never see the other.
// The rail asks again whenever the window gets focus; the answer is kept for half a minute.
let peerLookup = { at: 0, found: null };
function findPeer() {
    if (Date.now() - peerLookup.at < 30_000) return peerLookup.found;
    const found = locatePeer({
        platform: process.platform,
        env: process.env,
        home: os.homedir(),
        registry: (key, value) => readRegistry(spawnSync, key, value),
        fs: { exists: (file) => fs.existsSync(file), readdir: (dir) => fs.readdirSync(dir), readFile: (file) => fs.readFileSync(file, "utf8") },
    });
    peerLookup = { at: Date.now(), found };
    return found;
}
ipcMain.handle("suite:peer-installed", (event) => fromMainFrame(event) && findPeer() !== null);
// How an AI assistant starts the MCP server of the local API (Settings › Local API); LibrePM never starts it itself.
ipcMain.handle("mcp:launch", (event) => {
    if (!fromMainFrame(event)) return null;
    try {
        return assistantLaunch({ userData: app.getPath("userData"), dataPath: getLibrePMHome(), execPath: process.execPath, appImage: ownAppImage(process), source: __dirname, fs });
    } catch (error) {
        console.warn("[MCP] Could not prepare the server files:", error?.message);
        return null;
    }
});
// The address AssociaGo published on this computer, when it runs: only loopback addresses are read.
ipcMain.handle("suite:discover-peer", (event) => (fromMainFrame(event) ? readDiscovery(app.getPath("appData"), "associago") : null));
ipcMain.handle("suite:open-peer", async (event) => {
    if (!fromMainFrame(event)) return false;
    try { return await launchPeer(findPeer(), { shell, spawn }); } catch (error) {
        console.warn("[Suite] Could not open AssociaGo:", error?.message);
        return false;
    }
});
let backendPort = BACKEND_DEFAULT_PORT;
let backendProcess = null;
let latestStartupFailure = null;
let startupFailureUserMessage = null;
let databaseManager = null;
let startupTask = null;
let startupGeneration = 0;
let databaseSetupRequested = false;
const databaseChildren = new Set();
const rendererLogBuffer = [];
const backendLogBuffer = [];
const mainLogBuffer = [];

// =========================================================
// Focus Broker v2.1 (Conservative + webContents key focus)
// =========================================================
let _lastFocusReqAt = 0;
let _hardFocusCount = 0;

function hardFocus(win, reason = 'unknown', force = false) {
    if (!win || win.isDestroyed()) return false;

    const focusId = ++_hardFocusCount;

    try {
        if (!force && win.isFocused()) {
            console.log(`[Main] hardFocus #${focusId} SKIPPED (already focused) reason: ${reason}`);
            return true;
        }

        if (win.isMinimized()) {
            win.restore();
        }

        if (!win.isVisible()) {
            win.show();
        }

        if (process.platform === 'darwin') {
            try { app.focus({ steal: true }); } catch { /* Platform may reject a window focus request. */ }
        }

        win.setFocusable(true);
        try { win.moveTop(); } catch { /* Platform may reject a window focus request. */ }
        win.focus();

        console.log(`[Main] hardFocus #${focusId} EXECUTED reason: ${reason}`);

        setTimeout(() => {
            if (!win || win.isDestroyed()) return;
            if (win.isFocused()) return;

            console.log(`[Main] hardFocus #${focusId} FALLBACK (window still not focused)`);

            const wasAOT = win.isAlwaysOnTop();
            win.setAlwaysOnTop(true, 'screen-saver');
            win.show();
            try { win.moveTop(); } catch { /* Platform may reject a window focus request. */ }
            win.focus();

            setTimeout(() => {
                if (!win.isDestroyed()) win.setAlwaysOnTop(wasAOT);
            }, 120);
        }, 50);

        return true;
    } catch (e) {
        console.warn(`[Main] hardFocus #${focusId} FAILED:`, e);
        return false;
    }
}

function throttledHardFocus(win, reason, force = false) {
    const now = Date.now();
    if (now - _lastFocusReqAt < 300) {
        console.log(`[Main] hardFocus THROTTLED (too soon) reason: ${reason}`);
        return;
    }
    _lastFocusReqAt = now;
    hardFocus(win, reason, force);
}

// ----------------------------
// Utility Functions
// ----------------------------

function trimLogBuffer(buffer) {
    while (buffer.length > LOG_BUFFER_LIMIT) {
        buffer.shift();
    }
}

function appendLog(buffer, level, message) {
    buffer.push(`[${new Date().toISOString()}] [${level}] ${message}`);
    trimLogBuffer(buffer);
}

function serializeLogPart(part) {
    if (typeof part === "string") return part;
    try {
        return JSON.stringify(part);
    } catch (_) {
        return String(part);
    }
}

function truncateText(text, maxLength = LOG_TEXT_LIMIT) {
    if (text.length <= maxLength) return text;
    return `${text.slice(text.length - maxLength)}\n[truncated]`;
}

function getLogSection(title, buffer) {
    const content = buffer.length ? buffer.join("\n") : "No logs captured.";
    return `=== ${title} ===\n${truncateText(content)}`;
}

function openBugReportEmail(source = "general") {
    const subject = `[LibrePM] Bug Report (${source})`;
    const body = [
        "Please describe the issue here.",
        "",
        `Source: ${source}`,
        `App version: ${app.getVersion()}`,
        `Platform: ${process.platform}`,
        `Arch: ${process.arch}`,
        `Electron: ${process.versions.electron}`,
        `Chrome: ${process.versions.chrome}`,
        `Node: ${process.versions.node}`,
        latestStartupFailure ? `Startup failure: ${latestStartupFailure}` : "Startup failure: none recorded",
        "",
        getLogSection("MAIN LOGS", mainLogBuffer),
        "",
        getLogSection("FRONTEND LOGS", rendererLogBuffer),
        "",
        getLogSection("BACKEND LOGS", backendLogBuffer)
    ].join("\n");

    const url = `mailto:${BUG_REPORT_RECIPIENT}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
    return shell.openExternal(url);
}

// ----------------------------
// Backend Management (Spawn & Port Reading)
// ----------------------------

function getLibrePMHome() {
    const configured = process.env.LIBREPM_DATA_PATH?.trim();
    if (configured) return path.resolve(configured);
    return isDev
        ? path.resolve(__dirname, "..", "..", ".librepm-dev")
        : path.join(os.homedir(), ".librepm");
}

function getBackendPortFile() {
    return path.join(getLibrePMHome(), "config", "backend.port");
}

function tryParseBackendPort(content) {
    const s = (content ?? "").trim();
    if (!s) return null;

    if (s.startsWith("{")) {
        try {
            const obj = JSON.parse(s);
            const p = Number(obj?.port);
            if (Number.isInteger(p) && p > 0 && p < 65536) return p;
        } catch (_) {
            // ignore
        }
    }

    const p = Number(s);
    if (Number.isInteger(p) && p > 0 && p < 65536) return p;

    return null;
}

function waitForBackendPort(retries = 120, delay = 1000, isRunning = () => true) {
    return new Promise((resolve) => {
        const portFile = getBackendPortFile();
        let attempts = 0;

        const check = () => {
            if (!isRunning()) {
                resolve(null);
                return;
            }
            attempts++;
            try {
                if (fs.existsSync(portFile)) {
                    const content = fs.readFileSync(portFile, "utf-8");
                    const port = tryParseBackendPort(content);
                    if (port) {
                        console.log(`[Main] Backend port found: ${port} (attempt ${attempts})`);
                        resolve(port);
                        return;
                    }
                }
            } catch (e) {
                console.warn(`[Main] Error reading port file: ${e.message}`);
            }

            if (attempts >= retries) {
                console.error("[Main] Timeout waiting for backend port.");
                resolve(null);
            } else {
                setTimeout(check, delay);
            }
        };

        check();
    });
}

function getBundledJavaExecutable() {
    const jrePath = path.join(process.resourcesPath, "jre");
    const javaBin = process.platform === "win32" ? "bin/java.exe" : "bin/java";
    const bundledJava = path.join(jrePath, javaBin);

    if (fs.existsSync(bundledJava)) {
        return bundledJava;
    }

    return null;
}

function getSystemJavaExecutable() {
    return process.platform === "win32" ? "java.exe" : "java";
}

function looksLikeNativeJavaRuntimeFailure(text) {
    if (!text) return false;
    return /GLIBC_[0-9.]+['"]?\s+not found/i.test(text)
        || /error while loading shared libraries/i.test(text)
        || /No such file or directory/i.test(text)
        || /Exec format error/i.test(text)
        || /cannot execute/i.test(text)
        || /failed to start/i.test(text);
}

function summarizeRuntimeFailure(result) {
    const details = (result?.output || result?.error?.message || "").trim();
    if (/GLIBC_[0-9.]+['"]?\s+not found/i.test(details)) {
        return "Il runtime Java incluso non e' compatibile con questa versione di Linux.";
    }
    if (result?.error?.code === "ENOENT") {
        return result?.source === "system"
            ? "Java di sistema non trovato nel PATH."
            : "Runtime Java incluso non trovato nel pacchetto.";
    }
    if (/error while loading shared libraries/i.test(details)) {
        return "Il runtime Java non riesce a caricare le librerie di sistema richieste.";
    }
    return "Il backend Java non e' riuscito ad avviarsi.";
}

function buildStartupFailureUserMessage(details = {}) {
    const bundledFailed = details.bundledFailed;
    const systemTried = details.systemTried;
    const systemFailed = details.systemFailed;
    const bundledSummary = details.bundledResult ? summarizeRuntimeFailure(details.bundledResult) : null;
    const systemSummary = details.systemResult ? summarizeRuntimeFailure(details.systemResult) : null;

    if (bundledFailed && systemTried && systemFailed) {
        return `${bundledSummary || "Il runtime integrato non e' partito."} Ho provato anche con Java di sistema, ma non e' disponibile o non e' compatibile. Installa Java 21 oppure usa un pacchetto LibrePM compatibile con la tua distribuzione.`;
    }

    if (bundledFailed && systemTried && !systemFailed) {
        return `${bundledSummary || "Il runtime integrato non e' partito."} LibrePM sta usando Java di sistema come workaround.`;
    }

    if (bundledFailed) {
        return bundledSummary || "Il runtime Java incluso non e' riuscito a partire.";
    }

    return systemSummary || "Il backend non e' riuscito a partire.";
}

function getBackendJar() {
    if (isDev) {
        if (process.env.LIBREPM_DEV_BACKEND_JAR) {
            const explicitJar = path.resolve(process.env.LIBREPM_DEV_BACKEND_JAR);
            return fs.existsSync(explicitJar) ? explicitJar : null;
        }
        const { version } = require("../package.json");
        const jar = path.resolve(__dirname, "..", "..", "build", "libs", `LibrePM-${version}.jar`);
        return fs.existsSync(jar) ? jar : null;
    }

    // In production, look for bundled JAR
    // We configured electron-builder to put backend-libs in resources
    const libPath = path.join(process.resourcesPath, "backend-libs");
    
    if (!fs.existsSync(libPath)) {
        console.error("[Main] Backend libs directory not found:", libPath);
        return null;
    }

    const canonicalJarPath = path.join(libPath, "backend.jar");
    if (fs.existsSync(canonicalJarPath)) {
        return canonicalJarPath;
    }

    console.error("[Main] Canonical backend JAR not found:", canonicalJarPath);
    return null;
}

function trustedRenderer(value) {
    try {
        const url = new URL(value);
        if (isDev) return url.origin === "http://127.0.0.1:5173" && ["/", "/index.html"].includes(url.pathname);
        return url.protocol === "file:" && path.resolve(require("node:url").fileURLToPath(url)) === path.resolve(__dirname, "..", "dist", "index.html");
    } catch { return false; }
}

function loadRenderer(window, databaseSetup) {
    if (isDev) window.loadURL(`http://127.0.0.1:5173/${databaseSetup ? "?databaseSettings=1" : ""}`);
    else window.loadFile(path.join(__dirname, "..", "dist", "index.html"), { query: databaseSetup ? { databaseSettings: "1" } : {} });
}

function beginStartup(isRetry) {
    if (startupTask) return startupTask;
    const task = attemptStartup(isRetry).finally(() => { if (startupTask === task) startupTask = null; });
    startupTask = task;
    return task;
}

function runDatabaseTool(java, jar, flag, environment) {
    return new Promise((resolve) => {
        let output = "";
        let timedOut = false;
        let finished = false;
        let escalation;
        const child = spawn(java, [`-Dlibrepm.data.path=${getLibrePMHome()}`, "-jar", jar, flag], {
            cwd: path.dirname(jar), env: environment, stdio: ["ignore", "pipe", "pipe"], shell: false,
        });
        databaseChildren.add(child);
        const finish = (result) => {
            if (finished) return;
            finished = true;
            clearTimeout(timer);
            clearTimeout(escalation);
            databaseChildren.delete(child);
            resolve(result);
        };
        const timer = setTimeout(() => {
            timedOut = true;
            child.kill();
            escalation = setTimeout(() => child.kill("SIGKILL"), 2000);
        }, flag === "--provision-mariadb" ? 180000 : 20000);
        const collect = (data) => { output = (output + String(data)).slice(-64000); };
        child.stdout.on("data", collect);
        child.stderr.on("data", collect);
        child.once("error", () => finish({ ok: false, code: "DB_RUNTIME_UNAVAILABLE", nativeFailure: true }));
        child.once("close", (code) => {
            if (timedOut) return finish({ ok: false, code: "DB_TIMEOUT" });
            const line = output.split(/\r?\n/).findLast(value => value.startsWith("LIBREPM_DATABASE_RESULT="));
            if (code === 0 && line) {
                try { return finish(JSON.parse(line.slice("LIBREPM_DATABASE_RESULT=".length))); }
                catch { return finish({ ok: false, code: "DB_CONNECTION_FAILED" }); }
            }
            if (code === 0 && flag === "--provision-mariadb") return finish({ ok: true });
            finish({ ok: false, code: "DB_CONNECTION_FAILED", nativeFailure: looksLikeNativeJavaRuntimeFailure(output) });
        });
    });
}

async function executeDatabaseTool(flag, environment) {
    const jar = getBackendJar();
    if (!jar) return { ok: false, code: "DB_RUNTIME_UNAVAILABLE" };
    const choices = isDev ? [getSystemJavaExecutable()] : [...new Set([getBundledJavaExecutable(), getSystemJavaExecutable()].filter(Boolean))];
    for (const java of choices) {
        const result = await runDatabaseTool(java, jar, flag, environment);
        if (!result.nativeFailure) return result;
    }
    return { ok: false, code: "DB_RUNTIME_UNAVAILABLE" };
}

async function restartForDatabase(environment) {
    if (isDev && process.env.LIBREPM_DEV_EXTERNAL_BACKEND === "1") throw Object.assign(new Error("DB_EXTERNALLY_MANAGED"), { code: "DB_EXTERNALLY_MANAGED" });
    startupGeneration++;
    const pending = startupTask;
    await stopBackendAndWait(10000);
    if (pending) await pending;
    backendPort = 0;
    await startBackend(environment);
    const child = backendProcess;
    const owned = () => {
        if (!child || child.exitCode !== null || child.signalCode !== null) return false;
        try {
            const connection = JSON.parse(fs.readFileSync(getBackendPortFile(), "utf8"));
            return connection.pid === child.pid && connection.port === backendPort;
        } catch { return false; }
    };
    if (!owned() || !await waitForBackendReady(backendPort, 60, 500, owned)) {
        await stopBackendAndWait(10000);
        throw Object.assign(new Error("DB_RESTART_FAILED"), { code: "DB_RESTART_FAILED" });
    }
    databaseSetupRequested = false;
}

function getDatabaseManager() {
    if (!app.isReady()) throw new Error("DB_NOT_READY");
    if (!databaseManager) databaseManager = createDatabaseConnection({ directory: getLibrePMHome(), storage: safeStorage,
        execute: executeDatabaseTool, restart: restartForDatabase, confirm: confirmDatabaseChange });
    return databaseManager;
}

async function confirmDatabaseChange(operation, configuration, language) {
    if (!mainWindow || mainWindow.isDestroyed()) return false;
    const english = language === "en";
    const initialize = operation === "initialize";
    const target = configuration.engine === "sqlite" ? "SQLite" : `${configuration.host}:${configuration.port}/${configuration.database}`;
    const result = await dialog.showMessageBox(mainWindow, {
        type: "question", defaultId: 1, cancelId: 1,
        title: english ? "Database configuration" : "Configurazione database",
        message: initialize ? (english ? "Initialize this empty database?" : "Inizializzare questo database vuoto?")
            : (english ? "Apply the connection and restart the local backend?" : "Applicare la connessione e riavviare il backend locale?"),
        detail: `${target}\n${initialize
            ? (english ? "Creates the LibrePM schema. No local data is copied. Initialization remains even if activation fails." : "Crea lo schema LibrePM. Nessun dato locale viene copiato. L’inizializzazione rimane anche se l’attivazione non riesce.")
            : (english ? "Existing databases are preserved. You will sign in to the selected database again." : "Gli archivi esistenti vengono conservati. Dovrai accedere nuovamente al database selezionato.")}`,
        buttons: english ? [initialize ? "Initialize" : "Apply", "Cancel"] : [initialize ? "Inizializza" : "Applica", "Annulla"],
    });
    return result.response === 0;
}

// Interface zoom, an accessibility setting: closed list of factors, main frame only.
const ZOOM_LEVELS = [25, 50, 75, 100, 125, 150, 200];
ipcMain.handle("ui:set-zoom", (event, percent) => {
    if (event.sender !== mainWindow?.webContents || event.senderFrame !== mainWindow?.webContents.mainFrame || !trustedRenderer(event.senderFrame.url))
        throw new Error("Zoom is restricted to the application main frame");
    if (!ZOOM_LEVELS.includes(percent)) throw new Error("Unsupported zoom level");
    event.sender.setZoomFactor(percent / 100);
    return percent;
});

for (const [channel, method] of Object.entries({ "database:read": "read", "database:test": "test", "database:initialize": "initialize", "database:apply": "apply" })) {
    ipcMain.handle(channel, async (event, input) => {
        if (event.sender !== mainWindow?.webContents || event.senderFrame !== mainWindow?.webContents.mainFrame || !trustedRenderer(event.senderFrame.url))
            throw new Error("Database configuration is restricted to the application main frame");
        try {
            if (method === "read") return { ok: true, configuration: { ...getDatabaseManager().read(), managed: !(isDev && process.env.LIBREPM_DEV_EXTERNAL_BACKEND === "1") } };
            if (isDev && process.env.LIBREPM_DEV_EXTERNAL_BACKEND === "1") return { ok: false, code: "DB_EXTERNALLY_MANAGED" };
            return await getDatabaseManager()[method](input);
        } catch (error) { return { ok: false, code: /^DB_[A-Z_]+$/.test(error.code || "") ? error.code : "DB_OPERATION_FAILED", backendRestarted: error.backendRestarted === true }; }
    });
}

// Remote copies of documents (suite contract "Suite remote storage v1"), main frame only like the database settings.
registerRemoteStorage({ ipcMain, dialog, safeStorage, directory: () => getLibrePMHome(), window: () => mainWindow, trusted: fromMainFrame });

app.on("before-quit", () => { for (const child of databaseChildren) child.kill(); });

async function startBackend(environmentOverride) {
    if (isDev && process.env.LIBREPM_DEV_EXTERNAL_BACKEND === "1") {
        return waitForBackendPort(120, 500).then(port => {
            if (!port) throw new Error("Backend esterno non trovato: controllare LIBREPM_DATA_PATH e avviare Java.");
            backendPort = port;
        });
    }

    let environment;
    try { environment = environmentOverride || getDatabaseManager().runtimeEnvironment(); }
    catch (error) {
        startupFailureUserMessage = "Configurazione database non disponibile. Apri Configura database per correggere parametri o password.";
        throw error;
    }
    environment = withSecretKey(environment);
    const jarPath = getBackendJar();
    if (!jarPath) {
        console.error("[Main] Cannot start backend: JAR not found.");
        startupFailureUserMessage = isDev
            ? "Backend di sviluppo assente. Eseguire npm run dev per compilarlo."
            : "LibrePM non trova il backend incluso nel pacchetto.";
        return Promise.reject(new Error("Bundled backend JAR not found."));
    }

    if (isDev) {
        return tryStartBackendWithJava(getSystemJavaExecutable(), "development", jarPath, environment).then(result => {
            if (!result.ok) throw new Error(result.error?.message || result.output || "Backend di sviluppo non avviato.");
        });
    }

    const bundledJava = getBundledJavaExecutable();
    const systemJava = getSystemJavaExecutable();
    const startupDetails = {
        bundledFailed: false,
        systemTried: false,
        systemFailed: false,
        bundledResult: null,
        systemResult: null
    };

    return (async () => {
        if (bundledJava) {
            startupDetails.bundledResult = await tryStartBackendWithJava(bundledJava, "bundled", jarPath, environment);
            if (startupDetails.bundledResult.ok) {
                if (startupDetails.bundledResult.port == null) {
                    console.warn("[Main] Bundled Java started but backend port was not found yet.");
                }
                return;
            }

            startupDetails.bundledFailed = true;
            appendLog(mainLogBuffer, "startup-warning", `Bundled Java failed: ${startupDetails.bundledResult.output || startupDetails.bundledResult.error?.message || startupDetails.bundledResult.code || "unknown error"}`);
            console.warn("[Main] Bundled Java failed to start backend.");

            if (!looksLikeNativeJavaRuntimeFailure(startupDetails.bundledResult.output || startupDetails.bundledResult.error?.message || "")) {
                startupFailureUserMessage = buildStartupFailureUserMessage(startupDetails);
                throw new Error(startupDetails.bundledResult.output || startupDetails.bundledResult.error?.message || "Bundled Java failed.");
            }

            updateSplashStatus("Runtime integrato non compatibile, provo Java di sistema...");
        } else {
            startupDetails.bundledFailed = true;
            startupDetails.bundledResult = {
                ok: false,
                source: "bundled",
                output: "",
                error: new Error("Bundled Java not found")
            };
            appendLog(mainLogBuffer, "startup-warning", "Bundled Java not found. Falling back to system Java.");
            updateSplashStatus("Runtime integrato non trovato, provo Java di sistema...");
        }

        startupDetails.systemTried = true;
        startupDetails.systemResult = await tryStartBackendWithJava(systemJava, "system", jarPath, environment);
        if (startupDetails.systemResult.ok) {
            appendLog(mainLogBuffer, "startup-warning", "Using system Java as backend runtime fallback.");
            if (startupDetails.systemResult.port == null) {
                console.warn("[Main] System Java started but backend port was not found yet.");
            }
            return;
        }

        startupDetails.systemFailed = true;
        startupFailureUserMessage = buildStartupFailureUserMessage(startupDetails);
        throw new Error(
            startupDetails.systemResult.output
            || startupDetails.systemResult.error?.message
            || "System Java fallback failed."
        );
    })();
}

function waitForBackendReady(port, retries = 480, delay = 20000, canContinue = () => true) {
    return new Promise((resolve) => {
        let attempts = 0;

        const check = () => {
            if (!canContinue()) { resolve(false); return; }
            attempts++;
            if (attempts > 99) {
                updateSplashStatus(`Preparazione Workspace in corso, potrebbe volerci del tempo... (${attempts}/${retries})`);
            } else{
                updateSplashStatus(`Caricamento dei dati preliminari in corso... (${attempts}/${retries})`);
            }

            const req = http.get(`http://localhost:${port}/api/health`, { timeout: 3000 }, (res) => {
                res.resume();
                if (!canContinue()) { resolve(false); return; }
                if (res.statusCode >= 200 && res.statusCode < 300) {
                    console.log(`[Main] Backend ready on port ${port} (attempt ${attempts})`);
                    resolve(true);
                } else {
                    retryOrFail();
                }
            });

            req.on("error", () => retryOrFail());
            req.on("timeout", () => { req.destroy(); retryOrFail(); });

            function retryOrFail() {
                if (!canContinue() || attempts >= retries) {
                    console.warn(`[Main] Backend not ready after ${retries} attempts on port ${port}`);
                    resolve(false);
                } else {
                    setTimeout(check, delay);
                }
            }
        };

        check();
    });
}

function stopBackend() {
    if (backendProcess) {
        console.log("[Main] Stopping backend process...");
        backendProcess.kill();
        backendProcess = null;
    }
}

/** The backend's environment with the installation key of its secret store, when the system keychain holds one. */
function withSecretKey(environment) {
    try {
        const key = installationSecretKey({ directory: getLibrePMHome(), storage: safeStorage });
        return key ? { ...environment, LIBREPM_SECRET_KEY: key } : environment;
    } catch (error) {
        console.warn("[Main] Secret store key unavailable:", error.message);
        return environment;
    }
}

function spawnBackendProcess(javaExec, source, jarPath, environment) {
    console.log(`[Main] Spawning backend (${source}): ${javaExec} -jar ${jarPath}`);

    const dataPath = getLibrePMHome();
    if (!fs.existsSync(dataPath)) {
        fs.mkdirSync(dataPath, { recursive: true });
    }

    // A report from an earlier failed update is replaced by this start's outcome.
    recovery.clearStartupFailure(dataPath);

    const portFile = getBackendPortFile();
    if (fs.existsSync(portFile)) {
        try {
            fs.unlinkSync(portFile);
        } catch (_) {
            // ignore
        }
    }

    const child = spawn(javaExec, [
        `-Dlibrepm.data.path=${dataPath}`,
        "-jar",
        jarPath,
        "--server.address=127.0.0.1",
        "--server.port=0"
    ], {
        cwd: path.dirname(jarPath),
        env: environment,
        detached: false,
        stdio: "pipe"
    });

    backendProcess = child;

    return child;
}

function attachBackendLogging(child, source, state) {
    child.stdout.on("data", (data) => {
        const text = String(data).trim();
        if (!text) return;
        state.output += `${text}\n`;
        appendLog(backendLogBuffer, `stdout:${source}`, text);
        console.log(`[Backend:${source}] ${text}`);
    });

    child.stderr.on("data", (data) => {
        const text = String(data).trim();
        if (!text) return;
        state.output += `${text}\n`;
        appendLog(backendLogBuffer, `stderr:${source}`, text);
        console.error(`[Backend:${source}] ${text}`);
    });

    child.on("error", (error) => {
        state.error = error;
        if (backendProcess === child) {
            backendProcess = null;
        }
    });

    child.on("close", (code) => {
        state.closed = true;
        state.code = code;
        appendLog(backendLogBuffer, `close:${source}`, `Process exited with code ${code}`);
        console.log(`[Backend:${source}] Process exited with code ${code}`);
        if (backendProcess === child) {
            backendProcess = null;
        }
    });
}

async function tryStartBackendWithJava(javaExec, source, jarPath, environment) {
    const state = {
        source,
        output: "",
        error: null,
        closed: false,
        code: null
    };

    let child;
    try {
        child = spawnBackendProcess(javaExec, source, jarPath, environment);
    } catch (error) {
        state.error = error;
        return {
            ok: false,
            source,
            error,
            output: state.output
        };
    }

    attachBackendLogging(child, source, state);

    await new Promise((resolve) => setTimeout(resolve, 2500));

    if (state.error || state.closed) {
        return {
            ok: false,
            source,
            error: state.error,
            code: state.code,
            output: state.output
        };
    }

    const port = await waitForBackendPort(120, 1000, () => !state.error && !state.closed);
    if (port) {
        backendPort = port;
        return {
            ok: true,
            source,
            port,
            output: state.output
        };
    }

    return {
        ok: false,
        source,
        port: null,
        error: state.error || new Error("Backend terminated or did not publish its port within 120 seconds."),
        code: state.code,
        output: state.output
    };
}

// ----------------------------
// Window
// ----------------------------

// ----------------------------
// Splash Screen Helpers
// ----------------------------

function renderSplashState(message, error = false) {
    if (!splashWindow || splashWindow.isDestroyed()) return;
    const contents = splashWindow.webContents;
    const render = () => {
        if (contents.isDestroyed()) return;
        contents.executeJavaScript(`(() => {
            const state = ${JSON.stringify({ message, error })};
            document.body.dataset.state = state.error ? 'error' : 'loading';
            const status = document.getElementById('status');
            status.textContent = state.message;
            status.className = state.error ? 'status warning' : 'status';
            status.setAttribute('role', state.error ? 'alert' : 'status');
            status.setAttribute('aria-live', state.error ? 'assertive' : 'polite');
            document.getElementById('loader').style.display = state.error ? 'none' : '';
            for (const id of ['retryBtn', 'bugBtn']) document.getElementById(id).style.display = state.error ? 'inline-block' : 'none';
        })()`).catch(() => {});
    };
    if (contents.isLoadingMainFrame()) contents.once('did-finish-load', render);
    else render();
}

function updateSplashStatus(text) { renderSplashState(text); }
function showSplashWarning(message) { renderSplashState(message, true); }

function createSplashWindow() {
    splashWindow = new BrowserWindow({
        width: 520,
        height: 560,
        frame: false,
        backgroundColor: "#102d48",
        alwaysOnTop: true,
        resizable: false,
        icon: path.join(__dirname, "window-icon.png"),
        webPreferences: {
            preload: path.join(__dirname, "splash-preload.cjs"),
            nodeIntegration: false,
            contextIsolation: true
        }
    });

    splashWindow.loadFile(path.join(__dirname, "splash.html"));
    splashWindow.center();

    splashWindow.on('closed', () => {
        splashWindow = null;
    });
}

function createWindow({ databaseSetup = false } = {}) {
    if (mainWindow && !mainWindow.isDestroyed()) {
        if (databaseSetup) loadRenderer(mainWindow, true);
        mainWindow.show();
        return;
    }
    const opening = initialWindowSize(screen.getPrimaryDisplay().workAreaSize);
    mainWindow = new BrowserWindow({
        width: opening.width,
        height: opening.height,
        center: true,
        minWidth: 480,
        minHeight: 360,
        title: "LibrePM",
        // 256 px: a 1080 px image is too large for the X11 window icon property, so the taskbar showed none.
        icon: path.join(__dirname, "window-icon.png"),
        show: false, // Hidden initially, shown when ready
        webPreferences: {
            preload: path.join(__dirname, "preload.cjs"),
            nodeIntegration: false,
            contextIsolation: true,
            sandbox: false
        }
    });

    // Debug focus
    mainWindow.webContents.on('focus', () => console.log('[Main] webContents FOCUS'));
    mainWindow.webContents.on('blur', () => console.log('[Main] webContents BLUR'));

    // Notify renderer + hook for focus recovery
    mainWindow.on('focus', () => {
        console.log('[Main] window FOCUS');
        try { mainWindow.webContents.send('app:focus'); } catch { /* Platform may reject a window focus request. */ }
    });
    mainWindow.on('blur', () => {
        console.log('[Main] window BLUR');
        try { mainWindow.webContents.send('app:blur'); } catch { /* Platform may reject a window focus request. */ }
    });

    mainWindow.webContents.on("did-fail-load", (_event, errorCode, errorDescription, validatedURL) => {
        appendLog(mainLogBuffer, "did-fail-load", JSON.stringify({ errorCode, errorDescription, validatedURL }));
        console.error("[Main] did-fail-load", { errorCode, errorDescription, validatedURL });
    });

    if (isDev) {
        loadRenderer(mainWindow, databaseSetup);
        if (mainWindow.webContents.isDevToolsOpened()) {
            mainWindow.webContents.closeDevTools();
        }
        mainWindow.webContents.openDevTools({ mode: 'detach', activate: false });
    } else {
        loadRenderer(mainWindow, databaseSetup);
    }

    // `ready-to-show` waits for the first frame, which may never come (locked screen,
    // minimal graphical sessions): a loaded page is enough to leave the splash.
    const reveal = (reason) => {
        if (splashWindow && !splashWindow.isDestroyed()) splashWindow.close();
        hardFocus(mainWindow, reason, true);
    };
    mainWindow.once('ready-to-show', () => reveal('ready-to-show'));

    mainWindow.on('restore', () => hardFocus(mainWindow, 'restore'));
    saveBeforeClose(mainWindow);

    mainWindow.on("closed", () => {
        mainWindow = null;
    });

    mainWindow.webContents.setWindowOpenHandler(({ url }) => {
        if (/^(https?:|mailto:)/i.test(url)) shell.openExternal(url);
        return { action: "deny" };
    });
    for (const event of ["will-navigate", "will-redirect"]) {
        mainWindow.webContents.on(event, (navigation, url) => {
            if (!trustedRenderer(url)) navigation.preventDefault();
        });
    }
    mainWindow.webContents.on("did-fail-load", (_e, code, desc, url) => {
        console.error("[Main] did-fail-load", { code, desc, url });
    });

    mainWindow.webContents.on("render-process-gone", (_e, details) => {
        appendLog(mainLogBuffer, "render-process-gone", serializeLogPart(details));
        console.error("[Main] render-process-gone", details);
    });

    mainWindow.webContents.on("console-message", (_e, level, message, line, sourceId) => {
        appendLog(rendererLogBuffer, `console:${level}`, `${message} (${sourceId}:${line})`);
        console.log(`[Renderer][L${level}] ${message} (${sourceId}:${line})`);
    });

    let didFinishLoadCalled = false;
    mainWindow.webContents.on("did-finish-load", () => {
        console.log("[Main] did-finish-load URL =", mainWindow.webContents.getURL());
        if (!didFinishLoadCalled) {
            didFinishLoadCalled = true;
            reveal('did-finish-load');
        }
    });
}

// ----------------------------
// App lifecycle
// ----------------------------

// ----------------------------
// Startup orchestration
// ----------------------------

/** A failed data update leaves a report: offer restore, logs, diagnostics or quit. */
async function offerUpgradeRecovery() {
    const dataPath = getLibrePMHome();
    const report = recovery.readStartupFailure(dataPath);
    if (!report) return false;
    const locale = app.getLocale();
    const m = (key, values) => recovery.message(locale, key, values);
    if (splashWindow && !splashWindow.isDestroyed()) splashWindow.hide();
    const backup = recovery.restorableBackup(dataPath, report);
    const buttons = [], actions = [];
    if (backup) { buttons.push(m("restore")); actions.push("restore"); }
    buttons.push(m("openLogs")); actions.push("logs");
    buttons.push(m("exportDiagnostics")); actions.push("diagnostics");
    buttons.push(m("quit")); actions.push("quit");
    for (;;) {
        const { response } = await dialog.showMessageBox({
            type: "error", title: m("title"), noLink: true,
            message: m(recovery.failureMessageKey(report, backup)),
            detail: m("detail", { from: report.fromVersion ?? "-", target: report.targetVersion ?? "-",
                backup: report.backup ? path.basename(report.backup) : m("noBackup"), error: report.error ?? "" }),
            buttons, defaultId: actions.indexOf("diagnostics"), cancelId: actions.indexOf("quit")
        });
        const action = actions[response];
        if (action === "logs") { await shell.openPath(path.join(dataPath, "logs")); continue; }
        if (action === "diagnostics") {
            const { canceled, filePath } = await dialog.showSaveDialog({ title: m("diagnosticsTitle"),
                defaultPath: path.join(app.getPath("documents"), `librepm-diagnostics-${recovery.stamp()}.txt`) });
            if (!canceled && filePath) {
                let lines = [...mainLogBuffer, ...backendLogBuffer];
                try { lines = lines.concat(fs.readFileSync(path.join(dataPath, "logs", "librepm.log"), "utf8").split("\n").slice(-2000)); } catch { /* no file log */ }
                fs.writeFileSync(filePath, recovery.diagnosticsText(lines, report));
                await dialog.showMessageBox({ type: "info", message: m("diagnosticsSaved", { file: filePath }), buttons: [m("ok")] });
            }
            continue;
        }
        if (action === "restore") {
            const confirm = await dialog.showMessageBox({ type: "warning", message: m("restoreConfirm"),
                detail: m("restoreConfirmDetail"), buttons: [m("restoreConfirmButton"), m("cancel")], defaultId: 1, cancelId: 1, noLink: true });
            if (confirm.response !== 0) continue;
            stopBackend();
            try {
                const result = recovery.restorePreUpgradeBackup(dataPath, report);
                await dialog.showMessageBox({ type: "info", message: m("restoreDone"),
                    detail: result.kept ? m("restoreKept", { file: result.kept }) : "", buttons: [m("ok")] });
            } catch (error) {
                await dialog.showMessageBox({ type: "error", message: m("restoreFailed", { error: error.message }), buttons: [m("ok")] });
                continue;
            }
        }
        app.quit();
        return true;
    }
}


async function attemptStartup(isRetry = false) {
    const generation = ++startupGeneration;
    try {
        startupFailureUserMessage = null;

        // 1. Spawn backend. On retry, respawn it if the previous attempt failed.
        if (!isRetry || !backendProcess) {
            updateSplashStatus("Avvio App in corso...");
            await startBackend();
        } else {
            // On retry, re-read port file in case it appeared late
            updateSplashStatus("Ricerca backend...");
            const p = await waitForBackendPort(30, 1000);
            if (p) backendPort = p;
        }

        if (generation !== startupGeneration || databaseSetupRequested) return;
        console.log("[Main] Backend port:", backendPort);

        // Wait for HTTP readiness after the backend has published its port.
        const retries = isDev ? 120 : (isRetry ? 240 : 480);
        const delay   = isDev ? 500 : (isRetry ? 10000 : 20000);
        const ready = await waitForBackendReady(backendPort, retries, delay, () => generation === startupGeneration && !databaseSetupRequested);
        if (generation !== startupGeneration || databaseSetupRequested) return;

        if (ready) {
            latestStartupFailure = null;
            startupFailureUserMessage = null;
            publishSuiteAddress();
            updateSplashStatus("Caricamento interfaccia...");
            createWindow();
        } else {
            latestStartupFailure = `Backend not ready on port ${backendPort} after ${retries} attempts`;
            startupFailureUserMessage = "LibrePM non riesce ancora a contattare il backend locale. Riprova tra poco. Se il problema persiste, verifica il runtime Java o segnala il bug.";
            appendLog(mainLogBuffer, "startup-warning", latestStartupFailure);
            console.warn("[Main] Backend not ready after health-check loop");
            if (await offerUpgradeRecovery()) return;
            showSplashWarning(startupFailureUserMessage);
        }
    } catch (e) {
        if (generation !== startupGeneration || databaseSetupRequested) return;
        latestStartupFailure = e?.stack || e?.message || String(e);
        if (!startupFailureUserMessage) {
            startupFailureUserMessage = "LibrePM non e' riuscito ad avviare il backend locale. Verifica Java di sistema o usa un pacchetto compatibile con la tua distribuzione.";
        }
        appendLog(mainLogBuffer, "startup-error", latestStartupFailure);
        console.error("[Main] Startup error:", e);
        if (await offerUpgradeRecovery()) return;
        showSplashWarning(startupFailureUserMessage);
    }
}

if (isDev) {
    const profileDir = path.join(getLibrePMHome(), "electron");
    fs.mkdirSync(profileDir, { recursive: true });
    app.setPath("userData", profileDir);
}

process.on("SIGINT", () => app.quit());
process.on("SIGTERM", () => app.quit());

app.whenReady().then(async () => {
    installFileLogging(path.join(getLibrePMHome(), "logs"));
    console.log("[Main] LibrePM starting...");
    console.log("[Main] isDev:", isDev);
    console.log("[Main] cwd:", process.cwd());
    console.log("[Main] userData:", app.getPath("userData"));
    console.log("[Main] Data path:", getLibrePMHome());

    Menu.setApplicationMenu(null);

    try {
        refreshMcpServer({ userData: app.getPath("userData"), source: __dirname, fs });
    } catch (error) {
        console.warn("[MCP] Could not update the server files:", error?.message);
    }

    // 1. Show Splash Screen immediately
    createSplashWindow();

    // 2. Start backend + health-check (small delay so splash renders first)
    setTimeout(() => { if (!databaseSetupRequested) beginStartup(false); }, 500);

    // 3. Handle manual retry from splash
    ipcMain.on("splash:retry", () => {
        console.log("[Main] Retry requested from splash");
        latestStartupFailure = null;
        beginStartup(true);
    });
    ipcMain.on("splash:database-settings", (event) => {
        if (event.sender !== splashWindow?.webContents || event.senderFrame !== splashWindow?.webContents.mainFrame
            || event.senderFrame.url !== require("node:url").pathToFileURL(path.join(__dirname, "splash.html")).href) return;
        databaseSetupRequested = true;
        startupGeneration++;
        stopBackendAndWait(10000).catch(() => {});
        createWindow({ databaseSetup: true });
    });

    app.on("activate", () => {
        if (BrowserWindow.getAllWindows().length === 0) createWindow();
        else hardFocus(mainWindow, 'app-activate');
    });
});

app.on("window-all-closed", () => {
    if (process.platform !== "darwin") {
        stopBackend();
        app.quit();
    }
});

app.on("will-quit", () => {
    withdrawSuiteAddress();
    stopBackend();
});

// The suite's other app finds LibrePM through this file while the backend answers (no token in it).
function publishSuiteAddress() {
    try {
        writeDiscovery(app.getPath("appData"), "librepm", backendPort);
    } catch (error) {
        console.warn("[Suite] Discovery file not written:", error?.message || error);
    }
}
function withdrawSuiteAddress() {
    try { removeDiscovery(app.getPath("appData"), "librepm"); } catch { /* Nothing to remove. */ }
}

// ----------------------------
// IPC - Core
// ----------------------------

ipcMain.on('lpm:force-focus', (event, payload) => {
    const win = BrowserWindow.fromWebContents(event.sender);
    const reason = payload?.reason || 'async';
    console.log('[Main] lpm:force-focus RECEIVED reason:', reason);
    if (!win) return;
    throttledHardFocus(win, `ipc:${reason}`, false);
});

ipcMain.on('lpm:force-focus-sync', (event, payload) => {
    const win = BrowserWindow.fromWebContents(event.sender);
    const reason = payload?.reason || 'sync';
    if (!win) { event.returnValue = true; return; }

    if (!win.isFocused()) {
        throttledHardFocus(win, `ipc-sync:${reason}`, false);
    } else {
        // Window is focused but webContents might not have key focus
        try { win.webContents.focus(); } catch (e) { /* ignore */ }
    }
    event.returnValue = true;
});

ipcMain.on('lpm:ensure-webcontent-focus', (event, payload) => {
    const win = BrowserWindow.fromWebContents(event.sender);
    const reason = payload?.reason || 'ensure';

    if (!win || win.isDestroyed()) {
        event.returnValue = false;
        return;
    }

    // Only log for window-refocus (proactive), not for every call
    if (reason !== 'window-refocus') {
        console.log(`[Main] lpm:ensure-webcontent-focus reason: ${reason}`);
    }

    if (win.isFocused()) {
        // Window is focused → webContents.focus() to recover key focus
        try {
            win.webContents.focus();
        } catch (e) { /* ignore */ }
    } else {
        // Window not focused → focus window first, then webContents
        if (!win.isVisible()) win.show();
        try {
            win.focus();
            win.webContents.focus();
        } catch (e) { /* ignore */ }
    }

    event.returnValue = true;
});

ipcMain.handle("librepm:focus-window", () => {
    const win = BrowserWindow.getFocusedWindow() || mainWindow;
    if (!win) return false;
    if (win.isFocused()) {
        console.log('[Main] librepm:focus-window SKIPPED (already focused)');
        return true;
    }
    throttledHardFocus(win, "ipc:librepm:focus-window", false);
    return true;
});

// Task reminders: a system notification; clicking it brings the window forward.
ipcMain.handle("notification:show", (event, { title, body } = {}) => {
    if (!fromMainFrame(event) || !Notification.isSupported()) return false;
    const notification = new Notification({
        title: String(title || "LibrePM").slice(0, 120),
        body: String(body || "").slice(0, 300),
    });
    notification.on("click", () => {
        if (!mainWindow || mainWindow.isDestroyed()) return;
        if (mainWindow.isMinimized()) mainWindow.restore();
        mainWindow.show();
        mainWindow.focus();
    });
    notification.show();
    return true;
});
ipcMain.handle("notification:requestPermission", (event) => fromMainFrame(event) && Notification.isSupported());

ipcMain.handle("backend:getPort", () => backendPort);

ipcMain.handle("backend:refreshPort", () => {
    // In standalone mode, we rely on the port we found at startup
    // But we can re-check the file if needed
    return backendPort;
});

ipcMain.handle("app:getPath", (_, name) => {
    try {
        return app.getPath(name);
    } catch (e) {
        return null;
    }
});

ipcMain.handle("data:getLocalDataPath", () => getLibrePMHome());

ipcMain.handle("shell:openPath", async (_, filePath) => shell.openPath(filePath));
ipcMain.handle("shell:showItemInFolder", (_, filePath) => shell.showItemInFolder(filePath));
ipcMain.handle("shell:openExternal", async (_, url) => shell.openExternal(url));
ipcMain.handle("bug-report:open", async (_, source = "general") => openBugReportEmail(source));
ipcMain.handle("bug-report:open-startup", async () => openBugReportEmail("startup"));

ipcMain.on("window:minimize", () => mainWindow?.minimize());
ipcMain.on("window:maximize", () => {
    if (mainWindow?.isMaximized()) mainWindow.unmaximize();
    else mainWindow?.maximize();
});
ipcMain.on("window:close", () => mainWindow?.close());

ipcMain.on("renderer:log", (_, level, ...args) => {
    const prefix = "[Renderer]";
    appendLog(rendererLogBuffer, level || "log", args.map(serializeLogPart).join(" "));
    if (level === "warn") console.warn(prefix, ...args);
    else if (level === "error") console.error(prefix, ...args);
    else console.log(prefix, ...args);
});

// ----------------------------
// Proxy IPC -> Backend HTTP
// ----------------------------

async function callBackend(method, apiPath, body = null, extraHeaders = {}) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: "localhost",
            port: backendPort,
            path: `/api${apiPath}`,
            method,
            headers: {
                "Content-Type": "application/json",
                Accept: "application/json",
                ...extraHeaders
            }
        };

        const req = http.request(options, (res) => {
            let data = "";
            res.on("data", (chunk) => (data += chunk));
            res.on("end", () => {
                if (res.statusCode >= 200 && res.statusCode < 300) {
                    try {
                        resolve(data ? JSON.parse(data) : null);
                    } catch (e) {
                        reject(e);
                    }
                } else {
                    reject(new Error(`HTTP ${res.statusCode}: ${data}`));
                }
            });
        });

        req.on("error", reject);
        req.setTimeout(10000, () => {
            req.destroy();
            reject(new Error("Request timeout"));
        });

        if (body) req.write(JSON.stringify(body));
        req.end();
    });
}

// Projects
ipcMain.handle("projects:list", async () => callBackend("GET", "/projects"));
ipcMain.handle("projects:create", async (_, name) => callBackend("POST", "/projects", { name }));
ipcMain.handle("projects:delete", async (_, id) => callBackend("DELETE", `/projects/${id}`));

// Tasks
ipcMain.handle("tasks:list", async (_, projectId) => callBackend("GET", `/projects/${projectId}/tasks`));
ipcMain.handle("tasks:create", async (_, payload) =>
    callBackend("POST", `/projects/${payload.projectId}/tasks`, payload)
);
ipcMain.handle("tasks:update", async (_, taskId, patch) =>
    callBackend("PUT", `/projects/${patch.projectId}/tasks/${taskId}`, patch)
);
ipcMain.handle("tasks:delete", async (_, taskId) => callBackend("DELETE", `/tasks/${taskId}`));

// Focus Sessions
ipcMain.handle("focus:start", async (_, taskId) => callBackend("POST", "/focus/start", { taskId }));
ipcMain.handle("focus:stop", async () => callBackend("POST", "/focus/stop"));
ipcMain.handle("focus:running", async () => callBackend("GET", "/focus/running"));
ipcMain.handle("focus:history", async (_, taskId) => callBackend("GET", `/focus/task/${taskId}`));
ipcMain.handle("focus:historyAll", async () => callBackend("GET", "/focus"));

// ----------------------------
// IPC - Export/Import Data (see data-transfer.cjs)
// ----------------------------

/**
 * Stops the backend and waits for the process to exit, so the SQLite file is released.
 * Falls back to a hard kill after the timeout.
 */
function stopBackendAndWait(timeoutMs = 20000) {
    const child = backendProcess;
    if (!child) return Promise.resolve();
    return new Promise((resolve) => {
        let done = false;
        const finish = () => {
            if (done) return;
            done = true;
            clearTimeout(timer);
            resolve();
        };
        const timer = setTimeout(() => {
            console.warn("[Main] Backend did not stop in time, forcing kill");
            try { child.kill("SIGKILL"); } catch { /* already gone */ }
            setTimeout(finish, 1000);
        }, timeoutMs);
        child.once("close", finish);
        if (child.exitCode !== null || child.signalCode !== null) finish();
        console.log("[Main] Stopping backend for database import...");
        try { child.kill(); } catch { finish(); }
    });
}

/**
 * Applies a staged database import: restart the backend (it backs up the current DB and swaps in
 * the staged one at startup). Externally managed development backends require a manual restart.
 */
async function restartBackendForImport() {
    if (isDev && process.env.LIBREPM_DEV_EXTERNAL_BACKEND === "1") {
        console.warn("[Main] Dev mode: restart the external backend to apply the staged import");
        return { restarted: false };
    }
    await stopBackendAndWait();
    await startBackend();
    const ready = await waitForBackendReady(backendPort, 180, 1000);
    if (!ready) {
        throw new Error("The backend did not come back after the import. Restart LibrePM.");
    }
    return { restarted: true };
}

createDataTransfer({
    dialog,
    app,
    getBackendPort: () => backendPort,
    getWindow: () => mainWindow,
    getDataDir: () => getLibrePMHome(),
    restartBackend: restartBackendForImport,
}).register(ipcMain);

console.log("[Main] IPC handlers registered");
