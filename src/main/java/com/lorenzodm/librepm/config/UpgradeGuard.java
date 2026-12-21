package com.lorenzodm.librepm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Runs Flyway behind a safety net: before any pending migration touches an existing database a
 * copy is written to {@code <data>/backups}; if the copy or the migration fails, a startup failure
 * report is written to {@code <data>/config/startup-failure.json} for the desktop recovery screen.
 * Shared suite contract with AssociaGo (upgrade section).
 */
public final class UpgradeGuard {

    private static final Logger log = LoggerFactory.getLogger(UpgradeGuard.class);
    static final String FAILURE_FILE = "startup-failure.json";
    static final String PROGRESS_FILE = "upgrade-in-progress.json";
    static final int KEEP_BACKUPS = 5;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final int MAX_ERROR = 600;

    private final Path dataPath;
    private final ObjectMapper objectMapper;

    public UpgradeGuard(String dataPath, ObjectMapper objectMapper) {
        this.dataPath = Paths.get(dataPath).toAbsolutePath().normalize();
        this.objectMapper = objectMapper;
    }

    public Path failureReport() {
        return dataPath.resolve("config").resolve(FAILURE_FILE);
    }

    public Path backupsDir() {
        return dataPath.resolve("backups");
    }

    public Path progressMarker() {
        return backupsDir().resolve(PROGRESS_FILE);
    }

    /**
     * Backs up when needed, migrates, and records any failure before rethrowing it. Every attempt makes a
     * fresh copy and the report names it, so a restore never brings back data older than the last attempt.
     * The copy made before the first failed attempt is kept apart from pruning until an upgrade succeeds.
     */
    public void upgrade(Flyway flyway) {
        String from = null;
        String target = null;
        Path backup = null;
        String phase = "backup";
        try {
            MigrationInfoService info = flyway.info();
            MigrationInfo current = info.current();
            from = current == null || current.getVersion() == null ? null : current.getVersion().getVersion();
            MigrationInfo[] pending = info.pending();
            target = pending.length == 0 ? from : pending[pending.length - 1].getVersion().getVersion();
            if (from != null && pending.length > 0) {
                Path first = firstCopyOfUnfinishedUpgrade();
                backup = backup(flyway.getConfiguration().getDataSource(), from, first);
                if (first == null) markInProgress(from, backup);
            }
            phase = "migration";
            flyway.migrate();
        } catch (Throwable e) {
            writeFailure(phase, from, target, backup, e);
            if (phase.equals("backup") && e instanceof RuntimeException) {
                throw new IllegalStateException("Pre-upgrade backup failed: upgrade not started", e);
            }
            throw e;
        }
        clearFailure();
    }

    private Path firstCopyOfUnfinishedUpgrade() {
        try {
            if (!Files.isRegularFile(progressMarker())) return null;
            Map<?, ?> marker = objectMapper.readValue(progressMarker().toFile(), Map.class);
            return marker.get("backup") instanceof String path && Files.isRegularFile(Path.of(path)) ? Path.of(path) : null;
        } catch (IOException e) {
            log.warn("Unreadable upgrade marker ignored: {}", e.getMessage());
            return null;
        }
    }

    private void markInProgress(String from, Path backup) {
        Map<String, Object> marker = new LinkedHashMap<>();
        marker.put("fromVersion", from);
        marker.put("backup", backup.toAbsolutePath().toString());
        try {
            writeAtomically(progressMarker(), objectMapper.writeValueAsBytes(marker));
        } catch (IOException e) {
            throw new IllegalStateException("Upgrade marker not written: " + e.getMessage(), e);
        }
    }

    Path backup(DataSource dataSource, String fromVersion) {
        return backup(dataSource, fromVersion, null);
    }

    private Path backup(DataSource dataSource, String fromVersion, Path keep) {
        try {
            Files.createDirectories(backupsDir());
            ownerOnly(backupsDir(), "rwx------");
            try (Connection connection = dataSource.getConnection()) {
                boolean sqlite = connection.getMetaData().getDatabaseProductName().toLowerCase().contains("sqlite");
                // A new, private, empty file: SQLite accepts it as the VACUUM INTO target, and no copy is overwritten.
                Path target = privateNewFile(fromVersion, sqlite ? ".db" : ".zip");
                try {
                    if (sqlite) {
                        try (Statement statement = connection.createStatement()) {
                            statement.execute("VACUUM INTO '" + target.toString().replace("'", "''") + "'");
                        }
                    } else {
                        exportTables(connection, target);
                    }
                    if (Files.size(target) == 0) throw new IllegalStateException("Backup file was not written: " + target);
                } catch (IOException | java.sql.SQLException | RuntimeException e) {
                    Files.deleteIfExists(target);
                    throw e;
                }
                prune(target, keep);
                log.info("Pre-upgrade backup written to {}", target);
                return target;
            }
        } catch (IOException | java.sql.SQLException e) {
            throw new IllegalStateException("Backup could not be written: " + e.getMessage(), e);
        }
    }

    /** Server databases: one JSON-lines entry per table, readable without LibrePM. */
    private void exportTables(Connection connection, Path target) throws IOException, java.sql.SQLException {
        List<String> tables = new ArrayList<>();
        try (ResultSet rs = connection.getMetaData().getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
            while (rs.next()) tables.add(rs.getString("TABLE_NAME"));
        }
        try (OutputStream out = Files.newOutputStream(target); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String table : tables) {
                zip.putNextEntry(new ZipEntry(table + ".jsonl"));
                try (Statement statement = connection.createStatement(ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {
                    // Stream the rows: attachment contents would not fit in memory all at once.
                    statement.setFetchSize(100);
                    try (ResultSet rows = statement.executeQuery("SELECT * FROM `" + table.replace("`", "``") + "`")) {
                        ResultSetMetaData meta = rows.getMetaData();
                        while (rows.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= meta.getColumnCount(); i++) {
                                Object value = rows.getObject(i);
                                row.put(meta.getColumnLabel(i), value instanceof byte[] || value == null || value instanceof Number
                                        || value instanceof Boolean ? value : value.toString());
                            }
                            zip.write(objectMapper.writeValueAsBytes(row));
                            zip.write('\n');
                        }
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private Path privateNewFile(String fromVersion, String extension) throws IOException {
        LocalDateTime when = LocalDateTime.now();
        for (int attempt = 0; ; attempt++) {
            Path target = backupsDir().resolve("pre-migration_v" + fromVersion + "_" + when.plusSeconds(attempt).format(STAMP) + extension);
            try {
                Files.createFile(target);
                ownerOnly(target, "rw-------");
                return target;
            } catch (java.nio.file.FileAlreadyExistsException e) {
                if (attempt > 60) throw e;
            }
        }
    }

    /** The copies hold every record: on POSIX systems only the account running LibrePM may read them. */
    private static void ownerOnly(Path file, String permissions) {
        try {
            Files.setPosixFilePermissions(file, java.nio.file.attribute.PosixFilePermissions.fromString(permissions));
        } catch (UnsupportedOperationException | IOException e) {
            log.debug("Backup permissions left to the system: {}", e.getMessage());
        }
    }

    private void prune(Path newest, Path keep) throws IOException {
        try (var files = Files.list(backupsDir())) {
            files.filter(p -> p.getFileName().toString().startsWith("pre-migration_") && !p.equals(newest)
                            && (keep == null || !p.toAbsolutePath().equals(keep.toAbsolutePath())))
                    .sorted(Comparator.comparing((Path p) -> p.toFile().lastModified())
                            .thenComparing(Path::toString).reversed())
                    .skip(KEEP_BACKUPS - 1)
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException e) {
                            log.warn("Old pre-upgrade backup not removed: {}", p);
                        }
                    });
        }
    }

    void writeFailure(String phase, String from, String target, Path backup, Throwable error) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("schemaVersion", 1);
        report.put("phase", phase);
        report.put("fromVersion", from);
        report.put("targetVersion", target);
        report.put("backup", backup == null ? null : backup.toAbsolutePath().toString());
        report.put("error", describe(error));
        report.put("at", Instant.now().toString());
        try {
            writeAtomically(failureReport(), objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report));
        } catch (IOException e) {
            log.error("Startup failure report not written: {}", e.getMessage());
        }
    }

    private static void writeAtomically(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temporary, content);
        try {
            Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        for (Throwable t = error; t != null && text.length() < MAX_ERROR; t = t.getCause() == t ? null : t.getCause()) {
            if (!text.isEmpty()) text.append(" <- ");
            text.append(t.getClass().getSimpleName());
            if (t.getMessage() != null) text.append(": ").append(t.getMessage().replaceAll("\\s+", " ").trim());
        }
        String line = text.toString();
        return line.length() > MAX_ERROR ? line.substring(0, MAX_ERROR) : line;
    }

    private void clearFailure() {
        try {
            Files.deleteIfExists(progressMarker());
            Files.deleteIfExists(failureReport());
        } catch (IOException e) {
            log.warn("Startup failure report not removed: {}", e.getMessage());
        }
    }
}
