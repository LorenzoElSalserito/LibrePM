package com.lorenzodm.librepm.service.suite;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.SuitePairingCode;
import com.lorenzodm.librepm.core.entity.SuitePairingFailure;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.repository.SuitePairingCodeRepository;
import com.lorenzodm.librepm.repository.SuitePairingFailureRepository;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.SecretStore;
import com.lorenzodm.librepm.service.suite.lan.LanAddresses;
import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.lorenzodm.librepm.service.suite.lan.SuiteLan;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.lorenzodm.librepm.util.Digests.sha256Hex;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Pairing with the other app of the suite, in both directions: LibrePM shows a code and the other app sends it
 * ({@link #accept}), or LibrePM sends the code the other app shows ({@link #pairWith}). Each side keeps the hash of
 * the token it receives and seals the token it sends. One active pairing per app.
 */
@Service
@Transactional
public class SuitePairing {

    public static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    static final Duration FAILURE_WINDOW = Duration.ofMinutes(5);
    static final int FAILURE_LIMIT = 5;
    private static final Pattern APP = Pattern.compile("^[a-z0-9_.]{1,32}$");
    private static final Pattern TOKEN = Pattern.compile("^[A-Za-z0-9_-]{43,256}$");
    private static final Pattern FINGERPRINT = Pattern.compile("^[0-9A-F]{64}$");

    private final SuitePeerRepository peers;
    private final SuitePairingCodeRepository codes;
    private final SuitePairingFailureRepository failures;
    private final SecretStore secrets;
    private final SuiteClient client;
    private final SuiteLan lan;
    private final LanAddresses addresses;
    private final SecureRandom random = new SecureRandom();

    public SuitePairing(SuitePeerRepository peers, SuitePairingCodeRepository codes, SuitePairingFailureRepository failures,
                        SecretStore secrets, SuiteClient client, SuiteLan lan, LanAddresses addresses) {
        this.peers = peers;
        this.codes = codes;
        this.failures = failures;
        this.secrets = secrets;
        this.client = client;
        this.lan = lan;
        this.addresses = addresses;
    }

    /** A new code for the other app to type; it cancels the codes still open. */
    public Map<String, Object> newCode(String actor) {
        requireSecrets();
        Instant now = Instant.now();
        cancelOpenCodes(now);
        char[] code = new char[8];
        for (int i = 0; i < code.length; i++) code[i] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
        SuitePairingCode stored = new SuitePairingCode();
        stored.setCodeHash(sha256Hex(new String(code)));
        stored.setCreatedBy(actor);
        stored.setExpiresAt(now.plus(CODE_LIFETIME));
        codes.save(stored);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", new String(code));
        out.put("expiresAt", stored.getExpiresAt().toString());
        String lanUrl = lan.baseUrl();
        if (lanUrl != null) {
            out.put("lanBaseUrl", lanUrl);
            out.put("certFingerprint", SelfSignedCertificate.grouped(lan.fingerprint()));
        }
        return out;
    }

    /** Whether a code shown here is still open: {@code POST /pair} on the local network answers only then. */
    @Transactional(readOnly = true)
    public boolean codeOpen() {
        Instant now = Instant.now();
        return codes.findByUsedAtIsNullAndCancelledAtIsNull().stream().anyMatch(c -> c.open(now));
    }

    /**
     * The other app sends the code LibrePM showed, with the token LibrePM will present to it; LibrePM answers with
     * the token the other app will present. Wrong codes count: five in five minutes lock pairing and cancel the codes.
     * On the local network ({@code onLan}) the other app also sends its certificate's fingerprint, which LibrePM pins,
     * and LibrePM answers with its own.
     */
    @Transactional(noRollbackFor = SuiteException.class)
    public Map<String, Object> accept(JsonNode request, String ownLabel, boolean onLan) {
        Instant now = Instant.now();
        if (failures.countByFailedAtAfter(now.minus(FAILURE_WINDOW)) >= FAILURE_LIMIT) {
            throw new SuiteException(429, "SUITE_PAIRING_LOCKED", "Too many wrong codes: wait a few minutes and show a new code");
        }
        if (request == null || request.path("schema").asInt(0) != 1 || !text(request, "code").matches("^[" + ALPHABET + "]{8}$")
                || !APP.matcher(text(request, "app")).matches() || SuiteRefs.APP.equals(text(request, "app"))
                || !TOKEN.matcher(text(request, "token")).matches() || text(request, "label").length() > 200) {
            throw new SuiteException(400, "SUITE_PAIRING_REQUEST", "Malformed pairing request");
        }
        String fingerprint = onLan ? fingerprint(text(request, "certFingerprint")) : null;
        if (onLan && fingerprint == null) throw new SuiteException(400, "SUITE_PAIRING_REQUEST", "Malformed pairing request");
        String baseUrl = onLan ? addresses.requireLan(text(request, "suiteBaseUrl")) : SuiteClient.requireLoopback(text(request, "suiteBaseUrl"));
        String hash = sha256Hex(text(request, "code"));
        Optional<SuitePairingCode> match = codes.findByCodeHash(hash).stream().filter(c -> c.open(now)).findFirst();
        if (match.isEmpty()) {
            failures.save(new SuitePairingFailure());
            if (failures.countByFailedAtAfter(now.minus(FAILURE_WINDOW)) >= FAILURE_LIMIT) {
                cancelOpenCodes(now);
                throw new SuiteException(429, "SUITE_PAIRING_LOCKED", "Too many wrong codes: wait a few minutes and show a new code");
            }
            throw new SuiteException(400, "SUITE_PAIRING_CODE", "Wrong or expired code");
        }
        String app = text(request, "app");
        if (peers.findFirstByAppAndRevokedAtIsNull(app).isPresent()) {
            throw new SuiteException(409, "SUITE_ALREADY_PAIRED", "This app is already paired: unpair it first");
        }
        SuitePairingCode code = match.get();
        code.setUsedAt(now);
        String inbound = token();
        save(app, text(request, "label"), baseUrl, inbound, text(request, "token"), code.getCreatedBy(), fingerprint);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("schema", 1);
        answer.put("app", SuiteRefs.APP);
        answer.put("label", ownLabel);
        answer.put("token", inbound);
        if (onLan) answer.put("certFingerprint", lan.fingerprint());
        return answer;
    }

    /**
     * LibrePM sends the code the other app shows, at the address of that app. An {@code https} address is on the local
     * network: the user has compared {@code confirmedFingerprint} with the one the other app shows, the call trusts that
     * certificate alone, and the other app must answer with the same fingerprint.
     */
    public SuitePeer pairWith(String actor, String code, String baseUrl, String ownBaseUrl, String ownLabel, String confirmedFingerprint) {
        requireSecrets();
        String normalized = code == null ? "" : code.strip().toUpperCase(Locale.ROOT);
        if (!normalized.matches("^[" + ALPHABET + "]{8}$")) throw new SuiteException(400, "SUITE_PAIRING_CODE", "The code has eight characters");
        boolean onLan = baseUrl != null && baseUrl.strip().startsWith("https:");
        String pinned = null;
        String address;
        if (onLan) {
            address = addresses.requireLan(baseUrl);
            ownBaseUrl = lan.baseUrl();
            if (ownBaseUrl == null) throw new SuiteException(409, "SUITE_LAN_OFF", "Turn on the local network in LibrePM first");
            pinned = fingerprint(confirmedFingerprint);
            if (pinned == null) throw new SuiteException(400, "SUITE_FINGERPRINT", "Read and compare the other app's fingerprint first");
        } else {
            address = SuiteClient.requireLoopback(baseUrl);
        }
        String inbound = token();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("schema", 1);
        body.put("code", normalized);
        body.put("app", SuiteRefs.APP);
        body.put("label", ownLabel);
        body.put("suiteBaseUrl", ownBaseUrl);
        body.put("token", inbound);
        if (onLan) body.put("certFingerprint", lan.fingerprint());
        SuiteClient.Answer answer;
        try {
            answer = client.send("POST", address, "/pair", null, body, pinned);
        } catch (SuiteException e) {
            if (!SuiteClient.CERTIFICATE_CHANGED.equals(e.code())) throw e;
            throw new SuiteException(400, "SUITE_FINGERPRINT", "The other app presents a certificate with another fingerprint than the one confirmed");
        }
        if (answer.status() != 200) {
            String reason = answer.code() == null ? "SUITE_PAIRING_FAILED" : answer.code();
            throw new SuiteException(answer.status() >= 400 && answer.status() < 500 ? answer.status() : 502, reason,
                    "The other app refused the pairing");
        }
        JsonNode reply = answer.body();
        String app = reply == null ? "" : text(reply, "app");
        if (reply == null || reply.path("schema").asInt(0) != 1 || !APP.matcher(app).matches() || SuiteRefs.APP.equals(app)
                || !TOKEN.matcher(text(reply, "token")).matches()) {
            throw new SuiteException(502, "SUITE_PAIRING_FAILED", "The other app answered the pairing in an unknown form");
        }
        if (onLan && !pinned.equals(fingerprint(text(reply, "certFingerprint")))) {
            throw new SuiteException(400, "SUITE_PAIRING_REQUEST", "The other app answered with another certificate's fingerprint");
        }
        if (peers.findFirstByAppAndRevokedAtIsNull(app).isPresent()) {
            throw new SuiteException(409, "SUITE_ALREADY_PAIRED", "This app is already paired: unpair it first");
        }
        return save(app, text(reply, "label"), address, inbound, text(reply, "token"), actor, pinned);
    }

    /** The active peer that presents this token, if any. */
    @Transactional(readOnly = true)
    public Optional<SuitePeer> peerFor(String token) {
        if (token == null || !TOKEN.matcher(token).matches()) return Optional.empty();
        return peers.findFirstByInboundTokenHashAndRevokedAtIsNull(sha256Hex(token));
    }

    public void revoke(SuitePeer peer) {
        if (peer.getRevokedAt() == null) {
            peer.setRevokedAt(Instant.now());
            peers.save(peer);
        }
    }

    /** The token this installation presents to the peer, or null when the installation key cannot open it. */
    @Transactional(readOnly = true)
    public String outboundToken(SuitePeer peer) {
        return secrets.open(peer.getOutboundToken());
    }

    private SuitePeer save(String app, String label, String baseUrl, String inbound, String outbound, String owner, String fingerprint) {
        SuitePeer peer = new SuitePeer();
        peer.setApp(app);
        peer.setLabel(label == null || label.isBlank() ? app : label.strip());
        peer.setBaseUrl(baseUrl);
        peer.setInboundTokenHash(sha256Hex(inbound));
        peer.setOutboundToken(secrets.seal(outbound));
        peer.setOwnerUserId(owner);
        peer.setCertFingerprint(fingerprint);
        if (fingerprint != null) peer.setLocalCertFingerprint(lan.fingerprint());
        return peers.save(peer);
    }

    private void cancelOpenCodes(Instant now) {
        for (SuitePairingCode open : codes.findByUsedAtIsNullAndCancelledAtIsNull()) open.setCancelledAt(now);
    }

    private void requireSecrets() {
        if (!secrets.available()) throw new SuiteException(409, "SUITE_SECRET_STORE", "This installation cannot keep secrets yet");
    }

    private String token() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** A fingerprint as typed or sent (spaces, colons, any case) in its stored form, or null when it is not one. */
    static String fingerprint(String value) {
        if (value == null) return null;
        String bare = value.replaceAll("[\\s:]", "").toUpperCase(Locale.ROOT);
        return FINGERPRINT.matcher(bare).matches() ? bare : null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || !value.isTextual() ? "" : value.asText();
    }
}
