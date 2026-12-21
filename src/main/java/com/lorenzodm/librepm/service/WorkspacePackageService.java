package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.core.entity.ImportExportJob;
import com.lorenzodm.librepm.repository.ImportExportJobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The workspace as a package: a ZIP with {@code workspace.json} (the JSON export) and {@code manifest.json} (format,
 * version of the app, counts and the SHA-256 of every file). Importing checks the manifest, the files and their
 * checksums before writing anything, then imports and compares what was saved with the file: every difference is
 * kept as a case of the guided recovery. A JSON import goes through the same comparison.
 */
@Service
public class WorkspacePackageService {

    public static final String FORMAT = "librepm-workspace-package";
    public static final int FORMAT_VERSION = 1;
    static final String WORKSPACE = "workspace.json";
    static final String MANIFEST = "manifest.json";
    /** Decompressed, all files together: a small ZIP must not fill the memory. */
    private static final long MAX_BYTES = 64L * 1024 * 1024;
    private static final int MAX_ENTRIES = 16;

    public record ImportResult(WorkspaceTransferService.ImportSummary summary, String batchId, int recoveryCases) { }

    private final WorkspaceTransferService workspace;
    private final ImportRecoveryService recovery;
    private final IdempotentOperationService idempotency;
    private final ImportExportJobRepository jobs;
    private final ObjectMapper json;

    @Autowired(required = false)
    private BuildProperties build;

    public WorkspacePackageService(WorkspaceTransferService workspace, ImportRecoveryService recovery,
                                   IdempotentOperationService idempotency, ImportExportJobRepository jobs, ObjectMapper json) {
        this.workspace = workspace;
        this.recovery = recovery;
        this.idempotency = idempotency;
        this.jobs = jobs;
        this.json = json;
    }

    /** The package of the person's workspace. */
    @Transactional(readOnly = true)
    public byte[] export(String userId) {
        Map<String, Object> doc = workspace.export(userId);
        try {
            byte[] content = json.writerWithDefaultPrettyPrinter().writeValueAsBytes(doc);
            Map<String, Object> manifest = new LinkedHashMap<>();
            manifest.put("format", FORMAT);
            manifest.put("formatVersion", FORMAT_VERSION);
            manifest.put("appVersion", build != null ? build.getVersion() : "dev");
            manifest.put("createdAt", Instant.now().toString());
            manifest.put("counts", doc.get("summary"));
            manifest.put("files", List.of(Map.of("name", WORKSPACE, "bytes", content.length, "sha256", IdempotentOperationService.digest(content))));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(out)) {
                zip.putNextEntry(new ZipEntry(MANIFEST));
                zip.write(json.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
                zip.closeEntry();
                zip.putNextEntry(new ZipEntry(WORKSPACE));
                zip.write(content);
                zip.closeEntry();
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Checks the package whole, then imports it; nothing is written when a check fails. The same key with the same
     * package returns the first result, so a repeated request never imports twice.
     */
    @Transactional
    public ImportResult importPackage(String userId, byte[] data, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new BadRequestException("Idempotency-Key obbligatoria");
        ImportExportJob job = idempotency.execute(userId, "WORKSPACE_PACKAGE_IMPORT", userId, idempotencyKey,
                IdempotentOperationService.digest(data), () -> create(userId, data),
                id -> jobs.findById(id).orElseThrow(), ImportExportJob::getId);
        try {
            return json.readValue(job.getResultPayload(), ImportResult.class);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private ImportExportJob create(String userId, byte[] data) {
        ImportResult result = importDocument(userId, checked(data));
        ImportExportJob job = new ImportExportJob();
        job.setUserId(userId);
        job.setJobType(ImportExportJob.JobType.IMPORT_WORKSPACE_PACKAGE);
        job.setStatus(ImportExportJob.JobStatus.COMPLETED);
        job.setRecordCount(result.summary().projects() + result.summary().tasks());
        job.setCompletedAt(Instant.now());
        try {
            job.setResultPayload(json.writeValueAsString(result));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return jobs.save(job);
    }

    /** The workspace document of a package whose manifest, files and checksums all match. */
    private JsonNode checked(byte[] data) {
        Map<String, byte[]> files = unzip(data);
        byte[] manifestBytes = files.get(MANIFEST);
        if (manifestBytes == null) throw new BadRequestException("PACKAGE_NO_MANIFEST");
        JsonNode manifest = parse(manifestBytes);
        if (!FORMAT.equals(manifest.path("format").asText())) throw new BadRequestException("PACKAGE_FORMAT");
        if (manifest.path("formatVersion").asInt(0) > FORMAT_VERSION) throw new BadRequestException("PACKAGE_NEWER");
        // Each listed file is hashed once: a manifest that names a file twice, or lists more files than a package
        // may hold, would make a small upload hash the same megabytes over and over.
        if (manifest.path("files").size() > MAX_ENTRIES) throw new BadRequestException("PACKAGE_UNREADABLE");
        Set<String> listed = new HashSet<>();
        for (JsonNode file : manifest.path("files")) {
            String name = file.path("name").asText();
            if (!listed.add(name)) throw new BadRequestException("PACKAGE_UNREADABLE");
            byte[] content = files.get(name);
            if (content == null) throw new BadRequestException("PACKAGE_MISSING_FILE");
            if (content.length != file.path("bytes").asLong(-1)
                    || !IdempotentOperationService.digest(content).equalsIgnoreCase(file.path("sha256").asText())) {
                throw new BadRequestException("PACKAGE_CHECKSUM");
            }
        }
        for (String name : files.keySet()) {
            if (!MANIFEST.equals(name) && !listed.contains(name)) throw new BadRequestException("PACKAGE_EXTRA_FILE");
        }
        if (!listed.contains(WORKSPACE)) throw new BadRequestException("PACKAGE_MISSING_FILE");
        JsonNode doc = parse(files.get(WORKSPACE));
        JsonNode counts = manifest.path("counts");
        if (counts.isObject() && (counts.path("projects").asInt(-1) != doc.path("projects").size()
                || counts.path("tasks").asInt(-1) != tasks(doc))) {
            throw new BadRequestException("PACKAGE_COUNTS");
        }
        return doc;
    }

    /** Imports a workspace document and compares what was saved with it. */
    @Transactional
    public ImportResult importDocument(String userId, JsonNode doc) {
        List<WorkspaceTransferService.Placed> placed = new ArrayList<>();
        WorkspaceTransferService.ImportSummary summary = workspace.importWorkspace(userId, doc, placed::add);
        String batchId = UUID.randomUUID().toString();
        return new ImportResult(summary, batchId, recovery.verify(userId, batchId, placed));
    }

    private static int tasks(JsonNode doc) {
        int count = 0;
        for (JsonNode project : doc.path("projects")) count += project.path("tasks").size();
        return count;
    }

    private JsonNode parse(byte[] bytes) {
        JsonNode node;
        try {
            node = json.readTree(bytes);
        } catch (IOException e) {
            throw new BadRequestException("PACKAGE_UNREADABLE");
        }
        if (node == null || !node.isObject()) throw new BadRequestException("PACKAGE_UNREADABLE");
        return node;
    }

    private static Map<String, byte[]> unzip(byte[] data) {
        if (data == null || data.length < 4 || data[0] != 'P' || data[1] != 'K') throw new BadRequestException("PACKAGE_UNREADABLE");
        Map<String, byte[]> files = new HashMap<>();
        long total = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                // A folder is never read, but its data would still be inflated to reach the next entry.
                if (entry.isDirectory()) {
                    if (zip.read() != -1) throw new BadRequestException("PACKAGE_UNREADABLE");
                    continue;
                }
                if (files.size() >= MAX_ENTRIES) throw new BadRequestException("PACKAGE_EXTRA_FILE");
                byte[] bytes = zip.readNBytes((int) (MAX_BYTES - total) + 1);
                total += bytes.length;
                if (total > MAX_BYTES) throw new BadRequestException("PACKAGE_TOO_LARGE");
                if (files.put(entry.getName(), bytes) != null) throw new BadRequestException("PACKAGE_UNREADABLE");
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new BadRequestException("PACKAGE_UNREADABLE");
        }
        return files;
    }
}
