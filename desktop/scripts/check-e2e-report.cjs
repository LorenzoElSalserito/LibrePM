const fs = require("node:fs");
const path = require("node:path");

const report = JSON.parse(
  fs.readFileSync(path.resolve(__dirname, "..", "test-results", "e2e-results.json"), "utf8"),
);
const stats = report.stats;
if (
  !stats ||
  !Number.isSafeInteger(stats.expected) ||
  stats.expected < 1 ||
  !Array.isArray(report.errors) ||
  report.errors.length !== 0 ||
  stats.skipped !== 0 ||
  stats.unexpected !== 0 ||
  stats.flaky !== 0
) {
  console.error(
    "Certificazione E2E rifiutata: richiesti test eseguiti, nessun errore, skip o retry instabile.",
    stats,
  );
  process.exitCode = 1;
} else {
  console.log(`E2E verificati: ${stats.expected} superati, nessuno saltato o instabile.`);
}
