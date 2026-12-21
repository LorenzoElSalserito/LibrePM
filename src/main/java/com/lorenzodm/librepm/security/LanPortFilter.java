package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.service.suite.SuitePairing;
import com.lorenzodm.librepm.service.suite.lan.LanConnector;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Set;

/**
 * The first filter of the chain, decided by the local port: on the connector of the local network only
 * {@code /api/suite/v1/**} exists, and {@code POST /pair} only while a code shown here is open; everything else is 404
 * before security, tokens or the profile are looked at. A profile header, a cookie or a session sent there opens
 * nothing: the request goes on without them.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LanPortFilter extends OncePerRequestFilter {

    /** Set on a request that came through the local network. */
    public static final String LAN = "librepm.suite.lan";
    private static final String PREFIX = "/api/suite/v1/";
    private static final Set<String> HIDDEN = Set.of("x-user-id", "cookie");

    private final LanConnector connector;
    private final SuitePairing pairing;

    public LanPortFilter(LanConnector connector, SuitePairing pairing) {
        this.connector = connector;
        this.pairing = pairing;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !connector.receives(request.getLocalAddr(), request.getLocalPort());
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean pair = path.equals(PREFIX + "pair") && "POST".equals(request.getMethod());
        if (!path.startsWith(PREFIX) || path.contains("..") || (pair && !pairing.codeOpen())) {
            response.setStatus(404);
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"code\":\"SUITE_NOT_FOUND\",\"message\":\"Not found\"}");
            return;
        }
        request.setAttribute(LAN, Boolean.TRUE);
        chain.doFilter(new Stripped(request), response);
    }

    /** The request without the profile header, cookies or session of the app. */
    private static final class Stripped extends HttpServletRequestWrapper {
        Stripped(HttpServletRequest request) {
            super(request);
        }

        @Override public String getHeader(String name) { return HIDDEN.contains(name.toLowerCase()) ? null : super.getHeader(name); }
        @Override public Enumeration<String> getHeaders(String name) {
            return HIDDEN.contains(name.toLowerCase()) ? Collections.emptyEnumeration() : super.getHeaders(name);
        }
        @Override public Enumeration<String> getHeaderNames() {
            return Collections.enumeration(Collections.list(super.getHeaderNames()).stream().filter(n -> !HIDDEN.contains(n.toLowerCase())).toList());
        }
        @Override public jakarta.servlet.http.Cookie[] getCookies() { return null; }
        @Override public HttpSession getSession(boolean create) { return null; }
        @Override public HttpSession getSession() { return null; }
        @Override public String getRequestedSessionId() { return null; }
        @Override public boolean isRequestedSessionIdValid() { return false; }
    }
}
