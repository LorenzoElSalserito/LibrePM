package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.LibrePMApplication;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Code repositories on a real SQLite database and a real local Git repository: read-only browsing, commit and branch
 * references, signed webhooks of GitHub and GitLab, updates from a provider's API (a local stand-in), merged requests
 * in the task's activity, permissions and removal with the project.
 */
class CodeRepositoriesE2ETest {

    private static final String KEY = Base64.getEncoder().encodeToString("librepm-test-secret-store-key-32".getBytes(StandardCharsets.UTF_8));

    @TempDir static Path data;
    @TempDir static Path repo;
    @TempDir static Path plain;
    private static ConfigurableApplicationContext context;
    private static HttpServer provider;
    private static final AtomicReference<String> providerAuth = new AtomicReference<>();
    private static final AtomicReference<String> providerBody = new AtomicReference<>("[]");
    private static String base;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() throws Exception {
        provider = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        provider.createContext("/", exchange -> {
            providerAuth.set(Optional.ofNullable(exchange.getRequestHeaders().getFirst("Authorization"))
                    .orElse(exchange.getRequestHeaders().getFirst("PRIVATE-TOKEN")));
            byte[] body = providerBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().contains("missing") ? 404 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        provider.start();
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false", "LIBREPM_SECRET_KEY=" + KEY,
                        "librepm.code.github-api=http://127.0.0.1:" + provider.getAddress().getPort())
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
    void aLocalRepositoryIsReadOnlyAndLinksTheCommitsAndBranchesThatNameATask() throws Exception {
        Person owner = person("Titolare");
        Person viewer = person("Lettore");
        String project = project(owner, "Sito");
        member(owner, project, viewer, "VIEWER");
        JsonNode first = task(owner, project, "Preparare la sala", null);
        JsonNode second = task(owner, project, "Scrivere l'invito", null);
        int n1 = first.get("referenceNumber").asInt();
        int n2 = second.get("referenceNumber").asInt();

        git("init", "-q", "-b", "main");
        Files.writeString(repo.resolve("README.md"), "# Sito\n");
        Files.createDirectories(repo.resolve("docs"));
        Files.writeString(repo.resolve("docs/guida.md"), "Guida\n");
        Files.write(repo.resolve("logo.bin"), new byte[] {1, 0, 2, 0});
        git("add", "-A");
        git("commit", "-q", "-m", "Prima versione, chiude #" + n1);
        git("checkout", "-q", "-b", "lp-" + n2 + "-scrivere-l-invito");
        Files.writeString(repo.resolve("invito.txt"), "Caro amico\n");
        git("add", "-A");
        git("commit", "-q", "-m", "Bozza dell'invito (LP-" + n2 + ")");
        git("checkout", "-q", "main");

        String repos = "/api/projects/" + project + "/repositories";
        send("POST", repos, owner.id, Map.of("kind", "LOCAL", "localPath", plain.toString()), 400);
        send("POST", repos, owner.id, Map.of("kind", "LOCAL", "localPath", repo.resolve("missing").toString()), 400);
        send("POST", repos, viewer.id, Map.of("kind", "LOCAL", "localPath", repo.toString()), 403);
        // Every route names its caller, as the other project routes do: without identity nothing is read or changed.
        send("POST", repos, null, Map.of("kind", "LOCAL", "localPath", repo.toString()), 400);
        send("GET", repos, null, null, 400);
        JsonNode local = send("POST", repos, owner.id, Map.of("kind", "LOCAL", "localPath", repo.toString()), 201);
        String id = local.get("id").asText();
        assertEquals(repo.getFileName().toString(), local.get("name").asText());
        assertTrue(local.get("available").asBoolean());
        assertNull(local.get("webhookPath").textValue());

        // Browsing: branches, commits, folders, text and binary files; never an option or a path outside the tree.
        Set<String> branches = new HashSet<>();
        send("GET", repos + "/" + id + "/branches", viewer.id, null, 200).forEach(b -> branches.add(b.get("name").asText()));
        assertEquals(Set.of("main", "lp-" + n2 + "-scrivere-l-invito"), branches);
        JsonNode commits = send("GET", repos + "/" + id + "/commits", viewer.id, null, 200);
        assertEquals(1, commits.size());
        assertEquals("Prima versione, chiude #" + n1, commits.get(0).get("subject").asText());
        JsonNode onBranch = send("GET", repos + "/" + id + "/commits?ref=" + enc("lp-" + n2 + "-scrivere-l-invito"), viewer.id, null, 200);
        assertEquals(2, onBranch.size());
        JsonNode root = send("GET", repos + "/" + id + "/tree", viewer.id, null, 200);
        assertEquals("docs", root.get(0).get("name").asText());
        assertEquals("dir", root.get(0).get("type").asText());
        assertEquals("guida.md", send("GET", repos + "/" + id + "/tree?path=docs", viewer.id, null, 200).get(0).get("name").asText());
        assertEquals("# Sito\n", send("GET", repos + "/" + id + "/file?path=README.md", viewer.id, null, 200).get("text").asText());
        JsonNode binary = send("GET", repos + "/" + id + "/file?path=logo.bin", viewer.id, null, 200);
        assertTrue(binary.get("binary").asBoolean());
        assertTrue(binary.get("text").isNull());
        send("GET", repos + "/" + id + "/commits?ref=" + enc("--output=/tmp/x"), viewer.id, null, 400);
        send("GET", repos + "/" + id + "/commits?ref=nessuno", viewer.id, null, 400);
        send("GET", repos + "/" + id + "/file?path=" + enc("../README.md"), viewer.id, null, 400);
        send("GET", repos + "/" + id + "/file?path=docs", viewer.id, null, 400);
        send("GET", repos + "/" + id + "/file?path=README.md", null, null, 400);
        send("GET", repos + "/" + id + "/commits?ref=" + enc("HEAD^{/Prima}"), viewer.id, null, 400);
        send("DELETE", repos + "/" + id, null, null, 400);

        // Scanning links the commit naming the first task and the branch and commit naming the second, once.
        send("POST", repos + "/" + id + "/scan", viewer.id, null, 403);
        JsonNode scan = send("POST", repos + "/" + id + "/scan", owner.id, null, 200);
        assertEquals(2, scan.get("commits").asInt());
        assertEquals(3, scan.get("links").asInt());
        assertEquals(0, send("POST", repos + "/" + id + "/scan", owner.id, null, 200).get("links").asInt());

        JsonNode code = send("GET", "/api/projects/" + project + "/tasks/" + second.get("id").asText() + "/code", viewer.id, null, 200);
        assertEquals("lp-" + n2 + "-scrivere-l-invito", code.get("branchName").asText());
        Set<String> kinds = new HashSet<>();
        code.get("links").forEach(l -> kinds.add(l.get("kind").asText()));
        assertEquals(Set.of("COMMIT", "BRANCH"), kinds);
        JsonNode activity = send("GET", "/api/users/" + owner.id + "/projects/" + project + "/tasks/" + first.get("id").asText() + "/activity",
                owner.id, null, 200);
        assertTrue(actions(activity).contains("CODE_LINKED"), activity.toString());
        assertEquals(3, send("GET", repos, viewer.id, null, 200).get(0).get("links").asInt());

        // A deleted task keeps no link to the code.
        send("DELETE", "/api/users/" + owner.id + "/projects/" + project + "/tasks/" + second.get("id").asText(), owner.id, null, 204);
        assertEquals(0, new JdbcTemplate(context.getBean(DataSource.class))
                .queryForObject("SELECT COUNT(*) FROM code_links WHERE task_id = ?", Integer.class, second.get("id").asText()));
        assertEquals(1, send("GET", repos, viewer.id, null, 200).get(0).get("links").asInt());
    }

    @Test
    void githubWebhooksMustBeSignedAndAMergeIsProposedToWhoCarriesTheTask() throws Exception {
        Person owner = person("Titolare");
        Person dev = person("Sviluppatrice");
        String project = project(owner, "App");
        member(owner, project, dev, "EDITOR");
        JsonNode task = task(owner, project, "Pagina di accesso", dev.id);
        int number = task.get("referenceNumber").asInt();
        String repos = "/api/projects/" + project + "/repositories";

        send("POST", repos, owner.id, Map.of("kind", "GITHUB", "remotePath", "not a repo"), 400);
        JsonNode created = send("POST", repos, owner.id, Map.of("kind", "GITHUB", "remotePath", "acme/app",
                "webhookEnabled", true, "accessToken", "ghp_example"), 201);
        String id = created.get("id").asText();
        String secret = created.get("webhookSecret").asText();
        assertEquals(64, secret.length());
        assertEquals("/api/webhooks/github/" + id, created.get("webhookPath").asText());
        assertEquals("https://github.com/acme/app", created.get("webUrl").asText());
        JsonNode listed = send("GET", repos, owner.id, null, 200).get(0);
        assertNull(listed.get("webhookSecret"), "the secret is shown only once");
        assertTrue(listed.get("hasToken").asBoolean());
        String stored = new JdbcTemplate(context.getBean(DataSource.class))
                .queryForObject("SELECT webhook_secret || access_token FROM code_repositories WHERE id = ?", String.class, id);
        assertFalse(stored.contains(secret) || stored.contains("ghp_example"), "secrets are stored encrypted");

        String opened = pullRequest(number, "open", false);
        String hook = "/api/webhooks/github/" + id;
        assertEquals(401, post(hook, opened, Map.of("X-GitHub-Event", "pull_request")));
        assertEquals(401, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", "sha256=" + "0".repeat(64))));
        assertEquals(401, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign("wrong", opened))));
        assertEquals(404, post("/api/webhooks/github/unknown", opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, opened))));
        assertEquals(404, post("/api/webhooks/gitlab/" + id, opened, Map.of("X-Gitlab-Event", "Merge Request Hook", "X-Gitlab-Token", secret)));
        assertEquals(202, post(hook, "{}", Map.of("X-GitHub-Event", "ping", "X-Hub-Signature-256", sign(secret, "{}"))));
        assertEquals(200, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, opened))));
        assertEquals(0, notices(dev, "CODE_MERGED").size());

        String merged = pullRequest(number, "closed", true);
        for (int i = 0; i < 2; i++) {
            assertEquals(200, post(hook, merged, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, merged))));
        }
        // An older event arriving late does not reopen a merged request, nor tell the merge again.
        String late = pullRequest(number, "open", false).replace("2026-12-16T09:00:00Z", "2026-12-16T08:00:00Z");
        assertEquals(200, post(hook, late, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, late))));
        assertEquals(200, post(hook, merged, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, merged))));
        // GitHub's default content type: the event in the form field «payload», signed as sent.
        String form = "payload=" + URLEncoder.encode(merged, StandardCharsets.UTF_8);
        assertEquals(200, post(hook, form, Map.of("Content-Type", "application/x-www-form-urlencoded", "X-GitHub-Event", "pull_request",
                "X-Hub-Signature-256", sign(secret, form))));
        assertEquals(401, post(hook, form, Map.of("Content-Type", "application/x-www-form-urlencoded", "X-GitHub-Event", "pull_request",
                "X-Hub-Signature-256", sign(secret, merged))));
        // An oversized body is refused before any lookup or signature, also on an unknown address.
        String huge = "{\"x\":\"" + "a".repeat(1024 * 1024) + "\"}";
        assertEquals(413, post("/api/webhooks/github/unknown", huge, Map.of("X-GitHub-Event", "pull_request")));
        assertEquals(413, post(hook, huge, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, huge))));

        JsonNode code = send("GET", "/api/projects/" + project + "/tasks/" + task.get("id").asText() + "/code", dev.id, null, 200);
        JsonNode link = code.get("links").get(0);
        assertEquals("PULL_REQUEST", link.get("kind").asText());
        assertEquals("MERGED", link.get("state").asText());
        assertEquals("https://github.com/acme/app/pull/7", link.get("url").asText());
        JsonNode notice = notices(dev, "CODE_MERGED");
        assertEquals(1, notice.size(), "a merge is told once");
        assertEquals(task.get("id").asText(), notice.get(0).get("referenceId").asText());
        List<String> actions = actions(send("GET", "/api/users/" + owner.id + "/projects/" + project + "/tasks/" + task.get("id").asText() + "/activity",
                owner.id, null, 200));
        assertEquals(1, actions.stream().filter("CODE_MERGED"::equals).count());
        assertEquals(1, actions.stream().filter("CODE_LINKED"::equals).count());

        // Updating from the provider's API: the token goes with it; a newer pull request links another task.
        JsonNode other = task(owner, project, "Recupero password", null);
        providerBody.set("[" + pullRequestObject(other.get("referenceNumber").asInt(), 8, "open", false) + "]");
        assertEquals(1, send("POST", repos + "/" + id + "/refresh", owner.id, null, 200).get("links").asInt());
        assertEquals("Bearer ghp_example", providerAuth.get());

        // Switching the webhook off closes the address; a new secret replaces the old one.
        send("PATCH", repos + "/" + id, owner.id, Map.of("webhookEnabled", false), 200);
        assertEquals(404, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, opened))));
        String renewed = send("PATCH", repos + "/" + id, owner.id, Map.of("webhookEnabled", true, "regenerateSecret", true), 200).get("webhookSecret").asText();
        assertNotEquals(secret, renewed);
        assertEquals(401, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(secret, opened))));
        assertEquals(200, post(hook, opened, Map.of("X-GitHub-Event", "pull_request", "X-Hub-Signature-256", sign(renewed, opened))));

        // The workspace file carries the repository and its links, never the token or the secret; a local folder that
        // is not a repository here is skipped with a warning.
        JsonNode exported = send("GET", "/api/users/" + owner.id + "/workspace/export", owner.id, null, 200);
        String file = exported.toString();
        assertFalse(file.contains(renewed) || file.contains("ghp_example") || file.contains("v1:"), "no secret in the export");
        ObjectNode exportedProject = null;
        for (JsonNode p : exported.get("projects")) {
            if (p.get("ref").asText().equals(project)) exportedProject = (ObjectNode) p;
        }
        assertNotNull(exportedProject);
        assertEquals(2, exportedProject.get("codeRepositories").get(0).get("links").size());
        ((ArrayNode) exportedProject.get("codeRepositories")).addObject()
                .put("name", "Altrove").put("kind", "LOCAL").put("localPath", plain.resolve("missing").toString());
        JsonNode summary = send("POST", "/api/users/" + owner.id + "/workspace/import", owner.id, exported, 200);
        assertTrue(summary.get("warnings").toString().contains("Altrove"), summary.toString());
        String copy = null;
        for (JsonNode p : send("GET", "/api/users/" + owner.id + "/projects", owner.id, null, 200)) {
            if (!p.get("id").asText().equals(project) && "App".equals(p.get("name").asText())) copy = p.get("id").asText();
        }
        assertNotNull(copy);
        JsonNode restored = only(send("GET", "/api/projects/" + copy + "/repositories", owner.id, null, 200));
        assertEquals("acme/app", restored.get("remotePath").asText());
        assertFalse(restored.get("hasToken").asBoolean());
        assertFalse(restored.get("webhookEnabled").asBoolean());
        assertEquals(2, restored.get("links").asInt());
    }

    @Test
    void gitlabWebhooksNeedTheSecretAndProjectsTakeTheirRepositoriesAway() throws Exception {
        Person owner = person("Titolare");
        String project = project(owner, "Portale");
        JsonNode task = task(owner, project, "Ricerca", null);
        String repos = "/api/projects/" + project + "/repositories";
        send("POST", repos, owner.id, Map.of("kind", "GITLAB", "remotePath", "team/portale", "baseUrl", "http://gitlab.example.org"), 400);
        send("POST", repos, owner.id, Map.of("kind", "GITLAB", "remotePath", "team/portale", "baseUrl", "http://127.0.0.1:8929"), 400);
        JsonNode created = send("POST", repos, owner.id, Map.of("kind", "GITLAB", "remotePath", "team/portale",
                "baseUrl", "https://gitlab.example.org/", "webhookEnabled", true), 201);
        assertEquals("https://gitlab.example.org", created.get("baseUrl").asText());
        String id = created.get("id").asText();
        String secret = created.get("webhookSecret").asText();
        String event = "{\"object_kind\":\"merge_request\",\"user\":{\"username\":\"anna\"},\"object_attributes\":{\"iid\":3,"
                + "\"title\":\"Ricerca veloce\",\"description\":\"Closes #" + task.get("referenceNumber").asInt() + "\",\"state\":\"merged\","
                + "\"source_branch\":\"main\",\"url\":\"https://gitlab.example.org/team/portale/-/merge_requests/3\",\"updated_at\":\"2026-12-16T10:00:00Z\"}}";
        String hook = "/api/webhooks/gitlab/" + id;
        assertEquals(401, post(hook, event, Map.of("X-Gitlab-Event", "Merge Request Hook")));
        assertEquals(401, post(hook, event, Map.of("X-Gitlab-Event", "Merge Request Hook", "X-Gitlab-Token", secret + "x")));
        assertEquals(200, post(hook, event, Map.of("X-Gitlab-Event", "Merge Request Hook", "X-Gitlab-Token", secret)));
        JsonNode link = send("GET", "/api/projects/" + project + "/tasks/" + task.get("id").asText() + "/code", owner.id, null, 200).get("links").get(0);
        assertEquals("MERGE_REQUEST", link.get("kind").asText());
        assertEquals("3", link.get("ref").asText());
        assertEquals("anna", link.get("author").asText());

        JdbcTemplate jdbc = new JdbcTemplate(context.getBean(DataSource.class));
        send("DELETE", repos + "/" + id, owner.id, null, 204);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM code_links WHERE repository_id = ?", Integer.class, id));
        send("POST", repos, owner.id, Map.of("kind", "GITHUB", "remotePath", "team/portale"), 201);
        send("DELETE", "/api/users/" + owner.id + "/projects/" + project, owner.id, null, 204);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM code_repositories WHERE project_id = ?", Integer.class, project));
    }

    // ---------- helpers

    private record Person(String id, String username) {}

    /** The {@code pull_request} webhook event of pull request 7. */
    private static String pullRequest(int task, String state, boolean merged) {
        return "{\"action\":\"" + (merged ? "closed" : "opened") + "\",\"pull_request\":" + pullRequestObject(task, 7, state, merged) + "}";
    }

    /** A pull request as GitHub describes it, in webhooks and in its API. */
    private static String pullRequestObject(int task, int number, String state, boolean merged) {
        return "{\"number\":" + number + ",\"title\":\"Accesso con email\",\"body\":\"Chiude #" + task + "\",\"state\":\"" + state
                + "\",\"merged\":" + merged + ",\"merged_at\":" + (merged ? "\"2026-12-16T09:00:00Z\"" : "null")
                + ",\"html_url\":\"https://github.com/acme/app/pull/" + number + "\",\"head\":{\"ref\":\"feature\"},"
                + "\"user\":{\"login\":\"dev\"},\"updated_at\":\"2026-12-16T09:00:00Z\"}";
    }

    private static String sign(String secret, String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    private int post(String path, String body, Map<String, String> headers) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path)).POST(HttpRequest.BodyPublishers.ofString(body));
        if (!headers.containsKey("Content-Type")) request.header("Content-Type", "application/json");
        headers.forEach(request::header);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private JsonNode notices(Person person, String type) throws Exception {
        return send("GET", "/api/notifications?types=" + type, person.id, null, 200).get("items");
    }

    private static List<String> actions(JsonNode activity) {
        List<String> actions = new ArrayList<>();
        activity.forEach(entry -> actions.add(entry.get("action").asText()));
        return actions;
    }

    private static JsonNode only(JsonNode list) {
        assertEquals(1, list.size(), list.toString());
        return list.get(0);
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void git(String... args) throws Exception {
        List<String> line = new ArrayList<>(List.of("git", "-c", "user.name=Test", "-c", "user.email=test@example.org",
                "-c", "commit.gpgsign=false", "-C", repo.toString()));
        line.addAll(List.of(args));
        Process process = new ProcessBuilder(line).redirectErrorStream(true).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), String.join(" ", args) + ": " + out);
    }

    private Person person(String label) throws Exception {
        String username = "code" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String id = send("POST", "/api/users", null, Map.of("username", username, "displayName", label,
                "password", "password123"), 201).get("id").asText();
        return new Person(id, username);
    }

    private String project(Person owner, String name) throws Exception {
        return send("POST", "/api/users/" + owner.id + "/projects", owner.id, Map.of("name", name), 201).get("id").asText();
    }

    private void member(Person owner, String project, Person person, String role) throws Exception {
        send("POST", "/api/users/" + owner.id + "/projects/" + project + "/members", owner.id,
                Map.of("userId", person.id, "role", role), 200);
    }

    private JsonNode task(Person owner, String project, String title, String assignee) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("title", title));
        if (assignee != null) body.put("assignedToId", assignee);
        return send("POST", "/api/users/" + owner.id + "/projects/" + project + "/tasks", owner.id, body, 201);
    }

    private JsonNode send(String method, String path, String actor, Object body, int expected) throws Exception {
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
