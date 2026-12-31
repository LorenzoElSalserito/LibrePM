package com.lorenzodm.librepm.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller whose every change checks the permission of its own area (TASK_WRITE, BUDGET_WRITE...). Its
 * changes then need PROJECT_READ instead of PROJECT_WRITE from the generic project check, so a catalog role such as
 * Finance Manager or Planner can do what its permissions say without also holding PROJECT_WRITE. On a method it
 * stands for that route only.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ChecksOwnPermissions {
    /**
     * Every read checks a read permission of its own (BUDGET_READ, EVIDENCE_READ...) too, so the generic check
     * stays out entirely: an Auditor reads evidence packs without reading the rest of the project.
     */
    boolean reads() default false;
}
