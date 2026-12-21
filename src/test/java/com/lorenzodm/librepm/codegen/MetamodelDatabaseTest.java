package com.lorenzodm.librepm.codegen;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The metamodel against real databases: existing schemas match the Flyway tables on SQLite and on
 * MariaDB, and generated "create" migrations apply and enforce their constraints on both.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MetamodelDatabaseTest {
    private static final Path REPO = Path.of("").toAbsolutePath();
    private static final Path SAMPLE = REPO.resolve("src/test/resources/metamodel/sample/risk_note.yaml");

    @TempDir
    static Path temporary;
    private String sqliteUrl;
    private DB mariaDb;
    private String mariaUrl;

    @BeforeAll
    void migrateBothDatabases() throws Exception {
        Path sqlite = temporary.resolve("metamodel.db");
        sqliteUrl = "jdbc:sqlite:" + sqlite;
        Flyway.configure().dataSource(sqliteUrl, null, null).locations("classpath:db/migration").load().migrate();

        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1").addArg("--skip-ssl")
                .setBaseDir(temporary.resolve("maria-base").toFile()).setDataDir(temporary.resolve("maria-data").toFile());
        mariaDb = DB.newEmbeddedDB(configuration.build());
        mariaDb.start();
        mariaUrl = configuration.getURL("librepm_metamodel") + "?createDatabaseIfNotExist=true";
        new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(mariaUrl, "root", ""), false);
    }

    @AfterAll
    void stopMariaDb() throws Exception {
        if (mariaDb != null) mariaDb.stop();
    }

    @Test
    void existingSchemasMatchTheMigratedTablesOnSqliteAndMariaDb() throws Exception {
        for (EntitySchema schema : SchemaLoader.loadAll(REPO.resolve(Metamodel.SCHEMAS)).values()) {
            if (schema.migration() != EntitySchema.Migration.EXISTING) continue;
            try (Connection sqlite = DriverManager.getConnection(sqliteUrl);
                 Connection maria = DriverManager.getConnection(mariaUrl, "root", "")) {
                assertMatches(schema, columns(sqlite, schema.table()), "SQLite");
                assertMatches(schema, columns(maria, schema.table()), "MariaDB");
            }
        }
    }

    @Test
    void generatedMigrationAppliesAndEnforcesConstraintsOnSqlite() throws Exception {
        EntitySchema schema = SchemaLoader.load(SAMPLE);
        String ddl = MigrationGenerator.generate(schema, MigrationGenerator.Dialect.SQLITE, "sample");
        assertEquals(expected("risk_note.sqlite.sql"), ddl);
        try (Connection connection = DriverManager.getConnection(sqliteUrl); Statement sql = connection.createStatement()) {
            sql.execute("PRAGMA foreign_keys=ON");
            for (String statement : ddl.split(";\n")) if (!statement.isBlank()) sql.execute(statement);
            seedOwner(sql);
            sql.executeUpdate(insert("ok-1", "'Sintesi'", "'HIGH'", "50", "1"));
            assertEquals(1, count(sql));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-len", "'" + "x".repeat(121) + "'", "'LOW'", "1", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-enum", "'S'", "'EXTREME'", "1", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-range", "'S'", "'LOW'", "101", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-bool", "'S'", "'LOW'", "1", "2")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("no-summary", "NULL", "'LOW'", "1", "0")));
            sql.executeUpdate("DELETE FROM projects WHERE id='mm-project'");
            assertEquals(0, count(sql), "required relation cascades with its project");
        }
    }

    @Test
    void generatedMigrationAppliesAndEnforcesConstraintsOnMariaDb() throws Exception {
        EntitySchema schema = SchemaLoader.load(SAMPLE);
        String ddl = MigrationGenerator.generate(schema, MigrationGenerator.Dialect.MARIADB, "sample");
        assertEquals(expected("risk_note.mariadb.sql"), ddl);
        try (Connection connection = DriverManager.getConnection(mariaUrl, "root", ""); Statement sql = connection.createStatement()) {
            sql.execute("SET SESSION sql_mode='STRICT_ALL_TABLES'");
            for (String statement : ddl.split(";\n")) if (!statement.isBlank()) sql.execute(statement);
            seedOwner(sql);
            sql.executeUpdate(insert("ok-1", "'Sintesi'", "'HIGH'", "50", "1"));
            assertEquals(1, count(sql));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-len", "'" + "x".repeat(121) + "'", "'LOW'", "1", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-enum", "'S'", "'EXTREME'", "1", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("bad-range", "'S'", "'LOW'", "101", "0")));
            assertThrows(SQLException.class, () -> sql.executeUpdate(insert("no-summary", "NULL", "'LOW'", "1", "0")));
        }
    }

    @Test
    void migrationCommandWritesNextVersionsAndNeverOverwrites() throws Exception {
        Path repo = temporary.resolve("repo");
        Files.createDirectories(repo.resolve(Metamodel.SQLITE_MIGRATIONS));
        Files.createDirectories(repo.resolve(Metamodel.MARIADB_MIGRATIONS));
        Files.writeString(repo.resolve(Metamodel.SQLITE_MIGRATIONS).resolve("V66__existing.sql"), "-- old\n");
        Files.writeString(repo.resolve(Metamodel.MARIADB_MIGRATIONS).resolve("V5__existing.sql"), "-- old\n");
        Path schema = repo.resolve("schemas/risk_note.yaml");
        Files.createDirectories(schema.getParent());
        Files.copy(SAMPLE, schema);

        var written = Metamodel.migration(repo, schema, "risk_notes");
        assertEquals(repo.resolve(Metamodel.SQLITE_MIGRATIONS).resolve("V67__risk_notes.sql"), written.get(0));
        assertEquals(repo.resolve(Metamodel.MARIADB_MIGRATIONS).resolve("V6__risk_notes.sql"), written.get(1));
        assertTrue(Files.readString(written.get(0)).contains("CREATE TABLE metamodel_risk_notes"));

        var again = Metamodel.migration(repo, schema, "risk_notes");
        assertEquals("V68__risk_notes.sql", again.get(0).getFileName().toString(), "a new run never overwrites");
        assertEquals("-- old\n", Files.readString(repo.resolve(Metamodel.SQLITE_MIGRATIONS).resolve("V66__existing.sql")));
        assertThrows(SchemaException.class, () -> Metamodel.migration(repo, schema, "Bad-Name"));
        assertThrows(SchemaException.class, () -> Metamodel.migration(repo, REPO.resolve("schemas/work_items/task.yaml"), "tasks"));
    }

    private static void assertMatches(EntitySchema schema, Map<String, Boolean> nullableByColumn, String database) {
        for (FieldSchema field : schema.fields()) {
            Boolean nullable = nullableByColumn.get(field.column());
            assertTrue(nullable != null, database + ": " + schema.table() + "." + field.column() + " is missing");
            if (field.required()) assertEquals(false, nullable, database + ": " + field.column() + " must be NOT NULL");
        }
    }

    private static Map<String, Boolean> columns(Connection connection, String table) throws SQLException {
        Map<String, Boolean> out = new HashMap<>();
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet rows = metadata.getColumns(connection.getCatalog(), null, table, null)) {
            while (rows.next()) {
                out.put(rows.getString("COLUMN_NAME").toLowerCase(), rows.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls);
            }
        }
        return out;
    }

    private static void seedOwner(Statement sql) throws SQLException {
        sql.executeUpdate("INSERT INTO users (id, username, password_hash, created_at, updated_at) "
                + "VALUES ('mm-user', 'mm-user', 'hash', '2026-01-01 00:00:00', '2026-01-01 00:00:00')");
        sql.executeUpdate("INSERT INTO projects (id, name, owner_id, created_at, updated_at) "
                + "VALUES ('mm-project', 'Metamodel', 'mm-user', '2026-01-01 00:00:00', '2026-01-01 00:00:00')");
    }

    private static String insert(String id, String summary, String severity, String probability, String accepted) {
        return "INSERT INTO metamodel_risk_notes (id, summary, severity, probability, accepted, project_id, created_at, updated_at) "
                + "VALUES ('" + id + "', " + summary + ", " + severity + ", " + probability + ", " + accepted
                + ", 'mm-project', '2026-01-01 00:00:00', '2026-01-01 00:00:00')";
    }

    private static int count(Statement sql) throws SQLException {
        try (ResultSet row = sql.executeQuery("SELECT COUNT(*) FROM metamodel_risk_notes")) {
            row.next();
            return row.getInt(1);
        }
    }

    private static String expected(String name) throws Exception {
        return Files.readString(REPO.resolve("src/test/resources/metamodel/expected").resolve(name), StandardCharsets.UTF_8);
    }
}
