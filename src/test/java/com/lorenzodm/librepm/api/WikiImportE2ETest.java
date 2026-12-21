package com.lorenzodm.librepm.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.LibrePMApplication;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Markdown pages into the wiki on a real SQLite database: folders become the tree, a folder's README is its page, the
 * first heading is the title; unsafe, hidden, binary and badly encoded entries are left out and reported; the dry run
 * writes nothing and the import happens once whatever the retries.
 */
class WikiImportE2ETest {

    @TempDir static Path data;
    private static ConfigurableApplicationContext context;
    private static String base;
    private static JdbcTemplate jdbc;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @BeforeAll
    static void start() {
        context = new SpringApplicationBuilder(LibrePMApplication.class)
                .profiles("desktop")
                .properties("spring.task.scheduling.enabled=false")
                .run("--server.address=127.0.0.1", "--server.port=0", "--librepm.data.path=" + data,
                        "--spring.datasource.url=jdbc:sqlite:" + data.resolve("librepm.db") + "?busy_timeout=5000",
                        "--spring.datasource.driver-class-name=org.sqlite.JDBC",
                        "--spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
                        "--librepm.remote-migration.enabled=false", "--librepm.assets.backfill-on-startup=false",
                        "--logging.file.name=" + data.resolve("backend.log"));
        base = "http://127.0.0.1:" + ((WebServerApplicationContext) context).getWebServer().getPort();
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void aZipOfMarkdownFoldersBecomesTheWikiTreeOnce() throws Exception {
        String owner = user("wiki.titolare", "Titolare");
        String viewer = user("wiki.lettore", "Lettore");
        String project = send("POST", "/api/users/" + owner + "/projects", owner, Map.of("name", "Manuali"), 201).get("id").asText();
        send("POST", "/api/users/" + owner + "/projects/" + project + "/members", owner, Map.of("userId", viewer, "role", "VIEWER"), 200);
        String path = "/api/projects/" + project + "/wiki-import";
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("manuale/README.md", "# Manuale d'uso\n\nIntroduzione al manuale.\n".getBytes(StandardCharsets.UTF_8));
        entries.put("manuale/installazione.md", "\uFEFF# Installazione\r\n\r\nPassi da seguire.\r\n".getBytes(StandardCharsets.UTF_8));
        entries.put("manuale/avanzate/reti-e-proxy.md", "Configurare la rete.".getBytes(StandardCharsets.UTF_8));
        entries.put("note_rapide.md", new byte[0]);
        entries.put("immagine.png", new byte[] {(byte) 0x89, 'P', 'N', 'G'});
        entries.put("../fuori.md", "# Fuori\n".getBytes(StandardCharsets.UTF_8));
        entries.put(".git/config.md", "# Nascosto\n".getBytes(StandardCharsets.UTF_8));
        entries.put("latino.md", new byte[] {'C', 'a', 'f', (byte) 0xE8});
        byte[] archive = zip(entries);

        int before = pages(project);
        JsonNode dry = upload(path + "/preview", owner, null, "manuale.zip", archive, 200);
        assertEquals(before, pages(project), "a dry run writes nothing");
        Map<String, JsonNode> byPath = new HashMap<>();
        dry.get("pages").forEach(p -> byPath.put(p.get("path").asText(), p));
        assertEquals("Manuale d'uso", byPath.get("manuale").get("title").asText(), "a folder's README is its page");
        assertTrue(byPath.get("manuale").get("folder").asBoolean());
        assertEquals("Installazione", byPath.get("manuale/installazione.md").get("title").asText());
        assertEquals("manuale", byPath.get("manuale/installazione.md").get("parent").asText());
        assertEquals("Avanzate", byPath.get("manuale/avanzate").get("title").asText(), "a folder without README is an empty page");
        assertEquals("Reti e proxy", byPath.get("manuale/avanzate/reti-e-proxy.md").get("title").asText());
        assertEquals("manuale/avanzate", byPath.get("manuale/avanzate/reti-e-proxy.md").get("parent").asText());
        assertEquals("[\"EMPTY\"]", byPath.get("note_rapide.md").get("warnings").toString());
        for (String[] left : new String[][] {{"immagine.png", "NOT_MARKDOWN"}, {"../fuori.md", "UNSAFE_PATH"},
                {".git/config.md", "HIDDEN"}, {"latino.md", "NOT_UTF8"}}) {
            assertTrue(byPath.get(left[0]).get("skipped").asBoolean(), left[0]);
            assertEquals("[\"" + left[1] + "\"]", byPath.get(left[0]).get("warnings").toString(), left[0]);
        }
        assertEquals(5, dry.get("create").asInt());
        assertEquals(4, dry.get("skip").asInt());

        upload(path + "/preview", viewer, null, "manuale.zip", archive, 403);
        upload(path, owner, null, "manuale.zip", archive, 400);
        upload(path + "/preview", owner, null, "foto.png", new byte[] {1, 2, 3}, 400);
        upload(path + "/preview", owner, null, "vuoto.zip", zip(Map.of("foto.png", new byte[] {1})), 400);

        String key = UUID.randomUUID().toString();
        JsonNode done = upload(path, owner, key, "manuale.zip", archive, 201);
        assertEquals(5, done.get("imported").asInt());
        assertEquals(done.get("jobId"), upload(path, owner, key, "manuale.zip", archive, 201).get("jobId"));
        assertEquals(before + 5, pages(project), "a retry creates nothing twice");
        Map<String, Object> manual = page(project, "Manuale d'uso");
        assertEquals("Introduzione al manuale.", manual.get("content"), "the heading becomes the title, not a repeated line");
        assertEquals(manual.get("id"), page(project, "Installazione").get("parent_id"));
        assertEquals("Passi da seguire.", page(project, "Installazione").get("content"));
        assertEquals(page(project, "Avanzate").get("id"), page(project, "Reti e proxy").get("parent_id"));
        assertEquals(manual.get("id"), page(project, "Avanzate").get("parent_id"));

        // One file, and a ZIP of one folder whose name is the archive's and not a page.
        upload(path, owner, UUID.randomUUID().toString(), "verbale.md", "# Verbale\n\nTesto.".getBytes(StandardCharsets.UTF_8), 201);
        assertNull(page(project, "Verbale").get("parent_id"));
        JsonNode single = upload(path + "/preview", owner, null, "wiki.zip",
                zip(Map.of("wiki/a.md", "# A\n".getBytes(StandardCharsets.UTF_8), "wiki/b.md", "# B\n".getBytes(StandardCharsets.UTF_8))), 200);
        assertEquals(2, single.get("create").asInt());
        single.get("pages").forEach(p -> assertTrue(p.get("parent").isNull(), p.toString()));
        JsonNode withReadme = upload(path + "/preview", owner, null, "guida.zip",
                zip(Map.of("guida/README.md", "# Guida\n".getBytes(StandardCharsets.UTF_8), "guida/a.md", "# A\n".getBytes(StandardCharsets.UTF_8))), 200);
        Map<String, String> parents = new HashMap<>();
        withReadme.get("pages").forEach(p -> parents.put(p.get("title").asText(), p.get("parent").isNull() ? null : p.get("parent").asText()));
        assertEquals("guida", parents.get("A"), "a folder with its README stays the page that holds the others");
        assertNull(parents.get("Guida"));

        // Too deep a path is left out; a folder name longer than a title is shortened, and the import goes through.
        String longFolder = "cartella-".repeat(40);
        Map<String, byte[]> odd = new LinkedHashMap<>();
        odd.put("a/".repeat(21) + "fondo.md", "# Fondo\n".getBytes(StandardCharsets.UTF_8));
        odd.put(longFolder + "/pagina.md", "# Pagina\n".getBytes(StandardCharsets.UTF_8));
        odd.put("indice.md", "# Indice\n".getBytes(StandardCharsets.UTF_8));
        odd.put("vuoto//pagina.md", "# Vuoto\n".getBytes(StandardCharsets.UTF_8));
        // Names and headings the wiki would hold blank: spaces, an ideographic space, a control character.
        odd.put("  .md", "testo\n".getBytes(StandardCharsets.UTF_8));
        odd.put(" /pagina.md", "# Sotto\n".getBytes(StandardCharsets.UTF_8));
        odd.put("\u0001.md", "testo\n".getBytes(StandardCharsets.UTF_8));
        odd.put("spazio.md", "# \u3000\ntesto\n".getBytes(StandardCharsets.UTF_8));
        JsonNode oddReport = upload(path + "/preview", owner, null, "strano.zip", zip(odd), 200);
        Map<String, JsonNode> oddPages = new HashMap<>();
        oddReport.get("pages").forEach(p -> oddPages.put(p.get("path").asText(), p));
        assertEquals("TOO_DEEP", oddPages.get("a/".repeat(21) + "fondo.md").get("warnings").get(0).asText());
        assertEquals("UNSAFE_PATH", oddPages.get("vuoto//pagina.md").get("warnings").get(0).asText(), "an empty folder name is not a page");
        for (String blankName : List.of("  .md", " /pagina.md", "\u0001.md")) {
            assertEquals("UNSAFE_PATH", oddPages.get(blankName).get("warnings").get(0).asText(), "a blank name is not a page");
        }
        assertEquals("Spazio", oddPages.get("spazio.md").get("title").asText(), "a blank heading gives way to the file name");
        JsonNode folder = oddPages.get(longFolder);
        assertEquals(255, folder.get("title").asText().length());
        assertEquals("TITLE_TRUNCATED", folder.get("warnings").get(0).asText());
        assertEquals(4, upload(path, owner, UUID.randomUUID().toString(), "strano.zip", zip(odd), 201).get("imported").asInt(),
                "the folder, its page, the index and the page named after its file");

        // A single file follows the same rules as a file in an archive: a blank or hidden name is no page.
        for (String name : List.of(" .md", "\u3000.md", ".md")) {
            assertEquals("WIKI_IMPORT_EMPTY", upload(path + "/preview", owner, null, name, "testo\n".getBytes(StandardCharsets.UTF_8), 400)
                    .get("message").asText(), name);
        }
        // Closing «#»s leave the title; a heading of a million blanks is read at once, not retried from every blank.
        Map<String, byte[]> headings = new LinkedHashMap<>();
        headings.put("chiusa.md", "# Chiusa ##  \ntesto\n".getBytes(StandardCharsets.UTF_8));
        headings.put("linguaggio.md", "# C#\ntesto\n".getBytes(StandardCharsets.UTF_8));
        headings.put("lunga.md", ("# a" + " ".repeat(999_000) + "x\n").getBytes(StandardCharsets.UTF_8));
        // Titles as the wiki saves them: control characters and spaces of any kind trimmed, in one pass however they alternate.
        headings.put("controllo.md", "# \u0001\u3000\u0001\ntesto\n".getBytes(StandardCharsets.UTF_8));
        headings.put("tronca.md", ("# t" + "\u0001".repeat(300) + "b\ntesto\n").getBytes(StandardCharsets.UTF_8));
        headings.put("alterna.md", ("# " + "\u3000\u0001".repeat(200_000) + "z\ntesto\n").getBytes(StandardCharsets.UTF_8));
        long headingsStarted = System.nanoTime();
        JsonNode headingReport = upload(path + "/preview", owner, null, "titoli.zip", zip(headings), 200);
        assertTrue(System.nanoTime() - headingsStarted < 5_000_000_000L, "long headings cost their length");
        Map<String, String> titles = new HashMap<>();
        headingReport.get("pages").forEach(p -> titles.put(p.get("path").asText(), p.get("title").asText()));
        assertEquals("Chiusa", titles.get("chiusa.md"));
        assertEquals("C#", titles.get("linguaggio.md"));
        assertEquals("a", titles.get("lunga.md"), "cut to 255 characters, then trimmed as the wiki saves it");
        assertEquals("Controllo", titles.get("controllo.md"), "a heading the wiki would trim to nothing gives way to the file name");
        assertEquals("t", titles.get("tronca.md"), "a title cut among control characters loses them");
        assertEquals("z", titles.get("alterna.md"));
        int beforeTitles = pages(project);
        assertEquals(headings.size(), upload(path, owner, UUID.randomUUID().toString(), "titoli.zip", zip(headings), 201).get("imported").asInt());
        assertEquals(beforeTitles + headings.size(), pages(project));
        for (String title : List.of("Chiusa", "C#", "Controllo", "a", "t", "z")) assertEquals(title, page(project, title).get("title"), "saved as previewed");

        // What is not read counts as well: a folder carrying data, the tail of a page over the limit.
        Map<String, byte[]> folderData = new LinkedHashMap<>();
        folderData.put("d/", new byte[1_000_000]);
        folderData.put("pagina.md", "# Pagina\n".getBytes(StandardCharsets.UTF_8));
        assertEquals("WIKI_IMPORT_UNREADABLE", upload(path + "/preview", owner, null, "cartella.zip", zip(folderData), 400).get("message").asText());
        long tailStarted = System.nanoTime();
        assertEquals("WIKI_IMPORT_TOO_LARGE", upload(path + "/preview", owner, null, "coda.zip",
                zip(Map.of("enorme.md", new byte[60 * 1024 * 1024])), 400).get("message").asText(), "60 MB of one page exceed the 50 MB of the whole archive");
        assertTrue(System.nanoTime() - tailStarted < 10_000_000_000L);
        Map<String, byte[]> tail = new LinkedHashMap<>();
        tail.put("grande.md", new byte[2 * 1024 * 1024]);
        tail.put("piccola.md", "# Piccola\n".getBytes(StandardCharsets.UTF_8));
        Map<String, JsonNode> tailPages = new HashMap<>();
        upload(path + "/preview", owner, null, "coda.zip", zip(tail), 200).get("pages").forEach(p -> tailPages.put(p.get("path").asText(), p));
        assertEquals("TOO_LARGE", tailPages.get("grande.md").get("warnings").get(0).asText(), "a page over 1 MB under the total is still only skipped");

        // A page left out that also holds pages («x.md» and «x.md/y.md») stays as their folder: saved as previewed.
        Map<String, byte[]> clash = new LinkedHashMap<>();
        clash.put("contenitore.md", new byte[] {(byte) 0xFF, (byte) 0xFE, 'x'});
        clash.put("contenitore.md/figlia.md", "# Figlia\n".getBytes(StandardCharsets.UTF_8));
        clash.put("accanto.md", "# Accanto\n".getBytes(StandardCharsets.UTF_8));
        Map<String, JsonNode> clashPages = new HashMap<>();
        upload(path + "/preview", owner, null, "contenitore.zip", zip(clash), 200).get("pages").forEach(p -> clashPages.put(p.get("path").asText(), p));
        JsonNode holder = clashPages.get("contenitore.md");
        assertFalse(holder.get("skipped").asBoolean(), "kept as the folder of its pages");
        assertEquals("NOT_UTF8", holder.get("warnings").get(0).asText());
        assertEquals("Contenitore", holder.get("title").asText());
        assertEquals("contenitore.md", clashPages.get("contenitore.md/figlia.md").get("parent").asText());
        assertEquals(3, upload(path, owner, UUID.randomUUID().toString(), "contenitore.zip", zip(clash), 201).get("imported").asInt());
        assertEquals(page(project, "Contenitore").get("id"), page(project, "Figlia").get("parent_id"), "under its folder, as previewed");
        assertNull(page(project, "Accanto").get("parent_id"));
    }

    private static int pages(String project) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wiki_pages WHERE project_id = ?", Integer.class, project);
    }

    private static Map<String, Object> page(String project, String title) {
        return jdbc.queryForMap("SELECT * FROM wiki_pages WHERE project_id = ? AND title = ?", project, title);
    }

    private static byte[] zip(Map<String, byte[]> entries) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private String user(String username, String name) throws Exception {
        return send("POST", "/api/users", null, Map.of("username", username, "displayName", name, "password", "password123"), 201).get("id").asText();
    }

    private JsonNode upload(String path, String actor, String key, String fileName, byte[] file, int expected) throws Exception {
        String boundary = "librepm" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + fileName
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(file);
        body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(base + path))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary).header("X-User-Id", actor);
        if (key != null) request.header("Idempotency-Key", key);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), path + ": " + response.body());
        return json.readTree(response.body());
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
