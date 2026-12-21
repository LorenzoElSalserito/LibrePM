import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const desktopDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const source = fs.readFileSync(path.join(desktopDir, "scripts", "package-prepare.cjs"), "utf8");
const stagingSource = fs.readFileSync(path.join(desktopDir, "scripts", "prepare-self-contained.cjs"), "utf8");

const steps = [...source.matchAll(/run\("([^"]+)"/g)].map((match) => match[1]);

test("the SBOM is written after staging empties build-resources and before the packaging check", () => {
  assert.match(stagingSource, /fs\.rmSync\(stagingDir, \{ recursive: true, force: true \}\)/, "staging still empties build-resources");
  const staging = steps.indexOf("staging self-contained");
  const sbom = steps.indexOf("SBOM");
  const check = steps.indexOf("verifica packaging");
  assert.ok(staging >= 0 && sbom >= 0 && check >= 0, `steps: ${steps.join(", ")}`);
  assert.ok(steps.indexOf("SBOM backend") < sbom, "backend components are listed before the SBOM is built");
  assert.ok(staging < sbom, "the SBOM must follow staging, which deletes build-resources");
  assert.ok(sbom < check, "the packaging check must see the SBOM");
});
