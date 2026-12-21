package com.lorenzodm.librepm.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Before copying to MariaDB, values longer than their column are found; attachment paths are shortened. */
class MariaDbPreflightTest {
    @TempDir Path directory;

    @Test
    void overlongIndexedValuesAreListedBeforeAnythingIsCopied() throws Exception {
        Path sqlite = directory.resolve("source.db");
        String url = "jdbc:sqlite:" + sqlite;
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").load().migrate();
        String longName = "u".repeat(200);
        try (var connection = DriverManager.getConnection(url); var sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('u1','" + longName + "','h','2025-01-01','2025-01-01')");
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('u2','short','h','2025-01-01','2025-01-01')");
        }
        var overflows = new SqliteToMariaDbMigrator().preflight(sqlite);
        assertEquals(1, overflows.size());
        var overflow = overflows.get(0);
        assertEquals("users", overflow.table());
        assertEquals("username", overflow.column());
        assertEquals("u1", overflow.rowKey());
        assertEquals(200, overflow.length());
        assertEquals(191, overflow.limit());
        assertEquals("users.username (row u1): 200 characters, limit 191", overflow.describe());
    }

    @Test
    void longAttachmentPathsAreShortenedUniquelyAndTheFileIsCopiedNotMoved() throws Exception {
        String id = "0123abcd-0000-1111-2222-333344445555";
        String name = id + "-" + "verbale-".repeat(25) + "finale.pdf";
        String shortened = SqliteToMariaDbMigrator.shortenAssetPath(name);
        assertTrue(shortened.length() <= 191);
        assertTrue(shortened.startsWith(id + "-"), "the id prefix keeps the path unique");
        assertTrue(shortened.endsWith("finale.pdf"), "the extension and the end of the name are kept");

        // Older names without the id prefix get a fingerprint: same ending, different results.
        String first = SqliteToMariaDbMigrator.shortenAssetPath("a-" + "x".repeat(250) + ".pdf");
        String second = SqliteToMariaDbMigrator.shortenAssetPath("b-" + "x".repeat(250) + ".pdf");
        assertNotEquals(first, second);
        assertTrue(first.length() <= 191 && first.endsWith(".pdf"));
        assertEquals("short.txt".length() + 13, SqliteToMariaDbMigrator.shortenAssetPath("short.txt").length());

        // The source keeps its file; the copy is placed only inside the attachments folder.
        Path assets = Files.createDirectories(directory.resolve("assets"));
        Files.writeString(assets.resolve(name), "content");
        SqliteToMariaDbMigrator.copyShortenedFiles(Map.of(name, shortened, "../outside.pdf", "escaped.pdf"), assets);
        assertEquals("content", Files.readString(assets.resolve(shortened)));
        assertEquals("content", Files.readString(assets.resolve(name)));
        assertFalse(Files.exists(assets.resolve("escaped.pdf")));
    }
}
