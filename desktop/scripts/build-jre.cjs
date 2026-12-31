const fs = require("fs");
const path = require("path");
const { spawnSync } = require("child_process");
const { DEBIAN, requirementsOf } = require("./lib/linux-libraries.cjs");

const desktopDir = path.resolve(__dirname, "..");
const outputDir = path.join(desktopDir, "jre");

const modules = [
  "java.base",
  "java.desktop",
  "java.instrument",
  "java.logging",
  "java.management",
  "java.naming",
  "java.net.http",
  "java.prefs",
  "java.rmi",
  "java.scripting",
  "java.security.jgss",
  "java.sql",
  "java.xml",
  "jdk.unsupported",
  "jdk.crypto.ec",
  "jdk.localedata"
];

fs.rmSync(outputDir, { recursive: true, force: true });

const result = spawnSync(
  "jlink",
  [
    "--add-modules",
    modules.join(","),
    "--compress=2",
    "--no-header-files",
    "--no-man-pages",
    "--strip-debug",
    "--output",
    outputDir
  ],
  {
    cwd: desktopDir,
    stdio: "inherit",
    shell: process.platform === "win32"
  }
);

if (result.status !== 0) {
  process.exit(result.status ?? 1);
}

// The runtime travels with the app: one taken from a JDK built for a single distribution leans on the image and font
// libraries of that distribution, and does not work on the others.
if (process.platform === "linux") {
  const foreign = [...requirementsOf(outputDir).libraries.keys()].filter((name) => !DEBIAN[name]);
  if (foreign.length) {
    console.error(`[build-jre] This JDK needs ${foreign.join(", ")}. Use a portable one, such as Eclipse Temurin 21 (JAVA_HOME and PATH).`);
    process.exit(1);
  }
}
