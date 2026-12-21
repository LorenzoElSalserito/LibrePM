package com.lorenzodm.librepm.service.plugin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Reads and checks a plugin manifest (schema 1). The manifest is data and nothing in it runs: there is no place for
 * code, scripts, addresses or markup, and any property the schema does not name is refused. It declares exactly the
 * permissions it uses. Every problem is reported with its path, so the author can fix them all at once.
 */
public final class PluginManifests {

    public static final int MAX_BYTES = 64 * 1024;
    static final int MAX_FIELDS = 30;
    static final int MAX_TYPES = 10;
    static final int MAX_VIEWS = 10;
    static final int MAX_CHOICES = 30;
    static final int LABEL_MAX = 80;
    static final int HELP_MAX = 200;
    static final int TEXT_MAX = 2000;
    static final int TEXT_DEFAULT = 200;
    public static final List<String> LANGUAGES = List.of("en", "it", "de", "es", "fr", "nl", "pl", "pt");
    public static final List<String> FIELD_TYPES = List.of("text", "number", "date", "boolean", "choice");
    public static final List<String> CORE_COLUMNS = List.of("title", "status", "priority", "deadline");
    public static final List<String> STATUS_CATEGORIES = List.of("TODO", "IN_PROGRESS", "DONE", "ARCHIVED");
    static final String FIELD_COLUMN = "field:";

    private static final Pattern ID = Pattern.compile("^[a-z][a-z0-9-]*(\\.[a-z][a-z0-9-]*)+$");
    private static final Pattern KEY = Pattern.compile("^[a-z][a-z0-9_]{0,39}$");
    private static final Pattern VERSION = Pattern.compile("^(0|[1-9]\\d{0,5})\\.(0|[1-9]\\d{0,5})\\.(0|[1-9]\\d{0,5})$");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}\\p{Cf}&&[^\\n]]");
    private static final ObjectMapper JSON = JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();

    private PluginManifests() {}

    /** The manifest, or the problems that keep it out; never both. */
    public record Result(PluginManifest manifest, List<String> problems) {
        public boolean valid() { return manifest != null; }
    }

    public static Result read(String text) {
        if (text == null || text.isBlank()) return refused("The manifest is empty");
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) return refused("The manifest is larger than " + MAX_BYTES / 1024 + " KiB");
        JsonNode root;
        try {
            root = JSON.readTree(text);
        } catch (JsonProcessingException e) {
            return refused(e.getLocation() == null ? "The manifest is not valid JSON" : "The manifest is not valid JSON (line " + e.getLocation().getLineNr() + ")");
        }
        if (root == null || !root.isObject()) return refused("The manifest is a JSON object");
        Checker check = new Checker();
        PluginManifest manifest = check.manifest(root);
        return check.problems.isEmpty() ? new Result(manifest, List.of()) : new Result(null, List.copyOf(check.problems));
    }

    private static Result refused(String problem) {
        return new Result(null, List.of(problem));
    }

    private static final class Checker {
        final List<String> problems = new ArrayList<>();

        PluginManifest manifest(JsonNode root) {
            only(root, "", "schema", "id", "name", "version", "description", "author", "permissions", "fields", "types", "views");
            if (!root.path("schema").isInt() || root.path("schema").asInt() != 1) problems.add("schema: must be 1");
            String id = text(root, "id", 100, true);
            if (id != null && !ID.matcher(id).matches()) problems.add("id: use a reverse domain name in lowercase, such as org.example.shifts");
            String name = text(root, "name", LABEL_MAX, true);
            String version = text(root, "version", 20, true);
            if (version != null && !VERSION.matcher(version).matches()) problems.add("version: use major.minor.patch, such as 1.0.0");
            String description = text(root, "description", 500, false);
            String author = text(root, "author", LABEL_MAX, false);

            List<PluginManifest.Field> fields = new ArrayList<>();
            for (JsonNode node : array(root, "fields", MAX_FIELDS)) fields.add(field(node, "fields[" + fields.size() + "]"));
            unique(fields.stream().map(PluginManifest.Field::key).toList(), "fields");
            Set<String> fieldKeys = new HashSet<>(fields.stream().map(PluginManifest.Field::key).filter(Objects::nonNull).toList());

            List<PluginManifest.TypeDef> types = new ArrayList<>();
            for (JsonNode node : array(root, "types", MAX_TYPES)) types.add(type(node, "types[" + types.size() + "]", fieldKeys));
            unique(types.stream().map(PluginManifest.TypeDef::key).toList(), "types");
            Set<String> typeKeys = new HashSet<>(types.stream().map(PluginManifest.TypeDef::key).filter(Objects::nonNull).toList());

            List<PluginManifest.View> views = new ArrayList<>();
            for (JsonNode node : array(root, "views", MAX_VIEWS)) views.add(view(node, "views[" + views.size() + "]", fieldKeys, typeKeys));
            unique(views.stream().map(PluginManifest.View::key).toList(), "views");
            if (fields.isEmpty() && types.isEmpty() && views.isEmpty()) problems.add("The plugin adds nothing: declare fields, types or views");

            List<String> used = new ArrayList<>();
            if (!fields.isEmpty()) used.add(PluginManifest.TASK_FIELDS);
            if (!types.isEmpty()) used.add(PluginManifest.TASK_TYPES);
            if (!views.isEmpty()) used.add(PluginManifest.TASK_VIEWS);
            List<String> declared = strings(root, "permissions", PluginManifest.PERMISSIONS, "permissions");
            if (!new HashSet<>(declared).equals(new HashSet<>(used)) && problems.stream().noneMatch(p -> p.startsWith("permissions"))) {
                problems.add("permissions: declare exactly what the plugin uses: " + String.join(", ", used));
            }
            return new PluginManifest(id, name, version, description, author, used, fields, types, views);
        }

        PluginManifest.Field field(JsonNode node, String path) {
            if (!node.isObject()) {
                problems.add(path + ": must be an object");
                return new PluginManifest.Field(null, Map.of(), Map.of(), null, null, null, null, false, List.of());
            }
            only(node, path, "key", "label", "help", "type", "maxLength", "min", "max", "integer", "choices");
            String key = key(node, path);
            Map<String, String> label = label(node, path, "label", LABEL_MAX, true);
            Map<String, String> help = label(node, path, "help", HELP_MAX, false);
            String type = text(node, "type", 10, true, path);
            if (type != null && !FIELD_TYPES.contains(type)) problems.add(path + ".type: one of " + String.join(", ", FIELD_TYPES));
            Integer maxLength = null;
            if (node.has("maxLength")) {
                if (!"text".equals(type)) problems.add(path + ".maxLength: only for text fields");
                else if (!node.get("maxLength").isInt() || node.get("maxLength").asInt() < 1 || node.get("maxLength").asInt() > TEXT_MAX) problems.add(path + ".maxLength: a whole number from 1 to " + TEXT_MAX);
                else maxLength = node.get("maxLength").asInt();
            }
            if ("text".equals(type) && maxLength == null) maxLength = TEXT_DEFAULT;
            BigDecimal min = number(node, "min", path, type);
            BigDecimal max = number(node, "max", path, type);
            if (min != null && max != null && min.compareTo(max) > 0) problems.add(path + ".min: must not exceed max");
            boolean integer = false;
            if (node.has("integer")) {
                if (!"number".equals(type)) problems.add(path + ".integer: only for number fields");
                else if (!node.get("integer").isBoolean()) problems.add(path + ".integer: true or false");
                else integer = node.get("integer").asBoolean();
            }
            List<PluginManifest.Choice> choices = new ArrayList<>();
            if ("choice".equals(type)) {
                for (JsonNode choice : array(node, "choices", MAX_CHOICES, path)) {
                    String at = path + ".choices[" + choices.size() + "]";
                    if (!choice.isObject()) {
                        problems.add(at + ": must be an object");
                        choices.add(new PluginManifest.Choice(null, Map.of()));
                        continue;
                    }
                    only(choice, at, "key", "label");
                    choices.add(new PluginManifest.Choice(key(choice, at), label(choice, at, "label", LABEL_MAX, true)));
                }
                if (choices.isEmpty()) problems.add(path + ".choices: a choice field needs at least one choice");
                unique(choices.stream().map(PluginManifest.Choice::key).toList(), path + ".choices");
            } else if (node.has("choices")) {
                problems.add(path + ".choices: only for choice fields");
            }
            return new PluginManifest.Field(key, label, help, type, maxLength, min, max, integer, choices);
        }

        PluginManifest.TypeDef type(JsonNode node, String path, Set<String> fieldKeys) {
            if (!node.isObject()) {
                problems.add(path + ": must be an object");
                return new PluginManifest.TypeDef(null, Map.of(), null, List.of());
            }
            only(node, path, "key", "label", "baseType", "fields");
            String key = key(node, path);
            Map<String, String> label = label(node, path, "label", LABEL_MAX, true);
            String base = text(node, "baseType", 40, true, path);
            if (base != null && (!TaskSchema.TYPE_VALUES.contains(base) || "SUMMARY_TASK".equals(base))) {
                problems.add(path + ".baseType: one of the task types, such as TASK, MEETING or DEADLINE");
            }
            List<String> fields = strings(node, "fields", null, path + ".fields");
            for (String field : fields) if (!fieldKeys.contains(field)) problems.add(path + ".fields: no field " + field);
            return new PluginManifest.TypeDef(key, label, base, fields);
        }

        PluginManifest.View view(JsonNode node, String path, Set<String> fieldKeys, Set<String> typeKeys) {
            if (!node.isObject()) {
                problems.add(path + ": must be an object");
                return new PluginManifest.View(null, Map.of(), List.of(), List.of(), List.of(), null, null);
            }
            only(node, path, "key", "label", "types", "statusCategories", "columns", "sort");
            String key = key(node, path);
            Map<String, String> label = label(node, path, "label", LABEL_MAX, true);
            List<String> types = strings(node, "types", null, path + ".types");
            for (String type : types) if (!typeKeys.contains(type)) problems.add(path + ".types: no type " + type);
            List<String> categories = strings(node, "statusCategories", STATUS_CATEGORIES, path + ".statusCategories");
            List<String> columns = strings(node, "columns", null, path + ".columns");
            if (columns.isEmpty()) problems.add(path + ".columns: at least one column");
            for (String column : columns) if (!column(column, fieldKeys)) problems.add(path + ".columns: no column " + column);
            unique(columns, path + ".columns");
            String sortBy = null;
            String direction = null;
            if (node.has("sort")) {
                JsonNode sort = node.get("sort");
                if (!sort.isObject()) {
                    problems.add(path + ".sort: must be an object");
                } else {
                    only(sort, path + ".sort", "by", "direction");
                    sortBy = text(sort, "by", 50, true, path + ".sort");
                    if (sortBy != null && !columns.contains(sortBy)) problems.add(path + ".sort.by: one of the view's columns");
                    direction = sort.has("direction") ? text(sort, "direction", 4, true, path + ".sort") : "asc";
                    if (direction != null && !Set.of("asc", "desc").contains(direction)) problems.add(path + ".sort.direction: asc or desc");
                }
            }
            return new PluginManifest.View(key, label, types, categories, columns, sortBy, direction);
        }

        boolean column(String column, Set<String> fieldKeys) {
            return CORE_COLUMNS.contains(column) || (column.startsWith(FIELD_COLUMN) && fieldKeys.contains(column.substring(FIELD_COLUMN.length())));
        }

        String key(JsonNode node, String path) {
            String key = text(node, "key", 40, true, path);
            if (key != null && !KEY.matcher(key).matches()) problems.add(path + ".key: lowercase letters, digits and _, starting with a letter");
            return key;
        }

        Map<String, String> label(JsonNode node, String path, String name, int max, boolean required) {
            String at = path + "." + name;
            if (!node.has(name)) {
                if (required) problems.add(at + ": required, with at least the English text (en)");
                return Map.of();
            }
            JsonNode value = node.get(name);
            if (!value.isObject()) {
                problems.add(at + ": an object of texts by language, such as {\"en\": \"…\", \"it\": \"…\"}");
                return Map.of();
            }
            Map<String, String> out = new LinkedHashMap<>();
            for (Map.Entry<String, JsonNode> entry : value.properties()) {
                if (!LANGUAGES.contains(entry.getKey())) {
                    problems.add(at + "." + entry.getKey() + ": not one of the languages " + String.join(", ", LANGUAGES));
                    continue;
                }
                String text = clean(entry.getValue(), at + "." + entry.getKey(), max);
                if (text != null) out.put(entry.getKey(), text);
            }
            if (!value.has("en")) problems.add(at + ".en: the English text is required");
            return out;
        }

        String text(JsonNode node, String name, int max, boolean required) {
            return text(node, name, max, required, "");
        }

        String text(JsonNode node, String name, int max, boolean required, String path) {
            String at = path.isEmpty() ? name : path + "." + name;
            if (!node.has(name) || node.get(name).isNull()) {
                if (required) problems.add(at + ": required");
                return null;
            }
            return clean(node.get(name), at, max);
        }

        String clean(JsonNode value, String at, int max) {
            if (!value.isTextual()) {
                problems.add(at + ": must be text");
                return null;
            }
            String text = value.asText().strip();
            if (text.isEmpty()) problems.add(at + ": must not be empty");
            else if (text.length() > max) problems.add(at + ": at most " + max + " characters");
            else if (CONTROL.matcher(text).find()) problems.add(at + ": contains control characters");
            else return text;
            return null;
        }

        BigDecimal number(JsonNode node, String name, String path, String type) {
            if (!node.has(name)) return null;
            if (!"number".equals(type)) {
                problems.add(path + "." + name + ": only for number fields");
                return null;
            }
            if (!node.get(name).isNumber()) {
                problems.add(path + "." + name + ": must be a number");
                return null;
            }
            return node.get(name).decimalValue();
        }

        List<JsonNode> array(JsonNode node, String name, int max) {
            return array(node, name, max, "");
        }

        List<JsonNode> array(JsonNode node, String name, int max, String path) {
            String at = path.isEmpty() ? name : path + "." + name;
            if (!node.has(name)) return List.of();
            JsonNode value = node.get(name);
            if (!value.isArray()) {
                problems.add(at + ": must be a list");
                return List.of();
            }
            if (value.size() > max) {
                problems.add(at + ": at most " + max);
                return List.of();
            }
            List<JsonNode> out = new ArrayList<>();
            value.forEach(out::add);
            return out;
        }

        List<String> strings(JsonNode node, String name, List<String> allowed, String at) {
            List<String> out = new ArrayList<>();
            for (JsonNode item : array(node, name, 50, "")) {
                if (!item.isTextual()) {
                    problems.add(at + ": a list of texts");
                    return List.of();
                }
                if (allowed != null && !allowed.contains(item.asText())) {
                    problems.add(at + ": " + item.asText() + " is not one of " + String.join(", ", allowed));
                    continue;
                }
                out.add(item.asText());
            }
            unique(out, at);
            return out;
        }

        void unique(List<String> keys, String at) {
            Set<String> seen = new HashSet<>();
            for (String key : keys) if (key != null && !seen.add(key)) problems.add(at + ": " + key + " appears twice");
        }

        void only(JsonNode node, String path, String... names) {
            Set<String> allowed = Set.of(names);
            node.fieldNames().forEachRemaining(name -> {
                if (!allowed.contains(name)) problems.add((path.isEmpty() ? "" : path + ".") + name + ": not part of the manifest");
            });
        }
    }
}
