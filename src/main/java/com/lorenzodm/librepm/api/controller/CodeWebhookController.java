package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.core.entity.CodeRepository;
import com.lorenzodm.librepm.service.CodeProviderClient;
import com.lorenzodm.librepm.service.CodeRepositoryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Inbound webhooks of GitHub and GitLab, one address per repository, only while its webhook switch is on. Nothing
 * unsigned is read: GitHub must sign the body ({@code X-Hub-Signature-256}, HMAC-SHA256 with the secret), GitLab must
 * send the secret ({@code X-Gitlab-Token}); both are compared in constant time. The raw body is read with a cap of
 * 1 MB before anything else (413 beyond it), so an anonymous caller cannot fill the memory. Wrong or missing
 * signature: 401, before the body is parsed. An unknown or switched-off address: 404. GitHub may send the event as
 * JSON or, its default, as the form field {@code payload}; the signature covers the raw body either way.
 */
@RestController
@RequestMapping("/api/webhooks")
public class CodeWebhookController {

    private static final int MAX_BODY = 1024 * 1024;

    private final CodeRepositoryService service;
    private final ObjectMapper json;

    public CodeWebhookController(CodeRepositoryService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @PostMapping("/github/{repositoryId}")
    public ResponseEntity<Map<String, Object>> github(@PathVariable String repositoryId,
                                                      @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
                                                      @RequestHeader(value = "X-GitHub-Event", required = false) String event,
                                                      HttpServletRequest request) throws IOException {
        byte[] payload = body(request);
        if (payload == null) return ResponseEntity.status(413).build();
        Optional<String> secret = service.webhookSecret(CodeRepository.Kind.GITHUB, repositoryId);
        if (secret.isEmpty()) return ResponseEntity.notFound().build();
        if (signature == null || !signature.startsWith("sha256=") || !same(hmac(secret.get(), payload), signature.substring(7).toLowerCase(Locale.ROOT)))
            return ResponseEntity.status(401).build();
        if (!"pull_request".equals(event)) return ResponseEntity.accepted().body(Map.of("handled", false));
        JsonNode root = parse(form(request) ? formPayload(payload) : payload);
        if (root == null || !root.path("pull_request").isObject()) return ResponseEntity.badRequest().build();
        int linked = service.ingestWebhook(repositoryId, CodeProviderClient.github(root.path("pull_request")));
        return ResponseEntity.ok(Map.of("handled", true, "links", linked));
    }

    @PostMapping("/gitlab/{repositoryId}")
    public ResponseEntity<Map<String, Object>> gitlab(@PathVariable String repositoryId,
                                                      @RequestHeader(value = "X-Gitlab-Token", required = false) String token,
                                                      @RequestHeader(value = "X-Gitlab-Event", required = false) String event,
                                                      HttpServletRequest request) throws IOException {
        byte[] payload = body(request);
        if (payload == null) return ResponseEntity.status(413).build();
        Optional<String> secret = service.webhookSecret(CodeRepository.Kind.GITLAB, repositoryId);
        if (secret.isEmpty()) return ResponseEntity.notFound().build();
        if (token == null || !same(secret.get(), token)) return ResponseEntity.status(401).build();
        if (!"Merge Request Hook".equals(event)) return ResponseEntity.accepted().body(Map.of("handled", false));
        JsonNode root = parse(payload);
        if (root == null || !root.path("object_attributes").isObject()) return ResponseEntity.badRequest().build();
        JsonNode mr = root.path("object_attributes");
        int linked = service.ingestWebhook(repositoryId, CodeProviderClient.gitlab(mr, root.path("user"), mr.path("url")));
        return ResponseEntity.ok(Map.of("handled", true, "links", linked));
    }

    /** The raw body, or null when it is (or announces to be) larger than the cap; never more than the cap is read. */
    private static byte[] body(HttpServletRequest request) throws IOException {
        if (request.getContentLengthLong() > MAX_BODY) return null;
        try (InputStream in = request.getInputStream()) {
            byte[] bytes = in.readNBytes(MAX_BODY + 1);
            return bytes.length > MAX_BODY ? null : bytes;
        }
    }

    private static boolean form(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("application/x-www-form-urlencoded");
    }

    /** The {@code payload} field of a form body, as GitHub sends it by default; empty when there is none. */
    private static byte[] formPayload(byte[] body) {
        for (String field : new String(body, StandardCharsets.US_ASCII).split("&")) {
            int eq = field.indexOf('=');
            if (eq > 0 && "payload".equals(field.substring(0, eq))) {
                try {
                    return URLDecoder.decode(field.substring(eq + 1), StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    return new byte[0];
                }
            }
        }
        return new byte[0];
    }

    private JsonNode parse(byte[] payload) {
        try {
            return json.readTree(payload);
        } catch (IOException e) {
            return null;
        }
    }

    private static String hmac(String secret, byte[] payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC unavailable", e);
        }
    }

    private static boolean same(String expected, String given) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
