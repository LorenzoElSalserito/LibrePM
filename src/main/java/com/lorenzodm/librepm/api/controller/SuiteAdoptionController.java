package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.suite.SuiteAdoption;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Settings › Suite › Adoption, for the profile that paired: read the other app's references, then choose what each
 * type becomes; the proposals wait in "Complete the data". A project shows the references linked to it.
 */
@RestController
@RequestMapping("/api")
public class SuiteAdoptionController {

    private final SuiteAdoption adoption;

    public SuiteAdoptionController(SuiteAdoption adoption) {
        this.adoption = adoption;
    }

    @GetMapping("/suite/adoption")
    public Map<String, Object> types(@CurrentUser String actor) {
        return Map.of("types", adoption.types(actor));
    }

    @PostMapping("/suite/adoption/fetch")
    public Map<String, Object> fetch(@CurrentUser String actor) {
        return Map.of("types", adoption.fetch(actor));
    }

    @PostMapping("/suite/adoption/proposals")
    public Map<String, Object> propose(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        if (!(body.get("choices") instanceof Map<?, ?> raw)) throw new BadRequestException("choices maps each type to PROJECT, PERSON or REFERENCE");
        Map<String, String> choices = new LinkedHashMap<>();
        raw.forEach((type, target) -> choices.put(String.valueOf(type), String.valueOf(target)));
        return adoption.propose(actor, choices);
    }

    @GetMapping("/projects/{projectId}/suite-links")
    public List<Map<String, Object>> projectLinks(@CurrentUser String actor, @PathVariable String projectId) {
        return adoption.projectLinks(actor, projectId);
    }
}
