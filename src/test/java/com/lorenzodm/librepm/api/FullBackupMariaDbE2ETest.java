package com.lorenzodm.librepm.api;

import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** On a shared MariaDB database the full backup is not offered: it covers the local SQLite file of one computer. */
class FullBackupMariaDbE2ETest {

    @TempDir Path data;

    @Test
    void theFullBackupIsRefusedOnTheSharedDatabase() throws Exception {
        Path sqlite = data.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(data.resolve("mariadb-base").toFile())
                .setDataDir(data.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        ConfigurableApplicationContext context = null;
        try {
            String url = configuration.getURL("librepm_backup_e2e") + "?createDatabaseIfNotExist=true";
            new SqliteToMariaDbMigrator().migrate(sqlite, new DriverManagerDataSource(url, "root", ""), false);
            context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"));
            String base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
            HttpClient http = HttpClient.newHttpClient();
            HttpResponse<String> export = http.send(HttpRequest.newBuilder(URI.create(base + "/api/db/export?format=zip&includeAssets=true")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(409, export.statusCode());
            assertTrue(export.body().contains("FILE_TRANSFER_UNSUPPORTED"), export.body());
            HttpResponse<String> restore = http.send(HttpRequest.newBuilder(URI.create(base + "/api/db/restore"))
                    .header("Content-Type", "application/octet-stream").POST(HttpRequest.BodyPublishers.ofByteArray(new byte[]{'P', 'K'})).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(409, restore.statusCode());
            assertTrue(restore.body().contains("FILE_TRANSFER_UNSUPPORTED"), restore.body());
        } finally {
            if (context != null) context.close();
            database.stop();
        }
    }
}
