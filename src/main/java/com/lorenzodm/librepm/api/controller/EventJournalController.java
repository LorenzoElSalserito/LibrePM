package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.EventJournalEntry;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.EntityAccess;
import com.lorenzodm.librepm.service.EventJournalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventJournalController {

    private final EventJournalService eventJournalService;
    private final EntityAccess access;

    public EventJournalController(EventJournalService eventJournalService, EntityAccess access) {
        this.eventJournalService = eventJournalService;
        this.access = access;
    }

    /** An entry is shown to who caused it or may read its record; old entries are removed daily by the service. */
    private List<Map<String, Object>> visible(String actor, List<EventJournalEntry> entries) {
        return entries.stream()
                .filter(e -> actor.equals(e.getUserId()) || access.canRead(actor, e.getEntityType(), e.getEntityId()))
                .map(this::toMap).toList();
    }

    @GetMapping("/recent")
    public ResponseEntity<List<Map<String, Object>>> recent(
            @CurrentUser String actor, @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(visible(actor, eventJournalService.recent(limit)));
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> query(
            @CurrentUser String actor,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) List<String> types,
            @RequestParam(defaultValue = "200") int limit) {
        Instant fromInstant = from != null ? Instant.parse(from) : Instant.now().minus(30, ChronoUnit.DAYS);
        Instant toInstant = to != null ? Instant.parse(to) : Instant.now();
        return ResponseEntity.ok(visible(actor, eventJournalService.query(fromInstant, toInstant, types, limit)));
    }

    private Map<String, Object> toMap(EventJournalEntry e) {
        return Map.of(
                "id", e.getId(),
                "eventType", e.getEventType(),
                "entityType", e.getEntityType() != null ? e.getEntityType() : "",
                "entityId", e.getEntityId() != null ? e.getEntityId() : "",
                "payload", e.getPayload() != null ? e.getPayload() : "",
                "userId", e.getUserId() != null ? e.getUserId() : "",
                "timestamp", e.getTimestamp().toString()
        );
    }
}
