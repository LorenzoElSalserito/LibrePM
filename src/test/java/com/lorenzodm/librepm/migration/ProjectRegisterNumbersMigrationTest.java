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

import static org.junit.jupiter.api.Assertions.*;

/** Upgrading to V72 numbers existing projects per year and tasks per project in creation order, deleted rows included. */
class ProjectRegisterNumbersMigrationTest {
    @TempDir Path temporaryDirectory;

    @Test
    void existingProjectsAndTasksAreNumberedInCreationOrder() throws Exception {
        String url = "jdbc:sqlite:" + temporaryDirectory.resolve("upgrade.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("71").load().migrate();
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('u','u','hash','2024-01-01','2024-01-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('b25','B','u','2025-03-01 10:00:00','2025-03-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('a25','A','u','2025-01-01 10:00:00','2025-01-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at,deleted_at) VALUES ('gone','Gone','u','2025-02-01 10:00:00','2025-02-01','2025-06-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('a26','C','u','2026-05-01 10:00:00','2026-05-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('ms','Millis','u'," + 1767225600000L + ",'2026-01-01')");
            sql.executeUpdate("INSERT INTO tasks (id,title,project_id,created_at,updated_at) VALUES ('t2','Second','a25','2025-01-03','2025-01-03')");
            sql.executeUpdate("INSERT INTO tasks (id,title,project_id,created_at,updated_at) VALUES ('t1','First','a25','2025-01-02','2025-01-02')");
            sql.executeUpdate("INSERT INTO tasks (id,title,project_id,created_at,updated_at) VALUES ('t9','Only','b25','2025-04-01','2025-04-01')");
        }

        var result = Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("72").load().migrate();
        assertEquals(1, result.migrationsExecuted);
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            assertEquals("2025-1", scalar(sql, "SELECT reference_year || '-' || reference_number FROM projects WHERE id='a25'"));
            assertEquals("2025-2", scalar(sql, "SELECT reference_year || '-' || reference_number FROM projects WHERE id='gone'"));
            assertEquals("2025-3", scalar(sql, "SELECT reference_year || '-' || reference_number FROM projects WHERE id='b25'"));
            assertEquals("2026-1", scalar(sql, "SELECT reference_year || '-' || reference_number FROM projects WHERE id='ms'"));
            assertEquals("2026-2", scalar(sql, "SELECT reference_year || '-' || reference_number FROM projects WHERE id='a26'"));
            assertEquals("1", scalar(sql, "SELECT reference_number FROM tasks WHERE id='t1'"));
            assertEquals("2", scalar(sql, "SELECT reference_number FROM tasks WHERE id='t2'"));
            assertEquals("1", scalar(sql, "SELECT reference_number FROM tasks WHERE id='t9'"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("UPDATE projects SET reference_number = 1 WHERE id='b25'"));
            assertThrows(SQLException.class, () -> sql.executeUpdate("UPDATE tasks SET reference_number = 1 WHERE id='t2'"));
        }
    }

    private String scalar(Statement sql, String query) throws SQLException {
        try (ResultSet rows = sql.executeQuery(query)) {
            assertTrue(rows.next(), query);
            return rows.getString(1);
        }
    }
}
