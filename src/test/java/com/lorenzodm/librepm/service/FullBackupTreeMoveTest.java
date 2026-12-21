package com.lorenzodm.librepm.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Moving the attachments folder when it cannot simply be renamed, and a file in it cannot be removed. */
class FullBackupTreeMoveTest {

    @Test
    void aFolderCopiedButNotFullyRemovedIsReportedAndTheCopyRestoresIt(@TempDir Path dir) throws IOException {
        assumeTrue(Files.getFileStore(dir).supportsFileAttributeView("posix"), "needs POSIX permissions");
        Path from = dir.resolve("assets");
        Path held = from.resolve("held");
        Files.createDirectories(held);
        Files.writeString(from.resolve("a.txt"), "a", StandardCharsets.UTF_8);
        Files.writeString(held.resolve("b.txt"), "b", StandardCharsets.UTF_8);
        // A folder without write permission keeps its file: as a file held open by another program would.
        Files.setPosixFilePermissions(held, PosixFilePermissions.fromString("r-xr-xr-x"));
        // The destination already holds something, so the folder cannot be renamed onto it and is copied instead.
        Path to = dir.resolve("aside");
        Files.createDirectories(to);
        Files.writeString(to.resolve("other.txt"), "o", StandardCharsets.UTF_8);
        try {
            assumeTrue(!Files.isWritable(held), "permissions are not enforced for this user");

            assertThatThrownBy(() -> FullBackupService.moveTree(from, to))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("not removed");
            assertThat(to.resolve("a.txt")).hasContent("a");
            assertThat(to.resolve("held").resolve("b.txt")).hasContent("b");
            assertThat(from.resolve("a.txt")).doesNotExist();
            assertThat(held.resolve("b.txt")).exists();

            FullBackupService.copyMissing(to, from);
            assertThat(from.resolve("a.txt")).hasContent("a");
            assertThat(held.resolve("b.txt")).hasContent("b");
        } finally {
            Files.setPosixFilePermissions(held, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }

    @Test
    void copyingBackKeepsTheFilesThatAreStillThere(@TempDir Path dir) throws IOException {
        Path copy = dir.resolve("copy");
        Path target = dir.resolve("target");
        Files.createDirectories(copy.resolve("p1"));
        Files.createDirectories(target.resolve("p1"));
        Files.writeString(copy.resolve("p1").resolve("kept.txt"), "copy", StandardCharsets.UTF_8);
        Files.writeString(copy.resolve("p1").resolve("lost.txt"), "lost", StandardCharsets.UTF_8);
        Files.writeString(target.resolve("p1").resolve("kept.txt"), "original", StandardCharsets.UTF_8);

        FullBackupService.copyMissing(copy, target);

        assertThat(target.resolve("p1").resolve("kept.txt")).hasContent("original");
        assertThat(target.resolve("p1").resolve("lost.txt")).hasContent("lost");
    }
}
