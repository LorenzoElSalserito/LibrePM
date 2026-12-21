package com.lorenzodm.librepm.migration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.config.UpgradeGuard;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Certifies that upgrading from the schema of every released version (0.2.0 = V64 onward) to the
 * current one loses nothing: every table is filled with rows generated from its own columns, and
 * after the upgrade every row is still there, field by field, or is parked or listed for review.
 */
class UpgradeFromOldestReleaseTest {

    private static final int ROWS = 3;

    @TempDir Path data;

    @ParameterizedTest(name = "from schema V{0}")
    @ValueSource(strings = {"64", "65", "66", "67", "68", "69"})
    void everyRowSurvivesTheUpgrade(String releasedSchema) throws Exception {
        String url = "jdbc:sqlite:" + data.resolve("librepm.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target(releasedSchema).load().migrate();

        Map<String, List<Map<String, Object>>> before;
        try (Connection c = DriverManager.getConnection(url)) {
            for (String table : tables(c)) fill(c, table);
            before = snapshot(c);
        }
        long rowsBefore = before.values().stream().mapToLong(List::size).sum();
        assertTrue(rowsBefore >= (long) ROWS * before.size(), "every table holds generated rows");

        new UpgradeGuard(data.toString(), new ObjectMapper())
                .upgrade(Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").load());

        try (Connection c = DriverManager.getConnection(url)) {
            Map<String, List<Map<String, Object>>> after = snapshot(c);
            long parked = count(c, "parked_rows");
            long inReview = count(c, "data_review_items");
            long kept = 0;
            for (var entry : before.entrySet()) {
                String table = entry.getKey();
                List<Map<String, Object>> now = after.get(table);
                assertNotNull(now, "table " + table + " still exists or its rows are parked");
                for (Map<String, Object> row : entry.getValue()) {
                    assertTrue(now.stream().anyMatch(candidate -> sameValues(row, candidate)),
                            () -> table + " lost or changed row " + row);
                    kept++;
                }
            }
            assertTrue(kept + parked + inReview >= rowsBefore);
            try (var copies = Files.list(data.resolve("backups"))) {
                assertEquals(1, copies.filter(p -> p.getFileName().toString().startsWith("pre-migration_v" + releasedSchema + "_")).count(),
                        "the upgrade made a copy first");
            }
            assertFalse(Files.exists(data.resolve("config/startup-failure.json")));
        }
    }

    /** Values of the columns the row had before; columns added by the upgrade are not compared. */
    private static boolean sameValues(Map<String, Object> before, Map<String, Object> after) {
        for (var column : before.entrySet()) {
            if (!after.containsKey(column.getKey())) return false;
            if (!Objects.equals(text(column.getValue()), text(after.get(column.getKey())))) return false;
        }
        return true;
    }

    private static String text(Object value) {
        if (value instanceof byte[] bytes) return java.util.HexFormat.of().formatHex(bytes);
        return value == null ? null : value.toString();
    }

    private static List<String> tables(Connection c) throws SQLException {
        List<String> names = new ArrayList<>();
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' "
                        + "AND name NOT LIKE '%_fts%' AND name <> 'flyway_schema_history' ORDER BY name")) {
            while (rs.next()) names.add(rs.getString(1));
        }
        return names;
    }

    private record Column(String name, String type, boolean notNull, boolean primaryKey) { }

    private static List<Column> columns(Connection c, String table) throws SQLException {
        List<Column> result = new ArrayList<>();
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("PRAGMA table_info(\"" + table + "\")")) {
            while (rs.next()) result.add(new Column(rs.getString("name"),
                    Objects.toString(rs.getString("type"), "").toUpperCase(Locale.ROOT), rs.getInt("notnull") != 0, rs.getInt("pk") > 0));
        }
        return result;
    }

    /** Rows built from the column types; unique per row so UNIQUE constraints hold. */
    private static void fill(Connection c, String table) throws SQLException {
        List<Column> columns = columns(c, table);
        String names = String.join(",", columns.stream().map(col -> "\"" + col.name() + "\"").toList());
        String marks = String.join(",", columns.stream().map(col -> "?").toList());
        try (PreparedStatement insert = c.prepareStatement("INSERT INTO \"" + table + "\" (" + names + ") VALUES (" + marks + ")")) {
            for (int row = 0; row < ROWS; row++) {
                for (int i = 0; i < columns.size(); i++) insert.setObject(i + 1, value(table, columns.get(i), row));
                insert.executeUpdate();
            }
        }
    }

    private static Object value(String table, Column column, int row) {
        String type = column.type();
        String name = column.name().toLowerCase(Locale.ROOT);
        if (type.contains("BOOL")) return row % 2;
        if (type.contains("INT")) return row + 1;
        if (type.contains("REAL") || type.contains("FLOA") || type.contains("DOUB") || type.contains("DEC") || type.contains("NUM")) return row + 1.5;
        if (type.contains("BLOB")) return new byte[]{(byte) row, 7};
        if (type.startsWith("DATE") && !type.startsWith("DATETIME")) return "2025-01-0" + (row + 1);
        if (type.startsWith("TIMESTAMP") || type.startsWith("DATETIME") || name.endsWith("_at")) return "2025-01-0" + (row + 1) + " 10:00:00";
        return table + "-" + column.name() + "-" + row;
    }

    private static Map<String, List<Map<String, Object>>> snapshot(Connection c) throws SQLException {
        Map<String, List<Map<String, Object>>> result = new HashMap<>();
        for (String table : tables(c)) {
            List<Map<String, Object>> rows = new ArrayList<>();
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT * FROM \"" + table + "\"")) {
                var meta = rs.getMetaData();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) row.put(meta.getColumnName(i), rs.getObject(i));
                    rows.add(row);
                }
            }
            result.put(table, rows);
        }
        return result;
    }

    private static long count(Connection c, String table) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT count(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
