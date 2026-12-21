package com.lorenzodm.librepm.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages the backend's dynamic port, shared with Electron.
 *
 * Features:
 * - Finds a free port in the configured range
 * - Saves the port to a JSON file for Electron to read
 * - Includes timestamp and PID for debugging
 *
 * Generated file: data/config/backend.port (JSON)
 * Format: { "port": 8234, "timestamp": "2025-01-27T...", "pid": 12345 }
 *
 * @author Lorenzo DM
 * @since 1.0.0
 */
@Component
public class PortManager {

    private static final Logger log = LoggerFactory.getLogger(PortManager.class);

    @Value("${librepm.port.config-file}")
    private String portConfigFile;

    @Value("${librepm.port.min:8000}")
    private int minPort;

    @Value("${librepm.port.max:9000}")
    private int maxPort;

    private final ObjectMapper objectMapper;

    public PortManager() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Finds a free port in the configured range.
     *
     * @return the free port found
     * @throws IOException if no port is available
     */
    public int findAvailablePort() throws IOException {
        // Strategy: try port 0 first (the OS picks one), then the configured range
        try (ServerSocket socket = new ServerSocket(0)) {
            int port = socket.getLocalPort();

            if (port >= minPort && port <= maxPort) {
                log.debug("✅ Porta dinamica trovata: {}", port);
                return port;
            }
        } catch (IOException e) {
            log.warn("⚠️ Impossibile usare porta dinamica OS, provo range specifico");
        }

        for (int port = minPort; port <= maxPort; port++) {
            if (isPortAvailable(port)) {
                log.debug("✅ Porta disponibile trovata: {}", port);
                return port;
            }
        }

        throw new IOException("❌ Nessuna porta disponibile nel range " + minPort + "-" + maxPort);
    }

    private boolean isPortAvailable(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            socket.setReuseAddress(true);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Writes the port to a JSON file that Electron reads.
     *
     * @param port port to save
     * @throws IOException if the file cannot be written
     */
    public void savePortToFile(int port) throws IOException {
        Path configPath = Paths.get(portConfigFile);

        Files.createDirectories(configPath.getParent());

        Map<String, Object> config = new HashMap<>();
        config.put("port", port);
        config.put("timestamp", Instant.now().toString());
        config.put("pid", ProcessHandle.current().pid());
        config.put("status", "running");

        objectMapper.writeValue(configPath.toFile(), config);

        log.info("✅ Configurazione porta salvata: {}", configPath.toAbsolutePath());
        log.debug("📄 Contenuto: {}", config);
    }

    /**
     * Reads the port from the config file.
     * Useful for testing or diagnostics.
     *
     * @return the saved port, or -1 if the file does not exist
     */
    public int readPortFromFile() {
        try {
            Path configPath = Paths.get(portConfigFile);

            if (!Files.exists(configPath)) {
                log.warn("⚠️ File config porta non esiste: {}", configPath);
                return -1;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> config = objectMapper.readValue(configPath.toFile(), Map.class);

            return (int) config.getOrDefault("port", -1);

        } catch (Exception e) {
            log.error("❌ Errore lettura file porta", e);
            return -1;
        }
    }

    /**
     * Removes the port file at a graceful stop, so programs that read it (the MCP server, scripts of the local API)
     * do not send a token to a port this backend no longer holds. Only the file this process wrote: another start may
     * already have replaced it.
     */
    public void cleanupPortFile() {
        Path configPath = Paths.get(portConfigFile);
        try {
            if (!Files.exists(configPath)) return;
            Object pid = objectMapper.readValue(configPath.toFile(), Map.class).get("pid");
            if (pid instanceof Number n && n.longValue() == ProcessHandle.current().pid()) {
                Files.deleteIfExists(configPath);
                log.info("Port file removed at shutdown");
            }
        } catch (Exception e) {
            log.warn("Could not remove the port file: {}", e.getMessage());
        }
    }
}
