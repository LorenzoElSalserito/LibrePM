const { spawn } = require("node:child_process");
const windows = process.platform === "win32";

const cleanups = new Map();

function stopTree(child) {
  if (!child.pid) return Promise.resolve();
  if (cleanups.has(child.pid)) return cleanups.get(child.pid);
  const cleanup = new Promise((resolve) => {
    if (windows) {
      const killer = spawn("taskkill", ["/PID", String(child.pid), "/T", "/F"], {
        stdio: "ignore",
      });
      killer.once("exit", resolve);
      killer.once("error", () => {
        child.kill();
        resolve();
      });
      return;
    }
    function signal(signalName) {
      try {
        process.kill(-child.pid, signalName);
        return true;
      } catch (error) {
        if (error.code !== "ESRCH") console.error(`[dev] ${error.message}`);
        return false;
      }
    }
    if (!signal("SIGTERM")) {
      resolve();
      return;
    }
    const deadline = Date.now() + 10000;
    function check() {
      // A group can outlive its leader. Keep escalation until the whole group exits.
      if (!signal(0)) {
        resolve();
        return;
      }
      if (Date.now() >= deadline) {
        signal("SIGKILL");
        resolve();
        return;
      }
      setTimeout(check, 100);
    }
    check();
  });
  cleanups.set(child.pid, cleanup);
  return cleanup;
}

module.exports = { stopTree };
