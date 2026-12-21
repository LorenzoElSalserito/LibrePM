package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.AuditEvent;
import com.lorenzodm.librepm.core.entity.ImportExportJob;
import com.lorenzodm.librepm.repository.ImportExportJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Markdown pages into the wiki of a project: one {@code .md} file, or a ZIP of them where folders become the tree.
 * A folder's {@code index.md} or {@code README.md} is the folder's own page; a folder without one becomes an empty page
 * that holds the others. The title is the first «# heading» of the file, else its name. {@link #preview} is the dry run
 * and writes nothing; {@link #importFile} creates the pages, parents first, all or none. The ZIP is read with limits on
 * entries and sizes, and an entry whose path leaves the archive or is hidden is left out and reported.
 */
@Service
public class WikiImportService {

    static final int MAX_PAGES = 500;
    private static final int MAX_ENTRIES = 5_000;
    private static final int MAX_PAGE_BYTES = WikiService.MAX_CONTENT;
    private static final long MAX_TOTAL_BYTES = 50L * 1024 * 1024;
    private static final Set<String> FOLDER_PAGES = Set.of("index.md", "readme.md");
    /** Deeper or longer paths are left out: a wiki tree never needs them, and building them would cost time. */
    private static final int MAX_DEPTH = 20;
    private static final int MAX_PATH = 1_024;
    private static final String BOM = "\uFEFF";

    /** A page as it will be created; {@code parent} is the path of the page that holds it. */
    public record Page(String path, String title, String parent, boolean folder, int bytes, List<String> warnings,
                       boolean skipped, String pageId) { }

    public record Report(List<Page> pages, int create, int skip, int imported, String jobId) { }

    private final WikiService wiki;
    private final ImportExportJobRepository jobs;
    private final IdempotentOperationService idempotency;
    private final AuditService audit;
    private final ObjectMapper json;

    public WikiImportService(WikiService wiki, ImportExportJobRepository jobs, IdempotentOperationService idempotency,
                             AuditService audit, ObjectMapper json) {
        this.wiki = wiki;
        this.jobs = jobs;
        this.idempotency = idempotency;
        this.audit = audit;
        this.json = json;
    }

    /** The dry run: the pages and folders the file would become; nothing is written. */
    public Report preview(String fileName, byte[] data) {
        List<Node> nodes = read(fileName, data);
        return report(nodes, Map.of(), 0, null);
    }

    /** Creates the pages, all or none; the same key returns the first result instead of importing twice. */
    @Transactional
    public Report importFile(String actorId, String projectId, String fileName, byte[] data, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new BadRequestException("Idempotency-Key obbligatoria");
        ImportExportJob job = idempotency.execute(actorId, "WIKI_IMPORT", projectId, idempotencyKey,
                IdempotentOperationService.digest(data), () -> create(actorId, projectId, fileName, data),
                id -> jobs.findById(id).orElseThrow(), ImportExportJob::getId);
        try {
            return json.readValue(job.getResultPayload(), Report.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private ImportExportJob create(String actorId, String projectId, String fileName, byte[] data) {
        List<Node> nodes = read(fileName, data);
        Map<String, String> created = new HashMap<>();
        for (Node node : nodes) {
            if (node.skipped) continue;
            Map<String, Object> body = new HashMap<>();
            body.put("title", node.title);
            body.put("content", node.content);
            if (node.parent != null) {
                String parentId = created.get(node.parent);
                if (parentId == null) throw new IllegalStateException("page " + node.path + " before its folder");
                body.put("parentId", parentId);
            }
            created.put(node.path, wiki.create(actorId, projectId, body).getId());
        }
        ImportExportJob job = new ImportExportJob();
        job.setUserId(actorId);
        job.setProjectId(projectId);
        job.setJobType(ImportExportJob.JobType.IMPORT_WIKI);
        job.setStatus(ImportExportJob.JobStatus.COMPLETED);
        job.setRecordCount(created.size());
        job.setCompletedAt(Instant.now());
        job = jobs.save(job);
        try {
            job.setResultPayload(json.writeValueAsString(report(nodes, created, created.size(), job.getId())));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        audit.log("Project", projectId, AuditEvent.Action.IMPORTED, actorId,
                "{\"wikiPages\":" + created.size() + ",\"job\":\"" + job.getId() + "\"}");
        return jobs.save(job);
    }

    private static Report report(List<Node> nodes, Map<String, String> created, int imported, String jobId) {
        List<Page> pages = nodes.stream().map(n -> new Page(n.path, n.title, n.parent, n.folder, n.bytes, n.warnings, n.skipped,
                created.get(n.path))).toList();
        int skip = (int) nodes.stream().filter(n -> n.skipped).count();
        return new Report(pages, nodes.size() - skip, skip, imported, jobId);
    }

    private static final class Node {
        final String path;
        String title;
        String parent;
        boolean folder;
        String content = "";
        int bytes;
        final List<String> warnings = new ArrayList<>();
        boolean skipped;

        Node(String path) { this.path = path; }
    }

    /** The pages in creation order: every page after the folder that holds it. */
    private List<Node> read(String fileName, byte[] data) {
        if (data == null || data.length == 0) throw new BadRequestException("WIKI_IMPORT_EMPTY");
        Map<String, byte[]> files = new TreeMap<>();
        List<Node> left = new ArrayList<>();
        boolean zip = data.length > 3 && data[0] == 'P' && data[1] == 'K' && data[2] == 3 && data[3] == 4;
        if (zip) {
            unzip(data, files, left);
        } else {
            String name = fileName == null ? "" : fileName.replace('\\', '/');
            name = name.substring(name.lastIndexOf('/') + 1);
            if (!name.toLowerCase(Locale.ROOT).endsWith(".md") && !name.toLowerCase(Locale.ROOT).endsWith(".markdown")) {
                throw new BadRequestException("WIKI_IMPORT_UNSUPPORTED");
            }
            String refused = refusal(name);
            if (refused != null) left.add(skipped(name, data.length, refused));
            else files.put(name, data);
        }
        Map<String, byte[]> markdown = new TreeMap<>();
        files.forEach((path, bytes) -> {
            String lower = path.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".md") || lower.endsWith(".markdown")) markdown.put(path, bytes);
            else left.add(skipped(path, bytes.length, "NOT_MARKDOWN"));
        });
        if (markdown.isEmpty()) throw new BadRequestException("WIKI_IMPORT_EMPTY");
        if (markdown.size() > MAX_PAGES) throw new BadRequestException("WIKI_IMPORT_TOO_MANY");

        // A ZIP made from one folder holds everything under it: without a README of its own, that folder is only the
        // archive and not a page.
        String root = commonFolder(files.keySet());
        String rootPrefix = root;
        if (markdown.keySet().stream().anyMatch(path -> FOLDER_PAGES.contains(path.substring(rootPrefix.length()).toLowerCase(Locale.ROOT)))) {
            root = "";
        }
        Map<String, Node> nodes = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> file : markdown.entrySet()) {
            String path = file.getKey().substring(root.length());
            String[] parts = path.split("/");
            String parent = null;
            for (int i = 0; i < parts.length - 1; i++) {
                String folder = parent == null ? parts[i] : parent + "/" + parts[i];
                String holder = parent;
                String name = parts[i];
                nodes.computeIfAbsent(folder, f -> {
                    Node n = new Node(f);
                    n.folder = true;
                    n.parent = holder;
                    n.title = title(n, pretty(name));
                    return n;
                });
                parent = folder;
            }
            boolean folderPage = parent != null && FOLDER_PAGES.contains(parts[parts.length - 1].toLowerCase(Locale.ROOT));
            Node node = folderPage ? nodes.get(parent) : nodes.computeIfAbsent(path, Node::new);
            if (!folderPage) node.parent = parent;
            fill(node, parts[parts.length - 1], file.getValue());
            // Folders become pages too: they count against the same limit.
            if (nodes.size() > MAX_PAGES) throw new BadRequestException("WIKI_IMPORT_TOO_MANY");
        }
        // A page whose text is left out (not UTF-8, too large) but that also holds pages, as «x.md» next to «x.md/y.md»,
        // stays as their folder, empty and with its warning: left out, its pages would be saved at the top while the
        // preview shows them under it.
        Set<String> holders = new HashSet<>();
        for (Node n : nodes.values()) if (n.parent != null) holders.add(n.parent);
        for (Node n : nodes.values()) {
            if (!n.skipped || !holders.contains(n.path)) continue;
            n.skipped = false;
            n.folder = true;
            n.title = title(n, pretty(n.path.substring(n.path.lastIndexOf('/') + 1).replaceFirst("(?i)\\.(md|markdown)$", "")));
        }
        List<Node> ordered = new ArrayList<>(nodes.values());
        // Parents first: a page is created after the folder that holds it.
        ordered.sort(Comparator.comparingInt((Node n) -> n.path.split("/").length).thenComparing(n -> n.path));
        // Files left out come last, only for the report.
        ordered.addAll(left);
        return ordered;
    }

    private static void fill(Node node, String fileName, byte[] bytes) {
        node.bytes = bytes.length;
        if (bytes.length > MAX_PAGE_BYTES) {
            node.skipped = !node.folder;
            node.warnings.add("TOO_LARGE");
            return;
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            node.skipped = !node.folder;
            node.warnings.add("NOT_UTF8");
            return;
        }
        if (text.startsWith(BOM)) text = text.substring(1);
        text = text.replace("\r\n", "\n");
        String heading = null;
        String[] lines = text.split("\n", -1);
        int first = 0;
        while (first < lines.length && lines[first].isBlank()) first++;
        if (first < lines.length && lines[first].matches("#\\s+\\S.*")) {
            heading = withoutClosingHashes(lines[first].replaceFirst("^#\\s+", "")).strip();
            text = String.join("\n", Arrays.copyOfRange(lines, first + 1, lines.length)).replaceFirst("^\\n+", "");
        }
        if (heading != null && !blank(heading)) {
            node.warnings.remove("TITLE_TRUNCATED"); // a folder's name gives way to its README's heading
            node.title = title(node, heading);
        }
        else if (!node.folder) node.title = title(node, pretty(fileName.replaceFirst("(?i)\\.(md|markdown)$", "")));
        if (text.isBlank()) node.warnings.add("EMPTY");
        node.content = text;
    }

    /**
     * The title as the wiki will save it: without the blanks and control characters it trims, shortened to what a page
     * accepts (with a warning when it was). Never empty when {@link #blank} said no.
     */
    private static String title(Node node, String title) {
        title = settled(title);
        if (title.length() <= WikiService.MAX_TITLE) return title;
        node.warnings.add("TITLE_TRUNCATED");
        // Never half of a character written as a surrogate pair.
        int end = Character.isHighSurrogate(title.charAt(WikiService.MAX_TITLE - 1)) ? WikiService.MAX_TITLE - 1 : WikiService.MAX_TITLE;
        return settled(title.substring(0, end));
    }

    /**
     * The text as the save's {@code trim().strip()} leaves it, and as it stays if trimmed again: both ends cleared, in
     * one pass, of everything either method removes (control characters and spaces up to U+0020, any other space).
     */
    private static String settled(String text) {
        int start = 0, end = text.length();
        while (start < end && trimmed(text.charAt(start))) start++;
        while (end > start && trimmed(text.charAt(end - 1))) end--;
        return text.substring(start, end);
    }

    private static boolean trimmed(char c) {
        return c <= ' ' || Character.isWhitespace(c);
    }

    /**
     * A heading without its closing «#»s ({@code # Title ##}), read once from the end of the line: a regular expression
     * here would retry from every blank of a long line, and a page of spaces would cost hours.
     */
    static String withoutClosingHashes(String line) {
        int end = line.length();
        while (end > 0 && asciiBlank(line.charAt(end - 1))) end--;
        int hashes = end;
        while (hashes > 0 && line.charAt(hashes - 1) == '#') hashes--;
        if (hashes == end || hashes == 0 || !asciiBlank(line.charAt(hashes - 1))) return line.substring(0, end);
        while (hashes > 0 && asciiBlank(line.charAt(hashes - 1))) hashes--;
        return line.substring(0, hashes);
    }

    /** The blanks a regular expression's {@code \s} matches. */
    private static boolean asciiBlank(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == 0x0B || c == '\f' || c == '\r';
    }

    /** Blank as the wiki sees a title: nothing left once spaces of any kind and control characters are trimmed. */
    private static boolean blank(String text) {
        return settled(text).isEmpty();
    }

    private static Node skipped(String path, int bytes, String code) {
        Node n = new Node(path);
        n.title = path.substring(path.lastIndexOf('/') + 1);
        n.bytes = bytes;
        n.skipped = true;
        n.warnings.add(code);
        return n;
    }

    /** «guida-utente_2» → «Guida utente 2». */
    private static String pretty(String name) {
        String text = name.replace('_', ' ').replace('-', ' ').replaceAll("\\s+", " ").strip();
        if (blank(text)) return name;
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String commonFolder(Set<String> paths) {
        String first = paths.iterator().next();
        int slash = first.indexOf('/');
        if (slash < 0) return "";
        String folder = first.substring(0, slash + 1);
        return paths.stream().allMatch(p -> p.startsWith(folder)) ? folder : "";
    }

    /** Why a path in an archive, or the name of a single file, does not become a page; {@code null} when it does. */
    private static String refusal(String path) {
        List<String> segments = Arrays.asList(path.split("/"));
        if (path.startsWith("/") || path.matches("^[A-Za-z]:.*") || segments.contains("..") || segments.contains(".") || segments.contains("")) {
            return "UNSAFE_PATH";
        }
        if (segments.stream().anyMatch(s -> s.startsWith(".") || s.equals("__MACOSX"))) return "HIDDEN";
        // A name of spaces alone would give a page without a title, which the wiki refuses.
        if (segments.stream().anyMatch(s -> blank(s.replaceFirst("(?i)\\.(md|markdown)$", "")))) return "UNSAFE_PATH";
        if (segments.size() > MAX_DEPTH || path.length() > MAX_PATH) return "TOO_DEEP";
        return null;
    }

    private static void unzip(byte[] data, Map<String, byte[]> files, List<Node> left) {
        long total = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES) throw new BadRequestException("WIKI_IMPORT_TOO_MANY");
                // What is not read is still inflated to reach the next entry: a folder with data, or the tail of a page
                // over the limit, counts like the rest, or a small upload would unpack gigabytes for nothing.
                if (entry.isDirectory()) {
                    if (zip.read() != -1) throw new BadRequestException("WIKI_IMPORT_UNREADABLE");
                    continue;
                }
                String path = entry.getName().replace('\\', '/');
                byte[] bytes = zip.readNBytes(MAX_PAGE_BYTES + 1);
                total += bytes.length;
                if (bytes.length > MAX_PAGE_BYTES) total += drained(zip, MAX_TOTAL_BYTES - total + 1);
                if (total > MAX_TOTAL_BYTES) throw new BadRequestException("WIKI_IMPORT_TOO_LARGE");
                String refused = refusal(path);
                if (refused != null) left.add(skipped(path, bytes.length, refused));
                else files.put(path, bytes);
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new BadRequestException("WIKI_IMPORT_UNREADABLE");
        }
    }

    /** Reads and drops what is left of an entry, at most {@code limit} bytes; returns how many it read. */
    private static long drained(ZipInputStream zip, long limit) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long read = 0;
        for (int n; read < limit && (n = zip.read(buffer, 0, (int) Math.min(buffer.length, limit - read))) != -1; ) read += n;
        return read;
    }
}
