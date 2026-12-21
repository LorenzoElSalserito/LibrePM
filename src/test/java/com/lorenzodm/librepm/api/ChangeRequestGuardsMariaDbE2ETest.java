package com.lorenzodm.librepm.api;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The scenarios of {@link ChangeRequestGuardsE2ETest} on an embedded MariaDB with the shared schema, plus branches
 * linked to the same draft at the same moment: MariaDB runs those transactions side by side.
 */
class ChangeRequestGuardsMariaDbE2ETest extends ChangeRequestGuardsE2ETest {

    private static DB database;

    @BeforeAll
    static void start() throws Exception {
        Path sqlite = data.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(data.resolve("mariadb-base").toFile())
                .setDataDir(data.resolve("mariadb-data").toFile());
        database = DB.newEmbeddedDB(configuration.build());
        database.start();
        String url = configuration.getURL("librepm_guards_e2e") + "?createDatabaseIfNotExist=true";
        new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
        Path client = data.resolve("mariadb-client");
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("mariadb")
                .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                        "--librepm.data.path=" + client, "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + client.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() throws Exception {
        try {
            if (context != null) context.close();
        } finally {
            if (database != null) database.stop();
        }
    }

    @Test
    void branchesLinkedToTheSameDraftAtOnceLeaveOneLink() throws Exception {
        String owner = user("Owner");
        String project = project(owner);
        String changes = "/api/projects/" + project + "/changes";
        int attempts = 8;
        for (int round = 0; round < 3; round++) {
            String request = send("POST", changes + "/requests", owner, Map.of("title", "Race " + round), 200).get("id").asText();
            ExecutorService pool = Executors.newFixedThreadPool(attempts);
            try {
                CountDownLatch go = new CountDownLatch(1);
                List<Future<Integer>> results = new ArrayList<>();
                for (int i = 0; i < attempts; i++) {
                    String name = "Branch " + i;
                    results.add(pool.submit(() -> {
                        go.await();
                        return call("POST", changes + "/branches", owner, Map.of("name", name, "changeRequestId", request)).statusCode();
                    }));
                }
                go.countDown();
                int created = 0, refused = 0;
                for (Future<Integer> result : results) {
                    int status = result.get(60, TimeUnit.SECONDS);
                    if (status == 200) created++;
                    else if (status == 409) refused++;
                }
                assertEquals(1, created, "exactly one branch is linked");
                assertEquals(attempts - 1, refused, "the others are refused as conflicts");
                assertEquals(1, linked(owner, changes, request).size());
            } finally {
                pool.shutdownNow();
            }
        }
    }
}
