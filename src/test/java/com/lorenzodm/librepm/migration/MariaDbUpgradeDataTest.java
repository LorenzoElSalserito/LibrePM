package com.lorenzodm.librepm.migration;

import ch.vorburger.mariadb4j.DB;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.config.UpgradeGuard;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.lorenzodm.librepm.qa.LegacyDatabaseFixture;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Shared MariaDB databases get the same upgrade as local ones: sponsors and donors move into a project,
 * the ones placed by default are listed for review once, and system roles get the project permissions.
 */
class MariaDbUpgradeDataTest {
    private static final String ATTACHMENT_ID = "0123abcd-0000-1111-2222-333344445555";
    private static final String LONG_ATTACHMENT = ATTACHMENT_ID + "-" + "board-".repeat(30) + "minutes.pdf";
    @TempDir Path directory;

    @Test
    void olderAndNewerSharedDatabasesUpgradeWithoutLossOrDuplicates() throws Exception {
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder();
        configuration.setPort(0);
        configuration.setBaseDir(directory.resolve("mariadb-base").toFile());
        configuration.setDataDir(directory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        try {
            database.start();

            // Shared database provisioned from an older release (SQLite schema V68).
            Path legacy = directory.resolve("legacy");
            LegacyDatabaseFixture.main(new String[]{legacy.toString()});
            String older = configuration.getURL("librepm_older") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(legacy.resolve("librepm.db"), new DriverManagerDataSource(older, "root", ""), false);
            vendorFlyway(older).baseline();
            // The shared update itself runs behind the same safety net: a streamed copy of every table first.
            Path data = directory.resolve("guard");
            new UpgradeGuard(data.toString(), new ObjectMapper()).upgrade(vendorFlyway(older));
            Path copy;
            try (var files = Files.list(data.resolve("backups"))) {
                copy = files.filter(f -> f.getFileName().toString().matches("pre-migration_v0_\\d{8}_\\d{6}\\.zip")).findFirst().orElseThrow();
            }
            try (var zip = new ZipFile(copy.toFile())) {
                String sponsors = new String(zip.getInputStream(zip.getEntry("sponsors.jsonl")).readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(sponsors.contains("Fondazione Alfa"));
                assertNotNull(zip.getEntry("projects.jsonl"));
            }
            assertFalse(Files.exists(data.resolve("config/startup-failure.json")));
            try (Connection connection = DriverManager.getConnection(older, "root", ""); Statement sql = connection.createStatement()) {
                assertEquals("legacy-oldest", value(sql, "SELECT project_id FROM sponsors WHERE id='legacy-sponsor'"));
                assertEquals("legacy-oldest", value(sql, "SELECT project_id FROM donors WHERE id='legacy-donor'"));
                assertEquals("2", value(sql, "SELECT count(*) FROM data_review_items WHERE status='OPEN' AND kind='PROJECT_ASSIGNED_BY_DEFAULT'"));
                assertEquals("Fondazione Alfa", value(sql, "SELECT details FROM data_review_items WHERE id='v69-sponsor-legacy-sponsor'"));
                assertEquals("1", value(sql, "SELECT count(*) FROM permission_policies WHERE role_id='role-lead' AND permission='PROJECT_WRITE'"));
                assertEquals("0", value(sql, "SELECT count(*) FROM permission_policies WHERE role_id='role-sponsor-viewer' AND permission='PROJECT_WRITE'"));
            }
            vendorMigrate(older);

            // Shared database provisioned from the current release: review items and roles are copied, never doubled,
            // and a sponsor registered by the user in the oldest project is not questioned.
            Path current = directory.resolve("current.db");
            String sqliteUrl = "jdbc:sqlite:" + current;
            Flyway.configure().dataSource(sqliteUrl, null, null).locations("classpath:db/migration").load().migrate();
            try (Connection connection = DriverManager.getConnection(sqliteUrl); Statement sql = connection.createStatement()) {
                sql.executeUpdate("INSERT INTO users (id,username,password_hash,active,created_at,updated_at) VALUES ('u','current','h',1,'2026-12-01 09:00:00','2026-12-01 09:00:00')");
                sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('p1','First','u','2026-12-01 10:00:00','2026-12-01 10:00:00')");
                sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('p2','Second','u','2026-12-02 10:00:00','2026-12-02 10:00:00')");
                sql.executeUpdate("INSERT INTO sponsors (id,name,project_id,created_at) VALUES ('s','Registered here','p1','2026-12-03 10:00:00')");
                sql.executeUpdate("INSERT INTO assets (id,file_name,file_path,size_bytes,created_at,owner_id,project_id) VALUES ('a','Minutes.pdf','"
                        + LONG_ATTACHMENT + "',7,'2026-12-03 10:00:00','u','p1')");
            }
            Path assets = Files.createDirectories(directory.resolve("assets"));
            Files.writeString(assets.resolve(LONG_ATTACHMENT), "minutes");
            long policies;
            try (Connection connection = DriverManager.getConnection(sqliteUrl); Statement sql = connection.createStatement()) {
                policies = Long.parseLong(value(sql, "SELECT count(*) FROM permission_policies"));
            }
            String newer = configuration.getURL("librepm_newer") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(current, new DriverManagerDataSource(newer, "root", ""), false);
            vendorMigrate(newer);
            try (Connection connection = DriverManager.getConnection(newer, "root", ""); Statement sql = connection.createStatement()) {
                assertEquals("0", value(sql, "SELECT count(*) FROM data_review_items"));
                assertEquals(String.valueOf(policies), value(sql, "SELECT count(*) FROM permission_policies"));
                assertEquals("p1", value(sql, "SELECT project_id FROM sponsors WHERE id='s'"));
                // The attachment path fits the column, and the file is found under it; the original stays.
                String shortened = value(sql, "SELECT file_path FROM assets WHERE id='a'");
                assertTrue(shortened.length() <= 191 && shortened.startsWith(ATTACHMENT_ID + "-") && shortened.endsWith("minutes.pdf"));
                assertEquals("minutes", Files.readString(assets.resolve(shortened)));
                assertEquals("minutes", Files.readString(assets.resolve(LONG_ATTACHMENT)));
            }
        } finally {
            database.stop();
        }
    }

    private static Flyway vendorFlyway(String url) {
        return Flyway.configure().dataSource(url, "root", "").locations("classpath:db/mariadb")
                .table("flyway_mariadb_schema_history").baselineOnMigrate(true).baselineVersion("0").load();
    }

    private static void vendorMigrate(String url) {
        vendorFlyway(url).migrate();
    }

    private static String value(Statement sql, String query) throws Exception {
        try (ResultSet row = sql.executeQuery(query)) {
            assertTrue(row.next(), query);
            return row.getString(1);
        }
    }
}
