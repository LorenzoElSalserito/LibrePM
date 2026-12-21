package com.lorenzodm.librepm.service.localapi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Requests per token in a window of one minute ({@code librepm.local-api.requests-per-minute}, 120 by default). Kept
 * in memory: a restart of the app starts every window again.
 */
@Component
public class LocalApiRateLimit {

    private static final long WINDOW_MILLIS = 60_000;

    /** Whether the request may go on and, when it may not, the seconds until the window ends. */
    public record Decision(boolean allowed, int limit, int remaining, long retryAfterSeconds) {}

    private record Window(long start, int count) {}

    private final int limit;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public LocalApiRateLimit(@Value("${librepm.local-api.requests-per-minute:120}") int limit) {
        this.limit = limit;
    }

    public Decision take(String tokenId) {
        long now = System.currentTimeMillis();
        Window window = windows.compute(tokenId, (id, w) ->
                w == null || now - w.start() >= WINDOW_MILLIS ? new Window(now, 1) : new Window(w.start(), w.count() + 1));
        if (window.count() <= limit) return new Decision(true, limit, limit - window.count(), 0);
        long retry = Math.max(1, (window.start() + WINDOW_MILLIS - now + 999) / 1000);
        return new Decision(false, limit, 0, retry);
    }
}
