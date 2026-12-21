package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.CodeLink;
import com.lorenzodm.librepm.repository.CodeLinkRepository;
import com.lorenzodm.librepm.repository.CodeRepositoryRepository;
import com.lorenzodm.librepm.service.CodeRepositoryService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The code repositories when things go wrong: a repository without commits, git or a provider that is slow, a webhook
 * secret the current key cannot open, a repository deleted while its webhook arrives and the same event delivered twice
 * at once. Real application on SQLite.
 */
class CodeRepositoryRobustnessE2ETest {

    private static final String KEY = Base64.getEncoder().encodeToString("librepm-test-secret-store-key-32".getBytes(StandardCharsets.UTF_8));
    private static final ObjectMapper json = new ObjectMapper();
    private static final HttpClient http = HttpClient.newHttpClient();

    @TempDir static Path data;
    @TempDir static Path repo;
    private static ConfigurableApplicationContext context;
    private static HttpServer provider;
    private static String base;

    @BeforeAll
    static void start() throws Exception {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // A provider that sends its headers at once and then the body one byte every half second.
        provider.createContext("/", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream out = exchange.getResponseBody()) {
                for (int i = 0; i < 120; i++) {
                    out.write(i == 0 ? '[' : ' ');
                    out.flush();
                    Thread.sleep(500);
                }
            } catch (Exception ignored) {
                // LibrePM stopped reading: that is the point.
            }
        });
        provider.start();
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + KEY,
                        "librepm.code.github-api=http://127.0.0.1:" + provider.getAddress().getPort(),
                        "librepm.code.body-timeout-ms=1500")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
        if (provider != null) provider.stop(0);
    }

    @Test
    void aRepositoryWithoutCommitsShowsAnEmptyHistoryAndTree() throws Exception {
        String owner = person();
        String project = project(owner);
        git("init", "-q", "-b", "main");
        String id = send("POST", "/api/projects/" + project + "/repositories", owner,
                Map.of("kind", "LOCAL", "localPath", repo.toString()), 201).get("id").asText();
        String repository = "/api/projects/" + project + "/repositories/" + id;

        assertEquals(0, send("GET", repository + "/commits", owner, null, 200).size());
        assertEquals(0, send("GET", repository + "/tree", owner, null, 200).size());
        assertEquals(0, send("GET", repository + "/branches", owner, null, 200).size());
        assertEquals(0, send("POST", repository + "/scan", owner, null, 200).get("commits").asInt());
        // A named branch that does not exist is still an invalid reference.
        assertEquals("GIT_REF_INVALID", send("GET", repository + "/commits?ref=nowhere", owner, null, 400).get("message").asText());
    }

    @Test
    void aProviderThatDripsItsAnswerIsCutOffAndTheDatabaseStaysFree() throws Exception {
        String owner = person();
        String project = project(owner);
        String id = send("POST", "/api/projects/" + project + "/repositories", owner,
                Map.of("kind", "GITHUB", "remotePath", "acme/slow"), 201).get("id").asText();

        long started = System.nanoTime();
        JsonNode refused = send("POST", "/api/projects/" + project + "/repositories/" + id + "/refresh", owner, null, 409);
        assertEquals("CODE_PROVIDER_UNREACHABLE", refused.get("message").asText());
        assertTrue(Duration.ofNanos(System.nanoTime() - started).compareTo(Duration.ofSeconds(20)) < 0, "cut off, not read for a minute");
    }

    @Test
    void aWebhookSecretTheKeyCannotOpenAnswersAsAnUnknownAddress() throws Exception {
        String owner = person();
        String project = project(owner);
        String id = send("POST", "/api/projects/" + project + "/repositories", owner,
                Map.of("kind", "GITLAB", "remotePath", "team/sito", "webhookEnabled", true), 201).get("id").asText();
        CodeRepositoryRepository repositories = context.getBean(CodeRepositoryRepository.class);
        var stored = repositories.findById(id).orElseThrow();
        stored.setWebhookSecret("sealed-with-another-key");
        repositories.save(stored);

        HttpResponse<String> answer = http.send(HttpRequest.newBuilder(URI.create(base + "/api/webhooks/gitlab/" + id))
                .header("X-Gitlab-Token", "anything").header("X-Gitlab-Event", "Merge Request Hook")
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(404, answer.statusCode(), answer.body());
    }

    @Test
    void aRepositoryDeletedBeforeItsEventIsSavedIsNotFound() throws Exception {
        String owner = person();
        String project = project(owner);
        String id = send("POST", "/api/projects/" + project + "/repositories", owner,
                Map.of("kind", "GITHUB", "remotePath", "acme/gone"), 201).get("id").asText();
        send("DELETE", "/api/projects/" + project + "/repositories/" + id, owner, null, 204);

        CodeRepositoryService service = context.getBean(CodeRepositoryService.class);
        assertThrows(ResourceNotFoundException.class, () -> service.ingestWebhook(id, change(1)));
    }

    @Test
    void theSameEventDeliveredSeveralTimesAtOnceLeavesOneLinkAndNoError() throws Exception {
        String owner = person();
        String project = project(owner);
        int number = send("POST", "/api/users/" + owner + "/projects/" + project + "/tasks", owner,
                Map.of("title", "Accesso con email"), 201).get("referenceNumber").asInt();
        String id = send("POST", "/api/projects/" + project + "/repositories", owner,
                Map.of("kind", "GITHUB", "remotePath", "acme/twice"), 201).get("id").asText();
        CodeRepositoryService service = context.getBean(CodeRepositoryService.class);

        // A provider retrying while the first delivery is still being saved: a few at the same moment.
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            List<Callable<Integer>> deliveries = new ArrayList<>();
            for (int i = 0; i < 3; i++) deliveries.add(() -> service.ingestWebhook(id, change(number)));
            int created = 0;
            for (Future<Integer> delivery : pool.invokeAll(deliveries)) created += delivery.get();
            assertEquals(1, created, "one delivery creates the link, the others find it");
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, context.getBean(CodeLinkRepository.class).countByRepositoryId(id));
    }

    private static CodeRepositoryService.ChangeRequest change(int task) {
        return new CodeRepositoryService.ChangeRequest(CodeLink.Kind.PULL_REQUEST, 7, "Chiude #" + task, null, "feature",
                "https://github.com/acme/twice/pull/7", CodeLink.State.OPEN, "dev", Instant.parse("2026-12-20T09:00:00Z"));
    }

    private static void git(String... args) throws Exception {
        List<String> line = new ArrayList<>(List.of("git", "-C", repo.toString()));
        line.addAll(List.of(args));
        Process process = new ProcessBuilder(line).redirectErrorStream(true).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), String.join(" ", args) + ": " + out);
    }

    private static String person() throws Exception {
        String username = "robust" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", "Robusta", "password", "password123"), 201)
                .get("id").asText();
    }

    private static String project(String owner) throws Exception {
        return send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Codice"), 201).get("id").asText();
    }

    private static JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)));
        if (body != null) request.header("Content-Type", "application/json");
        if (actor != null) request.header("X-User-Id", actor);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + " " + path + ": " + response.body());
        return response.body().isBlank() ? json.getNodeFactory().nullNode() : json.readTree(response.body());
    }
}
