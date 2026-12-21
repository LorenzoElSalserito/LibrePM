package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.service.suite.SuitePairing;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * The only way into {@code /api/suite/v1}: {@code Authorization: Suite <token>} of an active pairing. The profile
 * header of the app is not read here. {@code POST /pair} is open, guarded by the pairing code.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class SuiteTokenFilter extends OncePerRequestFilter {

    public static final String PEER = "librepm.suite.peer";
    private static final String PREFIX = "/api/suite/v1/";

    private final SuitePairing pairing;

    public SuiteTokenFilter(SuitePairing pairing) {
        this.pairing = pairing;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !path.startsWith(PREFIX) || ("POST".equals(request.getMethod()) && path.equals(PREFIX + "pair"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith("Suite ") ? header.substring(6).strip() : null;
        var peer = pairing.peerFor(token);
        if (peer.isEmpty()) {
            response.setStatus(401);
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"code\":\"SUITE_UNAUTHORIZED\",\"message\":\"Pair the apps first\"}");
            return;
        }
        request.setAttribute(PEER, peer.get());
        chain.doFilter(request, response);
    }
}
