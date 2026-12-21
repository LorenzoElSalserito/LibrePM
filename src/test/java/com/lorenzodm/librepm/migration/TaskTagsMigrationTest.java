package com.lorenzodm.librepm.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TaskTagsMigrationTest {
    @TempDir Path temporaryDirectory;

    @Test
    void upgradingFrom65PreservesTagLinksTimestampsIndexesAndForeignKeys() throws Exception {
        String url = "jdbc:sqlite:" + temporaryDirectory.resolve("upgrade.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("65").load().migrate();
        String firstTimestamp = "2024-02-29T23:59:59.123+01:00";
        String secondTimestamp = "2025-01-02 03:04:05";
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            sql.execute("PRAGMA foreign_keys=ON");
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('tag-owner','tag-owner','hash','2024-01-01','2024-01-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('tag-project','Tag upgrade','tag-owner','2024-01-01','2024-01-01')");
            for (String id : Set.of("first-task", "second-task")) {
                sql.executeUpdate("INSERT INTO tasks (id,title,project_id,created_at,updated_at) VALUES ('" + id + "','Task','tag-project','2024-01-01','2024-01-01')");
            }
            for (String id : Set.of("first-tag", "second-tag")) {
                sql.executeUpdate("INSERT INTO tags (id,name,owner_id,created_at) VALUES ('" + id + "','" + id + "','tag-owner','2024-01-01')");
            }
            sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id,created_at) VALUES ('first-task','first-tag','" + firstTimestamp + "')");
            sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id,created_at) VALUES ('second-task','first-tag','" + secondTimestamp + "')");
            assertThrows(SQLException.class, () -> sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id) VALUES ('first-task','second-tag')"));
        }

        var result = Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("66").load().migrate();
        assertEquals(1, result.migrationsExecuted);
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            sql.execute("PRAGMA foreign_keys=ON");
            assertEquals(2, scalarInt(sql, "SELECT COUNT(*) FROM task_tags"));
            assertEquals(firstTimestamp, scalar(sql, "SELECT created_at FROM task_tags WHERE task_id='first-task'"));
            assertEquals(secondTimestamp, scalar(sql, "SELECT created_at FROM task_tags WHERE task_id='second-task'"));
            Set<String> indexes = new HashSet<>();
            try (ResultSet rows = sql.executeQuery("PRAGMA index_list(task_tags)")) {
                while (rows.next()) indexes.add(rows.getString("name"));
            }
            assertTrue(indexes.containsAll(Set.of("idx_task_tags_task", "idx_task_tags_tag")));
            assertEquals("task_id", scalar(sql, "SELECT name FROM pragma_index_info('idx_task_tags_task')"));
            assertEquals("tag_id", scalar(sql, "SELECT name FROM pragma_index_info('idx_task_tags_tag')"));
            Set<String> foreignKeys = new HashSet<>();
            try (ResultSet rows = sql.executeQuery("PRAGMA foreign_key_list(task_tags)")) {
                while (rows.next()) foreignKeys.add(rows.getString("table") + ":" + rows.getString("from")
                        + ":" + rows.getString("to") + ":" + rows.getString("on_delete"));
            }
            assertEquals(Set.of("tasks:task_id:id:CASCADE", "tags:tag_id:id:CASCADE"), foreignKeys);
            try (ResultSet violations = sql.executeQuery("PRAGMA foreign_key_check(task_tags)")) {
                assertFalse(violations.next());
            }
            assertThrows(SQLException.class, () -> sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id) VALUES ('missing-task','second-tag')"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id) VALUES ('first-task','missing-tag')"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id) VALUES ('first-task','first-tag')"));
            sql.executeUpdate("INSERT INTO task_tags (task_id,tag_id) VALUES ('first-task','second-tag')");
            assertNotNull(scalar(sql, "SELECT created_at FROM task_tags WHERE task_id='first-task' AND tag_id='second-tag'"));
            assertEquals(3, scalarInt(sql, "SELECT COUNT(*) FROM task_tags"));
            sql.executeUpdate("DELETE FROM tags WHERE id='first-tag'");
            assertEquals(1, scalarInt(sql, "SELECT COUNT(*) FROM task_tags"));
            sql.executeUpdate("DELETE FROM tasks WHERE id='first-task'");
            assertEquals(0, scalarInt(sql, "SELECT COUNT(*) FROM task_tags"));
        }
    }

    private int scalarInt(Statement sql, String query) throws SQLException {
        try (ResultSet rows = sql.executeQuery(query)) {
            assertTrue(rows.next());
            return rows.getInt(1);
        }
    }

    private String scalar(Statement sql, String query) throws SQLException {
        try (ResultSet rows = sql.executeQuery(query)) {
            assertTrue(rows.next());
            return rows.getString(1);
        }
    }
}
