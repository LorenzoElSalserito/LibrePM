package com.lorenzodm.librepm.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/**
 * Spring Security configuration for LibrePM
 *
 * @author Lorenzo DM
 * @since 1.0.0
 * @updated 0.3.0 - Aggiunti endpoint bootstrap accessibili senza auth
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthProperties authProperties
    ) throws Exception {

        http.cors(Customizer.withDefaults());

        // With auth disabled (desktop/dev) allow everything so development is not blocked,
        // but keep CSRF off since it makes no sense without a session.
        if (!authProperties.isEnabled()) {
            http.csrf(csrf -> csrf.disable());
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            http.httpBasic(basic -> basic.disable());
            return http.build();
        }

        // Auth enabled: session-based, with the CSRF cookie (XSRF-TOKEN)
        http.csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                // Webhooks come from GitHub or GitLab, without a session: their signature is checked instead.
                // The other app of the suite presents its pairing token, without a session either, and so do the
                // programs that call the local API with a personal token.
                .ignoringRequestMatchers("/api/webhooks/**", "/api/suite/v1/**", "/api/local/v1/**")
        );

        http.authorizeHttpRequests(auth -> auth
                // Public endpoints (always open)
                .requestMatchers(
                        "/error",
                        "/actuator/health",
                        "/actuator/info",
                        "/api/auth/csrf",
                        "/api/health"
                ).permitAll()
                // Bootstrap endpoints (open without authentication, for onboarding)
                .requestMatchers(
                        "/api/bootstrap",
                        "/api/bootstrap/**"
                ).permitAll()
                // Base users endpoint (for the profile list)
                .requestMatchers(
                        "/api/users"
                ).permitAll()
                // Signed webhooks from code repositories (signature verified by CodeWebhookController)
                .requestMatchers("/api/webhooks/**").permitAll()
                // Suite channel: SuiteTokenFilter requires the token of a pairing (POST /pair is guarded by its code)
                .requestMatchers("/api/suite/v1/**").permitAll()
                // Local API: LocalApiFilter requires a personal token while the API is on
                .requestMatchers("/api/local/v1/**").permitAll()
                // All other API endpoints require authentication
                .requestMatchers("/api/**").authenticated()
                // Static (frontend) requests are always allowed
                .anyRequest().permitAll()
        );

        http.logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .deleteCookies("JSESSIONID", "XSRF-TOKEN")
                .invalidateHttpSession(true)
        );

        http.httpBasic(basic -> basic.disable());

        return http.build();
    }
}