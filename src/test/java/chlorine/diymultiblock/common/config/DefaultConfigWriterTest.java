package chlorine.diymultiblock.common.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The example machines are written only into a config that did not exist at all.
 *
 * Decided 2026-12-09 (run/future_roadmap.md, post-release 8 T1-T2 and 10 X1-X2): when the whole
 * config/diymultiblock/ is missing, every example machine is written; when it exists, nothing is,
 * even if structures/ or recipes/ is gone. Before this the check was per folder, so deleting one
 * folder brought back only its half of the examples (recipes without their structures).
 */
class DefaultConfigWriterTest {

    @TempDir
    File configDir;

    private final Map<String, byte[]> resources = new HashMap<>();

    private Map<String, List<String>> manifest() {
        Map<String, List<String>> manifest = new LinkedHashMap<>();
        manifest.put(DefaultConfigWriter.STRUCTURES, Arrays.asList("a.json", "b.json"));
        manifest.put(DefaultConfigWriter.RECIPES, Collections.singletonList("a.json"));
        manifest.put(DefaultConfigWriter.STRUCTURE_IO, Collections.singletonList("a.json"));
        for (Map.Entry<String, List<String>> e : manifest.entrySet()) {
            for (String file : e.getValue()) {
                resources.put(
                    DefaultConfigWriter.resourcePath(e.getKey(), file),
                    ("{\"from\":\"" + e.getKey() + "/" + file + "\"}").getBytes(StandardCharsets.UTF_8));
            }
        }
        return manifest;
    }

    private Map<String, Integer> write(boolean configExisted, File patternDir, Map<String, List<String>> manifest) {
        return DefaultConfigWriter.writeExamples(configExisted, configDir, patternDir, manifest, path -> {
            byte[] bytes = resources.get(path);
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        });
    }

    private Map<String, Integer> writeFresh() {
        return write(false, new File(configDir, "structure_io"), manifest());
    }

    @Test
    void writesEveryExampleIntoAConfigThatDidNotExist() {
        writeFresh();

        assertTrue(new File(configDir, "structures/a.json").isFile());
        assertTrue(new File(configDir, "structures/b.json").isFile());
        assertTrue(new File(configDir, "recipes/a.json").isFile());
        assertTrue(new File(configDir, "structure_io/a.json").isFile());
    }

    @Test
    void writesNothingWhenTheConfigExistedEvenWithFoldersMissing() {
        Map<String, Integer> written = write(true, new File(configDir, "structure_io"), manifest());

        assertTrue(written.isEmpty());
        assertFalse(new File(configDir, "structures").exists(), "a missing folder alone must not bring examples back");
        assertFalse(new File(configDir, "recipes").exists());
        assertFalse(new File(configDir, "structure_io").exists());
    }

    /** Other files of a fresh config (general.cfg) are written before the examples; they stay. */
    @Test
    void keepsAFileAlreadyThere() throws IOException {
        File recipes = new File(configDir, "recipes");
        assertTrue(recipes.mkdirs());
        Files.write(new File(recipes, "a.json").toPath(), "mine".getBytes(StandardCharsets.UTF_8));

        writeFresh();

        assertEquals(
            "mine",
            new String(Files.readAllBytes(new File(recipes, "a.json").toPath()), StandardCharsets.UTF_8));
        assertTrue(new File(configDir, "structures/a.json").isFile());
    }

    @Test
    void leavesAFileInTheWayOfAFolderUntouched() throws IOException {
        File recipes = new File(configDir, "recipes");
        Files.write(recipes.toPath(), "mine".getBytes(StandardCharsets.UTF_8));

        writeFresh();

        assertTrue(recipes.isFile(), "a file where recipes/ would go must be left as it is");
        assertEquals("mine", new String(Files.readAllBytes(recipes.toPath()), StandardCharsets.UTF_8));
        assertTrue(new File(configDir, "structures/a.json").isFile(), "the other folders are still written");
    }

    @Test
    void reportsHowManyFilesItActuallyWrote() {
        Map<String, List<String>> manifest = manifest();
        resources.remove(DefaultConfigWriter.resourcePath(DefaultConfigWriter.STRUCTURES, "a.json"));

        Map<String, Integer> written = write(false, new File(configDir, "structure_io"), manifest);

        assertEquals(Integer.valueOf(1), written.get(DefaultConfigWriter.STRUCTURES));
        assertEquals(Integer.valueOf(1), written.get(DefaultConfigWriter.RECIPES));
        assertFalse(new File(configDir, "structures/a.json").exists());
        assertTrue(new File(configDir, "structures/b.json").isFile());
    }

    @Test
    void writesPatternsToConfiguredDirectory() {
        write(false, new File(configDir, "custom_io"), manifest());

        assertTrue(new File(configDir, "custom_io/a.json").isFile());
        assertFalse(new File(configDir, "structure_io").exists());
    }

    @Test
    void writesResourceBytesUnchanged() throws IOException {
        writeFresh();

        assertArrayEquals(
            resources.get(DefaultConfigWriter.resourcePath(DefaultConfigWriter.STRUCTURES, "b.json")),
            Files.readAllBytes(new File(configDir, "structures/b.json").toPath()));
    }
}
