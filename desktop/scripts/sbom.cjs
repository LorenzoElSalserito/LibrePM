"use strict";

/**
 * Software bill of materials of the desktop packages, CycloneDX 1.5 JSON: the libraries of the backend JAR (from the
 * Gradle task writeSbomComponents), the npm packages the app ships (package-lock.json, devDependencies left out),
 * Electron, which runs the app, and the Java runtime included in the packages. No dependency beyond Node.
 *
 *   node scripts/sbom.cjs            writes build-resources/sbom/librepm-sbom.cdx.json (bundled in the packages)
 */

const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const SBOM_FILE = "librepm-sbom.cdx.json";

const SRI_ALGORITHMS = { sha512: "SHA-512", sha384: "SHA-384", sha256: "SHA-256", sha1: "SHA-1" };

/** The SRI integrity of the lockfile ("sha512-<base64>", possibly several separated by spaces) as CycloneDX hashes. */
function integrityHash(integrity) {
    return String(integrity || "").split(/\s+/).flatMap((one) => {
        const match = /^(sha512|sha384|sha256|sha1)-([A-Za-z0-9+/=]+)$/.exec(one);
        return match ? [{ alg: SRI_ALGORITHMS[match[1]], content: Buffer.from(match[2], "base64").toString("hex") }] : [];
    });
}

/** An SPDX expression goes in `expression`; free text ("SEE LICENSE IN ...") only as a license name. */
function licenseEntry(license) {
    const spdx = /^\(?[A-Za-z0-9.+-]+\)?( (AND|OR|WITH) \(?[A-Za-z0-9.+-]+\)?)*$/.test(license) && !/^(SEE[ -]|UNLICENSED$)/i.test(license);
    return spdx ? { expression: license } : { license: { name: license } };
}

function npmPurl(name, version) {
    const encoded = name.startsWith("@") ? `%40${name.slice(1)}` : name;
    return `pkg:npm/${encoded}@${version}`;
}

/** The name a lockfile path installs: the part after the last node_modules/. */
function packageName(lockPath) {
    return lockPath.slice(lockPath.lastIndexOf("node_modules/") + "node_modules/".length);
}

/**
 * The document. `backend` is the Gradle list ({group, name, version, sha256}); `lock` the parsed package-lock.json;
 * `licenseOf(lockPath)` the license an installed package declares, or null; `jreRelease` the text of the runtime's
 * release file, or null.
 */
function buildSbom({ version, backend, lock, licenseOf = () => null, jreRelease = null, timestamp, serial }) {
    const components = [];
    const seen = new Set();
    const add = (component) => {
        if (seen.has(component["bom-ref"])) return;
        seen.add(component["bom-ref"]);
        components.push(component);
    };
    for (const lib of backend) {
        const purl = `pkg:maven/${lib.group}/${lib.name}@${lib.version}`;
        add({ type: "library", "bom-ref": purl, group: lib.group, name: lib.name, version: lib.version, purl,
            hashes: lib.sha256 ? [{ alg: "SHA-256", content: lib.sha256 }] : [], properties: [{ name: "librepm:part", value: "backend" }] });
    }
    for (const [lockPath, entry] of Object.entries(lock.packages || {})) {
        if (!lockPath.includes("node_modules/") || !entry.version) continue;
        const name = packageName(lockPath);
        // devDependencies are not in the packages, except Electron: it is the runtime of the app.
        if (entry.dev && name !== "electron") continue;
        const purl = npmPurl(name, entry.version);
        const license = licenseOf(lockPath);
        add({ type: name === "electron" ? "framework" : "library", "bom-ref": purl, name, version: entry.version, purl,
            hashes: integrityHash(entry.integrity),
            ...(license ? { licenses: [licenseEntry(license)] } : {}),
            properties: [{ name: "librepm:part", value: name === "electron" ? "runtime" : "desktop" }] });
    }
    const jreVersion = /^JAVA_VERSION="([^"]+)"/m.exec(jreRelease || "")?.[1];
    if (jreVersion) {
        add({ type: "platform", "bom-ref": `librepm-jre@${jreVersion}`, name: "OpenJDK runtime (jlink)", version: jreVersion,
            properties: [{ name: "librepm:part", value: "runtime" },
                { name: "librepm:modules", value: /^MODULES="([^"]+)"/m.exec(jreRelease)?.[1] || "" }] });
    }
    return {
        bomFormat: "CycloneDX",
        specVersion: "1.5",
        serialNumber: `urn:uuid:${serial}`,
        version: 1,
        metadata: {
            timestamp,
            tools: { components: [{ type: "application", name: "librepm-sbom", version: "1" }] },
            component: { type: "application", "bom-ref": `pkg:generic/librepm@${version}`, name: "LibrePM", version,
                purl: `pkg:generic/librepm@${version}`, licenses: [{ expression: "AGPL-3.0-only" }] },
        },
        components,
    };
}

function main() {
    const desktop = path.resolve(__dirname, "..");
    const repo = path.resolve(desktop, "..");
    const version = JSON.parse(fs.readFileSync(path.join(desktop, "package.json"), "utf8")).version;
    const backendFile = path.join(repo, "build", "sbom", "backend-components.json");
    if (!fs.existsSync(backendFile)) throw new Error("build/sbom/backend-components.json missing: run ./gradlew writeSbomComponents");
    const jreFile = path.join(desktop, "build-resources", "jre", "release");
    const licenseOf = (lockPath) => {
        try {
            const license = JSON.parse(fs.readFileSync(path.join(desktop, lockPath, "package.json"), "utf8")).license;
            return typeof license === "string" ? license : null;
        } catch {
            return null;
        }
    };
    const sbom = buildSbom({
        version,
        backend: JSON.parse(fs.readFileSync(backendFile, "utf8")),
        lock: JSON.parse(fs.readFileSync(path.join(desktop, "package-lock.json"), "utf8")),
        licenseOf,
        jreRelease: fs.existsSync(jreFile) ? fs.readFileSync(jreFile, "utf8") : null,
        timestamp: new Date().toISOString(),
        serial: crypto.randomUUID(),
    });
    const out = path.join(desktop, "build-resources", "sbom", SBOM_FILE);
    fs.mkdirSync(path.dirname(out), { recursive: true });
    fs.writeFileSync(out, JSON.stringify(sbom, null, 2) + "\n");
    console.log(`[sbom] ${sbom.components.length} components -> ${path.relative(desktop, out)}`);
}

if (require.main === module) {
    try {
        main();
    } catch (error) {
        console.error(`[sbom] ${error.message}`);
        process.exit(1);
    }
}

module.exports = { buildSbom, integrityHash, npmPurl, SBOM_FILE };
