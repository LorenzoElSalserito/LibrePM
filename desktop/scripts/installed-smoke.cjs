// Installs the finished package (deb, exe or dmg) as a person would, starts it and checks that it works:
// own Java runtime, backend, first profile from the interface, the server for AI assistants, clean stop, uninstall.
//
//   node scripts/installed-smoke.cjs                 the package of this system in dist-electron
//   node scripts/installed-smoke.cjs <executable>    an app already unpacked (any system)
const fs = require("node:fs");
const net = require("node:net");
const os = require("node:os");
const path = require("node:path");
const { spawn, spawnSync } = require("node:child_process");
const { stopTree } = require("./process-group.cjs");

const { version } = require("../package.json");
const OUTPUT = path.join(__dirname, "..", "dist-electron");
const EVIDENCE = path.join(__dirname, "..", "test-results", "installed-smoke");
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function until(what, check, timeout) {
  const end = Date.now() + timeout;
  while (Date.now() < end) {
    const value = await check();
    if (value) return value;
    await sleep(500);
  }
  throw new Error(`${what}: nothing after ${timeout / 1000} s`);
}

function run(command, args) {
  const result = spawnSync(command, args, { encoding: "utf8", timeout: 300000, windowsHide: true });
  if (result.error || result.status !== 0) {
    throw new Error(`${path.basename(command)} ${args.join(" ")}: ${result.error?.message || `exit ${result.status}`}\n${result.stderr || ""}`);
  }
  return result.stdout.trim();
}
const powershell = (script) => run("powershell.exe", ["-NoProfile", "-NonInteractive", "-Command", script]);

/** Splits the command Windows keeps to uninstall an app: "C:\Program Files\App\Uninstall app.exe" /allusers /S */
function uninstallCommand(text) {
  const [, file, rest] = /^"([^"]+)"\s*(.*)$/.exec(String(text).trim()) || [];
  if (!file) throw new Error(`Unexpected uninstall command: ${text}`);
  return { file, args: rest.split(/\s+/).filter(Boolean) };
}

/** Starts the server for AI assistants as the app tells an assistant to, asks it for the projects and lets it end by itself. Gives the names of its tools. */
async function askAssistantServer({ command, args, env }) {
  const child = spawn(command, args, { env: { ...process.env, ...env }, stdio: ["pipe", "pipe", "inherit"], windowsHide: true });
  const answers = [];
  let text = "";
  child.stdout.on("data", (chunk) => {
    const lines = (text += chunk).split("\n");
    text = lines.pop();
    answers.push(...lines.map((line) => JSON.parse(line)));
  });
  const exited = new Promise((resolve, reject) => child.once("error", reject).once("exit", (code, signal) => resolve(code ?? signal)));
  const _meta = { "io.modelcontextprotocol/protocolVersion": "2026-07-28", "io.modelcontextprotocol/clientCapabilities": {} };
  const ask = async (id, method, params) => {
    child.stdin.write(JSON.stringify({ jsonrpc: "2.0", id, method, params: { ...params, _meta } }) + "\n");
    const { result, error } = await until(`Assistants' server, ${method}`, () => {
      if (child.exitCode !== null) throw new Error(`The assistants' server stopped by itself: ${child.exitCode}`);
      return answers.find((answer) => answer.id === id);
    }, 60000);
    if (error || result.isError) throw new Error(`Assistants' server, ${method}: ${JSON.stringify(error || result)}`);
    return result;
  };
  try {
    const { tools } = await ask(1, "tools/list");
    await ask(2, "tools/call", { name: "list_projects", arguments: {} });
    child.stdin.end();
    const code = await Promise.race([exited, sleep(15000)]);
    if (code !== 0) throw new Error(`The assistants' server closed with ${code ?? "nothing after 15 s"}`);
    return tools.map(({ name }) => name);
  } finally {
    child.kill();
  }
}

/** The environment of a computer without Java: only the system's own folders, no JAVA_HOME. */
function withoutJava(env, platform) {
  const clean = Object.fromEntries(Object.entries(env).filter(([name]) => !/^(path|java_home.*|jdk_.*|java_tool_options)$/i.test(name)));
  const root = env.SystemRoot || env.SYSTEMROOT || "C:\\Windows";
  clean.PATH = platform === "win32" ? `${root}\\System32;${root}` : "/usr/bin:/bin:/usr/sbin:/sbin";
  return clean;
}

function installOnWindows() {
  run(path.join(OUTPUT, `librepm_v${version}.exe`), ["/S"]);
  const keys = "'HKLM:\\Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\*','HKLM:\\Software\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\*'";
  const quiet = powershell(`(Get-ItemProperty ${keys} -ErrorAction SilentlyContinue | Where-Object DisplayName -eq 'LibrePM ${version}').QuietUninstallString`);
  const uninstall = uninstallCommand(quiet);
  const executable = path.join(path.dirname(uninstall.file), "librepm.exe");
  return {
    executable,
    async remove() {
      // The uninstaller hands over to a copy of itself and returns at once.
      run(uninstall.file, uninstall.args);
      await until("Uninstall", () => !fs.existsSync(executable), 120000);
    }
  };
}

function installOnMac() {
  const mount = fs.mkdtempSync(path.join(os.tmpdir(), "librepm-dmg-"));
  run("hdiutil", ["attach", "-nobrowse", "-readonly", "-mountpoint", mount, path.join(OUTPUT, `librepm_v${version}.dmg`)]);
  let bundle;
  try {
    const bundles = fs.readdirSync(mount).filter((name) => name.endsWith(".app"));
    // The name the guide and the README give, capitals included.
    if (bundles.join() !== "LibrePM.app") throw new Error(`The dmg should hold LibrePM.app, it holds: ${bundles.join(", ") || "no app"}`);
    bundle = path.join("/Applications", bundles[0]);
    if (fs.existsSync(bundle)) throw new Error(`${bundle} is already installed`);
    run("ditto", [path.join(mount, bundles[0]), bundle]);
  } finally {
    run("hdiutil", ["detach", "-force", mount]);
  }
  const executable = run("/usr/libexec/PlistBuddy", ["-c", "Print :CFBundleExecutable", path.join(bundle, "Contents", "Info.plist")]);
  return {
    executable: path.join(bundle, "Contents", "MacOS", executable),
    async remove() { fs.rmSync(bundle, { recursive: true, force: true }); }
  };
}

function installOnLinux() {
  run("sudo", ["apt-get", "install", "-y", path.join(OUTPUT, `librepm_v${version}.deb`)]);
  return {
    executable: fs.realpathSync("/usr/bin/librepm"),
    async remove() {
      run("sudo", ["apt-get", "purge", "-y", "librepm"]);
      const left = ["/usr/bin/librepm", "/etc/apparmor.d/librepm", "/opt/LibrePM"].filter((file) => fs.existsSync(file));
      if (left.length) throw new Error(`Left behind by the removal: ${left.join(", ")}`);
    }
  };
}

function resourcesOf(executable) {
  const folder = path.dirname(executable);
  return process.platform === "darwin" ? path.join(folder, "..", "Resources") : path.join(folder, "resources");
}

function programOf(pid) {
  if (process.platform === "win32") return powershell(`(Get-Process -Id ${pid}).Path`);
  return process.platform === "darwin" ? run("ps", ["-o", "comm=", "-p", String(pid)]) : fs.readlinkSync(`/proc/${pid}/exe`);
}

function alive(pid) {
  try { process.kill(pid, 0); return true; } catch { return false; }
}

function freePort() {
  return new Promise((resolve, reject) => {
    const server = net.createServer().once("error", reject);
    server.listen(0, "127.0.0.1", () => { const { port } = server.address(); server.close(() => resolve(port)); });
  });
}

async function answers(url) {
  try { return (await fetch(url, { signal: AbortSignal.timeout(2000) })).ok; } catch { return false; }
}

/** The person allows the assistants, creates a token and gives an assistant the start command the app shows. */
async function checkAssistantServer(page, api, userId) {
  const send = async (method, route, body) => {
    const response = await fetch(`${api}${route}`, { method, headers: { "Content-Type": "application/json", "X-User-Id": userId }, body: JSON.stringify(body) });
    if (!response.ok) throw new Error(`${method} ${route}: ${response.status} ${await response.text()}`);
    return response.json();
  };
  await send("PUT", "/local-api", { enabled: true, acknowledged: true });
  const { secret } = await send("POST", "/local-api/tokens", { name: "Installed Smoke", scopes: ["projects:read"], expiresInDays: 7 });
  const launch = await page.evaluate(() => globalThis.librepm.mcpLaunch());
  if (!launch) throw new Error("The app does not say how an assistant starts its server");
  const tools = await askAssistantServer({ ...launch, env: { ...launch.env, LIBREPM_TOKEN: secret } });
  if (tools.join() !== "whoami,list_projects,get_project") throw new Error(`Unexpected tools for assistants: ${tools.join(", ")}`);
  return tools;
}

async function checkApp(executable) {
  const { chromium } = require("@playwright/test");
  const work = fs.mkdtempSync(path.join(os.tmpdir(), "librepm-installed-"));
  const data = path.join(work, "data");
  const log = path.join(EVIDENCE, "app.log");
  const output = fs.openSync(log, "w");
  const debug = await freePort();
  const app = spawn(executable, [`--remote-debugging-port=${debug}`, `--user-data-dir=${path.join(work, "electron")}`], {
    cwd: work, env: { ...withoutJava(process.env, process.platform), LIBREPM_DATA_PATH: data },
    detached: process.platform !== "win32", stdio: ["ignore", output, output]
  });
  fs.closeSync(output);
  let failed;
  app.once("error", (error) => { failed = error; });
  const running = () => {
    if (failed) throw failed;
    if (app.exitCode !== null || app.signalCode !== null) throw new Error(`The app stopped by itself: ${app.exitCode ?? app.signalCode}`);
    return true;
  };
  let browser;
  let page;
  try {
    const portFile = path.join(data, "config", "backend.port");
    const backend = await until("Backend address", () => {
      if (!running() || !fs.existsSync(portFile)) return null;
      try { return JSON.parse(fs.readFileSync(portFile, "utf8")); } catch { return null; }
    }, 180000);
    const api = `http://127.0.0.1:${backend.port}/api`;
    await until("Backend answer", () => running() && answers(`${api}/health`), 120000);

    const java = fs.realpathSync.native(programOf(backend.pid));
    const runtime = fs.realpathSync.native(path.join(resourcesOf(executable), "jre"));
    if (!java.startsWith(runtime + path.sep)) throw new Error(`The backend runs ${java}, not the Java runtime of the package`);

    browser = await chromium.connectOverCDP(`http://127.0.0.1:${debug}`);
    const context = browser.contexts()[0];
    const problems = [];
    page = await until("Main window", () => running() && context.pages().find((item) => item.url().includes("/dist/index.html")), 90000);
    page.on("pageerror", (error) => problems.push(error.message));
    await page.locator("#username").waitFor({ timeout: 60000 });
    await page.locator("#username").fill("installed");
    await page.locator("#displayName").fill("Installed Smoke");
    await page.locator("#password").fill("InstalledSmoke123!");
    await page.locator('.onboarding-create button[type="submit"]').click();
    const workspace = page.locator(".onboarding-workspace .profile-card").first();
    const dashboard = page.locator('[data-page="dashboard"]');
    await workspace.or(dashboard).first().waitFor({ timeout: 60000 });
    if (await workspace.isVisible()) await workspace.click();
    await dashboard.waitFor({ timeout: 60000 });
    const users = await (await fetch(`${api}/users`)).json();
    const user = users.find(({ displayName }) => displayName === "Installed Smoke");
    if (!user) throw new Error("The profile created in the window is not in the database");
    const assistants = await checkAssistantServer(page, api, user.id);
    if (problems.length) throw new Error(`Errors in the window: ${problems.join("; ")}`);
    await page.screenshot({ path: path.join(EVIDENCE, "window.png") });

    const session = await browser.newBrowserCDPSession();
    // Not awaited: the app can close the connection before it answers.
    session.send("Browser.close").catch(() => {});
    await until("App stop", () => app.exitCode !== null || app.signalCode !== null, 30000);
    if (app.exitCode !== 0) throw new Error(`The app closed with ${app.exitCode ?? app.signalCode}`);
    await until("Backend stop", () => !alive(backend.pid), 30000);
    return { java, assistants, backendStoppedWithApp: true };
  } catch (error) {
    await page?.screenshot({ path: path.join(EVIDENCE, "failure.png") }).catch(() => {});
    throw error;
  } finally {
    await Promise.race([browser?.close().catch(() => {}), sleep(5000)]);
    if (app.exitCode === null && app.signalCode === null) await stopTree(app);
    fs.rmSync(work, { recursive: true, force: true, maxRetries: 20, retryDelay: 500 });
  }
}

async function main(executable) {
  fs.rmSync(EVIDENCE, { recursive: true, force: true });
  fs.mkdirSync(EVIDENCE, { recursive: true });
  const install = { linux: installOnLinux, win32: installOnWindows, darwin: installOnMac }[process.platform];
  if (!executable && !install) throw new Error("On this system pass the executable of an unpacked app");
  const installed = executable ? { executable: path.resolve(executable), async remove() {} } : install();
  console.log(`Installed: ${installed.executable}`);
  let result;
  try { result = await checkApp(installed.executable); } finally { await installed.remove(); }
  const report = { version, platform: process.platform, arch: process.arch, executable: installed.executable, ...result, removed: !executable };
  fs.writeFileSync(path.join(EVIDENCE, "result.json"), JSON.stringify(report, null, 2) + "\n");
  console.log(JSON.stringify(report, null, 2));
}

/** One line GitHub shows on the page of the run, with the end of the app's own log. */
function annotation(error, log = "") {
  const text = `${error.stack || error}\n--- app log ---\n${log.slice(-2500)}`;
  return `::error title=Installed package::${text.replaceAll("%", "%25").replaceAll("\r", "").replaceAll("\n", "%0A")}`;
}

module.exports = { annotation, askAssistantServer, uninstallCommand, withoutJava };

if (require.main === module) {
  // Only a finished check is a success: Node also ends, with 0, when a promise is left waiting for nothing.
  process.exitCode = 1;
  main(process.argv[2]).then(() => { process.exitCode = 0; }, (error) => {
    const log = path.join(EVIDENCE, "app.log");
    console.error(annotation(error, fs.existsSync(log) ? fs.readFileSync(log, "utf8") : ""));
  });
}
