package com.lorenzodm.librepm.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lorenzodm.librepm.service.localapi.LocalApiRateLimit;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.EnumSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** The gate of the local API: this computer only, the switch, the token and the requests per minute, in this order. */
class LocalApiFilterTest {

    final LocalApiTokens tokens = mock(LocalApiTokens.class);
    final LocalApiFilter filter = new LocalApiFilter(tokens, new LocalApiRateLimit(2), new ObjectMapper().registerModule(new JavaTimeModule()));
    final LocalApiTokens.Caller caller = new LocalApiTokens.Caller("token-1", "user-1", EnumSet.of(LocalApiScope.PROJECTS_READ));

    @Test
    void aRequestFromAnotherComputerIsRefusedBeforeAnythingElse() throws Exception {
        for (String address : new String[] {"192.168.1.20", "10.0.0.5", "100.64.0.1", "fe80::1"}) {
            MockHttpServletResponse response = run(request(address, "lpm_x"));
            assertEquals(403, response.getStatus(), address);
            assertTrue(response.getContentAsString().contains("LOCAL_API_LOOPBACK_ONLY"));
        }
        verifyNoInteractions(tokens);
    }

    @Test
    void loopbackInBothFamiliesPassesWithAValidToken() throws Exception {
        when(tokens.enabled()).thenReturn(true);
        when(tokens.authenticate("lpm_ok")).thenReturn(Optional.of(caller));
        for (String address : new String[] {"127.0.0.1", "::1"}) {
            MockHttpServletRequest request = request(address, "lpm_ok");
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request, new MockHttpServletResponse(), chain);
            assertSame(request, chain.getRequest(), address);
            assertSame(caller, request.getAttribute(LocalApiFilter.CALLER));
        }
    }

    @Test
    void offMissingTokenAndTooManyRequests() throws Exception {
        when(tokens.enabled()).thenReturn(false);
        assertEquals(404, run(request("127.0.0.1", "lpm_ok")).getStatus());
        verify(tokens, never()).authenticate(any());

        when(tokens.enabled()).thenReturn(true);
        MockHttpServletRequest suiteToken = request("127.0.0.1", null);
        suiteToken.addHeader("Authorization", "Suite lpm_ok");
        MockHttpServletResponse unauthorized = run(suiteToken);
        assertEquals(401, unauthorized.getStatus());
        assertEquals("Bearer", unauthorized.getHeader("WWW-Authenticate"));

        when(tokens.authenticate("lpm_ok")).thenReturn(Optional.of(caller));
        assertEquals(200, run(request("127.0.0.1", "lpm_ok")).getStatus());
        assertEquals(200, run(request("127.0.0.1", "lpm_ok")).getStatus());
        MockHttpServletResponse limited = run(request("127.0.0.1", "lpm_ok"));
        assertEquals(429, limited.getStatus());
        assertNotNull(limited.getHeader("Retry-After"));
        assertEquals("0", limited.getHeader("X-RateLimit-Remaining"));
    }

    @Test
    void otherPathsAreNotFiltered() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/projects");
        request.setRemoteAddr("192.168.1.20");
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertSame(request, chain.getRequest());
        verifyNoInteractions(tokens);
    }

    MockHttpServletRequest request(String address, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/local/v1/me");
        request.setRemoteAddr(address);
        if (token != null) request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    MockHttpServletResponse run(MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
