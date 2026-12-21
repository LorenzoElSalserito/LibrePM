package com.lorenzodm.librepm.service.plugin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.api.exception.ResourceNotFoundException;
import com.lorenzodm.librepm.core.entity.*;
import com.lorenzodm.librepm.repository.*;
import com.lorenzodm.librepm.service.ProjectAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Declarative plugins: installed for the whole installation after the person has seen what the plugin adds, turned
 * on project by project by who manages the project, and removed with everything they stored. A plugin adds fields to
 * tasks, task types built on the metamodel's types and saved task lists; their values live apart from the tasks'
 * own columns, so a plugin never changes or reads anything else.
 */
@Service
@Transactional
public class Plugins {

    /** The value key that holds a task's plugin type. */
    public static final String TYPE_KEY = "@type";

    private final InstalledPluginRepository plugins;
    private final PluginProjectRepository projects;
    private final PluginTaskValueRepository values;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final ProjectAccess access;
    private final ObjectMapper json;

    public Plugins(InstalledPluginRepository plugins, PluginProjectRepository projects, PluginTaskValueRepository values,
                   TaskRepository tasks, UserRepository users, ProjectAccess access, ObjectMapper json) {
        this.plugins = plugins;
        this.projects = projects;
        this.values = values;
        this.tasks = tasks;
        this.users = users;
        this.access = access;
        this.json = json;
    }

    /** What installing the manifest would do: the problems that keep it out, or what it adds and asks. */
    @Transactional(readOnly = true)
    public Map<String, Object> preview(String manifestText) {
        PluginManifests.Result result = PluginManifests.read(manifestText);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("valid", result.valid());
        out.put("problems", result.problems());
        if (!result.valid()) return out;
        PluginManifest manifest = result.manifest();
        out.put("plugin", manifest);
        Optional<InstalledPlugin> installed = plugins.findById(manifest.id());
        if (installed.isPresent()) {
            PluginManifest current = manifest(installed.get());
            out.put("installedVersion", current.version());
            out.put("newer", newer(manifest.version(), current.version()));
            out.put("removedFields", current.fields().stream().map(PluginManifest.Field::key)
                    .filter(key -> manifest.field(key).isEmpty()).toList());
            out.put("removedTypes", current.types().stream().map(PluginManifest.TypeDef::key)
                    .filter(key -> manifest.type(key).isEmpty()).toList());
        }
        return out;
    }

    /** Installs the manifest, or upgrades an older version: values the new version no longer accepts are removed. */
    public InstalledPlugin install(String actor, String manifestText, boolean acknowledged) {
        PluginManifests.Result result = PluginManifests.read(manifestText);
        if (!result.valid()) throw new BadRequestException("The manifest is not valid: " + String.join("; ", result.problems()));
        if (!acknowledged) throw new BadRequestException("Confirm what the plugin adds before installing it");
        PluginManifest manifest = result.manifest();
        InstalledPlugin plugin = plugins.findById(manifest.id()).orElse(null);
        if (plugin != null && !newer(manifest.version(), plugin.getVersion())) {
            throw new ConflictException("Version " + plugin.getVersion() + " of this plugin is installed: install a newer version or remove it first");
        }
        if (plugin == null) {
            plugin = new InstalledPlugin(manifest.id());
            plugin.setInstalledBy(actor);
        }
        plugin.setName(manifest.name());
        plugin.setVersion(manifest.version());
        plugin.setManifest(write(manifest));
        plugin.setUpdatedAt(java.time.Instant.now());
        InstalledPlugin saved = plugins.save(plugin);
        for (PluginTaskValue value : values.findByPluginId(manifest.id())) {
            if (!stillValid(manifest, value)) values.delete(value);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<InstalledPlugin> list() {
        return plugins.findAllByOrderByNameAsc();
    }

    /** How many projects use the plugin and how many values it keeps: shown before removing it. */
    @Transactional(readOnly = true)
    public Map<String, Long> usage(String pluginId) {
        return Map.of("projects", projects.countByPluginId(pluginId), "values", values.countByPluginId(pluginId));
    }

    /** Removes the plugin, the projects' choice of it and every value it stored. */
    public void remove(String pluginId) {
        InstalledPlugin plugin = plugins.findById(pluginId).orElseThrow(() -> new ResourceNotFoundException("No such plugin"));
        values.deleteByPluginId(pluginId);
        projects.deleteByPluginId(pluginId);
        plugins.delete(plugin);
    }

    /** The installed plugins with whether the project turned each on, and whether the actor may change that. */
    @Transactional(readOnly = true)
    public Map<String, Object> forProject(String actor, String projectId) {
        access.require(actor, projectId, "PROJECT_READ");
        Set<String> on = new HashSet<>(projects.findByProjectId(projectId).stream().map(PluginProject::getPluginId).toList());
        List<Map<String, Object>> out = new ArrayList<>();
        for (InstalledPlugin plugin : plugins.findAllByOrderByNameAsc()) {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("plugin", manifest(plugin));
            view.put("enabled", on.contains(plugin.getId()));
            out.add(view);
        }
        return Map.of("canManage", access.manages(actor, projectId), "plugins", out);
    }

    /** Who manages the project turns a plugin on or off there; off keeps the values for when it comes back. */
    public void setEnabled(String actor, String projectId, String pluginId, boolean enabled) {
        access.requireManager(actor, projectId);
        if (!plugins.existsById(pluginId)) throw new ResourceNotFoundException("No such plugin");
        Optional<PluginProject> current = projects.findByPluginIdAndProjectId(pluginId, projectId);
        if (enabled && current.isEmpty()) projects.save(new PluginProject(pluginId, projectId, actor));
        if (!enabled) current.ifPresent(projects::delete);
    }

    /** The plugin values of the task, by plugin, for the plugins its project has on. */
    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> values(String actor, String projectId, String taskId) {
        access.require(actor, projectId, "PROJECT_READ");
        Task task = task(projectId, taskId);
        Map<String, PluginManifest> on = enabled(projectId);
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (String pluginId : on.keySet()) out.put(pluginId, new LinkedHashMap<>());
        for (PluginTaskValue value : values.findByTaskId(task.getId())) {
            PluginManifest manifest = on.get(value.getPluginId());
            if (manifest != null) out.get(value.getPluginId()).put(value.getFieldKey(), typed(manifest, value.getFieldKey(), value.getValue()));
        }
        return out;
    }

    /**
     * Sets the given values of one plugin on the task; {@code null} clears one. {@link #TYPE_KEY} takes one of the
     * plugin's types, whose base type must be the task's. A field listed by a type applies only to tasks of that type.
     */
    public Map<String, Map<String, Object>> setValues(String actor, String projectId, String taskId, String pluginId, Map<String, JsonNode> changes) {
        access.require(actor, projectId, "TASK_WRITE");
        Task task = task(projectId, taskId);
        PluginManifest manifest = enabled(projectId).get(pluginId);
        if (manifest == null) throw new BadRequestException("The plugin is not on in this project");
        Map<String, PluginTaskValue> stored = new HashMap<>();
        for (PluginTaskValue value : values.findByTaskId(task.getId())) if (value.getPluginId().equals(pluginId)) stored.put(value.getFieldKey(), value);

        String typeKey = changes.containsKey(TYPE_KEY)
                ? (changes.get(TYPE_KEY) == null || changes.get(TYPE_KEY).isNull() ? null : changes.get(TYPE_KEY).asText())
                : Optional.ofNullable(stored.get(TYPE_KEY)).map(PluginTaskValue::getValue).orElse(null);
        if (typeKey != null) {
            PluginManifest.TypeDef type = manifest.type(typeKey).orElseThrow(() -> new BadRequestException("No type " + typeKey + " in the plugin"));
            if (task.getType() == null || !task.getType().name().equals(type.baseType())) {
                throw new BadRequestException("The task is not of type " + type.baseType());
            }
        }
        for (Map.Entry<String, JsonNode> change : changes.entrySet()) {
            String key = change.getKey();
            JsonNode raw = change.getValue();
            if (raw == null || raw.isNull()) {
                Optional.ofNullable(stored.remove(key)).ifPresent(values::delete);
                continue;
            }
            String canonical;
            if (TYPE_KEY.equals(key)) {
                canonical = typeKey;
            } else {
                PluginManifest.Field field = manifest.field(key).orElseThrow(() -> new BadRequestException("No field " + key + " in the plugin"));
                if (!applies(manifest, field.key(), typeKey)) throw new BadRequestException("The field " + key + " is not part of this task's type");
                canonical = canonical(field, raw);
            }
            PluginTaskValue value = stored.computeIfAbsent(key, k -> new PluginTaskValue(pluginId, projectId, task.getId(), k));
            value.setValue(canonical);
            values.save(value);
        }
        return values(actor, projectId, taskId);
    }

    /** A saved list of the plugin: its columns, then a row per matching task. */
    @Transactional(readOnly = true)
    public Map<String, Object> view(String actor, String projectId, String pluginId, String viewKey) {
        access.require(actor, projectId, "PROJECT_READ");
        PluginManifest manifest = enabled(projectId).get(pluginId);
        if (manifest == null) throw new ResourceNotFoundException("The plugin is not on in this project");
        PluginManifest.View view = manifest.view(viewKey).orElseThrow(() -> new ResourceNotFoundException("No such view"));
        Map<String, Map<String, String>> byTask = new HashMap<>();
        for (PluginTaskValue value : values.findByProjectIdAndPluginId(projectId, pluginId)) {
            byTask.computeIfAbsent(value.getTaskId(), k -> new HashMap<>()).put(value.getFieldKey(), value.getValue());
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Task task : tasks.findByProjectId(projectId)) {
            if (task.isArchived() && !view.statusCategories().contains("ARCHIVED")) continue;
            Map<String, String> own = byTask.getOrDefault(task.getId(), Map.of());
            if (!view.types().isEmpty() && !view.types().contains(own.get(TYPE_KEY))) continue;
            String category = task.getStatus() == null || task.getStatus().getCategory() == null ? null : task.getStatus().getCategory().name();
            if (!view.statusCategories().isEmpty() && !view.statusCategories().contains(category)) continue;
            Map<String, Object> cells = new LinkedHashMap<>();
            for (String column : view.columns()) cells.put(column, cell(manifest, task, own, column));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("taskId", task.getId());
            row.put("cells", cells);
            rows.add(row);
        }
        if (view.sortBy() != null) {
            Comparator<Map<String, Object>> order = Comparator.comparing(row -> sortable(((Map<?, ?>) row.get("cells")).get(view.sortBy())),
                    Comparator.nullsLast(Comparator.naturalOrder()));
            rows.sort("desc".equals(view.sortDirection()) ? order.reversed() : order);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("view", view);
        out.put("rows", rows);
        return out;
    }

    /** The values of a task go with it. */
    public void taskRemoved(String taskId) {
        values.deleteByTaskId(taskId);
    }

    /** The values and the choices of a project go with it. */
    public void projectRemoved(String projectId) {
        values.deleteByProjectId(projectId);
        projects.deleteByProjectId(projectId);
    }

    public PluginManifest manifest(InstalledPlugin plugin) {
        try {
            return json.readValue(plugin.getManifest(), PluginManifest.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored manifest of " + plugin.getId() + " cannot be read", e);
        }
    }

    public String installedByName(InstalledPlugin plugin) {
        return plugin.getInstalledBy() == null ? null : users.findById(plugin.getInstalledBy()).map(User::getDisplayName).orElse(null);
    }

    /** Whether version {@code a} is later than {@code b} (both major.minor.patch). */
    static boolean newer(String a, String b) {
        int[] x = Arrays.stream(a.split("\\.")).mapToInt(Integer::parseInt).toArray();
        int[] y = Arrays.stream(b.split("\\.")).mapToInt(Integer::parseInt).toArray();
        for (int i = 0; i < 3; i++) if (x[i] != y[i]) return x[i] > y[i];
        return false;
    }

    /** The text a value is stored as, after the checks of its field. */
    static String canonical(PluginManifest.Field field, JsonNode raw) {
        String key = field.key();
        switch (field.type()) {
            case "text" -> {
                if (!raw.isTextual()) throw new BadRequestException(key + ": must be text");
                String text = raw.asText().strip();
                if (text.isEmpty()) throw new BadRequestException(key + ": must not be empty (send null to clear it)");
                if (text.length() > field.maxLength()) throw new BadRequestException(key + ": at most " + field.maxLength() + " characters");
                return text;
            }
            case "number" -> {
                if (!raw.isNumber()) throw new BadRequestException(key + ": must be a number");
                BigDecimal number = raw.decimalValue();
                if (field.integer() && number.stripTrailingZeros().scale() > 0) throw new BadRequestException(key + ": must be a whole number");
                if (field.min() != null && number.compareTo(field.min()) < 0) throw new BadRequestException(key + ": at least " + field.min().toPlainString());
                if (field.max() != null && number.compareTo(field.max()) > 0) throw new BadRequestException(key + ": at most " + field.max().toPlainString());
                return number.stripTrailingZeros().toPlainString();
            }
            case "date" -> {
                try {
                    return LocalDate.parse(raw.asText()).toString();
                } catch (DateTimeParseException e) {
                    throw new BadRequestException(key + ": a date as YYYY-MM-DD");
                }
            }
            case "boolean" -> {
                if (!raw.isBoolean()) throw new BadRequestException(key + ": true or false");
                return String.valueOf(raw.asBoolean());
            }
            case "choice" -> {
                String choice = raw.asText();
                if (!raw.isTextual() || field.choices().stream().noneMatch(c -> c.key().equals(choice))) {
                    throw new BadRequestException(key + ": one of " + String.join(", ", field.choices().stream().map(PluginManifest.Choice::key).toList()));
                }
                return choice;
            }
            default -> throw new IllegalStateException(field.type());
        }
    }

    private static Object typed(PluginManifest manifest, String key, String stored) {
        if (TYPE_KEY.equals(key)) return stored;
        PluginManifest.Field field = manifest.field(key).orElse(null);
        if (field == null) return stored;
        return switch (field.type()) {
            case "number" -> new BigDecimal(stored);
            case "boolean" -> Boolean.parseBoolean(stored);
            default -> stored;
        };
    }

    private boolean stillValid(PluginManifest manifest, PluginTaskValue value) {
        if (TYPE_KEY.equals(value.getFieldKey())) return manifest.type(value.getValue()).isPresent();
        Optional<PluginManifest.Field> field = manifest.field(value.getFieldKey());
        if (field.isEmpty()) return false;
        try {
            canonical(field.get(), json.valueToTree(typedLoosely(field.get(), value.getValue())));
            return true;
        } catch (BadRequestException | NumberFormatException e) {
            return false;
        }
    }

    private static Object typedLoosely(PluginManifest.Field field, String stored) {
        return switch (field.type()) {
            case "number" -> new BigDecimal(stored);
            case "boolean" -> stored.equals("true") ? Boolean.TRUE : stored.equals("false") ? Boolean.FALSE : stored;
            default -> stored;
        };
    }

    /** A field in no type applies to every task; a field of some types only to tasks of one of them. */
    private static boolean applies(PluginManifest manifest, String fieldKey, String typeKey) {
        List<PluginManifest.TypeDef> owners = manifest.types().stream().filter(t -> t.fields().contains(fieldKey)).toList();
        return owners.isEmpty() || owners.stream().anyMatch(t -> t.key().equals(typeKey));
    }

    private static Object cell(PluginManifest manifest, Task task, Map<String, String> own, String column) {
        return switch (column) {
            case "title" -> task.getTitle();
            case "status" -> task.getStatus() == null ? null : task.getStatus().getName();
            case "priority" -> task.getPriority() == null ? null : task.getPriority().getName();
            case "deadline" -> task.getDeadline() == null ? null : task.getDeadline().toString();
            default -> {
                String key = column.substring(PluginManifests.FIELD_COLUMN.length());
                String stored = own.get(key);
                yield stored == null ? null : typed(manifest, key, stored);
            }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Comparable sortable(Object value) {
        if (value == null) return null;
        if (value instanceof Comparable comparable && !(value instanceof String)) return comparable;
        return value.toString().toLowerCase(Locale.ROOT);
    }

    private Map<String, PluginManifest> enabled(String projectId) {
        Map<String, PluginManifest> out = new LinkedHashMap<>();
        for (PluginProject choice : projects.findByProjectId(projectId)) {
            plugins.findById(choice.getPluginId()).ifPresent(plugin -> out.put(plugin.getId(), manifest(plugin)));
        }
        return out;
    }

    private Task task(String projectId, String taskId) {
        return tasks.findById(taskId).filter(t -> t.getProject() != null && t.getProject().getId().equals(projectId))
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
    }

    private String write(PluginManifest manifest) {
        try {
            return json.writeValueAsString(manifest);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
