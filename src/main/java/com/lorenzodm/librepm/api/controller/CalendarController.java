package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.CalendarService;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    private final CalendarService calendarService;
    private final ProjectAccess access;

    public CalendarController(CalendarService calendarService, ProjectAccess access) {
        this.calendarService = calendarService;
        this.access = access;
    }

    @GetMapping(value = "/{userId}/feed.ics", produces = "text/calendar")
    public ResponseEntity<String> getFeed(@PathVariable String userId, @RequestParam String token) {
        String ics = calendarService.generateIcsFeed(userId, token);
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"librepm.ics\"")
                .contentType(MediaType.parseMediaType("text/calendar"))
                .body(ics);
    }

    @PostMapping("/{userId}/rotate-token")
    public ResponseEntity<Map<String, String>> rotateToken(@CurrentUser String actor, @PathVariable String userId) {
        // The new token is returned: only its own person may create it.
        access.requireSelf(actor, userId);
        String newToken = calendarService.rotateToken(userId);
        return ResponseEntity.ok(Map.of("token", newToken));
    }
}
