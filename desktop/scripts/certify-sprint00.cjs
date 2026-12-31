const fs = require("node:fs");
const path = require("node:path");
const os = require("node:os");
const http = require("node:http");
const net = require("node:net");
const { createHash, randomBytes } = require("node:crypto");
const { spawn, spawnSync } = require("node:child_process");
const { stopTree } = require("./process-group.cjs");
const { chromium } = require("@playwright/test");

const repo = path.resolve(__dirname, "..", "..");
const desktop = path.join(repo, "desktop");
const sprint = process.argv.find((arg) => arg.startsWith("--sprint="))?.slice(9) || "00";
if (!/^\d{2}[A-Z]?$/.test(sprint)) throw new Error("Identificativo sprint non valido.");
const evidence = path.join(repo, "docs", "internal", "certification", `sprint-${sprint}`);
const windows = process.platform === "win32";
const npm = windows ? "npm.cmd" : "npm";
const wrapper = path.join(repo, windows ? "gradlew.bat" : "gradlew");
/** @type {NodeJS.ProcessEnv} */
const env = { ...process.env };
for (const key of Object.keys(env)) {
  if (
    key.startsWith("SPRING_") ||
    ["JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"].includes(key)
  )
    delete env[key];
}
Object.assign(env, {
  SPRING_PROFILES_ACTIVE: "desktop",
  SPRING_CONFIG_LOCATION: "classpath:/application.yml,classpath:/application.properties",
  LIBREPM_REMOTE_MIGRATION_ENABLED: "false",
  LIBREPM_AUTH_ENABLED: "false",
  LIBREPM_MODE: "desktop",
  VITE_API_BASE_URL: "",
  // The desktop app hands the backend a key kept in the system keychain; the isolated backend gets one for this run.
  LIBREPM_SECRET_KEY: randomBytes(32).toString("base64"),
  // The stand-in AssociaGo of the local-network tests listens on loopback, as a test machine may have no network.
  LIBREPM_SUITE_LAN_LOOPBACK_FOR_TESTS: "true",
});
// The legacy packaging test skips whenever this marker exists, even with sandboxing disabled.
if (env.CODEX_PERMISSION_PROFILE === ":danger-full-access") delete env.CODEX_PERMISSION_PROFILE;
fs.mkdirSync(evidence, { recursive: true });
const children = new Set();
let interrupted = false;

function launch(command, args, options = {}) {
  const child = spawn(command, args, { env, detached: !windows, shell: windows, ...options });
  children.add(child);
  child.once("exit", () => stopTree(child).finally(() => children.delete(child)));
  child.once("error", () => children.delete(child));
  return child;
}

for (const signal of ["SIGINT", "SIGTERM"]) {
  process.on(signal, () => {
    interrupted = true;
    process.exitCode = signal === "SIGINT" ? 130 : 143;
    for (const child of children) stopTree(child);
  });
}

async function run(command, args, name, cwd = repo, extraEnv = {}) {
  if (interrupted) throw new Error("Certificazione interrotta.");
  console.log(`[Sprint ${sprint}] ${name}`);
  const log = fs.openSync(path.join(evidence, `${name}.log`), "w");
  const child = launch(command, args, {
    cwd,
    env: { ...env, ...extraEnv },
    stdio: ["inherit", log, log],
  });
  fs.closeSync(log);
  const code = await new Promise((resolve, reject) => {
    child.once("error", reject);
    child.once("exit", resolve);
  });
  if (code !== 0 || interrupted)
    throw new Error(
      `${name}: verifica non superata (exit ${code}). Vedere docs/internal/certification/sprint-${sprint}/${name}.log`,
    );
}

function portInUse(port = 8080) {
  return new Promise((resolve) => {
    const socket = net.createConnection({ host: "127.0.0.1", port });
    socket.setTimeout(1000);
    socket.once("connect", () => {
      socket.destroy();
      resolve(true);
    });
    socket.once("error", (error) => resolve(!("code" in error) || error.code !== "ECONNREFUSED"));
    socket.once("timeout", () => {
      socket.destroy();
      resolve(true);
    });
  });
}

function healthy(url = "http://127.0.0.1:8080/api/health") {
  return new Promise((resolve) => {
    const request = http.get(url, { timeout: 1000 }, (response) => {
      response.resume();
      resolve(response.statusCode >= 200 && response.statusCode < 300);
    });
    request.on("error", () => resolve(false));
    request.on("timeout", () => {
      request.destroy();
      resolve(false);
    });
  });
}

function sourceManifest() {
  const result = spawnSync("git", ["ls-files", "-co", "--exclude-standard"], {
    cwd: repo,
    encoding: "utf8",
  });
  if (result.status !== 0) throw new Error("Impossibile acquisire manifest sorgenti.");
  const hashes = {};
  for (const file of [...new Set(result.stdout.trim().split("\n"))].sort()) {
    // Documentation receives the final status after checks; executable inputs stay frozen.
    if (
      (!file.endsWith(".md") || file.startsWith("desktop/src/docs/")) &&
      fs.existsSync(path.join(repo, file)) &&
      fs.statSync(path.join(repo, file)).isFile()
    ) {
      hashes[file] = createHash("sha256")
        .update(fs.readFileSync(path.join(repo, file)))
        .digest("hex");
    }
  }
  return hashes;
}

async function main() {
  if (!env.CHROMIUM_PATH) {
    env.CHROMIUM_PATH = ["/usr/bin/chromium", "/usr/bin/chromium-browser"].find((file) =>
      fs.existsSync(file),
    );
    if (!env.CHROMIUM_PATH && !fs.existsSync(chromium.executablePath()))
      throw new Error(
        "Browser Playwright assente: eseguire npx playwright install chromium oppure configurare CHROMIUM_PATH.",
      );
  }
  if (!windows && !process.env.DISPLAY) {
    await run(
      "xvfb-run",
      ["-a", process.execPath, __filename, ...process.argv.slice(2)],
      "display",
    );
    return;
  }
  for (const port of [8080, 4173, 5173]) {
    if (await portInUse(port))
      throw new Error(`Porta ${port} occupata: nessun server esistente viene arrestato.`);
  }
  const initialManifest = sourceManifest();
  fs.rmSync(path.join(evidence, "results.json"), { force: true });
  await run(npm, ["run", "check"], "quality");
  await run(wrapper, ["test", "bootJar", "writeQaClasspath", "--console=plain"], "backend");
  await run(npm, ["run", "build"], "renderer", desktop);
  // As in CI: some tests plan a meeting for today at 15:00 and open it as an upcoming one, so in the
  // afternoon the backend and the browser run twelve hours behind, in the morning of the same day.
  if (new Date().getUTCHours() >= 12) env.TZ = "Etc/GMT+12";
  // Own Preview directly: Playwright otherwise starts a separate detached process group.
  const previewLog = fs.openSync(path.join(evidence, "preview.log"), "w");
  const preview = launch(
    process.execPath,
    [
      path.join(desktop, "node_modules", "vite", "bin", "vite.js"),
      "preview",
      "--host",
      "127.0.0.1",
      "--port",
      "4173",
      "--strictPort",
    ],
    { cwd: desktop, stdio: ["ignore", previewLog, previewLog], shell: false },
  );
  fs.closeSync(previewLog);
  const previewDeadline = Date.now() + 30000;
  let previewReady = false;
  while (!previewReady) {
    if (
      interrupted ||
      preview.exitCode !== null ||
      preview.signalCode !== null ||
      Date.now() > previewDeadline
    )
      throw new Error("Preview isolata non disponibile.");
    const announced = fs.readFileSync(path.join(evidence, "preview.log"), "utf8");
    previewReady =
      announced.includes("http://127.0.0.1:4173/") && (await healthy("http://127.0.0.1:4173/"));
    if (!previewReady) await new Promise((resolve) => setTimeout(resolve, 200));
  }
  const scratch = fs.mkdtempSync(path.join(os.tmpdir(), "librepm-sprint00-"));
  const version = JSON.parse(fs.readFileSync(path.join(desktop, "package.json"), "utf8")).version;
  const jar = path.join(scratch, "backend.jar");
  fs.copyFileSync(path.join(repo, "build", "libs", `LibrePM-${version}.jar`), jar);
  const log = fs.openSync(path.join(evidence, "server.log"), "w");
  const backend = launch(
    "java",
    [
      `-Dlibrepm.data.path=${path.join(scratch, "data")}`,
      "-jar",
      jar,
      "--server.address=127.0.0.1",
      "--server.port=8080",
    ],
    { stdio: ["ignore", log, log], shell: false },
  );
  fs.closeSync(log);
  try {
    const deadline = Date.now() + 120000;
    const portFile = path.join(scratch, "data", "config", "backend.port");
    while (!interrupted) {
      if (
        interrupted ||
        backend.exitCode !== null ||
        backend.signalCode !== null ||
        Date.now() > deadline
      )
        throw new Error("Backend isolato non disponibile.");
      let owned = false;
      try {
        const connection = JSON.parse(fs.readFileSync(portFile, "utf8"));
        owned = connection.pid === backend.pid && connection.port === 8080;
      } catch {
        /* Wait for the port file from our own Java process. */
      }
      if (owned && (await healthy()) && backend.exitCode === null && backend.signalCode === null)
        break;
      await new Promise((resolve) => setTimeout(resolve, 200));
    }
    await run(npm, ["run", "test:e2e"], "e2e", desktop, {
      LIBREPM_E2E_BACKEND_JAR: jar,
      LIBREPM_E2E_MANAGED_PREVIEW: "1",
    });
    await run(npm, ["run", "test:e2e:check"], "e2e-gate", desktop);
    const results = JSON.parse(
      fs.readFileSync(path.join(desktop, "test-results", "e2e-results.json"), "utf8"),
    );
    fs.copyFileSync(
      path.join(desktop, "test-results", "e2e-results.json"),
      path.join(evidence, "e2e-results.json"),
    );
    const hashes = sourceManifest();
    if (JSON.stringify(initialManifest) !== JSON.stringify(hashes))
      throw new Error(
        "Sorgenti modificati durante la verifica: certificazione rifiutata, ripetere sullo stato finale.",
      );
    fs.writeFileSync(
      path.join(evidence, "results.json"),
      JSON.stringify(
        {
          sprint,
          version,
          status: "checks_passed",
          checkedAt: new Date().toISOString(),
          platform: process.platform,
          node: process.version,
          e2e: results.stats,
          sourceHashes: hashes,
        },
        null,
        2,
      ) + "\n",
    );
    console.log(
      `[Sprint ${sprint}] Verifiche superate: ${results.stats.expected} E2E, nessuno saltato. Revisione slop e documentazione restano condizioni distinte per la chiusura.`,
    );
  } finally {
    await stopTree(backend);
  }
}

main()
  .catch((error) => {
    console.error(error.message);
    if (!interrupted) process.exitCode = 1;
  })
  .finally(async () => {
    await Promise.all([...children].map(stopTree));
  });
