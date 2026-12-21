package com.lorenzodm.librepm.api;

import ch.vorburger.mariadb4j.DB;
import ch.vorburger.mariadb4j.DBConfigurationBuilder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.migration.SqliteToMariaDbMigrator;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The knowledge of a project on MariaDB made from a SQLite workspace: catalog roles read the wiki (their policies come
 * with the MariaDB migration too), a file gets a new version, and deleting the project leaves no page, version or
 * document behind, with foreign keys that have no cascade.
 */
class KnowledgeMariaDbE2ETest {

    @TempDir Path temporaryDirectory;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void wikiDocumentsAndFileVersionsWorkAndGoWithTheirProjectOnMariaDb() throws Exception {
        Path sqlite = temporaryDirectory.resolve("schema.db");
        Flyway.configure().dataSource("jdbc:sqlite:" + sqlite, null, null).locations("classpath:db/migration").load().migrate();
        DBConfigurationBuilder configuration = DBConfigurationBuilder.newBuilder().setPort(0)
                .addArg("--bind-address=127.0.0.1")
                .setBaseDir(temporaryDirectory.resolve("mariadb-base").toFile())
                .setDataDir(temporaryDirectory.resolve("mariadb-data").toFile());
        DB database = DB.newEmbeddedDB(configuration.build());
        database.start();
        try {
            String url = configuration.getURL("librepm_knowledge_e2e") + "?createDatabaseIfNotExist=true";
            DriverManagerDataSource source = new DriverManagerDataSource(url, "root", "");
            new SqliteToMariaDbMigrator().migrate(sqlite, source, false);
            Path data = temporaryDirectory.resolve("mariadb-client");
            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(LibrePMApplication.class)
                    .profiles("mariadb")
                    .properties("spring.task.scheduling.enabled=false", "librepm.remote-migration.enabled=false")
                    .run("--server.address=127.0.0.1", "--server.port=0",
                            "--spring.datasource.url=" + url, "--spring.datasource.username=root", "--spring.datasource.password=",
                            "--librepm.data.path=" + data, "--librepm.assets.backfill-on-startup=false",
                            "--logging.file.name=" + data.resolve("backend.log"))) {
                String api = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort() + "/api";
                String owner = user(api, "Conoscenza DB");
                String member = user(api, "Membro DB");
                String projects = "/users/" + owner + "/projects";
                String project = send(api, "POST", projects, owner, Map.of("name", "Conoscenza su MariaDB"), 201).get("id").asText();
                send(api, "POST", projects + "/" + project + "/members", owner, Map.of("userId", member, "role", "EDITOR"), 200);
                send(api, "PATCH", projects + "/" + project + "/members/" + member + "/role", owner, Map.of("systemRoleId", "role-member"), 200);

                String wiki = "/projects/" + project + "/wiki";
                String home = send(api, "POST", wiki, owner, Map.of("title", "Guida", "content", "uno"), 200).get("id").asText();
                send(api, "POST", wiki, member, Map.of("title", "Procedure", "parentId", home), 200);
                send(api, "PUT", wiki + "/" + home, owner, Map.of("content", "due", "baseRevision", 1), 200);
                assertEquals(2, send(api, "GET", wiki, member, null, 200).size());

                String call = send(api, "POST", "/projects/" + project + "/grants/calls", owner, Map.of("title", "Bando"), 200).get("id").asText();
                String requirement = send(api, "POST", "/projects/" + project + "/grants/calls/" + call + "/requirements", owner,
                        Map.of("description", "Piano"), 200).get("id").asText();
                send(api, "POST", "/projects/" + project + "/documents", owner, Map.of("title", "Piano", "status", "APPROVED",
                        "requirementId", requirement), 200);
                assertTrue(send(api, "GET", "/projects/" + project + "/grants/calls/" + call + "/requirements", owner, null, 200)
                        .get(0).get("isMet").asBoolean());

                String asset = upload(api, "/projects/" + project + "/assets", owner, "a.txt", "prima", 201).get("id").asText();
                String vault = "/projects/" + project + "/assets/" + asset;
                upload(api, vault + "/versions", owner, "a.txt", "seconda", 201);
                assertEquals(2, send(api, "GET", vault + "/versions", owner, null, 200).size());
                assertEquals("INTACT", send(api, "GET", vault + "/integrity", owner, null, 200).get("status").asText());

                JdbcTemplate jdbc = new JdbcTemplate(source);
                assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM asset_versions WHERE asset_id = ?", Integer.class, asset));
                send(api, "DELETE", "/assets/" + asset, owner, null, 204);
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM asset_versions WHERE asset_id = ?", Integer.class, asset));

                send(api, "DELETE", projects + "/" + project, owner, null, 204);
                for (String table : new String[] {"wiki_pages", "project_documents"}) {
                    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE project_id = ?", Integer.class, project), table);
                }
                assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM wiki_page_revisions", Integer.class));
            }
        } finally {
            database.stop();
        }
    }

    private String user(String api, String name) throws Exception {
        return send(api, "POST", "/users", null, Map.of("username", "knowledge-db-" + UUID.randomUUID(),
                "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private JsonNode upload(String api, String path, String actor, String name, String content, int expected) throws Exception {
        String boundary = "knowledge" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                + "\"\r\nContent-Type: text/plain\r\n\r\n" + content + "\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(api + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), "POST " + path + ": " + response.body());
        return json.readTree(response.body());
    }

    private JsonNode send(String api, String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(api + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}
