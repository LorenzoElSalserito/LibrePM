package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.repository.ProjectRepository;
import com.lorenzodm.librepm.service.PermissionChecker;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Guards every route of a project ({projectId} in the path). With sign-in on, the URL and header user must be the
 * signed-in one. In every mode, whoever the request names (the signed-in user, or in the desktop app the X-User-Id
 * header and the {userId} of the path) must be able to read the project, and to write it for a change, unless the
 * controller checks the permission of its own area ({@link ChecksOwnPermissions}). A desktop request that names
 * nobody is left to the route, which refuses it as before.
 */
@Configuration
public class AuthenticatedIdentityConfig implements WebMvcConfigurer {
    private static final Set<String> READING = Set.of("GET", "HEAD", "OPTIONS");

    private final AuthProperties auth;
    private final PermissionChecker permissions;
    private final ProjectRepository projects;

    public AuthenticatedIdentityConfig(AuthProperties auth, PermissionChecker permissions, ProjectRepository projects) {
        this.auth = auth;
        this.permissions = permissions;
        this.projects = projects;
    }

    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                Object variables = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
                Map<?, ?> path = variables instanceof Map<?, ?> map ? map : Map.of();
                String userId = (String) path.get("userId");
                String projectId = (String) path.get("projectId");
                String header = request.getHeader("X-User-Id");

                Set<String> actors = new LinkedHashSet<>();
                if (auth.isEnabled()) {
                    var identity = CurrentUserUtils.getUserIdOrNull();
                    if ((userId != null && !identity.filter(userId::equals).isPresent()) ||
                            (header != null && !identity.filter(header::equals).isPresent())) {
                        throw new ForbiddenException("Authenticated identity does not match requested user");
                    }
                    if (projectId == null) return true;
                    actors.add(identity.orElseThrow(() -> new ForbiddenException("Authenticated identity required")));
                } else {
                    // An unknown project is left to the route, which answers 404 as before.
                    if (projectId == null || !projects.existsById(projectId)) return true;
                    if (header != null && !header.isBlank()) actors.add(header.trim());
                    if (userId != null) actors.add(userId);
                    if (actors.isEmpty()) return true;
                }
                ChecksOwnPermissions own = null;
                if (handler instanceof HandlerMethod method) {
                    own = method.getMethodAnnotation(ChecksOwnPermissions.class);
                    if (own == null) own = method.getBeanType().getAnnotation(ChecksOwnPermissions.class);
                }
                if (own != null && own.reads()) return true;
                boolean ownChecks = own != null;
                // Whoever cannot read the project reaches none of its routes. A change also needs PROJECT_WRITE,
                // unless the controller checks the permission of its own area (TASK_WRITE, BUDGET_WRITE...).
                String needed = READING.contains(request.getMethod()) || ownChecks ? "PROJECT_READ" : "PROJECT_WRITE";
                for (String actor : actors) permissions.requirePermission(actor, projectId, needed);
                return true;
            }
        }).addPathPatterns("/api/**")
                // The local API acts for the profile of the personal token and checks its permissions itself.
                .excludePathPatterns(LocalApiFilter.PREFIX + "**");
    }
}
