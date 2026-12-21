package com.lorenzodm.librepm.service.suite;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.SuiteInboxRepository;
import com.lorenzodm.librepm.repository.SuiteOutboxRepository;
import com.lorenzodm.librepm.repository.SuitePeerRepository;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.events.ActivityEvent;
import com.lorenzodm.librepm.util.RetrySchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Events between the apps of the suite. Received events are kept once per event key; the references of the sender
 * they carry go to the read-only link cache. Events for the peer wait in the outbox and are retried from one minute
 * up to six hours; after ten attempts they stop and the Suite settings list them for a manual retry.
 */
@Service
@Transactional
public class SuiteEvents {

    private static final Logger log = LoggerFactory.getLogger(SuiteEvents.class);
    public static final int MAX_ATTEMPTS = RetrySchedule.MAX_ATTEMPTS;
    private static final Pattern TYPE = Pattern.compile("^[a-z0-9_.]{1,64}$");
    private static final int MAX_PAYLOAD = 256 * 1024;
    private static final int MAX_REFS = 200;

    private final SuiteInboxRepository inbox;
    private final SuiteOutboxRepository outbox;
    private final SuiteLinks links;
    private final SuitePeerRepository peers;
    private final SuitePairing pairing;
    private final SuiteRefs refs;
    private final SuiteClient client;
    private final ProjectAccess access;
    private final ObjectMapper json;

    public SuiteEvents(SuiteInboxRepository inbox, SuiteOutboxRepository outbox, SuiteLinks links, SuitePeerRepository peers,
                       SuitePairing pairing, SuiteRefs refs, SuiteClient client, ProjectAccess access, ObjectMapper json) {
        this.inbox = inbox;
        this.outbox = outbox;
        this.links = links;
        this.peers = peers;
        this.pairing = pairing;
        this.refs = refs;
        this.client = client;
        this.access = access;
        this.json = json;
    }

    /** An event from the peer: APPLIED when it carried references of the sender, IGNORED otherwise, DUPLICATE once seen. */
    public Map<String, Object> receive(SuitePeer peer, JsonNode event) {
        String key = text(event, "event_key");
        String type = text(event, "type");
        if (event == null || event.path("schema").asInt(0) != 1 || key.isEmpty() || key.length() > 191
                || !key.startsWith(peer.getApp() + ":") || !TYPE.matcher(type).matches()) {
            throw new SuiteException(400, "SUITE_EVENT", "Malformed event");
        }
        try {
            Instant.parse(text(event, "occurred_at"));
        } catch (DateTimeParseException e) {
            throw new SuiteException(400, "SUITE_EVENT", "occurred_at is an ISO-8601 instant");
        }
        if (inbox.existsById(key)) return Map.of("outcome", "DUPLICATE");
        String payload = write(event.path("payload"));
        if (payload.length() > MAX_PAYLOAD) throw new SuiteException(400, "SUITE_EVENT", "Payload too large");
        JsonNode carried = event.path("payload").path("refs");
        int applied = 0;
        if (carried.isArray() && carried.size() <= MAX_REFS) {
            for (JsonNode ref : carried) if (cache(peer.getApp(), ref)) applied++;
        }
        String outcome = applied > 0 ? "APPLIED" : "IGNORED";
        inbox.save(new SuiteInboxEvent(key, peer.getApp(), type, payload, outcome));
        return Map.of("outcome", outcome);
    }

    /**
     * The events of the suite contract: a project created, a deliverable completed, a reporting period of the
     * project's grant submitted (heard by AssociaGo as a published report). The peer hears of them when the profile
     * that paired reads the project; task events are not part of the contract.
     */
    @EventListener
    public void on(ActivityEvent event) {
        Optional<SuiteRefs.Ref> ref = switch (event.type()) {
            case ActivityEvent.PROJECT_CREATED, ActivityEvent.REPORT_PUBLISHED -> refs.projectRef(event.projectId());
            case ActivityEvent.DELIVERABLE_COMPLETED -> refs.deliverableRef(event.entityId());
            default -> Optional.empty();
        };
        ref.ifPresent(r -> announce(event.projectId(), event.type(), event.entityId(), r));
    }

    private void announce(String projectId, String type, String entityId, SuiteRefs.Ref ref) {
        for (SuitePeer peer : peers.findByRevokedAtIsNull()) {
            if (!access.reads(peer.getOwnerUserId(), projectId)) continue;
            String key = SuiteRefs.APP + ":" + type + ":" + entityId + ":1";
            if (outbox.existsByPeerIdAndEventKey(peer.getId(), key)) continue;
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("schema", 1);
            body.put("event_key", key);
            body.put("type", type);
            body.put("occurred_at", Instant.now().toString());
            body.put("payload", Map.of("refs", List.of(ref.asRef())));
            SuiteOutboxEvent event = new SuiteOutboxEvent();
            event.setPeerId(peer.getId());
            event.setEventKey(key);
            event.setType(type);
            event.setPayload(write(json.valueToTree(body)));
            outbox.save(event);
        }
    }

    /** Delivers the events that are due; called every minute and by the Suite settings. */
    @Scheduled(fixedDelayString = "${librepm.suite.outbox-delay-ms:60000}", initialDelayString = "${librepm.suite.outbox-delay-ms:60000}")
    public void deliverDue() {
        Instant now = Instant.now();
        for (SuiteOutboxEvent event : outbox.findByDeliveredAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(now)) {
            if (event.getAttempts() >= MAX_ATTEMPTS) continue;
            Optional<SuitePeer> peer = peers.findById(event.getPeerId()).filter(p -> p.getRevokedAt() == null);
            if (peer.isEmpty()) continue;
            deliver(peer.get(), event, now);
        }
    }

    /** A failed event of the active pairing goes back in the queue with its attempts reset. */
    public void retry(String eventId) {
        SuiteOutboxEvent event = outbox.findById(eventId).filter(e -> e.getDeliveredAt() == null)
                .filter(e -> peers.findById(e.getPeerId()).filter(p -> p.getRevokedAt() == null).isPresent())
                .orElseThrow(() -> new SuiteException(404, "SUITE_NOT_FOUND", "No such event waiting"));
        event.setAttempts(0);
        event.setNextAttemptAt(Instant.now());
        event.setLastError(null);
    }

    /** The last 50 events for the active pairing, newest first; none without a pairing. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> recentOutbox(SuitePeer peer) {
        if (peer == null) return List.of();
        return outbox.findTop50ByPeerIdOrderByCreatedAtDesc(peer.getId()).stream().map(e -> {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", e.getId());
            view.put("type", e.getType());
            view.put("eventKey", e.getEventKey());
            view.put("attempts", e.getAttempts());
            view.put("state", e.getDeliveredAt() != null ? "DELIVERED" : e.getAttempts() >= MAX_ATTEMPTS ? "FAILED" : "WAITING");
            view.put("nextAttemptAt", e.getDeliveredAt() == null ? e.getNextAttemptAt().toString() : null);
            view.put("deliveredAt", e.getDeliveredAt() == null ? null : e.getDeliveredAt().toString());
            view.put("lastError", e.getLastError());
            view.put("createdAt", e.getCreatedAt().toString());
            return view;
        }).toList();
    }

    private void deliver(SuitePeer peer, SuiteOutboxEvent event, Instant now) {
        String token = pairing.outboundToken(peer);
        String error;
        if (token == null) {
            error = "SUITE_SECRET_STORE";
        } else {
            try {
                SuiteClient.Answer answer = client.send(peer, "POST", "/events", token, json.readTree(event.getPayload()));
                String outcome = answer.body() == null ? "" : answer.body().path("outcome").asText("");
                if (answer.status() == 200 && Set.of("APPLIED", "DUPLICATE", "IGNORED").contains(outcome)) {
                    event.setDeliveredAt(now);
                    event.setLastError(null);
                    return;
                }
                error = answer.code() != null ? answer.code() : "HTTP " + answer.status();
            } catch (SuiteException e) {
                error = e.code();
            } catch (JsonProcessingException e) {
                error = "SUITE_EVENT";
            }
        }
        event.setAttempts(event.getAttempts() + 1);
        event.setLastError(error);
        event.setNextAttemptAt(now.plus(RetrySchedule.after(event.getAttempts())));
        if (event.getAttempts() >= MAX_ATTEMPTS) log.warn("[Suite] Event {} not delivered after {} attempts", event.getEventKey(), MAX_ATTEMPTS);
    }

    private boolean cache(String app, JsonNode ref) {
        if (!ref.isObject() || ref.path("schema").asInt(0) != 1 || !app.equals(text(ref, "app"))) return false;
        return links.remember(app, text(ref, "type"), text(ref, "id"), ref.path("code").isTextual() ? ref.get("code").asText() : null,
                text(ref, "label"), text(ref, "state"), text(ref, "url"));
    }

    private String write(JsonNode node) {
        try {
            return json.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new SuiteException(400, "SUITE_EVENT", "Unreadable payload");
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null) return "";
        JsonNode value = node.get(field);
        return value == null || !value.isTextual() ? "" : value.asText();
    }
}
