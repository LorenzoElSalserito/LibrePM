package com.lorenzodm.librepm.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** A git that works without writing anything is still stopped at the time limit. */
class GitReaderTimeoutTest {

    @TempDir Path folder;

    @Test
    void aSilentGitIsStoppedAtTheTimeLimit() throws Exception {
        assumeFalse(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows"));
        Path git = folder.resolve("slow-git");
        Files.writeString(git, "#!/bin/sh\nfor a in \"$@\"; do [ \"$a\" = --version ] && { echo 'git version 2.0'; exit 0; }; done\nexec sleep 120\n");
        assertTrue(git.toFile().setExecutable(true));
        GitReader reader = new GitReader(git.toString());
        assertTrue(reader.installed());

        long start = System.nanoTime();
        assertThrows(RuntimeException.class, () -> reader.requireRepository(folder.toString()));
        long seconds = (System.nanoTime() - start) / 1_000_000_000L;
        assertTrue(seconds >= 14 && seconds < 30, "stopped after " + seconds + " s");
    }
}
