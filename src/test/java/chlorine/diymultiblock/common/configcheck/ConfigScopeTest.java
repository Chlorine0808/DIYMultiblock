package chlorine.diymultiblock.common.configcheck;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The scan has to see exactly what the loaders read: structures and structure IO patterns only directly in their
 * folder, recipes in every subfolder (recipes/captured holds saved captures), plus tiers.json. What the game writes
 * itself (dump/, nbt/, scans/, errors.txt) and what only one side reads (lang/, NEIdimensions.json) stay out, or a
 * client would be refused for files that change nothing on the server.
 */
class ConfigScopeTest {

    @TempDir
    File root;

    private void file(String path, String text) throws IOException {
        File f = new File(root, path);
        f.getParentFile()
            .mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private List<String> scanned(String structureIo) {
        return new ArrayList<>(
            ConfigScope.scan(root, structureIo)
                .keySet());
    }

    @Test
    void picksWhatTheLoadersRead() throws IOException {
        file("tiers.json", "{}");
        file("structures/a.json", "{}");
        file("structures/old/b.json", "{}");
        file("recipes/r.json", "{}");
        file("recipes/captured/c.json", "{}");
        file("recipes/deep/er/d.json", "{}");
        file("structure_io/p.json", "{}");
        file("structure_io/sub/q.json", "{}");
        assertEquals(
            Arrays.asList(
                "recipes/captured/c.json",
                "recipes/deep/er/d.json",
                "recipes/r.json",
                "structure_io/p.json",
                "structures/a.json",
                "tiers.json"),
            scanned("structure_io"));
    }

    @Test
    void leavesOutWhatTheGameWritesAndWhatOneSideReads() throws IOException {
        file("recipes/errors.txt", "x");
        file("recipes/r.json.bak", "x");
        file("structures/a.json.pre-rename", "x");
        file("dump/items.json", "{}");
        file("nbt/held.json", "{}");
        file("scans/s.json", "{}");
        file("lang/ja_JP.lang", "x");
        file("NEIdimensions.json", "{}");
        file("editor.html", "x");
        assertEquals(new ArrayList<String>(), scanned("structure_io"));
    }

    @Test
    void theStructureIoFolderFollowsTheConfiguredName() throws IOException {
        file("structure_io/p.json", "{}");
        file("patterns/p.json", "{}");
        assertEquals(Arrays.asList("patterns/p.json"), scanned("  patterns "));
    }

    @Test
    void aBlankStructureIoNameFallsBackToTheDefault() throws IOException {
        file("structure_io/p.json", "{}");
        assertEquals(Arrays.asList("structure_io/p.json"), scanned("   "));
        assertEquals(Arrays.asList("structure_io/p.json"), scanned(null));
    }

    @Test
    void aNestedStructureIoNameIsWrittenWithForwardSlashes() throws IOException {
        file("io/patterns/p.json", "{}");
        assertEquals(Arrays.asList("io/patterns/p.json"), scanned("io\\patterns"));
    }

    @Test
    void aStructureIoFolderSharedWithStructuresIsListedOnce() throws IOException {
        file("structures/a.json", "{}");
        assertEquals(Arrays.asList("structures/a.json"), scanned("structures"));
    }

    @Test
    void theHashFollowsTheBytes() throws IOException {
        file("tiers.json", "{\"a\": 1}\n");
        file("structures/a.json", "{\"a\": 1}\r\n");
        file("recipes/r.json", "{\"a\": 2}\n");
        Map<String, Long> scan = ConfigScope.scan(root, "structure_io");
        assertEquals(scan.get("tiers.json"), scan.get("structures/a.json"));
        assertEquals(
            false,
            scan.get("tiers.json")
                .equals(scan.get("recipes/r.json")));
    }

    @Test
    void aMissingConfigFolderScansEmpty() {
        assertEquals(
            0,
            ConfigScope.scan(new File(root, "absent"), "structure_io")
                .size());
    }
}
