import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const desktopDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const versionFiles = ["package.json", "package-lock.json", "../build.gradle", "../CHANGELOG.md", "scripts/release-history.json"]
  .map((file) => path.join(desktopDir, file));

test("an unknown option stops the version script before it writes anything", () => {
  const before = versionFiles.map((file) => fs.readFileSync(file, "utf8"));
  for (const option of ["--help", "-h", "--patch"]) {
    const result = spawnSync(process.execPath, ["scripts/version-bump.cjs", option], { cwd: desktopDir, encoding: "utf8" });
    assert.equal(result.status, 1, `${option}: ${result.stdout}${result.stderr}`);
    assert.match(result.stderr, /opzione sconosciuta/);
    assert.doesNotMatch(result.stdout, /->/);
  }
  assert.deepEqual(versionFiles.map((file) => fs.readFileSync(file, "utf8")), before);
});

test("the known options still run", () => {
  const result = spawnSync(process.execPath, ["scripts/version-bump.cjs", "--no-bump", "--dry-run"], { cwd: desktopDir, encoding: "utf8" });
  assert.equal(result.status, 0, result.stderr);
  assert.match(result.stdout, /dry-run/);
});
