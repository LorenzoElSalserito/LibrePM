package com.lorenzodm.librepm.api;

import com.lorenzodm.librepm.security.LibrePMPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "librepm.auth.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticatedIdentityE2ETest {
    @Autowired MockMvc mvc;
    @Test void authenticatedSessionCannotImpersonateUrlOrHeaderUser() throws Exception {
        var principal = new UsernamePasswordAuthenticationToken(new LibrePMPrincipal("local-user"), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        mvc.perform(get("/api/users/another-user/projects").with(authentication(principal)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users/local-user/projects").header("X-User-Id", "another-user")
                .with(authentication(principal))).andExpect(status().isForbidden());
        mvc.perform(get("/api/users/local-user/projects/project/messages").with(authentication(principal)))
                .andExpect(status().isForbidden());
    }
}
