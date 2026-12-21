package com.lorenzodm.librepm.service.suite.lan;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.SecretStore;
import com.lorenzodm.librepm.service.suite.SuiteException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.boot.web.embedded.tomcat.TomcatWebServer;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * The suite on the local network, for this installation: off until a profile of this computer turns it on, after
 * reading the warning. Its settings and its certificate live in the data folder, never in the database (a shared
 * MariaDB serves several computers): {@code suite-lan.json} and the PKCS12 {@code suite-lan.p12}, whose password is
 * sealed with the installation key. The certificate is never exported; "Regenerate" is its only renewal and ends the
 * pairings made on the local network.
 */
@Service
public class SuiteLan implements ApplicationListener<WebServerInitializedEvent> {

    public static final int DEFAULT_PORT = 47812;
    static final Duration EXPIRY_WARNING = Duration.ofDays(30);
    private static final String SETTINGS = "suite-lan.json";
    private static final String KEYSTORE = "suite-lan.p12";
    private static final Logger log = LoggerFactory.getLogger(SuiteLan.class);

    private final Path folder;
    private final SecretStore secrets;
    private final LanConnector connector;
    private final LanAddresses addresses;
    private final SuitePeerRepository peers;
    private final ObjectMapper json;
    private String error;

    public SuiteLan(@Value("${librepm.data.path:./data}") String dataPath, SecretStore secrets, LanConnector connector,
                    LanAddresses addresses, SuitePeerRepository peers, ObjectMapper json) {
        this.folder = Path.of(dataPath);
        this.secrets = secrets;
        this.connector = connector;
        this.addresses = addresses;
        this.peers = peers;
        this.json = json;
    }

    /** When the app's web server is up, the connector starts again if the switch was left on. */
    @Override
    public synchronized void onApplicationEvent(WebServerInitializedEvent event) {
        if (event.getApplicationContext().getServerNamespace() != null || !(event.getWebServer() instanceof TomcatWebServer web)) return;
        connector.attach(web.getTomcat());
        ObjectNode settings = settings();
        if (!settings.path("enabledBy").asText("").isEmpty()) {
            try {
                listen(settings);
            } catch (SuiteException e) {
                error = e.code();
                log.warn("[Suite] The local network stays off: {}", e.getMessage());
            }
        }
    }

    public boolean listening() {
        return connector.localPort() > 0;
    }

    /** The address the other app calls on the local network, or null while LibrePM does not listen there. */
    public synchronized String baseUrl() {
        if (!listening()) return null;
        return "https://" + LanAddresses.host(settings().path("address").asText()) + ":" + connector.localPort() + LanAddresses.SUITE_PATH;
    }

    /** SHA-256 of this installation's certificate, or null before the first one is made. */
    public synchronized String fingerprint() {
        X509Certificate certificate = certificate();
        return certificate == null ? null : SelfSignedCertificate.fingerprint(certificate);
    }

    public synchronized Map<String, Object> view() {
        ObjectNode settings = settings();
        Map<String, Object> out = new LinkedHashMap<>();
        String enabledBy = settings.path("enabledBy").asText("");
        out.put("enabled", !enabledBy.isEmpty());
        out.put("listening", listening());
        out.put("enabledBy", enabledBy.isEmpty() ? null : enabledBy);
        out.put("address", settings.path("address").asText(null));
        out.put("port", settings.path("port").asInt(DEFAULT_PORT));
        out.put("candidates", addresses.candidates());
        out.put("baseUrl", baseUrl());
        X509Certificate certificate = certificate();
        out.put("fingerprint", certificate == null ? null : SelfSignedCertificate.grouped(SelfSignedCertificate.fingerprint(certificate)));
        out.put("expiresAt", certificate == null ? null : certificate.getNotAfter().toInstant().toString());
        out.put("expiresSoon", certificate != null && certificate.getNotAfter().toInstant().isBefore(Instant.now().plus(EXPIRY_WARNING)));
        out.put("error", error);
        return out;
    }

    /**
     * Turns the local network on at {@code address}:{@code port} (the warning read: {@code acknowledged}) or off. The
     * first time it makes the certificate.
     */
    public synchronized Map<String, Object> set(String actor, boolean on, String address, Integer port, boolean acknowledged) {
        ObjectNode settings = settings();
        if (!on) {
            connector.stop();
            settings.put("enabledBy", "");
            error = null;
            save(settings);
            return view();
        }
        if (!acknowledged) throw new SuiteException(400, "SUITE_LAN_WARNING", "Read and accept the warning before turning on the local network");
        int chosen = port == null ? DEFAULT_PORT : port;
        if (chosen < 1024 || chosen > 65535) throw new SuiteException(400, "SUITE_LAN_PORT", "Choose a port between 1024 and 65535");
        if (address == null || !addresses.candidates().contains(address)) {
            throw new SuiteException(400, "SUITE_ADDRESS", "Choose one of this computer's addresses on the local network");
        }
        requireSecrets();
        settings.put("address", address);
        settings.put("port", chosen);
        if (certificate() == null) {
            issue(settings);
            save(settings);
        }
        listen(settings);
        settings.put("enabledBy", actor);
        settings.put("enabledAt", Instant.now().toString());
        error = null;
        save(settings);
        return view();
    }

    /** A new certificate: the pairings on the local network end, as the other app no longer recognises this one. */
    public synchronized Map<String, Object> regenerate() {
        requireSecrets();
        ObjectNode settings = settings();
        String previous = fingerprint();
        issue(settings);
        save(settings);
        Instant now = Instant.now();
        // The pairings made with the certificate just replaced; those made before the certificate was recorded on the
        // pairing count as this computer's, as nothing tells them apart.
        for (SuitePeer peer : peers.findByCertFingerprintIsNotNullAndRevokedAtIsNull()) {
            String made = peer.getLocalCertFingerprint();
            if (made != null && !made.equals(previous)) continue;
            peer.setRevokedAt(now);
            peers.save(peer);
        }
        if (listening()) listen(settings);
        return view();
    }

    private void listen(ObjectNode settings) {
        String address = settings.path("address").asText("");
        if (!addresses.candidates().contains(address)) {
            throw new SuiteException(409, "SUITE_ADDRESS", "This computer no longer has the address " + address + " on the local network");
        }
        String password = secrets.open(settings.path("keystore").asText(null));
        KeyStore keys = keyStore(password);
        if (keys == null) throw new SuiteException(409, "SUITE_SECRET_STORE", "The certificate cannot be opened with this installation's key");
        connector.start(address, settings.path("port").asInt(DEFAULT_PORT), keys, password);
    }

    private void issue(ObjectNode settings) {
        String installation = settings.path("installationId").asText("");
        if (installation.isEmpty()) {
            installation = UUID.randomUUID().toString();
            settings.put("installationId", installation);
        }
        SelfSignedCertificate.Issued issued = SelfSignedCertificate.issue("librepm-" + installation, Instant.now());
        byte[] random = new byte[24];
        new SecureRandom().nextBytes(random);
        String password = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        try {
            KeyStore keys = KeyStore.getInstance("PKCS12");
            keys.load(null, null);
            keys.setKeyEntry(LanConnector.ALIAS, issued.key(), password.toCharArray(), new Certificate[]{issued.certificate()});
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            keys.store(out, password.toCharArray());
            write(KEYSTORE, out.toByteArray());
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("The certificate could not be kept", e);
        }
        settings.put("keystore", secrets.seal(password));
    }

    private X509Certificate certificate() {
        KeyStore keys = keyStore(secrets.open(settings().path("keystore").asText(null)));
        try {
            return keys == null ? null : (X509Certificate) keys.getCertificate(LanConnector.ALIAS);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }

    private KeyStore keyStore(String password) {
        Path file = folder.resolve(KEYSTORE);
        if (password == null || !Files.isRegularFile(file)) return null;
        try {
            KeyStore keys = KeyStore.getInstance("PKCS12");
            keys.load(new ByteArrayInputStream(Files.readAllBytes(file)), password.toCharArray());
            return keys;
        } catch (GeneralSecurityException | IOException e) {
            return null;
        }
    }

    private ObjectNode settings() {
        Path file = folder.resolve(SETTINGS);
        try {
            if (Files.isRegularFile(file) && json.readTree(file.toFile()) instanceof ObjectNode node) return node;
        } catch (IOException e) {
            log.warn("[Suite] {} is unreadable: the local network starts from its defaults", SETTINGS);
        }
        return json.createObjectNode();
    }

    private void save(ObjectNode settings) {
        try {
            write(SETTINGS, json.writerWithDefaultPrettyPrinter().writeValueAsBytes(settings));
        } catch (IOException e) {
            throw new IllegalStateException("The local network settings could not be kept", e);
        }
    }

    /** Written beside and moved in place, readable by this user only where the file system allows it. */
    private void write(String name, byte[] bytes) throws IOException {
        Files.createDirectories(folder);
        Path temporary = Files.createTempFile(folder, name, ".tmp");
        try {
            Files.write(temporary, bytes);
            try {
                Files.setPosixFilePermissions(temporary, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException notPosix) {
                // Windows: the data folder is already the user's own.
            }
            Files.move(temporary, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void requireSecrets() {
        if (!secrets.available()) throw new SuiteException(409, "SUITE_SECRET_STORE", "This installation cannot keep secrets yet");
    }
}
