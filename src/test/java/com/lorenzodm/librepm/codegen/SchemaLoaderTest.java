package com.lorenzodm.librepm.codegen;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A malformed schema is rejected with a message naming the problem, never weakened silently. */
class SchemaLoaderTest {

    private static final String VALID = """
            module: demo
            version: 1
            entity: Demo
            table: demo_items
            migration: create
            label: {it: Demo, en: Demo}
            fields:
              - name: title
                column: title
                type: string
                required: true
                max_length: 20
                label: {it: Titolo, en: Title}
                ui: {component: TextInput, section: main}
            """;

    @Test
    void validSchemaLoads() {
        EntitySchema schema = parse(VALID);
        assertEquals("Demo", schema.entity());
        assertEquals(20, schema.field("title").maxLength());
        assertTrue(schema.field("title").required());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "unknown top key        | 'table: demo_items'           | 'table: demo_items\\nextra: 1'              | unknown key 'extra'",
            "unsupported version    | 'version: 1'                  | 'version: 2'                               | unsupported version 2",
            "bad migration mode     | 'migration: create'           | 'migration: maybe'                         | migration must be",
            "missing translation    | 'label: {it: Demo, en: Demo}' | 'label: {it: Demo}'                        | needs translations",
            "unknown field type     | 'type: string'                | 'type: blob'                               | unknown field type 'blob'",
            "string without length  | 'max_length: 20'              | 'privacy: project_content'                 | string needs max_length",
            "length on number       | 'type: string'                | 'type: integer'                            | max_length needs a positive value",
            "unknown ui component   | 'component: TextInput'        | 'component: Slider'                        | unknown ui component Slider",
            "reserved column        | 'column: title'               | 'column: created_at'                       | generated automatically",
            "malformed field name   | 'name: title'                 | 'name: Title'                              | field name 'Title' is malformed",
            "unknown privacy        | 'required: true'              | 'required: true\\n    privacy: secret'      | unknown privacy secret",
    })
    void malformedSchemaIsRejected(String scenario, String from, String to, String message) {
        String yaml = VALID.replace(from, to.replace("\\n", "\n"));
        SchemaException error = assertThrows(SchemaException.class, () -> parse(yaml), scenario);
        assertTrue(error.getMessage().contains(message), scenario + ": " + error.getMessage());
    }

    @Test
    void duplicateFieldsAndInconsistentConstraintsAreRejected() {
        String duplicate = VALID + """
                  - name: title
                    column: title_copy
                    type: string
                    max_length: 5
                    label: {it: T, en: T}
                    ui: {component: TextInput, section: main}
                """;
        assertTrue(assertThrows(SchemaException.class, () -> parse(duplicate)).getMessage().contains("duplicate field title"));

        String range = VALID + """
                  - name: score
                    column: score
                    type: integer
                    min: 10
                    max: 1
                    label: {it: P, en: S}
                    ui: {component: NumberInput, section: main}
                """;
        assertTrue(assertThrows(SchemaException.class, () -> parse(range)).getMessage().contains("min is greater than max"));

        String relation = VALID + """
                  - name: projectId
                    column: project_id
                    type: relation
                    target: Project
                    label: {it: P, en: P}
                    ui: {component: Select, section: main}
                """;
        assertTrue(assertThrows(SchemaException.class, () -> parse(relation)).getMessage().contains("target_table"));

        String enumWithoutValues = VALID + """
                  - name: level
                    column: level
                    type: enum
                    label: {it: L, en: L}
                    ui: {component: Select, section: main}
                """;
        assertTrue(assertThrows(SchemaException.class, () -> parse(enumWithoutValues)).getMessage().contains("enum needs values"));
    }

    @Test
    void duplicateYamlKeysAndAliasesAreRejected() {
        assertThrows(RuntimeException.class, () -> parse(VALID.replace("version: 1", "version: 1\nversion: 1")));
        String aliased = VALID.replace("label: {it: Demo, en: Demo}", "label: &l {it: Demo, en: Demo}")
                .replace("label: {it: Titolo, en: Title}", "label: *l");
        assertThrows(RuntimeException.class, () -> parse(aliased));
        String scalarAlias = VALID.replace("max_length: 20", "max_length: &n 20\n    min: *n");
        assertTrue(assertThrows(SchemaException.class, () -> parse(scalarAlias)).getMessage().contains("aliases"));
    }

    private static EntitySchema parse(String yaml) {
        return SchemaLoader.parse("test.yaml", new StringReader(yaml));
    }
}
