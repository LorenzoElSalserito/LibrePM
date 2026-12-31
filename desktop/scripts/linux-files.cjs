#!/usr/bin/env node
/**
 * The files the Linux packages carry besides the app: the card shown by software centres (AppStream), the
 * copyright file with the whole licence, and the script the rpm runs when an installation or an upgrade ends.
 */
const fs = require("fs");
const path = require("path");
const meta = require("./lib/release-meta.cjs");

const APP_ID = "io.github.lorenzoelsalserito.LibrePM";
const OUTPUT = path.join(meta.paths.desktopDir, "build-resources", "linux");
const RELEASES = 10;
const pkg = meta.readJson(meta.paths.packageJson);
const texts = meta.readJson(path.join(__dirname, "linux", "appstream-texts.json"));

const xml = (text) => String(text).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
const lang = (code) => (code === "en" ? "" : ` xml:lang="${code}"`);

function metainfo(history = meta.history()) {
  const site = pkg.repository.url;
  const languages = Object.keys(texts);
  const releases = history.releases.slice(0, RELEASES)
    .map(({ version, date }) => `    <release version="${version}" date="${meta.isoDate(new Date(date))}"/>`);
  return `<?xml version="1.0" encoding="UTF-8"?>
<component type="desktop-application">
  <id>${APP_ID}</id>
  <metadata_license>CC0-1.0</metadata_license>
  <project_license>${pkg.license}</project_license>
  <name>LibrePM</name>
${languages.map((code) => `  <summary${lang(code)}>${xml(texts[code].summary)}</summary>`).join("\n")}
  <developer id="io.github.lorenzoelsalserito">
    <name>${xml(pkg.author.name)}</name>
  </developer>
  <description>
${languages.map((code) => `    <p${lang(code)}>${xml(texts[code].description)}</p>`).join("\n")}
  </description>
  <launchable type="desktop-id">librepm.desktop</launchable>
  <icon type="stock">librepm</icon>
  <categories>
    <category>Office</category>
    <category>ProjectManagement</category>
  </categories>
  <url type="homepage">${site}</url>
  <url type="bugtracker">${site}/issues</url>
  <content_rating type="oars-1.1"/>
  <releases>
${releases.join("\n")}
  </releases>
</component>
`;
}

/** Debian Policy 12.5: a licence missing from /usr/share/common-licenses, as the AGPL is, must be in this file as a whole. */
function copyright(license = fs.readFileSync(meta.paths.license, "utf8")) {
  const holder = `${pkg.author.name} <${pkg.author.email}>`;
  const body = license.replace(/\r\n/g, "\n").trimEnd().split("\n").map((line) => (line.trim() ? ` ${line.trimEnd()}` : " ."));
  return [
    "Format: https://www.debian.org/doc/packaging-manuals/copyright-format/1.0/",
    "Upstream-Name: LibrePM", `Upstream-Contact: ${holder}`, `Source: ${pkg.repository.url}`, "",
    "Files: *", `Copyright: 2026 ${holder}`, `License: ${pkg.license}`, ...body, ""
  ].join("\n");
}

/** electron-builder fills these names in for its own hooks; RPM's last hook has to be filled in here. */
function transactionEnd() {
  const names = { sanitizedProductName: pkg.build.productName, executable: pkg.build.executableName };
  return fs.readFileSync(path.join(__dirname, "linux", "after-install.tpl"), "utf8")
    .replace(/\$\{([a-zA-Z]+)\}/g, (match, name) => names[name] || match)
    .replace("stage='files'", "stage='end'");
}

function write(folder = OUTPUT) {
  fs.mkdirSync(folder, { recursive: true });
  fs.writeFileSync(path.join(folder, `${APP_ID}.metainfo.xml`), metainfo());
  fs.writeFileSync(path.join(folder, "copyright"), copyright());
  fs.writeFileSync(path.join(folder, "posttrans.sh"), transactionEnd());
}

if (require.main === module) {
  write();
  console.log(`[linux-files] ${path.relative(meta.paths.desktopDir, OUTPUT)}`);
}
module.exports = { APP_ID, metainfo, copyright, transactionEnd, write };
