package com.lorenzodm.librepm.bootstrap;

import com.lorenzodm.librepm.service.FullBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ConfigurableBootstrapContext;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringApplicationRunListener;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

public class PendingDbImportRunListener implements SpringApplicationRunListener {

    private static final Logger log = LoggerFactory.getLogger(PendingDbImportRunListener.class);
    private static final String SQLITE_HEADER = "SQLite format 3\u0000";

    public PendingDbImportRunListener(SpringApplication application, String[] args) {
        // richiesto da Spring
    }

    @Override
    public void environmentPrepared(ConfigurableBootstrapContext bootstrapContext, ConfigurableEnvironment environment) {
        String dataPathStr = environment.getProperty("librepm.data.path", "./data");

        Path dataPath = Paths.get(dataPathStr).toAbsolutePath().normalize();
        Path configDir = dataPath.resolve("config");
        Path importDir = configDir.resolve("db-import");
        Path marker = importDir.resolve("pending.marker");
        Path pending = importDir.resolve("pending-librepm.db");
        Path db = dataPath.resolve("librepm.db");

        if (!Files.exists(marker) || !Files.exists(pending)) {
            return;
        }

        try {
            if (!isSqliteFile(pending)) {
                log.warn("⚠️ Pending DB import trovato ma non è SQLite valido. Elimino pending.");
                Files.deleteIfExists(pending);
                Files.deleteIfExists(marker);
                return;
            }

            Files.createDirectories(configDir.resolve("backup"));

            String ts = DateTimeFormatter.ISO_INSTANT.format(Instant.now()).replace(":", "-");
            Path backup = configDir.resolve("backup").resolve("librepm-before-import-" + ts + ".db");

            if (Files.exists(db)) {
                Files.copy(db, backup, StandardCopyOption.REPLACE_EXISTING);
                log.info("🧷 Backup DB creato: {}", backup);
            } else {
                log.info("ℹ️ Nessun DB precedente trovato, import iniziale.");
            }

            // A full backup also brings its attachments. They go first: when they cannot be applied, the current
            // ones are put back and the database is not swapped, so data and attachments never come from two sources.
            Path pendingAssets = importDir.resolve(FullBackupService.PENDING_ASSETS);
            if (Files.isDirectory(pendingAssets)) {
                Path assets = Paths.get(environment.getProperty("librepm.assets.storage-path", dataPath.resolve("assets").toString()))
                        .toAbsolutePath().normalize();
                applyAssets(pendingAssets, assets, configDir.resolve("backup").resolve("assets-before-import-" + ts));
            }

            // The previous database may have left WAL/SHM side files (e.g. after a hard kill on
            // Windows). They belong to the OLD database: keep them with the backup and remove them,
            // otherwise SQLite would replay foreign WAL frames onto the imported file.
            for (String suffix : new String[]{"-wal", "-shm", "-journal"}) {
                Path side = Paths.get(db + suffix);
                if (Files.exists(side)) {
                    Files.move(side, Paths.get(backup + suffix), StandardCopyOption.REPLACE_EXISTING);
                }
            }

            safeMove(pending, db);

            Files.deleteIfExists(marker);

            log.info("✅ Import DB applicato all'avvio: {}", db);

        } catch (Exception e) {
            log.error("❌ Errore applicazione import DB all'avvio: {}", e.getMessage(), e);
        }
    }

    /** The current attachments are set aside, then those of the backup take their place; on failure the current ones return. */
    private static void applyAssets(Path pendingAssets, Path assets, Path setAside) throws IOException {
        boolean current = Files.exists(assets);
        if (current) {
            try {
                FullBackupService.moveTree(assets, setAside);
            } catch (IOException | RuntimeException e) {
                // Copied aside but only partly removed: the copy fills the gaps, and the attachments stay as they were.
                if (Files.exists(setAside)) {
                    FullBackupService.copyMissing(setAside, assets);
                    FullBackupService.deleteTree(setAside);
                }
                throw e;
            }
            log.info("Attachments set aside: {}", setAside);
        }
        try {
            Files.createDirectories(assets.getParent());
            FullBackupService.moveTree(pendingAssets, assets);
        } catch (IOException | RuntimeException e) {
            FullBackupService.deleteTree(assets);
            // Never mix the backup's files with the previous ones: if the folder did not empty, they stay set aside.
            if (current && Files.exists(assets)) log.error("Attachments folder {} not emptied: the previous attachments are in {}", assets, setAside);
            else if (current) FullBackupService.moveTree(setAside, assets);
            throw e;
        }
        log.info("Attachments of the backup applied: {}", assets);
    }

    private static void safeMove(Path src, Path dst) throws IOException {
        Files.createDirectories(dst.getParent());
        try {
            Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static boolean isSqliteFile(Path path) {
        try (InputStream is = Files.newInputStream(path, StandardOpenOption.READ)) {
            byte[] header = new byte[SQLITE_HEADER.length()];
            int read = is.read(header);
            if (read != SQLITE_HEADER.length()) return false;
            return SQLITE_HEADER.equals(new String(header));
        } catch (IOException e) {
            return false;
        }
    }
}
