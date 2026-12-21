package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.dto.request.StopFocusSessionRequest;
import com.lorenzodm.librepm.api.dto.response.FocusSessionResponse;
import com.lorenzodm.librepm.api.dto.response.TimeEntryResponse;
import com.lorenzodm.librepm.api.mapper.FocusSessionMapper;
import com.lorenzodm.librepm.api.mapper.TimeEntryMapper;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.FocusSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The person's running timer: only their own. */
@RestController
@RequestMapping("/api/users/{userId}/focus-sessions")
public class FocusSessionController {

    private final FocusSessionService service;
    private final FocusSessionMapper mapper;
    private final TimeEntryMapper entries;

    public FocusSessionController(FocusSessionService service, FocusSessionMapper mapper, TimeEntryMapper entries) {
        this.service = service;
        this.mapper = mapper;
        this.entries = entries;
    }

    @PostMapping("/tasks/{taskId}/start")
    public ResponseEntity<FocusSessionResponse> start(@CurrentUser String actor, @PathVariable String userId,
                                                      @PathVariable String taskId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(service.start(actor, userId, taskId)));
    }

    /** 200 with the saved time entry, or 204 when the time was discarded. */
    @PostMapping("/{sessionId}/stop")
    public ResponseEntity<TimeEntryResponse> stop(@CurrentUser String actor, @PathVariable String userId,
                                                  @PathVariable String sessionId,
                                                  @Valid @RequestBody StopFocusSessionRequest req) {
        return service.stop(actor, userId, sessionId, req)
                .map(entry -> ResponseEntity.ok(entries.toResponse(entry)))
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/running")
    public List<FocusSessionResponse> running(@CurrentUser String actor, @PathVariable String userId) {
        return service.running(actor, userId).stream().map(mapper::toResponse).toList();
    }
}
