package com.lorenzodm.librepm.service.localapi;

import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.AppPreference;
import com.lorenzodm.librepm.core.entity.PersonalAccessToken;
import com.lorenzodm.librepm.repository.AppPreferenceRepository;
import com.lorenzodm.librepm.repository.PersonalAccessTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static com.lorenzodm.librepm.util.Digests.sha256Hex;

/**
 * The switch of the local API and the personal tokens of each profile. The API is off until a profile turns it on
 * and accepts the warning; while it is off no token is accepted. A token is shown once, at creation: only its SHA-256
 * is kept. It expires after the days chosen (at most a year) and can be revoked by the profile that created it.
 */
@Service
@Transactional
public class LocalApiTokens {

    public static final String PREFIX = "lpm_";
    public static final Set<Integer> EXPIRY_DAYS = Set.of(7, 30, 90, 365);
    static final String ENABLED_BY = "local_api_enabled_by";
    static final int MAX_ACTIVE_TOKENS = 20;
    static final int NAME_MAX_LENGTH = 80;
    /** Last use is written at most once a minute, so a busy token does not write on every request. */
    private static final Duration LAST_USE_GRANULARITY = Duration.ofMinutes(1);

    /** Who calls: the profile of the token and its scopes. */
    public record Caller(String tokenId, String userId, Set<LocalApiScope> scopes) {
        public boolean has(LocalApiScope scope) { return scopes.contains(scope); }
    }

    private final PersonalAccessTokenRepository tokens;
    private final AppPreferenceRepository preferences;
    private final SecureRandom random = new SecureRandom();

    public LocalApiTokens(PersonalAccessTokenRepository tokens, AppPreferenceRepository preferences) {
        this.tokens = tokens;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public boolean enabled() {
        return preferences.findByKey(ENABLED_BY).map(p -> !p.getValue().isBlank()).orElse(false);
    }

    /** Who turned the API on and when, or empty while it is off. */
    @Transactional(readOnly = true)
    public Optional<AppPreference> enabledBy() {
        return preferences.findByKey(ENABLED_BY).filter(p -> !p.getValue().isBlank());
    }

    /** Turning the API on needs the warning accepted ({@code acknowledged}); turning it off needs nothing. */
    public void setEnabled(String actor, boolean on, boolean acknowledged) {
        if (on && !acknowledged) throw new BadRequestException("Read and accept the warning before turning on the local API");
        if (on == enabled()) return;
        AppPreference preference = preferences.findByKey(ENABLED_BY).orElseGet(() -> new AppPreference(ENABLED_BY, ""));
        preference.setValue(on ? actor : "");
        preferences.save(preference);
    }

    /** Creates a token for the actor; the returned text is the only time the token is shown. */
    public Created create(String actor, String name, Collection<String> scopeIds, Integer expiresInDays) {
        String label = name == null ? "" : name.strip();
        if (label.isEmpty() || label.length() > NAME_MAX_LENGTH) throw new BadRequestException("Give the token a name of up to " + NAME_MAX_LENGTH + " characters");
        if (expiresInDays == null || !EXPIRY_DAYS.contains(expiresInDays)) throw new BadRequestException("Choose an expiry of 7, 30, 90 or 365 days");
        Set<LocalApiScope> scopes = parseScopes(scopeIds);
        if (tokens.countByUserIdAndRevokedAtIsNull(actor) >= MAX_ACTIVE_TOKENS) {
            throw new ConflictException("Revoke a token before creating another: at most " + MAX_ACTIVE_TOKENS + " per profile");
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String secret = PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        PersonalAccessToken token = new PersonalAccessToken();
        token.setUserId(actor);
        token.setName(label);
        token.setTokenHash(sha256Hex(secret));
        token.setTokenHint(secret.substring(secret.length() - 4));
        token.setScopes(String.join(",", scopes.stream().map(LocalApiScope::id).toList()));
        token.setExpiresAt(token.getCreatedAt().plus(Duration.ofDays(expiresInDays)));
        return new Created(tokens.save(token), secret);
    }

    public record Created(PersonalAccessToken token, String secret) {}

    @Transactional(readOnly = true)
    public List<PersonalAccessToken> list(String actor) {
        return tokens.findByUserIdAndRevokedAtIsNullOrderByCreatedAtDesc(actor);
    }

    /** Revokes a token of the actor; a token of another profile is reported as missing. */
    public void revoke(String actor, String tokenId) {
        PersonalAccessToken token = tokens.findById(tokenId)
                .filter(t -> t.getRevokedAt() == null && t.getUserId().equals(actor))
                .orElseThrow(() -> new ResourceNotFoundException("Token not found"));
        token.setRevokedAt(Instant.now());
    }

    /** The caller of a presented token, when the token is known, not revoked and not expired. */
    public Optional<Caller> authenticate(String secret) {
        if (secret == null || !secret.startsWith(PREFIX)) return Optional.empty();
        Instant now = Instant.now();
        return tokens.findByTokenHashAndRevokedAtIsNull(sha256Hex(secret))
                .filter(t -> t.getExpiresAt().isAfter(now))
                .map(t -> {
                    if (t.getLastUsedAt() == null || t.getLastUsedAt().plus(LAST_USE_GRANULARITY).isBefore(now)) t.setLastUsedAt(now);
                    return new Caller(t.getId(), t.getUserId(), scopesOf(t));
                });
    }

    public static Set<LocalApiScope> scopesOf(PersonalAccessToken token) {
        Set<LocalApiScope> scopes = EnumSet.noneOf(LocalApiScope.class);
        for (String id : token.getScopes().split(",")) LocalApiScope.of(id).ifPresent(scopes::add);
        return scopes;
    }

    private static Set<LocalApiScope> parseScopes(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) throw new BadRequestException("Choose at least one scope");
        Set<LocalApiScope> scopes = EnumSet.noneOf(LocalApiScope.class);
        for (String id : ids) {
            scopes.add(LocalApiScope.of(id).orElseThrow(() -> new BadRequestException("Unknown scope: " + id)));
        }
        return scopes;
    }
}
