package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.DataReviewService;
import com.lorenzodm.librepm.util.RequestValues;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** "Complete the data": cases left by upgrades, settled one at a time by the user. */
@RestController
@RequestMapping("/api/v1/data-review")
public class DataReviewController {

    private final DataReviewService service;

    public DataReviewController(DataReviewService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@CurrentUser String actor,
                                                          @RequestParam(required = false) String status) {
        return ResponseEntity.ok(service.list(actor, status));
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> count(@CurrentUser String actor) {
        return ResponseEntity.ok(Map.of("open", service.countOpen(actor)));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<Map<String, Object>> resolve(@CurrentUser String actor, @PathVariable String id,
                                                       @RequestBody Map<String, Object> body) {
        var action = RequestValues.choice(DataReviewService.Action.class, body.get("action"));
        var projectId = body.get("projectId") == null ? null : RequestValues.text(body.get("projectId"), "projectId");
        var targetId = body.get("targetId") == null ? null : RequestValues.text(body.get("targetId"), "targetId");
        return ResponseEntity.ok(service.resolve(actor, id, action, projectId, targetId));
    }
}
