package com.lorenzodm.librepm.codegen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * LibrePM metamodel command line (Gradle tasks {@code generateMetamodel}, {@code checkMetamodel},
 * {@code metamodelMigration}).
 *
 * <pre>
 * generate  &lt;repo&gt;                     write every generated artifact
 * check     &lt;repo&gt;                     fail when a generated artifact is missing or stale
 * migration &lt;repo&gt; &lt;schema&gt; &lt;name&gt;    write new SQLite and MariaDB migrations for a "create" schema
 * </pre>
 */
public final class Metamodel {
    static final String SCHEMAS = "schemas";
    static final String JAVA_OUT = "src/main/java/com/lorenzodm/librepm/metamodel/generated";
    static final String JS_OUT = "desktop/src/generated/metamodel";
    static final String FIXTURE_OUT = "src/test/resources/metamodel/fixtures";
    static final String SQLITE_MIGRATIONS = "src/main/resources/db/migration";
    static final String MARIADB_MIGRATIONS = "src/main/resources/db/mariadb";
    private static final Pattern MIGRATION_VERSION = Pattern.compile("V(\\d+)__.*\\.sql");
    private static final Pattern MIGRATION_NAME = Pattern.compile("[a-z][a-z0-9_]*");

    private Metamodel() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 2) usage();
        Path repo = Path.of(args[1]).toAbsolutePath().normalize();
        switch (args[0]) {
            case "generate" -> {
                Map<Path, String> artifacts = artifacts(repo);
                for (var entry : artifacts.entrySet()) write(entry.getKey(), entry.getValue());
                System.out.println("metamodel: generated " + artifacts.size() + " files");
            }
            case "check" -> {
                List<String> stale = stale(repo);
                if (!stale.isEmpty()) {
                    System.err.println("metamodel: stale generated files (run ./gradlew generateMetamodel):");
                    stale.forEach(path -> System.err.println("  " + path));
                    System.exit(1);
                }
                System.out.println("metamodel: generated files are current");
            }
            case "migration" -> {
                if (args.length != 4) usage();
                for (Path written : migration(repo, repo.resolve(args[2]), args[3])) System.out.println("metamodel: wrote " + written);
            }
            default -> usage();
        }
    }

    /** Every generated file keyed by its absolute path, in deterministic order. */
    public static Map<Path, String> artifacts(Path repo) throws IOException {
        Map<Path, String> out = new LinkedHashMap<>();
        for (var entry : SchemaLoader.loadAll(repo.resolve(SCHEMAS)).entrySet()) {
            EntitySchema schema = entry.getValue();
            String source = repo.relativize(entry.getKey()).toString().replace('\\', '/');
            String stem = Names.fileStem(schema.entity());
            out.put(repo.resolve(JAVA_OUT).resolve(JavaGenerator.className(schema) + ".java"), JavaGenerator.generate(schema, source));
            out.put(repo.resolve(JS_OUT).resolve(stem + ".js"), JsGenerator.generate(schema, source));
            out.put(repo.resolve(FIXTURE_OUT).resolve(stem + ".json"), FixtureGenerator.generate(schema));
        }
        return out;
    }

    public static List<String> stale(Path repo) throws IOException {
        List<String> stale = new ArrayList<>();
        for (var entry : artifacts(repo).entrySet()) {
            Path path = entry.getKey();
            if (!Files.exists(path) || !Files.readString(path, StandardCharsets.UTF_8).equals(entry.getValue()))
                stale.add(repo.relativize(path).toString());
        }
        return stale;
    }

    /** Writes the next SQLite and MariaDB migration for a {@code migration: create} schema; never overwrites. */
    public static List<Path> migration(Path repo, Path schemaFile, String name) throws IOException {
        if (!MIGRATION_NAME.matcher(name).matches()) throw new SchemaException("migration name must be snake_case: " + name);
        EntitySchema schema = SchemaLoader.load(schemaFile);
        String source = repo.relativize(schemaFile.toAbsolutePath().normalize()).toString().replace('\\', '/');
        List<Path> written = new ArrayList<>();
        written.add(writeNew(repo.resolve(SQLITE_MIGRATIONS), name,
                MigrationGenerator.generate(schema, MigrationGenerator.Dialect.SQLITE, source)));
        written.add(writeNew(repo.resolve(MARIADB_MIGRATIONS), name,
                MigrationGenerator.generate(schema, MigrationGenerator.Dialect.MARIADB, source)));
        return written;
    }

    static int nextVersion(Path directory) throws IOException {
        int max = 0;
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.toList()) {
                Matcher matcher = MIGRATION_VERSION.matcher(file.getFileName().toString());
                if (matcher.matches()) max = Math.max(max, Integer.parseInt(matcher.group(1)));
            }
        }
        return max + 1;
    }

    private static Path writeNew(Path directory, String name, String content) throws IOException {
        Path target = directory.resolve("V" + nextVersion(directory) + "__" + name + ".sql");
        Files.writeString(target, content, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW);
        return target;
    }

    private static void write(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        if (Files.exists(path) && Files.readString(path, StandardCharsets.UTF_8).equals(content)) return;
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    private static void usage() {
        System.err.println("usage: Metamodel generate|check <repo> | migration <repo> <schema.yaml> <snake_name>");
        System.exit(2);
    }
}
