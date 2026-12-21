package com.lorenzodm.librepm.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Upgrades never start without a copy, and a failure leaves a report for the recovery screen. */
class UpgradeGuardTest {
    @TempDir Path data;
    private final ObjectMapper json = new ObjectMapper();

    private String url() {
        return "jdbc:sqlite:" + data.resolve("librepm.db");
    }

    private Flyway flyway(String target, String... extra) {
        var locations = new java.util.ArrayList<>(List.of("classpath:db/migration"));
        locations.addAll(List.of(extra));
        var config = Flyway.configure().dataSource(url(), null, null).locations(locations.toArray(String[]::new));
        if (target != null) config.target(target);
        return config.load();
    }

    private void seedVersion68() throws Exception {
        flyway("68").migrate();
        try (Connection c = DriverManager.getConnection(url()); Statement sql = c.createStatement()) {
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('u','ada','h','2024-01-01','2024-01-01')");
        }
    }

    private List<Path> backups() throws Exception {
        Path dir = data.resolve("backups");
        if (!Files.isDirectory(dir)) return List.of();
        try (var files = Files.list(dir)) {
            return files.filter(p -> p.getFileName().toString().startsWith("pre-migration_")).sorted().toList();
        }
    }

    @Test
    void pendingMigrationsOnAnExistingDatabaseAreBackedUpFirst() throws Exception {
        seedVersion68();
        Files.createDirectories(data.resolve("config"));
        Files.writeString(data.resolve("config/startup-failure.json"), "{}");

        new UpgradeGuard(data.toString(), json).upgrade(flyway(null));

        List<Path> copies = backups();
        assertEquals(1, copies.size());
        assertTrue(copies.get(0).getFileName().toString().matches("pre-migration_v68_\\d{8}_\\d{6}\\.db"));
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + copies.get(0)); Statement sql = c.createStatement();
             ResultSet rs = sql.executeQuery("SELECT (SELECT max(CAST(version AS INTEGER)) FROM flyway_schema_history), (SELECT username FROM users)")) {
            assertTrue(rs.next());
            assertEquals(68, rs.getInt(1), "the copy holds the database as it was before the upgrade");
            assertEquals("ada", rs.getString(2));
        }
        assertFalse(Files.exists(data.resolve("config/startup-failure.json")), "a successful upgrade removes the old report");
    }

    @Test
    void noCopyForANewDatabaseOrWhenNothingIsPending() throws Exception {
        UpgradeGuard guard = new UpgradeGuard(data.toString(), json);
        guard.upgrade(flyway(null));
        guard.upgrade(flyway(null));
        assertTrue(backups().isEmpty());
    }

    @Test
    void failedMigrationWritesTheReportWithTheBackup() throws Exception {
        seedVersion68();
        Path broken = Files.createDirectories(data.resolve("broken"));
        Files.writeString(broken.resolve("V9999__broken.sql"), "INSERT INTO table_that_does_not_exist VALUES (1);");

        UpgradeGuard guard = new UpgradeGuard(data.toString(), json);
        assertThrows(RuntimeException.class, () -> guard.upgrade(flyway(null, "filesystem:" + broken)));

        JsonNode report = json.readTree(data.resolve("config/startup-failure.json").toFile());
        assertEquals(1, report.get("schemaVersion").asInt());
        assertEquals("migration", report.get("phase").asText());
        assertEquals("68", report.get("fromVersion").asText());
        assertEquals("9999", report.get("targetVersion").asText());
        assertEquals(backups().get(0).toAbsolutePath().toString(), report.get("backup").asText());
        assertTrue(report.get("error").asText().length() <= 600);
        assertTrue(report.get("error").asText().contains("table_that_does_not_exist"));
        assertFalse(report.get("at").asText().isBlank());

        // Every retry copies the database as it is now and names that copy, so a restore never brings back
        // older data; the copy made before the first attempt survives any number of retries.
        String firstCopy = backups().get(0).toAbsolutePath().toString();
        for (int retry = 0; retry < 7; retry++) {
            Thread.sleep(1100);
            assertThrows(RuntimeException.class, () -> guard.upgrade(flyway(null, "filesystem:" + broken)));
        }
        List<Path> copies = backups();
        assertEquals(UpgradeGuard.KEEP_BACKUPS + 1, copies.size(), "five most recent plus the first one");
        assertTrue(copies.stream().anyMatch(p -> p.toAbsolutePath().toString().equals(firstCopy)));
        report = json.readTree(data.resolve("config/startup-failure.json").toFile());
        assertEquals(copies.get(copies.size() - 1).toAbsolutePath().toString(), report.get("backup").asText());
        if (!System.getProperty("os.name").toLowerCase().contains("win")) {
            assertEquals("rwx------", java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(data.resolve("backups"))));
            assertEquals("rw-------", java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(copies.get(0))));
        }

        // Once an upgrade succeeds, the report and the marker go away and the next update copies again.
        Files.delete(broken.resolve("V9999__broken.sql"));
        guard.upgrade(flyway(null, "filesystem:" + broken));
        assertFalse(Files.exists(data.resolve("config/startup-failure.json")));
        assertFalse(Files.exists(data.resolve("backups/upgrade-in-progress.json")));
    }

    @Test
    void failedBackupStopsTheUpgrade() throws Exception {
        seedVersion68();
        Files.writeString(data.resolve("backups"), "a file where the backup folder should be");

        UpgradeGuard guard = new UpgradeGuard(data.toString(), json);
        assertThrows(IllegalStateException.class, () -> guard.upgrade(flyway(null)));

        JsonNode report = json.readTree(data.resolve("config/startup-failure.json").toFile());
        assertEquals("backup", report.get("phase").asText());
        assertTrue(report.get("backup").isNull());
        try (Connection c = DriverManager.getConnection(url()); Statement sql = c.createStatement();
             ResultSet rs = sql.executeQuery("SELECT max(CAST(version AS INTEGER)) FROM flyway_schema_history")) {
            assertTrue(rs.next());
            assertEquals(68, rs.getInt(1), "no migration runs without a copy");
        }
    }

    @Test
    void onlyTheLastFiveCopiesAreKept() throws Exception {
        seedVersion68();
        Path dir = Files.createDirectories(data.resolve("backups"));
        for (int i = 0; i < 6; i++) {
            Path old = Files.writeString(dir.resolve("pre-migration_v1_2020010" + i + "_000000.db"), "old");
            Files.setLastModifiedTime(old, FileTime.fromMillis(1_000_000L * (i + 1)));
        }
        Files.writeString(dir.resolve("user-backup.db"), "kept");

        new UpgradeGuard(data.toString(), json).upgrade(flyway(null));

        List<Path> copies = backups();
        assertEquals(5, copies.size());
        assertTrue(copies.stream().anyMatch(p -> p.getFileName().toString().startsWith("pre-migration_v68_")));
        assertFalse(Files.exists(dir.resolve("pre-migration_v1_20200100_000000.db")));
        assertFalse(Files.exists(dir.resolve("pre-migration_v1_20200101_000000.db")));
        assertTrue(Files.exists(dir.resolve("user-backup.db")), "only automatic copies are pruned");
    }

    @Test
    void errorChainIsOneLineAndCapped() {
        var error = new IllegalStateException("outer\nline", new RuntimeException("x".repeat(900)));
        String text = UpgradeGuard.describe(error);
        assertFalse(text.contains("\n"));
        assertEquals(600, text.length());
        assertTrue(text.startsWith("IllegalStateException: outer line <- RuntimeException: "));
    }
}
