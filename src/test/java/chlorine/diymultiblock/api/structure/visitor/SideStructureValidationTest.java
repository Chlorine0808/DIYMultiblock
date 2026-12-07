package chlorine.diymultiblock.api.structure.visitor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;

// A structure named in another one's tierStructures is matched around that machine's controller,
// so it has no Q of its own and must still load.
class SideStructureValidationTest {

    private static final String FILE = "[{\"name\":\"Main\",\"layers\":[{\"rows\":[\"Q\"]}],"
        + "\"tierStructures\":[{\"name\":\"Booster\",\"component\":\"b\",\"offsets\":[[1,0,0]]}]},"
        + "{\"name\":\"Booster\",\"layers\":[{\"rows\":[\"G\"]}],\"mappings\":{\"G\":\"minecraft:glowstone\"}}]";

    private static Map<String, IStructureEntry> read() throws Exception {
        return new StructureJsonReader(null)
            .readStream(new ByteArrayInputStream(FILE.getBytes(StandardCharsets.UTF_8))).structures;
    }

    @Test
    void aSideStructureNeedsNoController() throws Exception {
        StructureValidationVisitor visitor = new StructureValidationVisitor();
        visitor.setSideStructures(Collections.singleton("Booster"));

        read().get("Booster")
            .accept(visitor);

        assertFalse(visitor.hasErrors(), visitor.getErrors()::toString);
    }

    @Test
    void anOrdinaryStructureStillNeedsOne() throws Exception {
        StructureValidationVisitor visitor = new StructureValidationVisitor();
        visitor.setSideStructures(Collections.singleton("Other"));

        read().get("Booster")
            .accept(visitor);

        assertTrue(visitor.hasErrors());
    }

    @Test
    void sideStructureNamesComeFromEveryTierStructuresList() throws Exception {
        assertEquals(
            Collections.singleton("Booster"),
            StructureValidationVisitor.sideStructureNames(
                Arrays.asList(
                    read().values()
                        .toArray(new IStructureEntry[0]))));
    }
}
