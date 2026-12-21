package com.lorenzodm.librepm.security;

import org.springframework.core.MethodParameter;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Resolves {@code @CurrentUser}: the profile of the authenticated session when sign-in is on, otherwise the profile the
 * desktop app names in the X-User-Id header (the backend listens on loopback only).
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String USER_ID_HEADER = "X-User-Id";

    @Override
    public boolean supportsParameter(@NonNull MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && String.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            @NonNull MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            @NonNull NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        // Authenticated sessions always take precedence over client-supplied identity.
        var authenticated = CurrentUserUtils.getUserIdOrNull();
        if (authenticated.isPresent()) return authenticated.get();

        // Desktop app: the profile chosen in the app, named in the header.
        String headerUserId = webRequest.getHeader(USER_ID_HEADER);
        if (headerUserId != null && !headerUserId.isBlank()) {
            return headerUserId.trim();
        }
        throw new IllegalStateException("Utente non autenticato (LibrePM). Invia header '" + USER_ID_HEADER + "'.");
    }
}