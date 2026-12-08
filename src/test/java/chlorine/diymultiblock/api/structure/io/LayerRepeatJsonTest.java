package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.LayerGroup;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureEntry;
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
    void aSetIsFlattenedWithEveryMemberSharingItsGroup() throws Exception {
        IStructureEntry entry = read(
            "{\"rows\":[\"QC\"]},{\"name\":\"coil\",\"repeat\":{\"min\":0,\"max\":3},\"layers\":[{\"rows\":[\"CC\"]},{\"name\":\"gap\",\"rows\":[\"C_\"]}]},{\"rows\":[\"CC\"]}");

        assertEquals(
            4,
            entry.getLayers()
                .size());
        LayerGroup group = entry.getLayers()
            .get(1)
            .getGroup();
        assertEquals("coil", group.getName());
        assertEquals(
            3,
            group.getRepeat()
                .getMax());
        assertSame(
            group,
            entry.getLayers()
                .get(2)
                .getGroup());
        assertNull(
            entry.getLayers()
                .get(3)
                .getGroup());
        assertEquals(
            "gap",
            entry.getLayers()
                .get(2)
                .getName());
    }

    @Test
    void aSetIsWrittenBackNested() throws Exception {
        IStructureEntry entry = read(
            "{\"rows\":[\"QC\"]},{\"name\":\"coil\",\"repeat\":{\"min\":0,\"max\":3},\"layers\":[{\"rows\":[\"CC\"]},{\"rows\":[\"C_\"]}]},{\"rows\":[\"CC\"]}");

        JsonArray layers = ((StructureEntry) entry).serialize()
            .getAsJsonArray("layers");

        assertEquals(3, layers.size());
        JsonObject set = layers.get(1)
            .getAsJsonObject();
        assertEquals(
            "coil",
            set.get("name")
                .getAsString());
        assertEquals(
            3,
            set.getAsJsonObject("repeat")
                .get("max")
                .getAsInt());
        assertEquals(
            2,
            set.getAsJsonArray("layers")
                .size());
        assertFalse(set.has("rows"));
    }

    @Test
    void aSetInsideASetIsMarkedNested() throws Exception {
        IStructureEntry entry = read(
            "{\"rows\":[\"QC\"]},{\"name\":\"a\",\"repeat\":{\"max\":2},\"layers\":[{\"rows\":[\"CC\"]},{\"name\":\"b\",\"layers\":[{\"rows\":[\"C_\"]}]}]}");

        assertTrue(
            entry.getLayers()
                .get(2)
                .getGroup()
                .isNested());
    }

    @Test
    void anEmptySetStandsAsALayerWithoutRows() throws Exception {
        IStructureEntry entry = read("{\"rows\":[\"QC\"]},{\"name\":\"a\",\"repeat\":{\"max\":2},\"layers\":[]}");

        assertTrue(
            entry.getLayers()
                .get(1)
                .getRows()
                .isEmpty());
    }

    @Test
    void aValidRepeatPassesValidation() throws Exception {
        IStructureEntry entry = read("{\"rows\":[\"QC\"]},{\"rows\":[\"CC\"],\"repeat\":{\"min\":1,\"max\":8}}");
        StructureValidationVisitor visitor = new StructureValidationVisitor();

        entry.accept(visitor);

        assertEquals(Arrays.asList(), visitor.getErrorKeys());
    }
}
