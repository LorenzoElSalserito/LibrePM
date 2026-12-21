package com.lorenzodm.librepm.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Read-only remote schema inspection; Flyway resolution uses a separate local in-memory database. */
public final class DatabaseConnectionProbe {
    private DatabaseConnectionProbe() {}

    public static Map<String, Object> inspect(String url, String username, String password) {
        if (url == null || !url.startsWith("jdbc:mariadb://")) return failure("DB_INVALID_CONFIG");
        try (Connection connection = new DriverManagerDataSource(url, username, password).getConnection()) {
            connection.setReadOnly(true);
            if (!connection.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("mariadb"))
                return failure("DB_UNSUPPORTED_ENGINE");
            Set<String> tables = new HashSet<>();
            try (var rows = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (rows.next()) tables.add(rows.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
            }
            if (tables.isEmpty()) {
                if (hasSchemaObjects(connection)) return failure("DB_SCHEMA_INCOMPATIBLE");
                return Map.of("ok", true, "engine", "mariadb", "needsInitialization", true);
            }
            if (!tables.containsAll(Set.of("users", "projects", "tasks", "flyway_schema_history")))
                return failure("DB_SCHEMA_INCOMPATIBLE");
            if (!compatibleHistory(connection, "flyway_schema_history", "classpath:db/migration", true))
                return failure("DB_SCHEMA_INCOMPATIBLE");
            if (tables.contains("flyway_mariadb_schema_history")
                    && !compatibleHistory(connection, "flyway_mariadb_schema_history", "classpath:db/mariadb", false))
                return failure("DB_SCHEMA_INCOMPATIBLE");
            return Map.of("ok", true, "engine", "mariadb", "needsInitialization", false);
        } catch (SQLException error) {
            String state = error.getSQLState();
            return failure(state != null && state.startsWith("28") ? "DB_ACCESS_DENIED" : "DB_CONNECTION_FAILED");
        } catch (Exception error) {
            return failure("DB_SCHEMA_INCOMPATIBLE");
        }
    }

    static boolean hasSchemaObjects(Connection connection) throws SQLException {
        for (String view : new String[]{"TABLES", "ROUTINES", "EVENTS"}) {
            String schemaColumn = view.equals("TABLES") ? "TABLE_SCHEMA" : view.equals("ROUTINES") ? "ROUTINE_SCHEMA" : "EVENT_SCHEMA";
            try (var statement = connection.prepareStatement("SELECT 1 FROM information_schema." + view + " WHERE " + schemaColumn + " = ? LIMIT 1")) {
                statement.setString(1, connection.getCatalog());
                try (var rows = statement.executeQuery()) { if (rows.next()) return true; }
                catch (SQLException error) {
                    // MariaDB hides information_schema.EVENTS when event_scheduler=DISABLED.
                    // Fail closed unless the administrative connection can inspect its backing table.
                    if (!view.equals("EVENTS") || error.getErrorCode() != 1577) throw error;
                    try (var fallback = connection.prepareStatement("SELECT 1 FROM mysql.event WHERE db = ? LIMIT 1")) {
                        fallback.setString(1, connection.getCatalog());
                        try (var rows = fallback.executeQuery()) { if (rows.next()) return true; }
                    }
                }
            }
        }
        return false;
    }

    private static boolean compatibleHistory(Connection connection, String table, String location, boolean requireBaseline) throws SQLException {
        // Never attach Flyway to the remote schema merely to test it: baseline/migrations write DDL.
        MigrationInfo[] resolved = Flyway.configure().dataSource("jdbc:sqlite::memory:", null, null)
                .locations(location).load().info().all();
        Map<String, MigrationInfo> expected = new HashMap<>();
        Arrays.stream(resolved).filter(info -> info.getVersion() != null)
                .forEach(info -> expected.put(info.getVersion().getVersion(), info));
        Set<String> applied = new HashSet<>();
        try (var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT version, script, checksum, success FROM " + table + " WHERE version IS NOT NULL")) {
            while (rows.next()) {
                String version = rows.getString("version");
                if (!rows.getBoolean("success")) return false;
                // Flyway's baseline marker is not a resolved SQL migration.
                if ("0".equals(version) && !requireBaseline) continue;
                MigrationInfo known = expected.get(version);
                Object checksum = rows.getObject("checksum");
                Integer value = checksum instanceof Number number ? number.intValue() : null;
                if (known == null || !known.getScript().equals(rows.getString("script"))
                        || !java.util.Objects.equals(known.getChecksum(), value)) return false;
                applied.add(version);
            }
        }
        if (!requireBaseline) return true;
        // SQLite V63/V64 have equivalent MariaDB migrations; older core tables do not.
        return expected.keySet().stream().filter(version -> Integer.parseInt(version) <= 62).allMatch(applied::contains);
    }

    private static Map<String, Object> failure(String code) { return Map.of("ok", false, "code", code); }
}
