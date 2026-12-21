package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

/** Routes of the local API are closed unless they declare their scopes, and a change needs a write scope. */
class LocalApiScopeCheckTest {

    static class Routes {
        @RequiresScope(LocalApiScope.WORKITEMS_READ) public void read() {}
        @RequiresScope(LocalApiScope.WORKITEMS_WRITE) public void write() {}
        @RequiresScope({}) public void anyToken() {}
        public void undeclared() {}
    }

    final LocalApiScopeConfig.ScopeCheck check = new LocalApiScopeConfig.ScopeCheck();
    final LocalApiTokens.Caller everything = new LocalApiTokens.Caller("t", "u", EnumSet.allOf(LocalApiScope.class));

    @Test
    void aRouteWithoutScopesIsClosedEvenToATokenWithEveryScope() {
        assertThrows(ForbiddenException.class, () -> run("GET", "undeclared", everything));
    }

    @Test
    void aChangeOnARouteThatDeclaresOnlyReadScopesIsClosed() throws Exception {
        assertTrue(run("GET", "read", everything));
        assertThrows(ForbiddenException.class, () -> run("POST", "read", everything));
        assertThrows(ForbiddenException.class, () -> run("PATCH", "anyToken", everything));
        assertTrue(run("PATCH", "write", everything));
    }

    @Test
    void theTokenMustHoldEveryScopeTheRouteDeclares() throws Exception {
        LocalApiTokens.Caller reader = new LocalApiTokens.Caller("t", "u", EnumSet.of(LocalApiScope.WORKITEMS_READ));
        assertTrue(run("GET", "read", reader));
        assertTrue(run("GET", "anyToken", reader));
        assertThrows(ForbiddenException.class, () -> run("PATCH", "write", reader));
        assertThrows(ForbiddenException.class, () -> run("GET", "read", null));
    }

    boolean run(String method, String route, LocalApiTokens.Caller caller) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api/local/v1/x");
        if (caller != null) request.setAttribute(LocalApiFilter.CALLER, caller);
        HandlerMethod handler = new HandlerMethod(new Routes(), Routes.class.getMethod(route));
        return check.preHandle(request, new MockHttpServletResponse(), handler);
    }
}
