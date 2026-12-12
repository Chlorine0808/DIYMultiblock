package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.BlockMapping;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureEntryBuilder;
import chlorine.diymultiblock.api.structure.core.StructureLayer;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TierStructureRef.OffsetPair;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;

/**
 * The blocks a blueprint's chosen form needs (C6 P6, P7), counted the way the machine editor's
 * material list counts them: every cell but the empty ones, the controller as one block.
 */
class BlueprintPlanTest {

    private static final String CONTROLLER = "diymultiblock:machine_controller";

    private static Map<String, Integer> map(Object... pairs) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], (Integer) pairs[i + 1]);
        return m;
    }

    private static IStructureEntry machine() {
        return new StructureEntryBuilder().setName("Tall")
            .addLayer(new StructureLayer("base", Arrays.asList("CQC", "C_C"), null))
            .addLayer(new StructureLayer("body", Arrays.asList("GSG"), new LayerRepeat(1, 6)))
            .addMapping('C', new TieredBlockMapping('C', "casing", map("a:low", 1, "a:high", 2)))
            .addMapping('G', new BlockMapping('G', "minecraft:glass"))
            .addMapping('S', new BlockMapping('S', Arrays.asList("minecraft:stone", "minecraft:cobblestone")))
            .addTierStructure(
                new TierStructureRef(
                    "Booster",
                    1,
                    "booster",
                    Arrays.asList(new OffsetPair(new int[] { 3, 0, 0 }, null)),
                    false))
            .build();
    }

    private static IStructureEntry booster() {
        return new StructureEntryBuilder().setName("Booster")
            .addLayer(new StructureLayer("only", Arrays.asList("GG"), null))
            .addMapping('G', new BlockMapping('G', "minecraft:glowstone"))
            .build();
    }

    private static Map<String, Integer> materials(BuildSettings settings) {
        Map<String, IStructureEntry> known = new HashMap<>();
        known.put("Booster", booster());
        return BlueprintPlan.materials(machine(), settings, known::get, CONTROLLER);
    }

    @Test
    void theShortestLowestFormNeedsItsOwnBlocks() {
        assertEquals(
            map("a:low", 4, CONTROLLER, 1, "minecraft:glass", 2, "minecraft:stone", 1),
            materials(BuildSettings.fromNbt(null)));
    }

    @Test
    void theChosenTierAndCountChangeTheBlocks() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setTier("casing", 2);
        s.setRepeat("body", 3);

        assertEquals(map("a:high", 4, CONTROLLER, 1, "minecraft:glass", 6, "minecraft:stone", 3), materials(s));
    }

    @Test
    void aChosenSideStructureAddsItsBlocks() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setSide("booster", 1);

        assertEquals(2, (int) materials(s).get("minecraft:glowstone"));
    }

    @Test
    void missingCountsOnlyTheShortfall() {
        Map<String, Integer> missing = BlueprintPlan.missing(
            map("a:low", 4, "minecraft:glass", 2, "minecraft:stone", 1),
            map("a:low", 1, "minecraft:glass", 5));

        assertEquals(map("a:low", 3, "minecraft:stone", 1), missing);
    }

    @Test
    void nothingIsMissingWhenAllIsCarried() {
        assertTrue(
            BlueprintPlan.missing(map("a:low", 4), map("a:low", 4))
                .isEmpty());
    }

    /**
     * The GUI draws the column on x, the layer counted from the bottom on y and the row on z. One
     * step from Q toward {@link BlueprintPlan#previewFront} must be one step toward the built
     * machine's front in StructureLib's terms (C - 1, A and B unchanged), where the player stands.
     */
    private static void assertPreviewFrontIsTheBuiltFront(String defaultFacing) {
        String[][] shape = { { "___", "___", "___" }, { "___", "_Q_", "___" }, { "___", "___", "___" } };
        ForgeDirection front = BlueprintPlan.previewFront(defaultFacing);
        int col = 1, layer = 1, row = 1;
        int[] q = StructureShape.toProcessed(shape, defaultFacing, col, layer, row);
        int[] step = StructureShape
            .toProcessed(shape, defaultFacing, col + front.offsetX, layer - front.offsetY, row + front.offsetZ);

        assertArrayEquals(new int[] { q[0], q[1], q[2] - 1 }, step, defaultFacing + " faces " + front);
    }

    @Test
    void theControllerInThePreviewFacesTheFrontOfAHorizontalMachine() {
        assertPreviewFrontIsTheBuiltFront(null);
        assertPreviewFrontIsTheBuiltFront("NORTH");
    }

    @Test
    void theControllerInThePreviewFacesTheFrontOfAnUprightMachine() {
        assertPreviewFrontIsTheBuiltFront("UP");
        assertPreviewFrontIsTheBuiltFront("DOWN");
    }
}
