package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Real file system events, so each wait polls instead of sleeping a fixed time.
class ConfigWatcherTest {

    @TempDir
    Path dir;

    private final List<String> changes = new CopyOnWriteArrayList<>();

    private void write(String name) throws Exception {
        Path file = dir.resolve(name);
        Files.createDirectories(file.getParent());
        Files.write(file, "{}".getBytes(StandardCharsets.UTF_8));
    }

    private boolean seen(String name) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (changes.contains(name)) return true;
            Thread.sleep(100);
        }
        return false;
    }

    @Test
    void jsonChangesAreReportedAtAnyDepthAndDumpAndOtherFilesAreNot() throws Exception {
        Files.createDirectories(dir.resolve("recipes/captured"));
        Files.createDirectories(dir.resolve("dump"));
        try (ConfigWatcher watcher = ConfigWatcher.start(dir, changes::add)) {
            write("dump/items.json");
            write("recipes/errors.txt");
            write("recipes/captured/a.json");
            write("tiers.json");
            assertTrue(seen("recipes/captured/a.json"));
            assertTrue(seen("tiers.json"));
        }
        assertFalse(changes.contains("dump/items.json"));
        assertFalse(changes.contains("recipes/errors.txt"));
    }

    @Test
    void aFolderCreatedAfterTheStartIsWatchedToo() throws Exception {
        try (ConfigWatcher watcher = ConfigWatcher.start(dir, changes::add)) {
            Files.createDirectories(dir.resolve("structures/more"));
            Thread.sleep(500);
            write("structures/more/s.json");
            assertTrue(seen("structures/more/s.json"));
        }
    }

    /** Nested folders filled right away: each one lands while its parent is being registered. */
    @Test
    void filesWrittenWhileTheirFoldersAreBeingRegisteredAreAllReported() throws Exception {
        try (ConfigWatcher watcher = ConfigWatcher.start(dir, changes::add)) {
            for (int i = 0; i < 200; i++) write("a" + i + "/b/c/s.json");
            for (int i = 0; i < 200; i++) assertTrue(seen("a" + i + "/b/c/s.json"), "a" + i);
        }
    }

    @Test
    void aDumpFolderCreatedAfterTheStartStaysUnwatched() throws Exception {
        try (ConfigWatcher watcher = ConfigWatcher.start(dir, changes::add)) {
            Files.createDirectories(dir.resolve("dump"));
            Thread.sleep(500);
            write("dump/blocks.json");
            write("marker.json");
            assertTrue(seen("marker.json"));
        }
        assertFalse(changes.contains("dump/blocks.json"));
    }
}
