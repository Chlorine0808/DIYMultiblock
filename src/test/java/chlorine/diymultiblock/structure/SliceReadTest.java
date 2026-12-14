package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;

/**
 * Structures in one file whose repeats share names keep their own ranges (MR1: the D2-1 page
 * showed D2-2's "body x1-2, coil x1-2").
 */
class SliceReadTest {

    private static final String SET = "{\"name\":\"coil\",\"repeat\":{\"min\":%d,\"max\":%d},"
        + "\"layers\":[{\"rows\":[\"G\"]},{\"rows\":[\"C\"]}]}";

    private static String structure(String name, int bodyMin, int bodyMax, int coilMin, int coilMax) {
        return "{\"name\":\"" + name
            + "\",\"layers\":[{\"name\":\"cap\",\"rows\":[\"C\"]},"
            + "{\"name\":\"body\",\"rows\":[\"C\"],\"repeat\":{\"min\":"
            + bodyMin
            + ",\"max\":"
            + bodyMax
            + "}},"
            + String.format(SET, coilMin, coilMax)
            + ",{\"name\":\"base\",\"rows\":[\"Q\"]}]}";
    }

    @Test
    void eachStructureKeepsItsOwnRepeatRanges() {
        String json = "[" + structure("A", 1, 3, 0, 2) + "," + structure("B", 1, 2, 1, 2) + "]";
        Map<String, IStructureEntry> read = StructureJsonReader.readFile(new JsonParser().parse(json)).structures;
        assertEquals(
            "Repeats: body x1-3, coil x0-2",
            StructureSlices.describe(
                read.get("A")
                    .getLayers()));
        assertEquals(
            "Repeats: body x1-2, coil x1-2",
            StructureSlices.describe(
                read.get("B")
                    .getLayers()));
    }
}
