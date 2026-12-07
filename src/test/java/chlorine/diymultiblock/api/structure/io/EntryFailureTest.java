package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/**
 * An entry that cannot be built used to throw out of the file and take its neighbours with it
 * (run/docs_audit_2026-12-07.md DC13).
 */
class EntryFailureTest {

    @Test
    void anEntryWithoutANameIsLeftOutAlone() {
        StructureJsonReader.FileData data = StructureJsonReader.readFile(
            new JsonParser().parse("[{\"layers\":[{\"rows\":[\"Q\"]}]},{\"name\":\"M\",\"layers\":[{\"rows\":[\"Q\"]}]}]"));

        assertEquals(
            1,
            data.structures.size());
        assertTrue(data.structures.containsKey("M"));
        assertEquals(1, data.failures.size());
    }
}
