package com.lorenzodm.librepm.api.dto.request;

public record AddBranchModificationRequest(
        String entityType,
        String entityId,
        String modificationType,
        String oldValueJson,
        String newValueJson
) {}
