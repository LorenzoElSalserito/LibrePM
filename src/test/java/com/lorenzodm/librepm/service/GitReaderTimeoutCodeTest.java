package com.lorenzodm.librepm.service;

import com.lorenzodm.librepm.api.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** A folder check that runs out of time says git was too slow, not that the folder is no repository. */
class GitReaderTimeoutCodeTest {

    @TempDir Path folder;

    @Test
    void aSlowFolderCheckIsReportedAsATimeout() throws Exception {
        assumeFalse(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows"));
        Path git = folder.resolve("slow-git");
        Files.writeString(git, "#!/bin/sh\nfor a in \"$@\"; do [ \"$a\" = --version ] && { echo 'git version 2.0'; exit 0; }; done\nexec sleep 120\n");
        assertTrue(git.toFile().setExecutable(true));
        GitReader reader = new GitReader(git.toString());

        ConflictException error = assertThrows(ConflictException.class, () -> reader.requireRepository(folder.toString()));
        assertEquals("GIT_TIMEOUT", error.getMessage());
    }
}
