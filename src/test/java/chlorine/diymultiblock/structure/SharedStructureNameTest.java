package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.io.StructureJsonReader;

/**
 * Two structures with one name used to leave whichever was read last, in an order listFiles does not fix
 * (run/docs_audit_2026-12-07.md DC12).
 */
class SharedStructureNameTest {

    private static String structure(String name) {
        return "{\"name\":\"" + name + "\",\"layers\":[{\"rows\":[\"Q\"]}]}";
    }

    private static StructureJsonReader.FileData read(String json) {
        return StructureJsonReader.readFile(new JsonParser().parse(json));
    }

    @Test
    void aNameInTwoFilesIsShared() {
        Map<String, StructureJsonReader.FileData> files = new LinkedHashMap<>();
        files.put("a.json", read("[" + structure("M") + "," + structure("N") + "]"));
        files.put("b.json", read(structure("M")));

        Map<String, List<String>> shared = StructureManager.sharedNames(files);

        assertEquals(Collections.singletonMap("M", Arrays.asList("a.json", "b.json")), shared);
    }

    @Test
    void aNameTwiceInOneFileIsShared() {
        Map<String, StructureJsonReader.FileData> files = new LinkedHashMap<>();
        files.put("a.json", read("[" + structure("M") + "," + structure("M") + "]"));

        assertEquals(
            Collections.singletonMap("M", Arrays.asList("a.json", "a.json")),
            StructureManager.sharedNames(files));
    }
}
