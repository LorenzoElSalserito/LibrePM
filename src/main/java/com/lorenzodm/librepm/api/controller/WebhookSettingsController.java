package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.WebhookDelivery;
import com.lorenzodm.librepm.core.entity.WebhookEndpoint;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.SecretStore;
import com.lorenzodm.librepm.service.webhook.Webhooks;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Integrations › Webhooks: the outbound destinations of the profile, the secret shown once at creation, a test
 * delivery, the last deliveries with their state and a retry. (Incoming webhooks of code repositories are elsewhere,
 * under {@code /api/webhooks}.)
 */
@RestController
@RequestMapping("/api/outbound-webhooks")
public class WebhookSettingsController {

    private final Webhooks webhooks;
    private final SecretStore secrets;

    public WebhookSettingsController(Webhooks webhooks, SecretStore secrets) {
        this.webhooks = webhooks;
        this.secrets = secrets;
    }

    @GetMapping
    public Map<String, Object> status(@CurrentUser String actor) {
        Map<String, String> names = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();
        for (WebhookEndpoint endpoint : webhooks.list(actor)) {
            names.put(endpoint.getId(), endpoint.getName());
            list.add(endpointView(endpoint));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("secretsAvailable", secrets.available());
        out.put("events", Webhooks.EVENTS);
        out.put("endpoints", list);
        out.put("deliveries", webhooks.recent(actor).stream().map(d -> deliveryView(d, names.get(d.getEndpointId()))).toList());
        return out;
    }

    /** The answer carries the signing secret in {@code secret}: the only time it is shown. */
    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        Object events = body.get("events");
        List<String> chosen = events instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
        Webhooks.Created created = webhooks.create(actor, body.get("name") instanceof String n ? n : null,
                body.get("url") instanceof String u ? u : null, chosen, Boolean.TRUE.equals(body.get("allowPrivateNetwork")));
        Map<String, Object> out = endpointView(created.endpoint());
        out.put("secret", created.secret());
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @DeleteMapping("/{endpointId}")
    public ResponseEntity<Void> delete(@CurrentUser String actor, @PathVariable String endpointId) {
        webhooks.delete(actor, endpointId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{endpointId}/test")
    public Map<String, Object> test(@CurrentUser String actor, @PathVariable String endpointId) {
        return deliveryView(webhooks.test(actor, endpointId), null);
    }

    @PostMapping("/deliveries/{deliveryId}/retry")
    public Map<String, Object> retry(@CurrentUser String actor, @PathVariable String deliveryId) {
        return deliveryView(webhooks.retry(actor, deliveryId), null);
    }

    private static Map<String, Object> endpointView(WebhookEndpoint endpoint) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", endpoint.getId());
        out.put("name", endpoint.getName());
        out.put("url", endpoint.getUrl());
        out.put("events", List.of(endpoint.getEvents().split(",")));
        out.put("allowPrivateNetwork", endpoint.isAllowPrivateNetwork());
        out.put("createdAt", endpoint.getCreatedAt());
        return out;
    }

    private static Map<String, Object> deliveryView(WebhookDelivery delivery, String endpointName) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", delivery.getId());
        out.put("endpointId", delivery.getEndpointId());
        out.put("endpointName", endpointName);
        out.put("type", delivery.getType());
        out.put("state", Webhooks.state(delivery));
        out.put("attempts", delivery.getAttempts());
        out.put("lastStatus", delivery.getLastStatus());
        out.put("lastError", delivery.getLastError());
        out.put("createdAt", delivery.getCreatedAt());
        out.put("deliveredAt", delivery.getDeliveredAt());
        out.put("nextAttemptAt", delivery.getDeliveredAt() == null ? delivery.getNextAttemptAt() : null);
        return out;
    }
}
