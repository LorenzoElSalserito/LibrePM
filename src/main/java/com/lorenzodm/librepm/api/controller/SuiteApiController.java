package com.lorenzodm.librepm.api.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.lorenzodm.librepm.core.entity.SuitePeer;
import com.lorenzodm.librepm.security.LanPortFilter;
import com.lorenzodm.librepm.security.SuiteTokenFilter;
import com.lorenzodm.librepm.service.suite.SuiteEvents;
import com.lorenzodm.librepm.service.suite.SuitePairing;
import com.lorenzodm.librepm.service.suite.SuiteRefs;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * The routes the other app of the suite calls ({@code /api/suite/v1}). Every route but {@code POST /pair} is reached
 * only with {@code Authorization: Suite <token>} ({@link SuiteTokenFilter}); the peer reads what the profile that
 * paired can read.
 */
@RestController
@RequestMapping("/api/suite/v1")
public class SuiteApiController {

    public static final String LABEL = "LibrePM";

    private final SuitePairing pairing;
    private final SuiteRefs refs;
    private final SuiteEvents events;

    public SuiteApiController(SuitePairing pairing, SuiteRefs refs, SuiteEvents events) {
        this.pairing = pairing;
        this.refs = refs;
        this.events = events;
    }

    @PostMapping("/pair")
    public Map<String, Object> pair(@RequestBody(required = false) JsonNode request,
                                    @RequestAttribute(name = LanPortFilter.LAN, required = false) Boolean onLan) {
        return pairing.accept(request, LABEL, Boolean.TRUE.equals(onLan));
    }

    @DeleteMapping("/pair")
    public ResponseEntity<Void> unpair(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer) {
        pairing.revoke(peer);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/refs/{type}/{id}")
    public Map<String, Object> ref(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer,
                                   @PathVariable String type, @PathVariable String id) {
        return refs.ref(peer.getOwnerUserId(), type, id);
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer,
                                            @RequestParam(required = false) String q, @RequestParam(required = false) String types) {
        return refs.search(peer.getOwnerUserId(), q, types);
    }

    @GetMapping("/export/refs")
    public Map<String, Object> export(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer,
                                      @RequestParam(required = false) String types, @RequestParam(required = false) Integer limit,
                                      @RequestParam(required = false) String cursor,
                                      @RequestParam(name = "updated_since", required = false) String updatedSince) {
        return refs.export(peer.getOwnerUserId(), types, limit, cursor, updatedSince);
    }

    @GetMapping("/agenda")
    public Map<String, Object> agenda(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer,
                                      @RequestParam(required = false) String from, @RequestParam(required = false) String to) {
        return refs.agenda(peer.getOwnerUserId(), from, to);
    }

    @PostMapping("/events")
    public Map<String, Object> receive(@RequestAttribute(SuiteTokenFilter.PEER) SuitePeer peer,
                                       @RequestBody(required = false) JsonNode event) {
        return events.receive(peer, event);
    }
}
