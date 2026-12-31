import test from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";

const { locatePeer } = createRequire(import.meta.url)("../electron/suite-peer.cjs");

test("Linux: AssociaGo is found under its present name, and under the one it had until 0.2.27", () => {
  const find = (...files) =>
    locatePeer({
      platform: "linux",
      home: "/home/a",
      env: {},
      fs: {
        exists: (file) => files.includes(file),
        readdir: () => [],
        readFile: () => "",
      },
    })?.command;
  assert.equal(find("/opt/AssociaGo/associago"), "/opt/AssociaGo/associago");
  assert.equal(find("/opt/AssociaGo/associago-desktop"), "/opt/AssociaGo/associago-desktop");
  assert.equal(
    find("/opt/AssociaGo/associago-desktop", "/opt/AssociaGo/associago"),
    "/opt/AssociaGo/associago",
  );
});

test("Windows: the program is found under both names, in the chosen folder and in the default one, without the Start menu", () => {
  const find = (folder, ...files) =>
    locatePeer({
      platform: "win32",
      env: { ProgramFiles: "C:\\Program Files" },
      registry: (_key, value) => (value === "InstallLocation" ? folder : null),
      fs: { exists: (file) => files.some((present) => present.toLowerCase() === file.toLowerCase()) },
    })?.command.toLowerCase();
  const old = "c:\\program files\\associago-desktop\\associago-desktop.exe";
  const present = "c:\\program files\\associago\\associago.exe";
  assert.equal(find("C:\\Program Files\\associago-desktop", old), old);
  assert.equal(find(null, old), old);
  assert.equal(find("C:\\Program Files\\associago", present), present);
  assert.equal(find(null, old, present), present);
  assert.equal(find("D:\\Suite", "D:\\Suite\\associago-desktop.exe"), "d:\\suite\\associago-desktop.exe");
  assert.equal(find(null), undefined);
});
