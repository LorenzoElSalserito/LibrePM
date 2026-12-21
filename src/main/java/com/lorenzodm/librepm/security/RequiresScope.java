package com.lorenzodm.librepm.security;

import com.lorenzodm.librepm.service.localapi.LocalApiScope;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The scopes a route of the local API needs, all of them; an empty list ({@code @RequiresScope({})}) admits any valid
 * token. A route of {@code /api/local/v1} without the annotation is refused to every token, so a new route is closed
 * until it says what it needs.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresScope {
    LocalApiScope[] value();
}
