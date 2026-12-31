import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { createRequire } from "node:module";
import test from "node:test";

const require = createRequire(import.meta.url);
const { transactionEnd } = require("../scripts/linux-files.cjs");
const skip = process.platform !== "linux";
const DURING = "--install /usr/bin/librepm librepm /usr/bin/librepm 1";
// The same text runs with the files in place and at the end of the transaction, which knows it is the end.
const remove = fs.readFileSync(new URL("../scripts/linux/after-remove.tpl", import.meta.url), "utf8").replaceAll("${executable}", "librepm").replaceAll("${sanitizedProductName}", "LibrePM");
const install = transactionEnd().replace("stage='end'", "stage='files'");

/** Runs the script the way RPM or dpkg do, over a folder of its own, and answers what it asked of update-alternatives. */
function asked(script, argument, prepare = () => {}) {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "librepm-scripts-"));
  try {
    for (const folder of ["usr/bin", "etc/apparmor.d", "opt/LibrePM", "tools"]) fs.mkdirSync(path.join(root, folder), { recursive: true });
    fs.writeFileSync(path.join(root, "opt/LibrePM/chrome-sandbox"), "");
    fs.writeFileSync(path.join(root, "tools/update-alternatives"), `#!/bin/sh\necho "$*" >> "${root}/asked"\n`, { mode: 0o755 });
    for (const tool of ["apparmor_status", "update-mime-database", "update-desktop-database"]) fs.writeFileSync(path.join(root, "tools", tool), "#!/bin/sh\nexit 1\n", { mode: 0o755 });
    fs.writeFileSync(path.join(root, "asked"), "");
    prepare(root);
    const text = script.replace(/\/(?=usr\/bin\/|etc\/|opt\/)/g, `${root}/`);
    const run = spawnSync("/bin/sh", ["-s", argument], { input: text, encoding: "utf8", env: { PATH: `${root}/tools:/usr/bin:/bin` } });
    assert.equal(run.status, 0, run.stderr);
    return fs.readFileSync(path.join(root, "asked"), "utf8").replaceAll(root, "").split("\n").filter(Boolean);
  } finally {
    fs.rmSync(root, { recursive: true, force: true });
  }
}

test("on an rpm upgrade the removal script of an old version finds the entry it withdraws", { skip }, () => {
  const calls = asked(install, "2");
  assert.ok(calls.includes("--install /usr/bin/librepm librepm /opt/LibrePM/librepm 100"));
  assert.equal(calls.at(-1), DURING);
});

test("that entry is made only then, and the end of the transaction takes it away", { skip }, () => {
  for (const [script, argument] of [[install, "1"], [install, "configure"], [transactionEnd(), "2"]]) {
    const calls = asked(script, argument);
    assert.ok(!calls.includes(DURING), argument);
    assert.equal(calls.at(-1), "--remove librepm /usr/bin/librepm");
  }
});

test("a removal takes both entries away, an upgrade none", { skip }, () => {
  assert.deepEqual(asked(remove, "0"), ["--remove librepm /usr/bin/librepm", "--remove librepm /opt/LibrePM/librepm"]);
  assert.deepEqual(asked(remove, "1"), []);
});
