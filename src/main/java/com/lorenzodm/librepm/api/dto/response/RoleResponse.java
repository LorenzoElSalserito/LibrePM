package com.lorenzodm.librepm.api.dto.response;

import java.time.Instant;
import java.util.List;

/** A role of the registry; {@code system} roles ship with LibrePM and are read-only. */
public record RoleResponse(
        String id,
        String name,
        String description,
        List<String> permissions,
        boolean system,
        String createdBy,
        Instant createdAt
) {}
