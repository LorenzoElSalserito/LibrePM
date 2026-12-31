const fs = require("fs");
const path = require("path");
const { spawnSync } = require("child_process");
const meta = require("./lib/release-meta.cjs");
const { verify } = require("./verify-linux-packages.cjs");

const SYSTEMS = { linux: "linux", win32: "windows", darwin: "macos" };

function sbomFileName(version, platform) {
  return `librepm_v${version}-${SYSTEMS[platform] || platform}.cdx.json`;
}

exports.sbomFileName = sbomFileName;
exports.default = async function afterAllArtifactBuild(context) {
  const debs = (context.artifactPaths || []).filter((file) => file.endsWith(".deb"));
  for (const deb of debs) {
    const available = spawnSync("sh", ["-c", "command -v fakeroot"], { stdio: "ignore" }).status === 0;
    if (!available) throw new Error("fakeroot richiesto per finalizzare pacchetto .deb");
    const result = spawnSync("fakeroot", [process.execPath, path.join(__dirname, "deb-finalize.cjs"), deb], { stdio: "inherit" });
    if (result.error || result.status !== 0) throw result.error || new Error(`deb-finalize exit ${result.status}`);
  }
  verify((context.artifactPaths || []).filter((file) => /\.(?:deb|rpm|AppImage)$/.test(file)));
  // The bill of materials the packages carry, also next to them as a release file. Each system bundles its own
  // Java runtime, so the name says which system it describes: the release gathers all three side by side.
  const sbom = path.join(__dirname, "..", "build-resources", "sbom", "librepm-sbom.cdx.json");
  const outDir = context.outDir || path.join(__dirname, "..", "dist-electron");
  const version = JSON.parse(fs.readFileSync(path.join(__dirname, "..", "package.json"), "utf8")).version;
  const published = path.join(outDir, sbomFileName(version, process.platform));
  fs.copyFileSync(sbom, published);
  if (fs.existsSync(meta.paths.pending)) fs.rmSync(meta.paths.pending);
  return [published];
};
