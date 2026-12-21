package com.lorenzodm.librepm.migration;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import java.nio.file.Path;
import java.sql.DriverManager;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseConnectionProbeTest {
    @TempDir static Path directory;
    static DB database;
    static DBConfigurationBuilder configuration;
    static String url(String schema) { return configuration.getURL(schema) + "?createDatabaseIfNotExist=true"; }
    @BeforeAll static void start() throws Exception {
        configuration = DBConfigurationBuilder.newBuilder().setPort(0).addArg("--bind-address=127.0.0.1")
                .setBaseDir(directory.resolve("base").toFile()).setDataDir(directory.resolve("data").toFile());
        database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try (var connection = DriverManager.getConnection(configuration.getURL("mysql"), "root", ""); var sql = connection.createStatement()) {
            sql.execute("FLUSH PRIVILEGES");
            sql.execute("ALTER USER 'root'@'localhost' IDENTIFIED BY ''");
        }
    }
    @AfterAll static void stop() throws Exception { if (database != null) database.stop(); }
    @Test void emptyAndForeignSchemasAreInspectedWithoutWriting() throws Exception {
        String url = url("foreign_schema");
        try (var connection = DriverManager.getConnection(url, "root", ""); var sql = connection.createStatement()) {
            assertEquals(true, DatabaseConnectionProbe.inspect(url, "root", "").get("needsInitialization"));
            sql.execute("CREATE TABLE foreign_record (id INT PRIMARY KEY, content VARCHAR(50))");
            sql.execute("INSERT INTO foreign_record VALUES (1, 'preserve me')");
            assertEquals("DB_SCHEMA_INCOMPATIBLE", DatabaseConnectionProbe.inspect(url, "root", "").get("code"));
            try (var rows = sql.executeQuery("SELECT content FROM foreign_record")) { assertTrue(rows.next()); assertEquals("preserve me", rows.getString(1)); }
            try (var rows = sql.executeQuery("SHOW TABLES")) { assertTrue(rows.next()); assertEquals("foreign_record", rows.getString(1)); assertFalse(rows.next()); }
        }
    }
    @Test void acceptsMigratedSchemaAndRejectsChangedOrNewerHistoryWithoutApplyingMigrations() throws Exception {
        String sqliteUrl = "jdbc:sqlite:" + directory.resolve("schema.db");
        Flyway.configure().dataSource(sqliteUrl, null, null).locations("classpath:db/migration").load().migrate();
        String url = url("valid_schema");
        new SqliteToMariaDbMigrator().migrate(directory.resolve("schema.db"), new DriverManagerDataSource(url, "root", ""), false);
        assertEquals(true, DatabaseConnectionProbe.inspect(url, "root", "").get("ok"));
        try (var connection = DriverManager.getConnection(url, "root", ""); var sql = connection.createStatement()) {
            sql.execute("UPDATE flyway_schema_history SET checksum=checksum+1 WHERE version='1'");
            assertEquals("DB_SCHEMA_INCOMPATIBLE", DatabaseConnectionProbe.inspect(url, "root", "").get("code"));
            sql.execute("UPDATE flyway_schema_history SET checksum=checksum-1 WHERE version='1'");
            sql.execute("UPDATE flyway_schema_history SET version='9999' WHERE version='1'");
            assertEquals("DB_SCHEMA_INCOMPATIBLE", DatabaseConnectionProbe.inspect(url, "root", "").get("code"));
            try (var rows = sql.executeQuery("SELECT version FROM flyway_schema_history WHERE version='9999'")) { assertTrue(rows.next()); }
            try (var rows = sql.executeQuery("SHOW TABLES LIKE 'flyway_mariadb_schema_history'")) { assertFalse(rows.next()); }
        }
    }
    @Test void invalidCredentialsReturnSafeErrorCode() {
        assertEquals("DB_ACCESS_DENIED", DatabaseConnectionProbe.inspect(url("mysql"), "unknown_qa", "do-not-log-this").get("code"));
        assertEquals("DB_INVALID_CONFIG", DatabaseConnectionProbe.inspect("jdbc:sqlite:private.db", "", "").get("code"));
    }
    @Test void viewOnlyAndRoutineOnlySchemasAreNeverTreatedAsEmpty() throws Exception {
        String sqliteUrl = "jdbc:sqlite:" + directory.resolve("objects-source.db");
        Flyway.configure().dataSource(sqliteUrl, null, null).locations("classpath:db/migration").load().migrate();
        for (String schema : new String[]{"view_only", "routine_only"}) {
            String url = url(schema);
            try (var connection = DriverManager.getConnection(url, "root", ""); var sql = connection.createStatement()) {
                sql.execute(schema.equals("view_only") ? "CREATE VIEW foreign_view AS SELECT 42 AS value" : "CREATE PROCEDURE foreign_routine() SELECT 42");
                assertEquals("DB_SCHEMA_INCOMPATIBLE", DatabaseConnectionProbe.inspect(url, "root", "").get("code"));
                var error = assertThrows(java.sql.SQLException.class, () -> new SqliteToMariaDbMigrator().migrate(
                        directory.resolve("objects-source.db"), new DriverManagerDataSource(url, "root", ""), false));
                assertTrue(error.getMessage().contains("target is not empty"));
                try (var rows = sql.executeQuery("SHOW TABLES LIKE 'users'")) { assertFalse(rows.next()); }
                if (schema.equals("view_only")) try (var rows = sql.executeQuery("SELECT value FROM foreign_view")) { assertTrue(rows.next()); assertEquals(42, rows.getInt(1)); }
            }
        }
    }
}
