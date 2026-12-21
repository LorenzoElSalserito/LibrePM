package com.lorenzodm.librepm.qa;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Map;

/**
 * A LibrePM data folder as an older release left it (schema V68, before sponsors and donors had a
 * project): one person, two projects, a sponsor and a donor not used anywhere. Desktop tests upgrade it.
 */
public final class LegacyDatabaseFixture {
    public static void main(String[] args) throws Exception {
        Path data = Path.of(args[0]);
        Files.createDirectories(data);
        String url = "jdbc:sqlite:" + data.resolve("librepm.db");
        Flyway.configure().dataSource(url, null, null).locations("classpath:db/migration").target("68").load().migrate();
        try (var connection = DriverManager.getConnection(url); var sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO users (id,username,display_name,password_hash,active,created_at,updated_at) "
                    + "VALUES ('legacy-user','legacy','Ada Legacy','',1,'2025-01-01 09:00:00','2025-01-01 09:00:00')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) "
                    + "VALUES ('legacy-oldest','Progetto storico','legacy-user','2025-01-01 10:00:00','2025-01-01 10:00:00')");
            sql.executeUpdate("INSERT INTO projects (id,name,owner_id,created_at,updated_at) "
                    + "VALUES ('legacy-newer','Progetto recente','legacy-user','2025-02-01 10:00:00','2025-02-01 10:00:00')");
            for (String project : new String[]{"legacy-oldest", "legacy-newer"}) {
                sql.executeUpdate("INSERT INTO project_members (project_id,user_id,role,created_at,updated_at) VALUES ('" + project
                        + "','legacy-user','OWNER','2025-01-01 10:00:00','2025-01-01 10:00:00')");
            }
            sql.executeUpdate("INSERT INTO sponsors (id,name,created_at) VALUES ('legacy-sponsor','Fondazione Alfa','2025-03-01 10:00:00')");
            sql.executeUpdate("INSERT INTO donors (id,name,created_at) VALUES ('legacy-donor','Bruno Beta','2025-03-01 10:00:00')");
        }
        new ObjectMapper().writeValue(data.resolve("legacy.json").toFile(), Map.of("userId", "legacy-user",
                "oldestProjectId", "legacy-oldest", "newerProjectId", "legacy-newer", "sponsorId", "legacy-sponsor"));
    }
}
