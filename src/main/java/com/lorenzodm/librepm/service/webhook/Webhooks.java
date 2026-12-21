package com.lorenzodm.librepm.service.webhook;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.WebhookDelivery;
import com.lorenzodm.librepm.core.entity.WebhookEndpoint;
import com.lorenzodm.librepm.repository.WebhookDeliveryRepository;
import com.lorenzodm.librepm.repository.WebhookEndpointRepository;
import com.lorenzodm.librepm.service.ProjectAccess;
import com.lorenzodm.librepm.service.SecretStore;
import com.lorenzodm.librepm.service.events.ActivityEvent;
import com.lorenzodm.librepm.service.suite.SuiteRefs;
import com.lorenzodm.librepm.util.RetrySchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Outbound webhooks of each profile. An event of a project the profile reads, of a type the destination chose, waits
 * in the queue and is sent as JSON signed with HMAC-SHA256 of {@code <timestamp>.<body>} with the destination's
 * secret; failures are retried from one minute up to six hours and stop after ten attempts. Only references travel:
 * register code, name and state, never people or amounts.
 */
@Service
@Transactional
public class Webhooks {

    private static final Logger log = LoggerFactory.getLogger(Webhooks.class);
    public static final List<String> EVENTS = List.of(ActivityEvent.PROJECT_CREATED, ActivityEvent.TASK_CREATED,
            ActivityEvent.TASK_COMPLETED, ActivityEvent.DELIVERABLE_COMPLETED, ActivityEvent.REPORT_PUBLISHED);
    public static final String TEST_EVENT = "webhook.test";
    public static final String SECRET_PREFIX = "whsec_";
    static final int MAX_ENDPOINTS = 10;
    static final int NAME_MAX_LENGTH = 80;

    private final WebhookEndpointRepository endpoints;
    private final WebhookDeliveryRepository deliveries;
    private final SecretStore secrets;
    private final SuiteRefs refs;
    private final ProjectAccess access;
    private final ObjectMapper json;
    private final SecureRandom random = new SecureRandom();

    public Webhooks(WebhookEndpointRepository endpoints, WebhookDeliveryRepository deliveries, SecretStore secrets,
                    SuiteRefs refs, ProjectAccess access, ObjectMapper json) {
        this.endpoints = endpoints;
        this.deliveries = deliveries;
        this.secrets = secrets;
        this.refs = refs;
        this.access = access;
        this.json = json;
    }

    public record Created(WebhookEndpoint endpoint, String secret) {}

    /** A new destination of the actor; the returned secret is the only time it is shown. */
    public Created create(String actor, String name, String url, Collection<String> events, boolean allowPrivateNetwork) {
        String label = name == null ? "" : name.strip();
        if (label.isEmpty() || label.length() > NAME_MAX_LENGTH) throw new BadRequestException("Give the destination a name of up to " + NAME_MAX_LENGTH + " characters");
        URI target = WebhookTargets.parse(url);
        WebhookTargets.check(target, allowPrivateNetwork);
        if (events == null || events.isEmpty()) throw new BadRequestException("Choose at least one event");
        for (String event : events) if (!EVENTS.contains(event)) throw new BadRequestException("Unknown event: " + event);
        secrets.requireKey();
        if (endpoints.countByOwnerUserId(actor) >= MAX_ENDPOINTS) throw new ConflictException("At most " + MAX_ENDPOINTS + " destinations per profile");
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String secret = SECRET_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        WebhookEndpoint endpoint = new WebhookEndpoint();
        endpoint.setOwnerUserId(actor);
        endpoint.setName(label);
        endpoint.setUrl(target.toString());
        endpoint.setSecret(secrets.seal(secret));
        endpoint.setEvents(String.join(",", EVENTS.stream().filter(events::contains).toList()));
        endpoint.setAllowPrivateNetwork(allowPrivateNetwork);
        return new Created(endpoints.save(endpoint), secret);
    }

    @Transactional(readOnly = true)
    public List<WebhookEndpoint> list(String actor) {
        return endpoints.findByOwnerUserIdOrderByCreatedAtAsc(actor);
    }

    /** The last 50 deliveries to the actor's destinations, newest first. */
    @Transactional(readOnly = true)
    public List<WebhookDelivery> recent(String actor) {
        List<String> ids = list(actor).stream().map(WebhookEndpoint::getId).toList();
        return ids.isEmpty() ? List.of() : deliveries.findTop50ByEndpointIdInOrderByCreatedAtDesc(ids);
    }

    public void delete(String actor, String endpointId) {
        WebhookEndpoint endpoint = own(actor, endpointId);
        deliveries.deleteByEndpointId(endpoint.getId());
        endpoints.delete(endpoint);
    }

    /** Sends a test event now and keeps it with the other deliveries. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public WebhookDelivery test(String actor, String endpointId) {
        WebhookEndpoint endpoint = own(actor, endpointId);
        Map<String, Object> data = Map.of("message", "Test from LibrePM");
        WebhookDelivery delivery = queue(endpoint, TEST_EVENT, "librepm:" + TEST_EVENT + ":" + UUID.randomUUID(), data);
        return deliver(endpoint, delivery, Instant.now());
    }

    /** A delivery that did not arrive is tried now, with its attempts reset. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public WebhookDelivery retry(String actor, String deliveryId) {
        WebhookDelivery delivery = deliveries.findById(deliveryId).filter(d -> d.getDeliveredAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("No such delivery waiting"));
        WebhookEndpoint endpoint = own(actor, delivery.getEndpointId());
        delivery.setAttempts(0);
        delivery.setLastError(null);
        return deliver(endpoint, delivery, Instant.now());
    }

    /** Queues the event for every destination that chose its type and whose profile reads the project. */
    @EventListener
    public void on(ActivityEvent event) {
        if (!EVENTS.contains(event.type())) return;
        List<WebhookEndpoint> listening = endpoints.findAll().stream()
                .filter(e -> Arrays.asList(e.getEvents().split(",")).contains(event.type()))
                .filter(e -> access.reads(e.getOwnerUserId(), event.projectId()))
                .toList();
        if (listening.isEmpty()) return;
        Optional<SuiteRefs.Ref> subject = switch (event.type()) {
            case ActivityEvent.TASK_CREATED, ActivityEvent.TASK_COMPLETED -> refs.taskRef(event.entityId());
            case ActivityEvent.DELIVERABLE_COMPLETED -> refs.deliverableRef(event.entityId());
            default -> Optional.empty();
        };
        Map<String, Object> data = new LinkedHashMap<>();
        refs.projectRef(event.projectId()).ifPresent(p -> data.put("project", p.asRef()));
        subject.ifPresent(s -> data.put("subject", s.asRef()));
        if (ActivityEvent.REPORT_PUBLISHED.equals(event.type())) data.put("reportingPeriodId", event.entityId());
        String key = "librepm:" + event.type() + ":" + event.entityId() + ":1";
        for (WebhookEndpoint endpoint : listening) {
            if (!deliveries.existsByEndpointIdAndEventKey(endpoint.getId(), key)) queue(endpoint, event.type(), key, data);
        }
    }

    /** Sends the deliveries that are due; called every minute. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @Scheduled(fixedDelayString = "${librepm.webhooks.delay-ms:60000}", initialDelayString = "${librepm.webhooks.delay-ms:60000}")
    public void deliverDue() {
        Instant now = Instant.now();
        for (WebhookDelivery delivery : deliveries.findByDeliveredAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(now)) {
            if (delivery.getAttempts() >= RetrySchedule.MAX_ATTEMPTS) continue;
            endpoints.findById(delivery.getEndpointId()).ifPresent(endpoint -> deliver(endpoint, delivery, now));
        }
    }

    public static String state(WebhookDelivery delivery) {
        return delivery.getDeliveredAt() != null ? "DELIVERED" : delivery.getAttempts() >= RetrySchedule.MAX_ATTEMPTS ? "FAILED" : "WAITING";
    }

    /** {@code sha256=} and the hex HMAC-SHA256 of {@code <timestamp>.<body>}: what the receiver recomputes. */
    public static String signature(String secret, long timestamp, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "sha256=" + HexFormat.of().formatHex(mac.doFinal((timestamp + "." + body).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private WebhookDelivery queue(WebhookEndpoint endpoint, String type, String key, Map<String, Object> data) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", key);
        body.put("type", type);
        body.put("occurredAt", Instant.now().toString());
        body.put("data", data);
        WebhookDelivery delivery = new WebhookDelivery();
        delivery.setEndpointId(endpoint.getId());
        delivery.setEventKey(key);
        delivery.setType(type);
        try {
            delivery.setPayload(json.writeValueAsString(body));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return deliveries.save(delivery);
    }

    /**
     * Sends one delivery. A failure keeps {@code HTTP <status>} or one of {@code UNREACHABLE}, {@code ADDRESS_REFUSED}
     * (the address now points where the destination may not go) and {@code SECRET_UNREADABLE} (another key sealed it).
     * Runs outside any transaction, so a slow receiver never holds the database: the outcome is saved on its own.
     */
    private WebhookDelivery deliver(WebhookEndpoint endpoint, WebhookDelivery delivery, Instant now) {
        String secret = secrets.open(endpoint.getSecret());
        Integer status = null;
        String error;
        if (secret == null) {
            error = "SECRET_UNREADABLE";
        } else {
            try {
                URI target = URI.create(endpoint.getUrl());
                // The connection goes to the address just checked: a name that resolves elsewhere a moment later
                // (DNS rebinding) cannot lead the delivery to this computer or the private network.
                InetAddress address = WebhookTargets.check(target, endpoint.isAllowPrivateNetwork());
                long timestamp = now.getEpochSecond();
                Map<String, String> headers = new LinkedHashMap<>();
                headers.put("Content-Type", "application/json");
                headers.put("User-Agent", "LibrePM-Webhooks");
                headers.put("X-LibrePM-Event", delivery.getType());
                headers.put("X-LibrePM-Delivery", delivery.getEventKey());
                headers.put("X-LibrePM-Timestamp", String.valueOf(timestamp));
                headers.put("X-LibrePM-Signature", signature(secret, timestamp, delivery.getPayload()));
                status = PinnedPost.send(target, address, headers, delivery.getPayload().getBytes(StandardCharsets.UTF_8),
                        Duration.ofSeconds(5), Duration.ofSeconds(15));
                error = status >= 200 && status < 300 ? null : "HTTP " + status;
            } catch (BadRequestException e) {
                error = "ADDRESS_REFUSED";
            } catch (IOException | IllegalArgumentException e) {
                // A malformed address or a name TLS cannot carry fails this delivery only, not the rest of the queue.
                error = "UNREACHABLE";
            }
        }
        delivery.setLastStatus(status);
        if (error == null) {
            delivery.setDeliveredAt(now);
            delivery.setLastError(null);
            return deliveries.save(delivery);
        }
        delivery.setAttempts(delivery.getAttempts() + 1);
        delivery.setLastError(error);
        delivery.setNextAttemptAt(now.plus(RetrySchedule.after(delivery.getAttempts())));
        if (delivery.getAttempts() >= RetrySchedule.MAX_ATTEMPTS) log.warn("[Webhooks] {} not delivered after {} attempts", delivery.getEventKey(), RetrySchedule.MAX_ATTEMPTS);
        return deliveries.save(delivery);
    }

    /** The destinations of a profile that is removed go with it. */
    public void removeProfile(String userId) {
        for (WebhookEndpoint endpoint : endpoints.findByOwnerUserIdOrderByCreatedAtAsc(userId)) {
            deliveries.deleteByEndpointId(endpoint.getId());
            endpoints.delete(endpoint);
        }
    }

    private WebhookEndpoint own(String actor, String endpointId) {
        return endpoints.findById(endpointId).filter(e -> e.getOwnerUserId().equals(actor))
                .orElseThrow(() -> new ResourceNotFoundException("No such destination"));
    }
}
