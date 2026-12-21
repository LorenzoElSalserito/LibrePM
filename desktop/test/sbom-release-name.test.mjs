import assert from "node:assert/strict";
import { createRequire } from "node:module";
import test from "node:test";

const require = createRequire(import.meta.url);
const { sbomFileName } = require("../scripts/after-all-artifact-build.cjs");

test("each system publishes its bill of materials under its own name", () => {
  const names = ["linux", "win32", "darwin"].map((platform) => sbomFileName("1.2.3", platform));
  assert.deepEqual(names, ["librepm_v1.2.3-linux.cdx.json", "librepm_v1.2.3-windows.cdx.json", "librepm_v1.2.3-macos.cdx.json"]);
  assert.equal(new Set(names).size, 3, "the release gathers the three files in one folder");
});
