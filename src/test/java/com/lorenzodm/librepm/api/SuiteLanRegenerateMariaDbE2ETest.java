package com.lorenzodm.librepm.api;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Path;

/** {@link SuiteLanRegenerateE2ETest} on an embedded MariaDB with the shared schema, the case several computers share. */
class SuiteLanRegenerateMariaDbE2ETest extends SuiteLanRegenerateE2ETest {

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
        String url = configuration.getURL("librepm_lan_regen_e2e") + "?createDatabaseIfNotExist=true";
        new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("mariadb")
                .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false",
                        "LIBREPM_SECRET_KEY=" + KEY, "librepm.suite.outbox-delay-ms=86400000", "librepm.suite.lan.loopback-for-tests=true")
                .run("--server.address=127.0.0.1", "--server.port=0",
                        "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                        "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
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
}
