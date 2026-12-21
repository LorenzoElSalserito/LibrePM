package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.config.LibrePMAssetsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The full backup of this computer's data: a ZIP with {@code manifest.json} first (format, versions and the size and
 * SHA-256 of every file), the database ({@code db/librepm.db}, a consistent snapshot) and the attachments
 * ({@code assets/...}). Restoring checks every file against the manifest while it is unpacked to a staging folder,
 * and refuses the whole backup at the first difference, before anything of the current data is touched; the verified
 * database and attachments replace the current ones at the next start, which first sets the current ones aside
 * (see {@code PendingDbImportRunListener}). Only for the local SQLite database, like the database import.
 */
@Service
public class FullBackupService {

    private static final Logger log = LoggerFactory.getLogger(FullBackupService.class);

    public static final String FORMAT = "librepm-full-backup";
    public static final int FORMAT_VERSION = 1;
    static final String MANIFEST = "manifest.json";
    static final String DATABASE = "db/librepm.db";
    static final String ASSETS = "assets/";
    /** The staged attachments, next to the staged database. */
    public static final String PENDING_ASSETS = "pending-assets";
    private static final int MANIFEST_MAX_BYTES = 32 * 1024 * 1024;
    private static final int MAX_FILES = 200_000;
    /** Room left free on the disk after unpacking, so a restore never fills it. */
    private static final long SPARE_BYTES = 256L * 1024 * 1024;
    private static final Pattern SAFE_NAME = Pattern.compile("[^\\\\:*?\"<>|\\x00-\\x1f]{1,1024}");

    public record Exported(Path path, String downloadName, int files) { }

    public record Restored(int files, long bytes, boolean includesAssets) { }

    private final DatabaseTransferService database;
    private final LibrePMAssetsProperties assets;
    private final ObjectMapper json;

    @Autowired(required = false)
    private BuildProperties build;

    public FullBackupService(DatabaseTransferService database, LibrePMAssetsProperties assets, ObjectMapper json) {
        this.database = database;
        this.assets = assets;
        this.json = json;
    }

    /** Writes the backup to the exports folder: the database always, the attachments when asked. */
    public Exported export(boolean includeAssets) {
        database.requireFileTransferSupported();
        DatabaseTransferService.ExportedFile snapshot = database.exportDbSnapshot();
        Map<String, Path> sources = new LinkedHashMap<>();
        sources.put(DATABASE, snapshot.path());
        Path assetsDir = assetsDir();
        if (includeAssets && Files.isDirectory(assetsDir)) {
            try (Stream<Path> files = Files.walk(assetsDir)) {
                files.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).sorted()
                        .forEach(p -> sources.put(ASSETS + assetsDir.relativize(p).toString().replace('\\', '/'), p));
            } catch (IOException e) {
                deleteQuietly(snapshot.path());
                throw new UncheckedIOException("The attachments cannot be read", e);
            }
            // A name the restore would refuse makes a backup that can never come back: refuse it now.
            if (!sources.keySet().stream().allMatch(FullBackupService::allowed)) {
                deleteQuietly(snapshot.path());
                throw new ConflictException("BACKUP_ASSET_NAME");
            }
        }
        List<Map<String, Object>> listed = new ArrayList<>();
        for (Map.Entry<String, Path> source : sources.entrySet()) {
            listed.add(Map.of("name", source.getKey(), "bytes", size(source.getValue()), "sha256", sha256(source.getValue())));
        }
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("format", FORMAT);
        manifest.put("formatVersion", FORMAT_VERSION);
        manifest.put("appVersion", build != null ? build.getVersion() : "dev");
        manifest.put("createdAt", Instant.now().toString());
        manifest.put("includesAssets", includeAssets);
        manifest.put("files", listed);

        String ts = DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(":", "-");
        // Named like the database snapshots, so the same pruning of the exports folder covers a zip left behind.
        Path zip = snapshot.path().resolveSibling("librepm-export-" + ts + "-backup.zip");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            out.putNextEntry(new ZipEntry(MANIFEST));
            out.write(json.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
            out.closeEntry();
            for (Map.Entry<String, Path> source : sources.entrySet()) {
                out.putNextEntry(new ZipEntry(source.getKey()));
                Files.copy(source.getValue(), out);
                out.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("The backup cannot be written", e);
        } finally {
            deleteQuietly(snapshot.path());
        }
        return new Exported(zip, "LibrePM-backup-" + ts + ".zip", listed.size());
    }

    /** The backup for the download: the copy in the exports folder goes away once the download stream closes. */
    public InputStream download(Path zip) {
        try {
            return Files.newInputStream(zip, StandardOpenOption.READ, StandardOpenOption.DELETE_ON_CLOSE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Checks the backup whole while unpacking it to a staging folder; on success stages the database and the
     * attachments for the next start. Nothing of the current data changes before then, and nothing at all when a
     * check fails: the error names the first difference. One restore at a time, so two never mix their files.
     */
    public synchronized Restored restore(InputStream in) {
        database.requireFileTransferSupported();
        Path importDir = database.getPendingImportDir();
        Path staging = importDir.resolve("restore-" + UUID.randomUUID());
        try {
            Files.createDirectories(staging);
            Restored restored = unpack(in, staging);
            String problem = database.validateLibrePmDatabase(staging.resolve(DATABASE));
            if (problem != null) throw new BadRequestException("BACKUP_DATABASE");
            stage(staging, importDir, restored.includesAssets());
            log.info("Full backup verified and staged: {} files, {} bytes", restored.files(), restored.bytes());
            return restored;
        } catch (IOException e) {
            throw new BadRequestException("BACKUP_UNREADABLE");
        } finally {
            deleteTree(staging);
        }
    }

    private Restored unpack(InputStream in, Path staging) throws IOException {
        Map<String, JsonNode> listed = new HashMap<>();
        long expected = 0;
        int seen = 0;
        long written = 0;
        boolean includesAssets;
        try (ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry first = zip.getNextEntry();
            if (first == null || !MANIFEST.equals(first.getName())) throw new BadRequestException("BACKUP_NO_MANIFEST");
            byte[] manifestBytes = zip.readNBytes(MANIFEST_MAX_BYTES + 1);
            if (manifestBytes.length > MANIFEST_MAX_BYTES) throw new BadRequestException("BACKUP_UNREADABLE");
            JsonNode manifest = parse(manifestBytes);
            if (!FORMAT.equals(manifest.path("format").asText())) throw new BadRequestException("BACKUP_FORMAT");
            if (manifest.path("formatVersion").asInt(0) > FORMAT_VERSION) throw new BadRequestException("BACKUP_NEWER");
            includesAssets = manifest.path("includesAssets").asBoolean(false);
            JsonNode files = manifest.path("files");
            if (!files.isArray() || files.size() > MAX_FILES) throw new BadRequestException("BACKUP_UNREADABLE");
            for (JsonNode file : files) {
                String name = file.path("name").asText("");
                long bytes = file.path("bytes").asLong(-1);
                if (!allowed(name) || bytes < 0 || !file.path("sha256").asText("").matches("[0-9a-fA-F]{64}")
                        || listed.put(name, file) != null) {
                    throw new BadRequestException("BACKUP_UNREADABLE");
                }
                if (!includesAssets && name.startsWith(ASSETS)) throw new BadRequestException("BACKUP_UNREADABLE");
                if (bytes > Long.MAX_VALUE - expected) throw new BadRequestException("BACKUP_UNREADABLE");
                expected += bytes;
            }
            if (!listed.containsKey(DATABASE)) throw new BadRequestException("BACKUP_MISSING_FILE");
            if (expected > Files.getFileStore(staging).getUsableSpace() - SPARE_BYTES) throw new ConflictException("BACKUP_NO_SPACE");

            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                // A folder is never written, but its data would still be inflated to reach the next entry.
                if (entry.isDirectory()) {
                    if (zip.read() != -1) throw new BadRequestException("BACKUP_UNREADABLE");
                    continue;
                }
                JsonNode file = listed.remove(entry.getName());
                if (file == null) throw new BadRequestException("BACKUP_EXTRA_FILE");
                Path target = staging.resolve(entry.getName()).normalize();
                if (!target.startsWith(staging)) throw new BadRequestException("BACKUP_UNREADABLE");
                long bytes = file.path("bytes").asLong();
                written += copyChecked(zip, target, bytes, file.path("sha256").asText());
                seen++;
            }
        }
        if (!listed.isEmpty()) throw new BadRequestException("BACKUP_MISSING_FILE");
        return new Restored(seen, written, includesAssets);
    }

    /** Copies at most the listed size plus one byte, so a file larger than its manifest entry stops at once. */
    private static long copyChecked(InputStream in, Path target, long bytes, String sha256) throws IOException {
        Files.createDirectories(target.getParent());
        MessageDigest digest = digest();
        long copied = 0;
        try (OutputStream out = new DigestOutputStream(Files.newOutputStream(target, StandardOpenOption.CREATE_NEW), digest)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer, 0, (int) Math.min(buffer.length, bytes - copied + 1))) > 0) {
                copied += read;
                if (copied > bytes) throw new BadRequestException("BACKUP_CHECKSUM");
                out.write(buffer, 0, read);
            }
        }
        if (copied != bytes || !HexFormat.of().formatHex(digest.digest()).equalsIgnoreCase(sha256)) {
            throw new BadRequestException("BACKUP_CHECKSUM");
        }
        return copied;
    }

    /**
     * The verified files take the place of the staged import of the next start. A backup without attachments leaves
     * the current ones as they are, like the database import; one with attachments replaces them all, even with none.
     */
    private void stage(Path staging, Path importDir, boolean includesAssets) throws IOException {
        Path pendingAssets = importDir.resolve(PENDING_ASSETS);
        deleteTree(pendingAssets);
        Path unpackedAssets = staging.resolve(ASSETS);
        if (includesAssets && Files.isDirectory(unpackedAssets)) {
            Files.move(unpackedAssets, pendingAssets);
        } else if (includesAssets) {
            Files.createDirectories(pendingAssets);
        }
        Files.move(staging.resolve(DATABASE), database.getPendingDbFile(), StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(database.getPendingMarkerFile(), "PENDING");
        database.checkpointLiveDatabase();
    }

    static boolean allowed(String name) {
        if (!SAFE_NAME.matcher(name).matches() || name.startsWith("/") || name.endsWith("/")) return false;
        for (String part : name.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return name.equals(DATABASE) || (name.startsWith(ASSETS) && name.length() > ASSETS.length());
    }

    private JsonNode parse(byte[] bytes) {
        try {
            JsonNode node = json.readTree(bytes);
            if (node != null && node.isObject()) return node;
        } catch (IOException e) {
            // refused below
        }
        throw new BadRequestException("BACKUP_UNREADABLE");
    }

    private Path assetsDir() {
        return Paths.get(assets.getStoragePath()).toAbsolutePath().normalize();
    }

    private static long size(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String sha256(Path file) {
        MessageDigest digest = digest();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            for (int read; (read = in.read(buffer)) > 0; ) digest.update(buffer, 0, read);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.debug("Could not delete {}: {}", file, e.getMessage());
        }
    }

    /**
     * Moves a folder: a rename on the same file system, otherwise a copy followed by the removal of the source (a
     * folder with files cannot be renamed across file systems).
     */
    public static void moveTree(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
            return;
        } catch (IOException e) {
            log.debug("Folder {} not renamed ({}): copying it", from, e.getMessage());
        }
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.copy(file, to.resolve(from.relativize(file).toString()), StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
        deleteTree(from);
        // A file that could not be removed (one held open, say) leaves the source half emptied: the caller must know.
        if (Files.exists(from, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Copied, but not removed: " + from);
    }

    /** Copies back into {@code to} every file of {@code from} that {@code to} no longer has; files still there are kept. */
    public static void copyMissing(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Path target = to.resolve(from.relativize(file).toString());
                if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) Files.copy(file, target, StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /**
     * Removes a folder. What cannot be removed (a file held open, say) stays with the folders that hold it, and the rest
     * goes all the same: what is left never depends on the order in which the disk lists the files.
     */
    public static void deleteTree(Path root) {
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) return;
        List<IOException> problems = new ArrayList<>();
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                private FileVisitResult delete(Path path) {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        problems.add(e);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    return delete(file);
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException error) {
                    problems.add(error);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException error) {
                    return delete(dir);
                }
            });
        } catch (IOException e) {
            problems.add(e);
        }
        if (!problems.isEmpty()) log.warn("Could not remove {}: {}", root, problems.get(0).toString());
    }
}
