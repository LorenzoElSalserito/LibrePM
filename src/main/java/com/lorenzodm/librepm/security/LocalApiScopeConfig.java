package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.api.exception.ForbiddenException;
import com.lorenzodm.librepm.service.localapi.LocalApiScope;
import com.lorenzodm.librepm.service.localapi.LocalApiTokens;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

/**
 * Each route of the local API needs the scopes it declares ({@link RequiresScope}). A route that declares none, or
 * that changes data without a {@code :write} scope, is refused: a token of read scopes never reaches a change.
 */
@Configuration
public class LocalApiScopeConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new ScopeCheck()).addPathPatterns(LocalApiFilter.PREFIX + "**");
    }

    static final class ScopeCheck implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            // A path that matches no route is answered 404 by the resource handler.
            if (!(handler instanceof HandlerMethod method)) return true;
            RequiresScope required = method.getMethodAnnotation(RequiresScope.class);
            if (required == null) throw new ForbiddenException("This route is not part of the local API");
            // A route that changes data and declares only read scopes is a mistake: it stays closed.
            boolean reading = "GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod());
            if (!reading && Arrays.stream(required.value()).noneMatch(LocalApiScope::writes)) {
                throw new ForbiddenException("This route changes data without a write scope");
            }
            if (!(request.getAttribute(LocalApiFilter.CALLER) instanceof LocalApiTokens.Caller caller)) {
                throw new ForbiddenException("A personal token is required");
            }
            for (LocalApiScope scope : required.value()) {
                if (!caller.has(scope)) throw new ForbiddenException("This token lacks the scope " + scope.id());
            }
            return true;
        }
    }
}
