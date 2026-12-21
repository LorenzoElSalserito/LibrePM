package com.lorenzodm.librepm.codegen;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Committed generated files match the schemas, and generation is deterministic. */
class MetamodelSnapshotTest {
    private static final Path REPO = Path.of("").toAbsolutePath();

    @Test
    void committedArtifactsAreCurrent() throws Exception {
        List<String> stale = Metamodel.stale(REPO);
        assertTrue(stale.isEmpty(), "run ./gradlew generateMetamodel, stale: " + stale);
    }

    @Test
    void generationIsDeterministic() throws Exception {
        assertEquals(Metamodel.artifacts(REPO), Metamodel.artifacts(REPO));
    }

    @Test
    void taskSchemaGeneratesTheConstantsUsedByRequestValidation() throws Exception {
        String java = Metamodel.artifacts(REPO).entrySet().stream()
                .filter(e -> e.getKey().endsWith("TaskSchema.java")).findFirst().orElseThrow().getValue();
        assertTrue(java.contains("public static final int TITLE_MAX_LENGTH = 500;"));
        assertTrue(java.contains("public static final int DESCRIPTION_MAX_LENGTH = 5000;"));
        assertEquals(500, com.lorenzodm.librepm.metamodel.generated.TaskSchema.TITLE_MAX_LENGTH);
    }
}
