package com.lorenzodm.librepm.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Removing a folder in which one file cannot be removed: the rest goes, in whatever order the disk lists it. */
class FullBackupTreeDeleteTest {

    @Test
    void onlyTheFileThatCannotBeRemovedStays(@TempDir Path dir) throws IOException {
        assumeTrue(Files.getFileStore(dir).supportsFileAttributeView("posix"), "needs POSIX permissions");
        Path root = Files.createDirectories(dir.resolve("assets"));
        Path held = Files.createDirectories(root.resolve("held"));
        Files.writeString(held.resolve("b.txt"), "b", StandardCharsets.UTF_8);
        // Enough entries on both sides of "held", wherever the file system lists it.
        for (int i = 0; i < 20; i++) {
            Files.writeString(root.resolve("file" + i + ".txt"), "x", StandardCharsets.UTF_8);
            Files.writeString(Files.createDirectories(root.resolve("folder" + i)).resolve("in.txt"), "x", StandardCharsets.UTF_8);
        }
        Files.setPosixFilePermissions(held, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            assumeTrue(!Files.isWritable(held), "permissions are not enforced for this user");

            FullBackupService.deleteTree(root);

            try (Stream<Path> left = Files.walk(root)) {
                assertThat(left).containsExactlyInAnyOrder(root, held, held.resolve("b.txt"));
            }
        } finally {
            Files.setPosixFilePermissions(held, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }
}
