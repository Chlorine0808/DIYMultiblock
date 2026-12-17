package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * The icon NEI puts beside a dimension condition (N2). The file has OmoshiroiKamo's
 * NEIdimensions.json shape and is only needed to change the built-in choices.
 */
class NeiDimensionIconsTest {

    @Test
    void theBuiltInIconsCoverTheThreeVanillaDimensions() {
        NeiDimensionIcons icons = NeiDimensionIcons.builtIn();
        assertEquals("minecraft:grass:0", icons.icon(0));
        assertEquals("minecraft:netherrack:0", icons.icon(-1));
        assertEquals("minecraft:end_stone:0", icons.icon(1));
        assertEquals("Overworld", icons.name(0));
    }

    @Test
    void aDimensionTheFileDoesNotNameTakesForgesName() {
        NeiDimensionIcons icons = NeiDimensionIcons.builtIn();
        assertEquals("Twilight Forest", icons.name(7, id -> "Twilight Forest"));
        assertEquals("Overworld", icons.name(0, id -> "Forge name"), "the file wins");
        assertEquals("Dim 7", icons.name(7, id -> null), "no Forge name either");
    }

    @Test
    void anUnknownDimensionHasNoIconAndANumberedName() {
        NeiDimensionIcons icons = NeiDimensionIcons.builtIn();
        assertNull(icons.icon(7), "null means the unknown icon");
        assertEquals("Dim 7", icons.name(7));
    }

    @Test
    void theFileAddsAndOverridesDimensions() {
        NeiDimensionIcons icons = NeiDimensionIcons.parse(
            "{\"dimensions\": ["
                + "{\"id\": 7, \"name\": \"Twilight\", \"catalystItem\": \"minecraft:sapling\", \"catalystMeta\": 2},"
                + "{\"id\": 0, \"name\": \"Home\", \"catalystItem\": \"minecraft:stone:1\"}"
                + "]}");
        assertEquals("minecraft:sapling:2", icons.icon(7));
        assertEquals("Twilight", icons.name(7));
        assertEquals("minecraft:stone:1", icons.icon(0), "a meta in the item name wins over catalystMeta");
        assertEquals("Home", icons.name(0));
        assertEquals("minecraft:netherrack:0", icons.icon(-1), "dimensions the file leaves out keep their default");
    }

    @Test
    void aBrokenFileFallsBackToTheBuiltInIcons() {
        assertEquals(
            "minecraft:grass:0",
            NeiDimensionIcons.parse("{ not json")
                .icon(0));
    }
}
