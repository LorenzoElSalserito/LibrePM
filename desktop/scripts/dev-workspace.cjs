const fs = require("node:fs");
const path = require("node:path");
const http = require("node:http");

const defaultDirectory = path.resolve(__dirname, "..", "..", ".librepm-dev");

function isAlive(pid) {
  if (!Number.isSafeInteger(pid) || pid <= 0) return false;
  try {
    process.kill(pid, 0);
    return true;
  } catch (error) {
    return error.code === "EPERM";
  }
}

function lockOwner(lock) {
  try {
    const { pid } = JSON.parse(fs.readFileSync(lock, "utf8"));
    if (!Number.isSafeInteger(pid) || pid <= 0) throw new Error("PID lock non valido.");
    return pid;
  } catch (error) {
    if (error.code === "ENOENT") return null;
    throw new Error("Lock sviluppo non leggibile: nessuna modifica eseguita.");
  }
}

function acquireSession() {
  const directory = path.resolve(process.env.LIBREPM_DATA_PATH || defaultDirectory);
  fs.mkdirSync(directory, { recursive: true });
  const lock = `${directory}.session.json`;
  if (fs.existsSync(lock) && fs.lstatSync(lock).isSymbolicLink())
    throw new Error("Lock sviluppo simbolico non consentito.");
  const owner = lockOwner(lock);
  if (isAlive(owner)) throw new Error("Sessione di sviluppo già attiva per questo archivio.");
  if (owner !== null) {
    // Serialize stale recovery and re-read after acquiring the recovery guard.
    const recovery = `${lock}.recovery`;
    const handle = fs.openSync(recovery, "wx");
    try {
      const currentOwner = lockOwner(lock);
      if (isAlive(currentOwner))
        throw new Error("Sessione di sviluppo già attiva per questo archivio.");
      if (currentOwner !== null) fs.unlinkSync(lock);
      fs.writeFileSync(lock, JSON.stringify({ pid: process.pid }), { flag: "wx" });
    } finally {
      fs.closeSync(handle);
      fs.unlinkSync(recovery);
    }
  } else {
    fs.writeFileSync(lock, JSON.stringify({ pid: process.pid }), { flag: "wx" });
  }
  return () => {
    if (lockOwner(lock) === process.pid) fs.unlinkSync(lock);
  };
}

function backendRunning(directory) {
  let port;
  try {
    const raw = fs.readFileSync(path.join(directory, "config", "backend.port"), "utf8").trim();
    port = Number(raw.startsWith("{") ? JSON.parse(raw).port : raw);
  } catch (error) {
    if (error.code === "ENOENT") return Promise.resolve(false);
    throw new Error("Porta backend non leggibile: nessuna modifica eseguita.");
  }
  if (!Number.isInteger(port) || port < 1 || port > 65535)
    throw new Error("Porta backend non valida.");
  return new Promise((resolve) => {
    const request = http.get(
      `http://127.0.0.1:${port}/api/health`,
      { timeout: 1500 },
      (response) => {
        response.resume();
        // Any HTTP service on the recorded port makes resetting unsafe.
        resolve(true);
      },
    );
    request.on("error", (error) => {
      if ("code" in error && error.code === "ECONNREFUSED") resolve(false);
      else resolve(true);
    });
    request.on("timeout", () => {
      resolve(true);
      request.destroy();
    });
  });
}

async function resetDevelopmentWorkspace() {
  if (
    process.argv.length > 2 ||
    (process.env.LIBREPM_DATA_PATH &&
      path.resolve(process.env.LIBREPM_DATA_PATH) !== defaultDirectory)
  ) {
    throw new Error(
      "Reset consentito soltanto per .librepm-dev del repository, senza percorsi personalizzati.",
    );
  }
  let info;
  try {
    info = fs.lstatSync(defaultDirectory);
  } catch (error) {
    if (error.code !== "ENOENT") throw error;
    console.log("Nessun archivio sviluppo da ripristinare.");
    return;
  }
  if (info.isSymbolicLink() || !info.isDirectory())
    throw new Error("Reset rifiutato: archivio sviluppo non è una directory reale.");
  const lock = path.join(defaultDirectory, "dev-session.json");
  if (fs.existsSync(lock) && fs.lstatSync(lock).isSymbolicLink())
    throw new Error("Reset rifiutato: lock simbolico.");
  const release = acquireSession();
  try {
    if (isAlive(lockOwner(lock)) || (await backendRunning(defaultDirectory)))
      throw new Error("Reset rifiutato: arrestare prima la sessione e il backend di sviluppo.");
    const backup = `${defaultDirectory}.backup-${Date.now()}`;
    fs.renameSync(defaultDirectory, backup);
    console.log(
      `Archivio sviluppo conservato in ${backup}. Il prossimo avvio creerà un database vuoto.`,
    );
  } finally {
    release();
  }
}

module.exports = { acquireSession, defaultDirectory, resetDevelopmentWorkspace };

if (require.main === module) {
  resetDevelopmentWorkspace().catch((error) => {
    console.error(error.message);
    process.exitCode = 1;
  });
}
