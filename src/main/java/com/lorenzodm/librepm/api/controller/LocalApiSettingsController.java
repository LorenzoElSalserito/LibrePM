package com.lorenzodm.librepm.api.controller;

import com.lorenzodm.librepm.core.entity.PersonalAccessToken;
import com.lorenzodm.librepm.repository.UserRepository;
import com.lorenzodm.librepm.security.CurrentUser;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

/**
 * Settings › Local API: the switch of the installation (off by default, on only with the warning accepted) and the
 * personal tokens of the profile, each shown once when created.
 */
@RestController
@RequestMapping("/api/local-api")
public class LocalApiSettingsController {

    private final LocalApiTokens tokens;
    private final UserRepository users;
    private final Environment environment;

    public LocalApiSettingsController(LocalApiTokens tokens, UserRepository users, Environment environment) {
        this.tokens = tokens;
        this.users = users;
        this.environment = environment;
    }

    @GetMapping
    public Map<String, Object> status(@CurrentUser String actor) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("enabled", tokens.enabled());
        tokens.enabledBy().ifPresent(p -> {
            out.put("enabledAt", p.getUpdatedAt());
            out.put("enabledByName", users.findById(p.getValue()).map(u -> u.getDisplayName() != null ? u.getDisplayName() : u.getUsername()).orElse(null));
        });
        out.put("baseUrl", baseUrl(environment));
        out.put("scopes", Arrays.stream(LocalApiScope.values()).map(LocalApiScope::id).toList());
        out.put("expiryDays", new TreeSet<>(LocalApiTokens.EXPIRY_DAYS));
        out.put("tokens", tokens.list(actor).stream().map(LocalApiSettingsController::tokenView).toList());
        return out;
    }

    /** {@code {"enabled": true, "acknowledged": true}} turns the API on; {@code {"enabled": false}} turns it off. */
    @PutMapping
    public Map<String, Object> setEnabled(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        tokens.setEnabled(actor, Boolean.TRUE.equals(body.get("enabled")), Boolean.TRUE.equals(body.get("acknowledged")));
        return status(actor);
    }

    /** The answer carries the token in {@code secret}: the only time it is shown. */
    @PostMapping("/tokens")
    public ResponseEntity<Map<String, Object>> create(@CurrentUser String actor, @RequestBody Map<String, Object> body) {
        Object scopes = body.get("scopes");
        List<String> ids = scopes instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
        Object days = body.get("expiresInDays");
        LocalApiTokens.Created created = tokens.create(actor, body.get("name") instanceof String name ? name : null, ids,
                days instanceof Integer d ? d : null);
        Map<String, Object> out = tokenView(created.token());
        out.put("secret", created.secret());
        return ResponseEntity.status(HttpStatus.CREATED).body(out);
    }

    @DeleteMapping("/tokens/{tokenId}")
    public ResponseEntity<Void> revoke(@CurrentUser String actor, @PathVariable String tokenId) {
        tokens.revoke(actor, tokenId);
        return ResponseEntity.noContent().build();
    }

    /** The address of the local API on this computer, as programs reach it. */
    static String baseUrl(Environment environment) {
        return "http://127.0.0.1:" + environment.getProperty("local.server.port", "8080") + "/api/local/v1";
    }

    private static Map<String, Object> tokenView(PersonalAccessToken token) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", token.getId());
        out.put("name", token.getName());
        out.put("hint", token.getTokenHint());
        out.put("scopes", LocalApiTokens.scopesOf(token).stream().map(LocalApiScope::id).toList());
        out.put("createdAt", token.getCreatedAt());
        out.put("expiresAt", token.getExpiresAt());
        out.put("expired", !token.getExpiresAt().isAfter(Instant.now()));
        out.put("lastUsedAt", token.getLastUsedAt());
        return out;
    }
}
