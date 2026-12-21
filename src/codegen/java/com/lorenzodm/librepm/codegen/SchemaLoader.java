package com.lorenzodm.librepm.codegen;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.events.AliasEvent;
import org.yaml.snakeyaml.events.Event;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads schema YAML strictly: unknown keys, missing translations and inconsistent constraints are
 * errors, so a typo never silently produces a weaker model.
 */
public final class SchemaLoader {

    static final Set<String> LANGUAGES = Set.of("it", "en");
    static final Set<String> RESERVED_COLUMNS =
            Set.of("id", "created_at", "updated_at", "deleted_at", "last_synced_at", "sync_status");
    private static final Set<String> TOP_KEYS =
            Set.of("module", "version", "entity", "work_item_type", "table", "migration", "label", "fields");
    private static final Set<String> FIELD_KEYS = Set.of("name", "column", "type", "required", "max_length",
            "min", "max", "values", "target", "target_table", "privacy", "label", "ui");
    private static final Set<String> UI_KEYS = Set.of("component", "section");
    private static final Set<String> PRIVACY = Set.of("personal_data", "project_content", "aggregate_only");
    private static final Set<String> COMPONENTS = Set.of("TextInput", "TextArea", "MarkdownEditor",
            "NumberInput", "Checkbox", "DatePicker", "DateTimePicker", "Select");
    private static final Pattern SNAKE = Pattern.compile("[a-z][a-z0-9_]*");
    private static final Pattern CAMEL = Pattern.compile("[a-z][A-Za-z0-9]*");
    private static final Pattern PASCAL = Pattern.compile("[A-Z][A-Za-z0-9]*");
    private static final Pattern ENUM_VALUE = Pattern.compile("[A-Z][A-Z0-9_]*");
    /** VARCHAR limit of an utf8mb4 MariaDB row-friendly column. */
    static final int MAX_VARCHAR = 16383;

    private SchemaLoader() {}

    /** Loads every {@code *.yaml} under {@code root} keyed by its file, sorted by path for deterministic output. */
    public static Map<Path, EntitySchema> loadAll(Path root) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".yaml")).sorted().toList();
        }
        Map<Path, EntitySchema> schemas = new LinkedHashMap<>();
        Set<String> entities = new HashSet<>();
        for (Path file : files) {
            EntitySchema schema = load(file);
            if (!entities.add(schema.entity())) throw new SchemaException(file + ": duplicate entity " + schema.entity());
            schemas.put(file, schema);
        }
        return schemas;
    }

    public static EntitySchema load(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(file.toString(), reader);
        }
    }

    public static EntitySchema parse(String source, Reader reader) {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        String content = read(reader);
        Yaml yaml = new Yaml(new SafeConstructor(options));
        // Aliases would let one value silently stand for another: every value is written out.
        for (Event event : yaml.parse(new StringReader(content))) {
            if (event instanceof AliasEvent) throw new SchemaException(source + ": YAML aliases are not allowed");
        }
        Object document = yaml.load(content);
        try {
            return entity(map(document, "document"));
        } catch (SchemaException e) {
            throw new SchemaException(source + ": " + e.getMessage());
        }
    }

    private static EntitySchema entity(Map<String, Object> raw) {
        keys(raw, TOP_KEYS, "schema");
        String module = matching(text(raw, "module"), SNAKE, "module");
        int version = integer(raw, "version");
        if (version != 1) throw new SchemaException("unsupported version " + version);
        String entity = matching(text(raw, "entity"), PASCAL, "entity");
        String workItemType = raw.containsKey("work_item_type")
                ? matching(text(raw, "work_item_type"), SNAKE, "work_item_type") : null;
        String table = matching(text(raw, "table"), SNAKE, "table");
        EntitySchema.Migration migration = switch (text(raw, "migration")) {
            case "existing" -> EntitySchema.Migration.EXISTING;
            case "create" -> EntitySchema.Migration.CREATE;
            default -> throw new SchemaException("migration must be 'existing' or 'create'");
        };
        Map<String, String> label = label(raw.get("label"), "entity label");

        Object rawFields = raw.get("fields");
        if (!(rawFields instanceof List<?> list) || list.isEmpty()) throw new SchemaException("fields must be a non-empty list");
        List<FieldSchema> fields = new ArrayList<>();
        Set<String> names = new HashSet<>();
        Set<String> columns = new HashSet<>();
        for (Object item : list) {
            FieldSchema field = field(map(item, "field"), migration);
            if (!names.add(field.name())) throw new SchemaException("duplicate field " + field.name());
            if (!columns.add(field.column())) throw new SchemaException("duplicate column " + field.column());
            fields.add(field);
        }
        return new EntitySchema(module, version, entity, workItemType, table, migration, label, List.copyOf(fields));
    }

    private static FieldSchema field(Map<String, Object> raw, EntitySchema.Migration migration) {
        String name = matching(text(raw, "name"), CAMEL, "field name");
        try {
            keys(raw, FIELD_KEYS, "field");
            String column = matching(text(raw, "column"), SNAKE, "column");
            if (migration == EntitySchema.Migration.CREATE && RESERVED_COLUMNS.contains(column))
                throw new SchemaException("column " + column + " is generated automatically");
            FieldType type = FieldType.parse(text(raw, "type"));
            boolean required = raw.containsKey("required") && bool(raw.get("required"));

            Integer maxLength = raw.containsKey("max_length") ? integer(raw, "max_length") : null;
            if (maxLength != null && (!type.textual() || maxLength <= 0))
                throw new SchemaException("max_length needs a positive value on a textual type");
            if (type == FieldType.STRING && (maxLength == null || maxLength > MAX_VARCHAR))
                throw new SchemaException("string needs max_length between 1 and " + MAX_VARCHAR);

            Long min = raw.containsKey("min") ? (long) integer(raw, "min") : null;
            Long max = raw.containsKey("max") ? (long) integer(raw, "max") : null;
            if ((min != null || max != null) && !type.numeric()) throw new SchemaException("min/max need a numeric type");
            if (min != null && max != null && min > max) throw new SchemaException("min is greater than max");

            List<String> values = enumValues(raw.get("values"), type);
            String target = raw.containsKey("target") ? matching(text(raw, "target"), PASCAL, "target") : null;
            String targetTable = raw.containsKey("target_table")
                    ? matching(text(raw, "target_table"), SNAKE, "target_table") : null;
            if ((type == FieldType.RELATION) != (target != null && targetTable != null))
                throw new SchemaException("target and target_table are required for, and only for, relation");

            String privacy = raw.containsKey("privacy") ? text(raw, "privacy") : null;
            if (privacy != null && !PRIVACY.contains(privacy)) throw new SchemaException("unknown privacy " + privacy);

            Map<String, Object> rawUi = map(raw.get("ui"), "ui");
            keys(rawUi, UI_KEYS, "ui");
            String component = text(rawUi, "component");
            if (!COMPONENTS.contains(component)) throw new SchemaException("unknown ui component " + component);
            FieldSchema.Ui ui = new FieldSchema.Ui(component, matching(text(rawUi, "section"), SNAKE, "section"));

            return new FieldSchema(name, column, type, required, maxLength, min, max, values, target, targetTable,
                    privacy, label(raw.get("label"), "label"), ui);
        } catch (SchemaException e) {
            throw new SchemaException("field " + name + ": " + e.getMessage());
        }
    }

    private static List<String> enumValues(Object raw, FieldType type) {
        if (type != FieldType.ENUM) {
            if (raw != null) throw new SchemaException("values need type enum");
            return List.of();
        }
        if (!(raw instanceof List<?> list) || list.isEmpty()) throw new SchemaException("enum needs values");
        List<String> values = new ArrayList<>();
        for (Object value : list) {
            if (!(value instanceof String s) || !ENUM_VALUE.matcher(s).matches())
                throw new SchemaException("enum value must be UPPER_SNAKE: " + value);
            if (values.contains(s)) throw new SchemaException("duplicate enum value " + s);
            values.add(s);
        }
        return List.copyOf(values);
    }

    private static Map<String, String> label(Object raw, String what) {
        Map<String, Object> map = map(raw, what);
        keys(map, LANGUAGES, what);
        if (!map.keySet().containsAll(LANGUAGES))
            throw new SchemaException(what + " needs translations " + LANGUAGES.stream().sorted().toList());
        Map<String, String> label = new LinkedHashMap<>();
        for (String language : LANGUAGES.stream().sorted().toList()) {
            label.put(language, text(map, language));
        }
        return Map.copyOf(label);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object raw, String what) {
        if (!(raw instanceof Map<?, ?> map)) throw new SchemaException(what + " must be a mapping");
        for (Object key : map.keySet()) {
            if (!(key instanceof String)) throw new SchemaException(what + " keys must be text");
        }
        return (Map<String, Object>) map;
    }

    private static void keys(Map<String, Object> raw, Set<String> allowed, String what) {
        for (String key : raw.keySet()) {
            if (!allowed.contains(key)) throw new SchemaException("unknown key '" + key + "' in " + what);
        }
    }

    private static String read(Reader reader) {
        try {
            StringWriter out = new StringWriter();
            reader.transferTo(out);
            return out.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String text(Map<String, Object> raw, String key) {
        Object value = raw.get(key);
        if (value == null) throw new SchemaException("missing " + key);
        if (!(value instanceof String s) || s.isBlank()) throw new SchemaException(key + " must be non-empty text");
        return s;
    }

    private static int integer(Map<String, Object> raw, String key) {
        if (!(raw.get(key) instanceof Integer value)) throw new SchemaException(key + " must be an integer");
        return value;
    }

    private static boolean bool(Object raw) {
        if (!(raw instanceof Boolean value)) throw new SchemaException("required must be true or false");
        return value;
    }

    private static String matching(String value, Pattern pattern, String what) {
        if (!pattern.matcher(value).matches()) throw new SchemaException(what + " '" + value + "' is malformed");
        return value;
    }
}
