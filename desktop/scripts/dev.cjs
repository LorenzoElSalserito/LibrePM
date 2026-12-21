const path = require("node:path");
const http = require("node:http");
const { spawn } = require("node:child_process");
const { acquireSession } = require("./dev-workspace.cjs");
const { stopTree } = require("./process-group.cjs");

const desktopDir = path.resolve(__dirname, "..");
const repoRoot = path.dirname(desktopDir);
const windows = process.platform === "win32";
const children = new Set();
let stopping = false;
let releaseWorkspace;

function launch(command, args, options = {}) {
  const child = spawn(command, args, {
    cwd: desktopDir,
    stdio: "inherit",
    detached: !windows,
    ...options,
  });
  children.add(child);
  child.once("exit", () => {
    stopTree(child).finally(() => children.delete(child));
  });
  child.once("error", (error) => {
    children.delete(child);
    console.error(`[dev] ${error.message}`);
    shutdown(1);
  });
  return child;
}

function completed(child) {
  return new Promise((resolve) => {
    child.once("exit", (code) => resolve(code ?? 1));
    child.once("error", () => resolve(1));
  });
}

async function shutdown(code) {
  if (stopping) return;
  stopping = true;
  process.exitCode = code;
  await Promise.all([...children].map(stopTree));
  releaseWorkspace?.();
}

function rendererReady() {
  return new Promise((resolve) => {
    const request = http.get("http://127.0.0.1:5173/", { timeout: 1000 }, (response) => {
      response.resume();
      resolve(response.statusCode === 200);
    });
    request.on("error", () => resolve(false));
    request.on("timeout", () => {
      request.destroy();
      resolve(false);
    });
  });
}

async function main() {
  if (await rendererReady())
    throw new Error("Porta 5173 già in uso: chiudere il server prima di avviare LibrePM.");
  if (stopping) return;
  releaseWorkspace = acquireSession();
  const wrapper = path.join(repoRoot, windows ? "gradlew.bat" : "gradlew");
  const build = launch(wrapper, ["bootJar"], { cwd: repoRoot, shell: windows });
  if ((await completed(build)) !== 0 || stopping) {
    if (!stopping) await shutdown(1);
    return;
  }

  const vite = path.join(path.dirname(require.resolve("vite/package.json")), "bin", "vite.js");
  const renderer = launch(process.execPath, [vite, "--host", "127.0.0.1"]);
  renderer.once("exit", (code) => {
    if (!stopping) shutdown(code || 1);
  });
  const deadline = Date.now() + 120000;
  while (!stopping && !(await rendererReady())) {
    if (Date.now() >= deadline)
      throw new Error("Vite non disponibile su 127.0.0.1:5173 entro 120 secondi.");
    await new Promise((resolve) => setTimeout(resolve, 200));
  }
  if (stopping) return;

  const electron = launch(require("electron"), [".", ...process.argv.slice(2)]);
  await shutdown(await completed(electron));
}

process.on("SIGINT", () => shutdown(130));
process.on("SIGTERM", () => shutdown(143));
main().catch(async (error) => {
  console.error(`[dev] ${error.message}`);
  await shutdown(1);
});
