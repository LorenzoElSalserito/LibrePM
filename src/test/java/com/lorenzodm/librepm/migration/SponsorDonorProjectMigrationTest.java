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

/** Upgrading to V69 gives every existing sponsor and donor a project, so none disappears from the app. */
class SponsorDonorProjectMigrationTest {
    @TempDir Path temporaryDirectory;

    @Test
    void existingSponsorsAndDonorsTakeTheProjectTheyAreUsedIn() throws Exception {
        String url = "jdbc:sqlite:" + temporaryDirectory.resolve("upgrade.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("68").load().migrate();
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO users (id,username,password_hash,created_at,updated_at) VALUES ('u','u','hash','2024-01-01','2024-01-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('oldest','Oldest','u','2024-01-01','2024-01-01')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) VALUES ('used','Used','u','2025-01-01','2025-01-01')");
            sql.executeUpdate("INSERT INTO sponsors (id,name) VALUES ('linked-sponsor','Acme')");
            sql.executeUpdate("INSERT INTO sponsors (id,name) VALUES ('lonely-sponsor','Solo')");
            sql.executeUpdate("INSERT INTO sponsor_commitments (id,sponsor_id,project_id) VALUES ('c','linked-sponsor','used')");
            sql.executeUpdate("INSERT INTO donors (id,name) VALUES ('linked-donor','Ada')");
            sql.executeUpdate("INSERT INTO donors (id,name) VALUES ('lonely-donor','Bob')");
            sql.executeUpdate("INSERT INTO donations (id,donor_id,project_id,amount) VALUES ('d','linked-donor','used',10)");
        }

        var result = Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("69").load().migrate();
        assertEquals(1, result.migrationsExecuted);
        try (Connection connection = DriverManager.getConnection(url); Statement sql = connection.createStatement()) {
            assertEquals("used", scalar(sql, "SELECT project_id FROM sponsors WHERE id='linked-sponsor'"));
            assertEquals("oldest", scalar(sql, "SELECT project_id FROM sponsors WHERE id='lonely-sponsor'"));
            assertEquals("used", scalar(sql, "SELECT project_id FROM donors WHERE id='linked-donor'"));
            assertEquals("oldest", scalar(sql, "SELECT project_id FROM donors WHERE id='lonely-donor'"));
            assertEquals("project_id", scalar(sql, "SELECT name FROM pragma_index_info('idx_sponsors_project')"));
            assertEquals("project_id", scalar(sql, "SELECT name FROM pragma_index_info('idx_donors_project')"));
        }
    }

    private String scalar(Statement sql, String query) throws SQLException {
        try (ResultSet rows = sql.executeQuery(query)) {
            assertTrue(rows.next(), query);
            return rows.getString(1);
        }
    }
}
