package com.lorenzodm.librepm.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** No web sign-in ships: with sign-in on nothing logs in and the API refuses every request without a session. */
@SpringBootTest(properties = "librepm.auth.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebSignInRemovedE2ETest {
    @Autowired MockMvc mvc;

    @Test
    void noProviderSignInAndNoSessionMeansNoApi() throws Exception {
        // A request without a session is refused, even when it names a profile.
        int projects = mvc.perform(get("/api/users/someone/projects").header("X-User-Id", "someone")).andReturn().getResponse().getStatus();
        assertTrue(projects == 401 || projects == 403, "status " + projects);
        // The sign-in address is no longer public, and the provider routes redirect nowhere.
        int loginUrl = mvc.perform(get("/api/auth/login-url")).andReturn().getResponse().getStatus();
        assertTrue(loginUrl == 401 || loginUrl == 403, "login-url " + loginUrl);
        for (String path : new String[] {"/oauth2/authorization/librepm", "/login/oauth2/code/librepm"}) {
            var response = mvc.perform(get(path)).andReturn().getResponse();
            assertFalse(response.getStatus() >= 300 && response.getStatus() < 400, path + " redirects to " + response.getHeader("Location"));
        }
    }
}
