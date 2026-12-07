package chlorine.diymultiblock.api.structure.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;

/**
 * The default object's mappings passed validation but never reached the structures, so a symbol drawn from it had
 * no block when the machine was built.
 */
class DefaultMappingsTest {

    private static IStructureEntry read(String json) {
        return StructureJsonReader.readFile(new JsonParser().parse(json)).structures.get("M");
    }

    @Test
    void aSymbolFromTheDefaultsReachesTheStructure() {
        IStructureEntry entry = read(
            "[{\"name\":\"M\",\"layers\":[{\"rows\":[\"QC\"]}]},"
                + "{\"name\":\"default\",\"mappings\":{\"C\":\"minecraft:stone\"}}]");

        assertTrue(
            entry.getMappings()
                .containsKey('C'));
    }

    @Test
    void theStructuresOwnMappingWins() {
        IStructureEntry entry = read(
            "[{\"name\":\"default\",\"mappings\":{\"C\":\"minecraft:stone\"}},"
                + "{\"name\":\"M\",\"layers\":[{\"rows\":[\"QC\"]}],\"mappings\":{\"C\":\"minecraft:dirt\"}}]");

        assertEquals(
            "minecraft:dirt",
            ((BlockMapping) entry.getMappings()
                .get('C')).getBlockId());
    }
}
