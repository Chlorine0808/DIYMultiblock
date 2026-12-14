package chlorine.diymultiblock.structure.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Two patterns with one name used to leave whichever was read last, in an order listFiles does not fix. Both are now
 * refused with an error (run/docs_audit_2026-12-07.md DC12).
 */
class DuplicatePatternNameTest {

    @TempDir
    File dir;

    private static String pattern(String name) {
        return "{ \"name\": \"" + name
            + "\", \"mappings\": { \"O\": \"minecraft:obsidian\" }, \"layers\": [ [\"O\"] ] }";
    }

    private void write(String file, String text) throws IOException {
        Files.write(new File(dir, file).toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    @AfterEach
    void clear() {
        StructurePatternLoader.getInstance()
            .clear();
    }

    @Test
    void aNameInTwoFilesIsRefused() throws IOException {
        write("a.json", pattern("pair"));
        write("b.json", pattern("pair"));
        write("c.json", pattern("other"));

        StructurePatternLoader loader = StructurePatternLoader.getInstance();
        loader.loadFrom(dir);

        assertNull(loader.get("pair"));
        assertNotNull(loader.get("other"));
        assertEquals(
            2,
            loader.getErrors()
                .size());
        assertTrue(
            loader.getErrors()
                .get(0)
                .getMessage()
                .contains("pair"));
    }

    @Test
    void aNameTwiceInOneFileIsRefused() throws IOException {
        write("a.json", "[" + pattern("pair") + "," + pattern("pair") + "]");

        StructurePatternLoader loader = StructurePatternLoader.getInstance();
        loader.loadFrom(dir);

        assertNull(loader.get("pair"));
        assertEquals(
            2,
            loader.getErrors()
                .size());
    }
}
