package com.lorenzodm.librepm.service.plugin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A plugin as its manifest declares it, after {@link PluginManifests#read} accepted it. A plugin is data only: fields
 * of its own on tasks, task types built on the types of the metamodel, and saved task lists. Labels are keyed by
 * language ({@code en} always present).
 */
public record PluginManifest(String id, String name, String version, String description, String author,
                             List<String> permissions, List<Field> fields, List<TypeDef> types, List<View> views) {

    public static final String TASK_FIELDS = "task_fields";
    public static final String TASK_TYPES = "task_types";
    public static final String TASK_VIEWS = "task_views";
    public static final List<String> PERMISSIONS = List.of(TASK_FIELDS, TASK_TYPES, TASK_VIEWS);

    /** A field of the plugin on tasks: {@code text}, {@code number}, {@code date}, {@code boolean} or {@code choice}. */
    public record Field(String key, Map<String, String> label, Map<String, String> help, String type, Integer maxLength,
                        BigDecimal min, BigDecimal max, boolean integer, List<Choice> choices) {}

    public record Choice(String key, Map<String, String> label) {}

    /** A task type of the plugin: a task of {@code baseType} that shows {@code fields}. */
    public record TypeDef(String key, Map<String, String> label, String baseType, List<String> fields) {}

    /**
     * A saved list of the project's tasks: those of {@code types} (plugin types; all when empty) whose status is in
     * {@code statusCategories} (all when empty), with {@code columns} ({@code title}, {@code status}, {@code priority},
     * {@code deadline} or {@code field:<key>}) sorted by {@code sortBy}.
     */
    public record View(String key, Map<String, String> label, List<String> types, List<String> statusCategories,
                       List<String> columns, String sortBy, String sortDirection) {}

    public Optional<Field> field(String key) {
        return fields.stream().filter(f -> f.key().equals(key)).findFirst();
    }

    public Optional<TypeDef> type(String key) {
        return types.stream().filter(t -> t.key().equals(key)).findFirst();
    }

    public Optional<View> view(String key) {
        return views.stream().filter(v -> v.key().equals(key)).findFirst();
    }
}
