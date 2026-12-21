import { test } from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { buildSbom, integrityHash, npmPurl } = require("../scripts/sbom.cjs");

test("the bill of materials lists the backend, the shipped npm packages, Electron and the Java runtime", () => {
    const lock = {
        packages: {
            "": { version: "0.2.26" },
            "node_modules/react": { version: "18.3.1", integrity: "sha512-" + Buffer.from("react").toString("base64") },
            "node_modules/@popperjs/core": { version: "2.11.8" },
            "node_modules/electron": { version: "32.3.3", dev: true },
            "node_modules/vite": { version: "5.4.0", dev: true },
            "node_modules/a/node_modules/react": { version: "18.3.1" },
        },
    };
    const sbom = buildSbom({
        version: "0.2.26",
        backend: [{ group: "org.springframework.boot", name: "spring-boot", version: "3.4.0", sha256: "ab".repeat(32) }],
        lock,
        licenseOf: (lockPath) => (lockPath === "node_modules/react" ? "MIT" : null),
        jreRelease: 'JAVA_VERSION="21.0.12.1"\nMODULES="java.base java.sql"\n',
        timestamp: "2026-12-19T00:00:00Z",
        serial: "00000000-0000-4000-8000-000000000000",
    });
    assert.equal(sbom.bomFormat, "CycloneDX");
    assert.equal(sbom.specVersion, "1.5");
    assert.equal(sbom.metadata.component.version, "0.2.26");
    assert.equal(sbom.metadata.component.licenses[0].expression, "AGPL-3.0-only");
    const refs = sbom.components.map((c) => c["bom-ref"]);
    assert.deepEqual(refs, [
        "pkg:maven/org.springframework.boot/spring-boot@3.4.0",
        "pkg:npm/react@18.3.1",
        "pkg:npm/%40popperjs/core@2.11.8",
        "pkg:npm/electron@32.3.3",
        "librepm-jre@21.0.12.1",
    ], "devDependencies left out except Electron; a package installed twice at one version listed once");
    const react = sbom.components[1];
    assert.deepEqual(react.licenses, [{ expression: "MIT" }]);
    assert.deepEqual(react.hashes, [{ alg: "SHA-512", content: Buffer.from("react").toString("hex") }]);
    assert.equal(sbom.components[0].hashes[0].alg, "SHA-256");
    assert.equal(sbom.components[3].type, "framework");
    assert.equal(sbom.components[4].properties.find((p) => p.name === "librepm:modules").value, "java.base java.sql");
});

test("hashes and package URLs follow the CycloneDX and purl rules", () => {
    assert.deepEqual(integrityHash("sha1-" + Buffer.from([1, 2]).toString("base64")), [{ alg: "SHA-1", content: "0102" }]);
    assert.deepEqual(integrityHash("md5-abc"), []);
    assert.deepEqual(integrityHash(undefined), []);
    assert.equal(npmPurl("@scope/pkg", "1.0.0"), "pkg:npm/%40scope/pkg@1.0.0");
    assert.equal(npmPurl("left-pad", "1.3.0"), "pkg:npm/left-pad@1.3.0");
});

test("a lockfile entry with several hashes keeps them all, and a free-text license is a name, not an expression", () => {
    const two = `sha512-${Buffer.from([3]).toString("base64")} sha1-${Buffer.from([4]).toString("base64")}`;
    assert.deepEqual(integrityHash(two), [{ alg: "SHA-512", content: "03" }, { alg: "SHA-1", content: "04" }]);
    const licenses = { "node_modules/a": "(MIT OR Apache-2.0)", "node_modules/b": "SEE LICENSE IN LICENSE.md", "node_modules/c": "UNLICENSED" };
    const sbom = buildSbom({
        version: "0.2.26", backend: [], licenseOf: (lockPath) => licenses[lockPath] ?? null,
        lock: { packages: { "": {}, "node_modules/a": { version: "1.0.0" }, "node_modules/b": { version: "1.0.0" }, "node_modules/c": { version: "1.0.0" } } },
        timestamp: "2026-12-19T00:00:00Z", serial: "00000000-0000-4000-8000-000000000000",
    });
    assert.deepEqual(sbom.components.map((c) => c.licenses), [
        [{ expression: "(MIT OR Apache-2.0)" }],
        [{ license: { name: "SEE LICENSE IN LICENSE.md" } }],
        [{ license: { name: "UNLICENSED" } }],
    ]);
});
