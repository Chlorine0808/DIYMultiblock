package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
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
 * NEI の構造ページで出すもの（スライダー・説明の行・建てる回数・建てる副構造）の検証。
 *
 * NEI の描画は実機でしか見えない（run/TESTING.md）。スライダーの値から何を建て、
 * 何を書くかはここで World なしに縛り、描画は人の確認（ingame_check_release.html）に回す。
 */
@DisplayName("NEI の構造ページの中身")
public class StructurePreviewPlanTest {

    private static StructureLayer layer(String name, LayerRepeat repeat, String... rows) {
        return new StructureLayer(name, Arrays.asList(rows), repeat);
    }

    private static OffsetPair at(int a, int b, int c) {
        return new OffsetPair(new int[] { a, b, c }, null);
    }

    /** Sample 9: glowstone beside the controller lifts booster to tier 2. */
    private static IStructureEntry sample9() {
        return new StructureEntryBuilder().setName("TierStructureDemo")
            .addLayer(layer("middle", null, "PQP"))
            .addTierStructure(
                new TierStructureRef(
                    "TierStructureDemoBooster",
                    2,
                    "booster",
                    Arrays.asList(at(2, 0, 0), at(-2, 0, 0)),
                    false))
            .build();
    }

    /** Tall Smelter: body stands 1 to 6 times. */
    private static IStructureEntry tallSmelter() {
        return new StructureEntryBuilder().setName("TallSmelter")
            .addLayer(layer("base", null, "CQC"))
            .addLayer(layer("body", new LayerRepeat(1, 6), "GGG"))
            .addLayer(layer("cap", null, "CCC"))
            .build();
    }

    private static Map<String, Integer> values(Object... pairs) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], (Integer) pairs[i + 1]);
        return m;
    }

    @Test
    @DisplayName("繰り返す層は層の名前のスライダーになり，最大は max")
    public void testRepeatSlider() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("body", 6);
        assertEquals(expected, StructurePreviewPlan.channels(tallSmelter()));
    }

    @Test
    @DisplayName("副構造の部品は部品の名前のスライダーになり，最大は Tier")
    public void testSideTierSlider() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("booster", 2);
        assertEquals(expected, StructurePreviewPlan.channels(sample9()));
    }

    @Test
    @DisplayName("count モードの部品の最大は置ける場所の総数")
    public void testCountSlider() {
        IStructureEntry e = new StructureEntryBuilder().setName("Coils")
            .addLayer(layer("only", null, "Q"))
            .addTierStructure(new TierStructureRef("Coil", 1, "coil", Arrays.asList(at(1, 0, 0), at(-1, 0, 0)), true))
            .addTierStructure(new TierStructureRef("Coil", 1, "coil", Arrays.asList(at(0, 0, 1)), true))
            .build();
        assertEquals(Collections.singletonMap("coil", 3), StructurePreviewPlan.channels(e));
    }

    @Test
    @DisplayName("層と部品が同じ名前なら部品のほうに _tier を付ける")
    public void testNameClash() {
        IStructureEntry e = new StructureEntryBuilder().setName("Clash")
            .addLayer(layer("base", null, "Q"))
            .addLayer(layer("body", new LayerRepeat(1, 3), "G"))
            .addTierStructure(new TierStructureRef("Side", 2, "body", Arrays.asList(at(2, 0, 0)), false))
            .build();
        assertEquals(
            Arrays.asList("body", "body_tier"),
            Arrays.asList(
                StructurePreviewPlan.channels(e)
                    .keySet()
                    .toArray()));
    }

    @Test
    @DisplayName("繰り返しも副構造も無い構造にはスライダーが無い")
    public void testNoSlider() {
        IStructureEntry e = new StructureEntryBuilder().setName("Plain")
            .addLayer(layer("only", null, "PQP"))
            .build();
        assertTrue(
            StructurePreviewPlan.channels(e)
                .isEmpty());
        assertTrue(
            StructurePreviewPlan.lines(e)
                .isEmpty());
    }

    @Test
    @DisplayName("建てる回数：スライダー未設定（0）は min，範囲の外は丸める")
    public void testBuildCount() {
        IStructureEntry e = tallSmelter();
        assertArrayEquals(new int[] { 1 }, StructurePreviewPlan.buildCounts(e, values()));
        assertArrayEquals(new int[] { 1 }, StructurePreviewPlan.buildCounts(e, values("body", 0)));
        assertArrayEquals(new int[] { 4 }, StructurePreviewPlan.buildCounts(e, values("body", 4)));
        assertArrayEquals(new int[] { 6 }, StructurePreviewPlan.buildCounts(e, values("body", 9)));
        assertArrayEquals(new int[0], StructurePreviewPlan.buildCounts(sample9(), values("body", 4)));
    }

    @Test
    @DisplayName("建てる piece：繰り返しがあれば回数の piece，無ければ構造の名前")
    public void testPiece() {
        assertEquals("TallSmelter#4", StructurePreviewPlan.piece(tallSmelter(), values("body", 4)));
        assertEquals("TallSmelter#1", StructurePreviewPlan.piece(tallSmelter(), values()));
        assertEquals("TierStructureDemo", StructurePreviewPlan.piece(sample9(), values()));
    }

    /** Two repeats: body x1-3 and a two-layer set coil x0-2. */
    private static IStructureEntry twoRepeats() {
        LayerGroup coil = new LayerGroup("Coil", new LayerRepeat(0, 2));
        return new StructureEntryBuilder().setName("Twin")
            .addLayer(layer("base", null, "CQC"))
            .addLayer(layer("body", new LayerRepeat(1, 3), "GGG"))
            .addLayer(new StructureLayer(null, Arrays.asList("RRR"), null, coil))
            .addLayer(new StructureLayer(null, Arrays.asList("C_C"), null, coil))
            .addLayer(layer("cap", null, "CCC"))
            .build();
    }

    @Test
    @DisplayName("繰り返しが 2 つならスライダーも 2 本，セットはセットの名前（小文字）")
    public void testTwoRepeatSliders() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("body", 3);
        expected.put("coil", 2);
        assertEquals(expected, StructurePreviewPlan.channels(twoRepeats()));
    }

    @Test
    @DisplayName("繰り返しが 2 つなら回数の組で piece を選ぶ")
    public void testTwoRepeatPiece() {
        assertEquals("Twin#3#2", StructurePreviewPlan.piece(twoRepeats(), values("body", 3, "coil", 2)));
        assertEquals("Twin#1#0", StructurePreviewPlan.piece(twoRepeats(), values()));
        assertEquals(Arrays.asList("Repeats: body x1-3, Coil x0-2"), StructurePreviewPlan.lines(twoRepeats()));
    }

    @Test
    @DisplayName("tier モード：スライダーが 0 なら副構造を建てず，Tier に届けばすべての場所に建てる")
    public void testSideTierPlacements() {
        assertTrue(
            StructurePreviewPlan.sidePlacements(sample9(), values())
                .isEmpty());
        assertTrue(
            StructurePreviewPlan.sidePlacements(sample9(), values("booster", 1))
                .isEmpty());

        List<StructurePreviewPlan.Placement> two = StructurePreviewPlan.sidePlacements(sample9(), values("booster", 2));
        assertEquals(2, two.size());
        assertEquals("TierStructureDemoBooster", two.get(0).structure);
        assertArrayEquals(new int[] { 2, 0, 0 }, two.get(0).baseOffset);
        assertEquals("TierStructureDemoBooster", two.get(1).structure);
        assertArrayEquals(new int[] { -2, 0, 0 }, two.get(1).baseOffset);
    }

    @Test
    @DisplayName("tier モード：スライダー以下で最も高い Tier の副構造を選ぶ")
    public void testSideTierPicksHighestReached() {
        IStructureEntry e = new StructureEntryBuilder().setName("Grades")
            .addLayer(layer("only", null, "Q"))
            .addTierStructure(new TierStructureRef("Low", 2, "grade", Arrays.asList(at(2, 0, 0)), false))
            .addTierStructure(new TierStructureRef("High", 4, "grade", Arrays.asList(at(-2, 0, 0)), false))
            .build();
        assertEquals(
            "Low",
            StructurePreviewPlan.sidePlacements(e, values("grade", 3))
                .get(0).structure);
        assertEquals(
            "High",
            StructurePreviewPlan.sidePlacements(e, values("grade", 4))
                .get(0).structure);
    }

    @Test
    @DisplayName("count モード：スライダーの数だけ場所を前から埋める")
    public void testSideCountPlacements() {
        IStructureEntry e = new StructureEntryBuilder().setName("Coils")
            .addLayer(layer("only", null, "Q"))
            .addTierStructure(new TierStructureRef("Coil", 1, "coil", Arrays.asList(at(1, 0, 0), at(-1, 0, 0)), true))
            .addTierStructure(new TierStructureRef("Coil", 1, "coil", Arrays.asList(at(0, 0, 1)), true))
            .build();
        List<StructurePreviewPlan.Placement> p = StructurePreviewPlan.sidePlacements(e, values("coil", 3));
        assertEquals(3, p.size());
        assertArrayEquals(new int[] { 0, 0, 1 }, p.get(2).baseOffset);
        assertEquals(
            2,
            StructurePreviewPlan.sidePlacements(e, values("coil", 2))
                .size());
    }

    @Test
    @DisplayName("副構造を置く基準は target から anchor を引いたもの（形成の判定と同じ）")
    public void testBaseOffset() {
        OffsetPair p = new OffsetPair(new int[] { 3, 1, 2 }, new int[] { 1, 0, 1 });
        assertArrayEquals(new int[] { 2, 1, 1 }, StructurePreviewPlan.baseOffset(p));
    }

    @Test
    @DisplayName("ブロックの部品の Tier の数の最大が，本体の Tier スライダーの最大になる")
    public void testBlockTierMax() {
        Map<String, Integer> casing = new HashMap<>();
        for (int i = 0; i < 6; i++) casing.put("diymultiblock:casing_plain:" + i, i + 1);
        Map<String, Integer> glass = new HashMap<>();
        glass.put("minecraft:glass:0", 1);
        glass.put("minecraft:stained_glass:0", 2);
        IStructureEntry e = new StructureEntryBuilder().setName("Tiered")
            .addLayer(layer("only", null, "CQG"))
            .addMapping('C', new TieredBlockMapping('C', "casing", casing))
            .addMapping('G', new TieredBlockMapping('G', "glass", glass))
            .build();
        assertEquals(6, StructurePreviewPlan.maxBlockTier(e));
        assertEquals(1, StructurePreviewPlan.maxBlockTier(sample9()));
    }

    @Test
    @DisplayName("説明の行：繰り返しの範囲と，副構造で上がる部品の Tier")
    public void testLines() {
        assertEquals(Collections.singletonList("Repeats: body x1-6"), StructurePreviewPlan.lines(tallSmelter()));
        assertEquals(
            Collections.singletonList("Tier: booster 2 if TierStructureDemoBooster stands at 1 of 2 spots"),
            StructurePreviewPlan.lines(sample9()));
    }

    @Test
    @DisplayName("説明の行：count モードは 1 つにつき +1 と上限を書く")
    public void testCountLine() {
        IStructureEntry e = new StructureEntryBuilder().setName("Coils")
            .addLayer(layer("only", null, "Q"))
            .addTierStructure(new TierStructureRef("Coil", 1, "coil", Arrays.asList(at(1, 0, 0), at(-1, 0, 0)), true))
            .build();
        assertEquals(
            Collections.singletonList("Tier: coil +1 per Coil standing, up to 2 spots"),
            StructurePreviewPlan.lines(e));
    }

    @Test
    @DisplayName("副構造だけの構造（Q が無く，どこかの tierStructures に載る）には NEI のページを作らない")
    public void testOwnPage() {
        java.util.Set<String> sides = Collections.singleton("TierStructureDemoBooster");
        IStructureEntry booster = new StructureEntryBuilder().setName("TierStructureDemoBooster")
            .addLayer(layer("only", null, "G"))
            .build();
        IStructureEntry machineAlsoSide = new StructureEntryBuilder().setName("TierStructureDemoBooster")
            .addLayer(layer("only", null, "GQ"))
            .build();
        assertEquals(false, StructurePreviewPlan.hasOwnPage(booster, sides));
        assertEquals(true, StructurePreviewPlan.hasOwnPage(machineAlsoSide, sides));
        assertEquals(true, StructurePreviewPlan.hasOwnPage(sample9(), sides));
    }
}
