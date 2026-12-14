package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.LayerGroup;
import chlorine.diymultiblock.api.structure.core.LayerRepeat;
import chlorine.diymultiblock.api.structure.core.StructureEntryBuilder;
import chlorine.diymultiblock.api.structure.core.StructureLayer;
import chlorine.diymultiblock.api.structure.core.TierStructureRef;
import chlorine.diymultiblock.api.structure.core.TierStructureRef.OffsetPair;
import chlorine.diymultiblock.api.structure.core.TieredBlockMapping;

/**
 * What the blueprint GUI keeps in the blueprint's NBT (C6 P2-P4, P9): a tier per component, a count
 * per repeatable layer and a tier per side-structure component, always inside the structure's range.
 */
class BuildSettingsTest {

    private static Map<String, Integer> tiers(Object... pairs) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], (Integer) pairs[i + 1]);
        return m;
    }

    /** Casing with three tiers, glass with two, body standing 1 to 6 times, a booster up to tier 2. */
    private static IStructureEntry machine() {
        return new StructureEntryBuilder().setName("Tall")
            .addLayer(new StructureLayer("base", Arrays.asList("CQC"), null))
            .addLayer(new StructureLayer("body", Arrays.asList("GGG"), new LayerRepeat(1, 6)))
            .addMapping('C', new TieredBlockMapping('C', "casing", tiers("a:a", 1, "a:b", 2, "a:c", 3)))
            .addMapping('G', new TieredBlockMapping('G', "glass", tiers("g:a", 1, "g:b", 2)))
            .addTierStructure(
                new TierStructureRef(
                    "Booster",
                    2,
                    "booster",
                    Arrays.asList(new OffsetPair(new int[] { 2, 0, 0 }, null)),
                    false))
            .build();
    }

    private static IStructureEntry oneCell(String name) {
        return new StructureEntryBuilder().setName(name)
            .addLayer(new StructureLayer("only", Arrays.asList("S"), null))
            .build();
    }

    @Test
    void anEmptyBlueprintBuildsTheSmallestLowestForm() {
        BuildSettings s = BuildSettings.fromNbt(null)
            .clampTo(machine());

        assertEquals(1, s.tier("casing"));
        assertEquals(1, s.tier("glass"));
        assertEquals(1, s.repeat("body"));
        assertEquals(0, s.side("booster"));
    }

    @Test
    void theChoicesSurviveTheNbt() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setTier("casing", 3);
        s.setRepeat("body", 5);
        s.setSide("booster", 2);

        BuildSettings back = BuildSettings.fromNbt(s.toNbt());

        assertEquals(3, back.tier("casing"));
        assertEquals(5, back.repeat("body"));
        assertEquals(2, back.side("booster"));
    }

    @Test
    void valuesOutsideTheRangeComeBackInside() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setTier("casing", 9);
        s.setTier("glass", -1);
        s.setRepeat("body", 40);
        s.setSide("booster", 7);

        BuildSettings c = s.clampTo(machine());

        assertEquals(3, c.tier("casing"));
        assertEquals(1, c.tier("glass"));
        assertEquals(6, c.repeat("body"));
        assertEquals(2, c.side("booster"));
    }

    @Test
    void choicesForPartsTheStructureNoLongerHasAreDropped() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setTier("coil", 2);
        s.setRepeat("tower", 3);
        s.setSide("pump", 1);

        NBTTagCompound tag = s.clampTo(machine())
            .toNbt();

        assertFalse(
            tag.getCompoundTag("tiers")
                .hasKey("coil"));
        assertFalse(
            tag.getCompoundTag("repeats")
                .hasKey("tower"));
        assertFalse(
            tag.getCompoundTag("sides")
                .hasKey("pump"));
    }

    @Test
    void theRangesFollowTheStructure() {
        BuildSettings.Ranges r = BuildSettings.ranges(machine());

        assertEquals(3, (int) r.tiers.get("casing"));
        assertEquals(2, (int) r.tiers.get("glass"));
        assertEquals(1, r.repeats.get("body")[0]);
        assertEquals(6, r.repeats.get("body")[1]);
        assertEquals(2, (int) r.sides.get("booster"));
    }

    @Test
    void eachRepeatHasItsOwnCountByName() {
        LayerGroup coil = new LayerGroup("coil", new LayerRepeat(0, 2));
        IStructureEntry twin = new StructureEntryBuilder().setName("Twin")
            .addLayer(new StructureLayer("base", Arrays.asList("CQC"), null))
            .addLayer(new StructureLayer("body", Arrays.asList("GGG"), new LayerRepeat(1, 3)))
            .addLayer(new StructureLayer(null, Arrays.asList("CCC"), null, coil))
            .addLayer(new StructureLayer(null, Arrays.asList("C_C"), null, coil))
            .build();
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setRepeat("body", 2);
        s.setRepeat("coil", 9);
        BuildSettings c = s.clampTo(twin);

        assertEquals(2, BuildSettings.ranges(twin).repeats.size());
        assertEquals(2, c.repeat("coil"));
        assertEquals("Twin#2#2", StructurePreviewPlan.piece(twin, c.planValues(twin)));
        assertEquals(1 + 2 + 2 * 2, BlueprintPlan.shape(twin, c).length);
    }

    @Test
    void thePreviewPlanBuildsTheChosenCountAndSide() {
        BuildSettings s = BuildSettings.fromNbt(null);
        s.setRepeat("body", 4);
        s.setSide("booster", 2);
        Map<String, Integer> values = s.clampTo(machine())
            .planValues(machine());

        assertEquals("Tall#4", StructurePreviewPlan.piece(machine(), values));
        assertEquals(
            "Booster",
            StructurePreviewPlan.sidePlacements(machine(), values, BuildSettingsTest::oneCell)
                .get(0).structure);
    }

    @Test
    void noSideIsBuiltUnlessChosen() {
        Map<String, Integer> values = BuildSettings.fromNbt(null)
            .clampTo(machine())
            .planValues(machine());

        assertTrue(
            StructurePreviewPlan.sidePlacements(machine(), values, BuildSettingsTest::oneCell)
                .isEmpty());
    }
}
