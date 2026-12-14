package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;

/** The optional "icon" a structure shows on its NEI tab and machine buttons (N15). */
class StructureIconTest {

    private static IStructureEntry read(String json) {
        return StructureJsonReader.readFile(new JsonParser().parse(json)).structures.get("M");
    }

    @Test
    void theIconIsRead() {
        IStructureEntry entry = read(
            "[{\"name\":\"M\",\"icon\":\"minecraft:furnace\",\"layers\":[{\"rows\":[\"Q\"]}]}]");
        assertEquals("minecraft:furnace", entry.getIcon());
    }

    @Test
    void noIconMeansTheBlueprint() {
        assertNull(read("[{\"name\":\"M\",\"layers\":[{\"rows\":[\"Q\"]}]}]").getIcon());
    }

    @Test
    void theIconSurvivesSerializing() {
        IStructureEntry entry = read(
            "[{\"name\":\"M\",\"icon\":\"minecraft:wool:14\",\"layers\":[{\"rows\":[\"Q\"]}]}]");
        assertEquals(
            "minecraft:wool:14",
            entry.serialize()
                .get("icon")
                .getAsString());
    }
}
