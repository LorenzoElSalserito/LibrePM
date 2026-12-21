package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.SecretStore;
import com.lorenzodm.librepm.service.suite.SuiteClient;
import com.lorenzodm.librepm.service.suite.SuiteEvents;
import com.lorenzodm.librepm.service.suite.SuiteException;
import com.lorenzodm.librepm.service.suite.SuitePairing;
import com.lorenzodm.librepm.service.suite.lan.SelfSignedCertificate;
import com.lorenzodm.librepm.service.suite.lan.SuiteLan;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Settings › Suite for the profiles of this installation: the pairing with the other app, its code in both
 * directions, the unpairing (by the profile that paired) and the queue of events for the other app.
 */
@RestController
@RequestMapping("/api/suite")
public class SuiteSettingsController {

    private final SuitePairing pairing;
    private final SuiteEvents events;
    private final SuitePeerRepository peers;
    private final SuiteClient client;
    private final SecretStore secrets;
    private final Environment environment;
    private final SuiteLan lan;

    public SuiteSettingsController(SuitePairing pairing, SuiteEvents events, SuitePeerRepository peers, SuiteClient client,
                                   SecretStore secrets, Environment environment, SuiteLan lan) {
        this.lan = lan;
        this.pairing = pairing;
        this.events = events;
        this.peers = peers;
        this.client = client;
        this.secrets = secrets;
        this.environment = environment;
    }

    @GetMapping
    public Map<String, Object> status(@CurrentUser String actor) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ownBaseUrl", ownBaseUrl());
        out.put("secretsAvailable", secrets.available());
        Optional<SuitePeer> peer = activePeer();
        out.put("peer", peer.map(p -> peerView(p, actor)).orElse(null));
        out.put("outbox", events.recentOutbox(peer.orElse(null)));
        return out;
    }

    @PostMapping("/pairing-code")
    public Map<String, Object> code(@CurrentUser String actor) {
        return pairing.newCode(actor);
    }

    @PostMapping("/pair")
    public Map<String, Object> pairWith(@CurrentUser String actor, @RequestBody Map<String, String> body) {
        return peerView(pairing.pairWith(actor, body.get("code"), body.get("suiteBaseUrl"), ownBaseUrl(), SuiteApiController.LABEL,
                body.get("certFingerprint")), actor);
    }

    /** The suite on the local network: switch, address, port and this installation's certificate. */
    @GetMapping("/lan")
    public Map<String, Object> lan() {
        return lan.view();
    }

    @PutMapping("/lan")
    public Map<String, Object> setLan(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        Object port = body.get("port");
        return lan.set(actor, Boolean.TRUE.equals(body.get("enabled")), body.get("address") instanceof String a ? a : null,
                port instanceof Number n ? n.intValue() : null, Boolean.TRUE.equals(body.get("acknowledged")));
    }

    /** A new certificate; the pairings on the local network end. */
    @PostMapping("/lan/regenerate")
    public Map<String, Object> regenerate() {
        return lan.regenerate();
    }

    /** The fingerprint the app at a local-network address presents, to compare with the one it shows before pairing. */
    @PostMapping("/lan/fingerprint")
    public Map<String, Object> fingerprint(@RequestBody Map<String, String> body) {
        return Map.of("certFingerprint", SelfSignedCertificate.grouped(client.fingerprintAt(body.get("suiteBaseUrl"))));
    }

    /** Unpairs: the other app is told when it answers, and the pairing ends here in any case. */
    @DeleteMapping("/peers/{peerId}")
    public ResponseEntity<Void> unpair(@CurrentUser String actor, @PathVariable String peerId) {
        SuitePeer peer = peers.findById(peerId).filter(p -> p.getRevokedAt() == null)
                .orElseThrow(() -> new SuiteException(404, "SUITE_NOT_FOUND", "No such pairing"));
        if (!peer.getOwnerUserId().equals(actor)) throw new SuiteException(403, "SUITE_FORBIDDEN", "Only the profile that paired can unpair");
        String token = pairing.outboundToken(peer);
        if (token != null) {
            try {
                client.send(peer, "DELETE", "/pair", token, null);
            } catch (SuiteException unreachable) {
                // The other app is off: it finds the pairing gone the next time it calls.
            }
        }
        pairing.revoke(peer);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/outbox/{eventId}/retry")
    public Map<String, Object> retry(@PathVariable String eventId) {
        events.retry(eventId);
        events.deliverDue();
        return Map.of("outbox", events.recentOutbox(activePeer().orElse(null)));
    }

    private Optional<SuitePeer> activePeer() {
        return peers.findByRevokedAtIsNull().stream().findFirst();
    }

    private Map<String, Object> peerView(SuitePeer peer, String actor) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", peer.getId());
        view.put("app", peer.getApp());
        view.put("label", peer.getLabel());
        view.put("baseUrl", peer.getBaseUrl());
        view.put("pairedAt", peer.getPairedAt().toString());
        view.put("pairedByMe", peer.getOwnerUserId().equals(actor));
        view.put("lan", peer.getCertFingerprint() != null);
        view.put("certFingerprint", SelfSignedCertificate.grouped(peer.getCertFingerprint()));
        view.put("certificateChanged", peer.getCertChangedAt() != null);
        return view;
    }

    private String ownBaseUrl() {
        return "http://127.0.0.1:" + environment.getProperty("local.server.port", "8080") + "/api/suite/v1";
    }
}
