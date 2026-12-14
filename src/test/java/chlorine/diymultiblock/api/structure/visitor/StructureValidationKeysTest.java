package chlorine.diymultiblock.api.structure.visitor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;

// The editor marks a structure error on the key it names, so each message needs the layer it is about.
class StructureValidationKeysTest {

    @Test
    void aRowOfTheWrongLengthPointsAtItsLayer() throws Exception {
        String json = "[{\"name\":\"M\",\"layers\":[{\"rows\":[\"QCC\"]},{\"rows\":[\"CC\"]}],"
            + "\"mappings\":{\"C\":{\"blocks\":[\"minecraft:stone:0\"]}}}]";
        IStructureEntry entry = new StructureJsonReader(null)
            .readStream(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))).structures.get("M");
        StructureValidationVisitor visitor = new StructureValidationVisitor();

        entry.accept(visitor);

        assertEquals(Arrays.asList("layers[1]"), visitor.getErrorKeys());
    }

    @Test
    void aMissingControllerPointsAtLayers() throws Exception {
        String json = "[{\"name\":\"M\",\"layers\":[{\"rows\":[\"CC\"]}],"
            + "\"mappings\":{\"C\":{\"blocks\":[\"minecraft:stone:0\"]}}}]";
        IStructureEntry entry = new StructureJsonReader(null)
            .readStream(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))).structures.get("M");
        StructureValidationVisitor visitor = new StructureValidationVisitor();

        entry.accept(visitor);

        assertEquals(Arrays.asList("layers"), visitor.getErrorKeys());
    }
}
