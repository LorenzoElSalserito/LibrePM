package com.lorenzodm.librepm.codegen;

import com.lorenzodm.librepm.core.entity.Task;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Generated constants follow the Java enums they describe, and fixture samples respect every range. */
class MetamodelAlignmentTest {

    @Test
    void generatedTaskTypesMatchTheEntityEnum() {
        List<String> entity = Arrays.stream(Task.Type.values()).map(Enum::name).toList();
        assertEquals(entity, TaskSchema.TYPE_VALUES);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "'',      ''",
            "0,       100",
            "5,       5",
            "'',      1",
            "'',      -3",
            "-2,      ''",
    })
    void decimalFixtureStaysInsideItsRange(String min, String max) {
        String bounds = (min.isBlank() ? "" : "\n    min: " + min) + (max.isBlank() ? "" : "\n    max: " + max);
        EntitySchema schema = SchemaLoader.parse("decimal.yaml", new StringReader("""
                module: demo
                version: 1
                entity: Demo
                table: demo_items
                migration: create
                label: {it: Demo, en: Demo}
                fields:
                  - name: amount
                    column: amount
                    type: decimal%s
                    label: {it: Importo, en: Amount}
                    ui: {component: NumberInput, section: main}
                """.formatted(bounds)));

        Matcher sample = Pattern.compile("\"amount\": ([-0-9.]+)").matcher(FixtureGenerator.generate(schema));
        assertTrue(sample.find());
        BigDecimal value = new BigDecimal(sample.group(1));
        if (!min.isBlank()) assertTrue(value.compareTo(new BigDecimal(min)) >= 0, value + " < " + min);
        if (!max.isBlank()) assertTrue(value.compareTo(new BigDecimal(max)) <= 0, value + " > " + max);
    }
}
