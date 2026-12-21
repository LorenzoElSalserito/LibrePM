package com.lorenzodm.librepm.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.ApiErrorResponse;
import com.lorenzodm.librepm.service.localapi.LocalApiRateLimit;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The only way into {@code /api/local/v1}: a request from this computer, while the local API is on, with
 * {@code Authorization: Bearer lpm_...} of a valid personal token, within the requests per minute of the token. The
 * profile header of the app is not read here: the token says who calls.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LocalApiFilter extends OncePerRequestFilter {

    public static final String CALLER = "librepm.localapi.caller";
    public static final String PREFIX = "/api/local/v1/";

    private final LocalApiTokens tokens;
    private final LocalApiRateLimit rateLimit;
    private final ObjectMapper json;

    public LocalApiFilter(LocalApiTokens tokens, LocalApiRateLimit rateLimit, ObjectMapper json) {
        this.tokens = tokens;
        this.rateLimit = rateLimit;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!fromThisComputer(request)) {
            refuse(request, response, 403, "LOCAL_API_LOOPBACK_ONLY", "The local API answers only programs on this computer");
            return;
        }
        if (!tokens.enabled()) {
            refuse(request, response, 404, "LOCAL_API_OFF", "The local API is off: turn it on in Settings");
            return;
        }
        String header = request.getHeader("Authorization");
        String secret = header != null && header.startsWith("Bearer ") ? header.substring(7).strip() : null;
        var caller = tokens.authenticate(secret);
        if (caller.isEmpty()) {
            response.setHeader("WWW-Authenticate", "Bearer");
            refuse(request, response, 401, "LOCAL_API_UNAUTHORIZED", "A valid personal token is required");
            return;
        }
        var decision = rateLimit.take(caller.get().tokenId());
        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        if (!decision.allowed()) {
            response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
            refuse(request, response, 429, "LOCAL_API_RATE_LIMITED", "Too many requests for this token: try again later");
            return;
        }
        request.setAttribute(CALLER, caller.get());
        chain.doFilter(request, response);
    }

    /** The address is the literal IP of the connection, so no name is looked up. */
    private static boolean fromThisComputer(HttpServletRequest request) {
        try {
            return InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private void refuse(HttpServletRequest request, HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(response.getWriter(), ApiErrorResponse.of(status, code, message, request.getRequestURI(), Map.of()));
    }
}
