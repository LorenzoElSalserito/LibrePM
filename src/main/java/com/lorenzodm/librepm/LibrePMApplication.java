package com.lorenzodm.librepm;

import com.lorenzodm.librepm.util.PortManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * LibrePM Backend Application
 *
 * Architecture:
 * - Offline-first: runs embedded in Electron
 * - Cloud-ready: same code for a future web service
 * - Dynamic port: finds a free port and saves it to a file for Electron
 * - Cross-platform: data stored in user.home/.librepm
 *
 * Operating modes:
 * - desktop: embedded in Electron, dynamic port, local SQLite
 * - web: standalone server, fixed port, remote MariaDB
 *
 * @author Lorenzo DM
 * @since 0.0.0
 */
@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class LibrePMApplication {

	private static final Logger log = LoggerFactory.getLogger(LibrePMApplication.class);

	public static void main(String[] args) throws Exception {
        if (java.util.Arrays.asList(args).contains("--check-database")) {
            var result = com.lorenzodm.librepm.migration.DatabaseConnectionProbe.inspect(
                    System.getenv("LIBREPM_DB_URL"), System.getenv("LIBREPM_DB_USERNAME"), System.getenv("LIBREPM_DB_PASSWORD"));
            System.out.println("LIBREPM_DATABASE_RESULT=" + new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(result));
            return;
        }
        if (java.util.Arrays.asList(args).contains("--provision-mariadb")) {
            var report = com.lorenzodm.librepm.migration.MariaDbProvisioner.provision();
            log.info("MariaDB provisioned: {} tables, {} rows", report.tables(), report.rows());
            return;
        }
		// 1. Configura Data Path Cross-Platform
		String dataPath = setupDataPath();
		
		// Sets the property for Spring (used in application.yml)
		System.setProperty("librepm.data.path", dataPath);
		
		// Banner custom
		System.setProperty("spring.banner.location", "classpath:banner.txt");

		SpringApplication.run(LibrePMApplication.class, args);
	}

	/**
	 * Computes and prepares the application data folder.
	 * Uses ~/.librepm on Linux/Mac and C:\Users\User\.librepm on Windows.
	 */
	private static String setupDataPath() {
		String userHome = System.getProperty("user.home");
		String appFolderName = ".librepm";
		
		// On Windows AppData could be used, but .librepm in the user home is standard and safe
		String configured = System.getProperty("librepm.data.path");
        if (configured == null || configured.isBlank()) configured = System.getenv("LIBREPM_DATA_PATH");
        String appPath = configured == null || configured.isBlank()
                ? userHome + File.separator + appFolderName : configured;
		
		File appDir = new File(appPath);
		if (!appDir.exists()) {
			boolean created = appDir.mkdirs();
			if (created) {
				System.out.println("Data folder created: " + appPath);
			} else {
				System.err.println("Could not create the data folder: " + appPath);
				// Fall back to the current directory if everything else fails
				return "./data";
			}
		}
		
		return appPath;
	}

	/**
	 * Writes the dynamic port to a file for Electron.
	 */
	@Bean
	ApplicationListener<ApplicationReadyEvent> applicationReadyListener(
			Environment environment,
			PortManager portManager) {

		return event -> {
			try {
				// Leggi porta effettiva assegnata
				String port = environment.getProperty("local.server.port");
				String mode = environment.getProperty("librepm.mode", "desktop");
				String dataPath = environment.getProperty("librepm.data.path");

				log.info("🚀 LibrePM Backend avviato!");
				log.info("📡 Modalità: {}", mode);
				log.info("🔌 Porta: {}", port);
				log.info("💾 Data path: {}", dataPath);

				ensureDirectories(dataPath);

				if ("desktop".equals(mode)) {
					portManager.savePortToFile(Integer.parseInt(port));
					log.info("✅ Porta salvata su file config per Electron");
				}

				log.info("✨ LibrePM Backend pronto!");
				log.info("📚 API disponibili su: http://localhost:{}/api", port);

			} catch (Exception e) {
				log.error("❌ Errore durante inizializzazione", e);
			}
		};
	}

	/** At a graceful stop, the port file of the desktop mode goes with the port it named. */
	@Bean
	ApplicationListener<ContextClosedEvent> portFileCleanup(Environment environment, PortManager portManager) {
		return event -> {
			if ("desktop".equals(environment.getProperty("librepm.mode", "desktop"))) portManager.cleanupPortFile();
		};
	}

	private void ensureDirectories(String dataPath) {
		try {
			Path root = Paths.get(dataPath);
			Path config = root.resolve("config");
			Path assets = root.resolve("assets");
			Path logs = root.resolve("logs");

			Files.createDirectories(config);
			Files.createDirectories(assets);
			Files.createDirectories(logs);

			log.debug("✅ Directory verificate: config, assets, logs");

		} catch (Exception e) {
			log.error("❌ Errore creazione directory", e);
		}
	}
}
