package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;

// layers[].repeat is optional: a file without it reads, validates and writes back as before.
class LayerRepeatJsonTest {

    private static final String MAPPINGS = "\"mappings\":{\"C\":{\"blocks\":[\"minecraft:stone:0\"]}}";

    private static IStructureEntry read(String layers) throws Exception {
        String json = "[{\"name\":\"M\",\"layers\":[" + layers + "]," + MAPPINGS + "}]";
        return new StructureJsonReader(null)
            .readStream(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))).structures.get("M");
    }

    @Test
    void aLayerWithoutRepeatHasNone() throws Exception {
        IStructureEntry entry = read("{\"rows\":[\"QC\"]},{\"rows\":[\"CC\"]}");

        assertNull(
            entry.getLayers()
                .get(1)
                .getRepeat());
        JsonObject written = entry.getLayers()
            .get(1)
            .serialize();
        assertFalse(written.has("repeat"));
    }

    @Test
    void repeatIsReadAndWrittenBack() throws Exception {
        IStructureEntry entry = read(
            "{\"rows\":[\"QC\"]},{\"name\":\"body\",\"rows\":[\"CC\"],\"repeat\":{\"min\":2,\"max\":5}}");

        LayerRepeat r = entry.getLayers()
            .get(1)
            .getRepeat();
        assertEquals(2, r.getMin());
        assertEquals(5, r.getMax());
        JsonObject written = entry.getLayers()
            .get(1)
            .serialize()
            .getAsJsonObject("repeat");
        assertEquals(
            2,
            written.get("min")
                .getAsInt());
        assertEquals(
            5,
            written.get("max")
                .getAsInt());
    }

    @Test
    void aMissingMinIsOneAndAMissingMaxIsMin() throws Exception {
        IStructureEntry entry = read(
            "{\"rows\":[\"QC\"]},{\"rows\":[\"CC\"],\"repeat\":{\"max\":4}},{\"rows\":[\"CC\"]}");
        assertEquals(
            1,
            entry.getLayers()
                .get(1)
                .getRepeat()
                .getMin());

        IStructureEntry fixed = read("{\"rows\":[\"QC\"]},{\"rows\":[\"CC\"],\"repeat\":{\"min\":3}}");
        assertEquals(
            3,
            fixed.getLayers()
                .get(1)
                .getRepeat()
                .getMax());
    }

    @Test
    void aRepeatingControllerLayerIsAnErrorOnItsRepeatKey() throws Exception {
        IStructureEntry entry = read("{\"rows\":[\"QC\"],\"repeat\":{\"min\":1,\"max\":2}},{\"rows\":[\"CC\"]}");
        StructureValidationVisitor visitor = new StructureValidationVisitor();

        entry.accept(visitor);

        assertEquals(Arrays.asList("layers[0].repeat"), visitor.getErrorKeys());
    }

    @Test
    void aValidRepeatPassesValidation() throws Exception {
        IStructureEntry entry = read("{\"rows\":[\"QC\"]},{\"rows\":[\"CC\"],\"repeat\":{\"min\":1,\"max\":8}}");
        StructureValidationVisitor visitor = new StructureValidationVisitor();

        entry.accept(visitor);

        assertEquals(Arrays.asList(), visitor.getErrorKeys());
    }
}
