import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { createRequire } from "node:module";
import test from "node:test";

const require = createRequire(import.meta.url);
const meta = require("../scripts/lib/release-meta.cjs");
const { control } = require("../scripts/deb-finalize.cjs");
const { metainfo, copyright, transactionEnd } = require("../scripts/linux-files.cjs");
const { DEBIAN, older, requirementsOf } = require("../scripts/lib/linux-libraries.cjs");
const desktopDir = path.resolve(import.meta.dirname, "..");
const pkg = meta.readJson(meta.paths.packageJson);
const electron = path.join(desktopDir, "node_modules/electron/dist");

test("the application card speaks every language of the app and lists this version", () => {
  const card = metainfo();
  const languages = fs.readdirSync(path.join(desktopDir, "src/locales")).filter((name) => /^[a-z]{2}$/.test(name));
  assert.equal(languages.length, 8);
  for (const language of languages) {
    const mark = language === "en" ? "" : ` xml:lang="${language}"`;
    assert.ok(card.includes(`<summary${mark}>`) && card.includes(`<p${mark}>`), language);
  }
  assert.match(card, new RegExp(`<release version="${pkg.version.replaceAll(".", "\\.")}" date="\\d{4}-\\d{2}-\\d{2}"/>`));
  assert.ok(card.includes(`<project_license>${pkg.license}</project_license>`));
});

test("the copyright file carries the whole licence, in the form Debian reads", () => {
  const text = copyright("First\r\n\r\n  second  \n");
  assert.ok(text.endsWith("License: AGPL-3.0-only\n First\n .\n   second\n"));
  assert.match(copyright(), /END OF TERMS AND CONDITIONS/);
});

test("the script at the end of an rpm transaction has its names filled in", () => {
  assert.doesNotMatch(transactionEnd(), /\$\{(?:executable|sanitizedProductName)\}/);
  assert.match(transactionEnd(), /^folder='\/opt\/LibrePM'$/m);
});

test("the rpm owns its folders, so removing it leaves none behind", () => {
  const { fpm } = pkg.build.rpm;
  assert.equal(fpm[fpm.indexOf("--directories") + 1], "/opt/LibrePM");
  assert.equal(fpm[fpm.lastIndexOf("--directories") + 1], "/usr/share/licenses/librepm");
});

test("deb and rpm declare every library Electron asks for", { skip: process.platform !== "linux" || !fs.existsSync(electron) }, () => {
  const { libraries, glibc } = requirementsOf(electron);
  assert.ok(libraries.has("libgbm.so.1"));
  const depends = pkg.build.deb.depends.flatMap((item) => item.split(" | "));
  for (const library of libraries.keys()) {
    if (library.startsWith("ld-linux")) continue;
    assert.ok(pkg.build.rpm.depends.includes(`${library}()(64bit)`), `rpm: ${library}`);
    for (const name of DEBIAN[library]) assert.ok(depends.some((item) => item.split(" ")[0] === name), `deb: ${name}`);
  }
  assert.ok(!older(/\(>= ([\d.]+)\)/.exec(pkg.build.deb.depends[0])[1], glibc));
});

test("the deb is described by package.json, never starting with the package name", () => {
  const [synopsis, ...extended] = control("Package: x\nDescription: y\n").split("Description: ")[1].trimEnd().split("\n");
  assert.equal(synopsis, pkg.build.linux.synopsis);
  assert.ok(extended.length > 2);
  for (const line of extended) {
    assert.ok(line.startsWith(" ") && line.length <= 80, line);
    assert.doesNotMatch(line, /^ librepm/i);
  }
});
