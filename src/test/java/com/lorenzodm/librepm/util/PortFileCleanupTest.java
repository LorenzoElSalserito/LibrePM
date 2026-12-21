package com.lorenzodm.librepm.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** The port file goes away with the backend that wrote it, and only with that one. */
class PortFileCleanupTest {

    @TempDir
    Path folder;

    private PortManager manager(Path file) {
        PortManager manager = new PortManager();
        ReflectionTestUtils.setField(manager, "portConfigFile", file.toString());
        return manager;
    }

    @Test
    void theFileThisProcessWroteIsRemovedAtShutdown() throws Exception {
        Path file = folder.resolve("config/backend.port");
        PortManager manager = manager(file);
        manager.savePortToFile(41234);
        assertThat(manager.readPortFromFile()).isEqualTo(41234);

        manager.cleanupPortFile();

        assertThat(file).doesNotExist();
        manager.cleanupPortFile();
    }

    @Test
    void aFileWrittenByAnotherStartStays() throws Exception {
        Path file = folder.resolve("config/backend.port");
        Files.createDirectories(file.getParent());
        String other = "{\"port\":42999,\"pid\":" + (ProcessHandle.current().pid() + 1) + "}";
        Files.writeString(file, other);

        manager(file).cleanupPortFile();

        assertThat(file).exists().hasContent(other);
    }
}
