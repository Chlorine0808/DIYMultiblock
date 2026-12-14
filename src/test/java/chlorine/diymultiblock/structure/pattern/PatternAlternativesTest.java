package chlorine.diymultiblock.structure.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * A pattern written as {@code alternatives} names other patterns and draws one per anchor.
 * <p>
 * Names are checked once every file is read, because a candidate may live in a later file.
 */
@DisplayName("Pattern alternatives")
public class PatternAlternativesTest {

    @TempDir
    File dir;

    private static final String IRON = "{ 'name': 'iron', 'anchor': 'X', 'mappings': { 'I': 'minecraft:iron_block' },"
        + " 'layers': [ ['IX'] ] }";
    private static final String GOLD = "{ 'name': 'gold', 'anchor': 'X', 'mappings': { 'G': 'minecraft:gold_block' },"
        + " 'layers': [ ['GX'] ] }";

    private void write(String file, String json) {
        try {
            Files.write(
                new File(dir, file).toPath(),
                json.replace('\'', '"')
                    .getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private StructurePatternLoader load() {
        StructurePatternLoader loader = StructurePatternLoader.getInstance();
        loader.loadFrom(dir);
        return loader;
    }

    private static ConditionContext seeded(long seed) {
        return new ConditionContext(null, 0, 0, 0, null, seed);
    }

    @Test
    @DisplayName("Weights 3:1 choose the first candidate about three times in four")
    public void testWeightedDraw() {
        write("a.json", "[" + IRON + "," + GOLD + "]");
        write("b.json", "{ 'name': 'ore', 'alternatives': { 'iron': 3, 'gold': 1 } }");
        StructurePattern ore = load().get("ore");
        assertNotNull(ore);

        int iron = 0;
        for (long seed = 0; seed < 4000; seed++) {
            if ("iron".equals(
                ore.choose(seeded(seed), 3, 64, 7)
                    .getName()))
                iron++;
        }
        assertTrue(Math.abs(iron - 3000) <= 150, "iron chosen " + iron + " of 4000");
    }

    @Test
    @DisplayName("The draw is fixed per seed and anchor, and differs between anchors")
    public void testPerAnchor() {
        write("a.json", "[" + IRON + "," + GOLD + "]");
        write("b.json", "{ 'name': 'ore', 'alternatives': { 'iron': 1, 'gold': 1 } }");
        StructurePattern ore = load().get("ore");

        boolean differs = false;
        for (long seed = 0; seed < 32; seed++) {
            String here = ore.choose(seeded(seed), 0, 64, 0)
                .getName();
            assertEquals(
                here,
                ore.choose(seeded(seed), 0, 64, 0)
                    .getName());
            if (!here.equals(
                ore.choose(seeded(seed), 5, 64, 0)
                    .getName()))
                differs = true;
        }
        assertTrue(differs, "two anchors always drew the same candidate");
    }

    @Test
    @DisplayName("A drawn pattern chooses itself")
    public void testDrawnChoosesItself() {
        write("a.json", IRON);
        StructurePattern iron = load().get("iron");
        assertEquals(iron, iron.choose(seeded(1), 0, 0, 0));
    }

    @Test
    @DisplayName("Weights that evaluate to zero choose nothing")
    public void testZeroTotal() {
        write("a.json", "[" + IRON + "," + GOLD + "]");
        write("b.json", "{ 'name': 'ore', 'alternatives': { 'iron': '0 * tier', 'gold': '0 * tier' } }");
        assertNull(
            load().get("ore")
                .choose(seeded(1), 0, 0, 0));
    }

    @Test
    @DisplayName("Alternatives are not deterministic and place what every candidate places")
    public void testPlacedBlocksUnion() {
        write("a.json", "[" + IRON + "," + GOLD + "]");
        write("b.json", "{ 'name': 'ore', 'alternatives': { 'iron': 1, 'gold': 1 } }");
        StructurePattern ore = load().get("ore");
        assertFalse(ore.isDeterministic());
        assertEquals(new HashSet<>(Arrays.asList("minecraft:iron_block", "minecraft:gold_block")), ore.placedBlocks());
        assertTrue(
            ore.cellsFor(null)
                .isEmpty());
    }

    @Test
    @DisplayName("An unknown candidate drops the pattern and reports it")
    public void testUnknownCandidate() {
        write("a.json", IRON);
        write("b.json", "{ 'name': 'ore', 'alternatives': { 'iron': 1, 'missing': 1 } }");
        StructurePatternLoader loader = load();
        assertNull(loader.get("ore"));
        assertNotNull(loader.get("iron"));
        assertTrue(
            loader.getErrors()
                .stream()
                .anyMatch(
                    e -> e.getMessage()
                        .contains("missing")));
    }

    @Test
    @DisplayName("A candidate that is itself alternatives is refused")
    public void testNested() {
        write("a.json", IRON);
        write(
            "b.json",
            "[{ 'name': 'inner', 'alternatives': { 'iron': 1 } }, { 'name': 'outer', 'alternatives': { 'inner': 1 } }]");
        StructurePatternLoader loader = load();
        assertNotNull(loader.get("inner"));
        assertNull(loader.get("outer"));
    }

    @Test
    @DisplayName("alternatives with layers, empty, or a negative weight is a load error")
    public void testParseErrors() {
        write("a.json", IRON);
        write(
            "b.json",
            "[{ 'name': 'both', 'alternatives': { 'iron': 1 }, 'layers': [ ['X'] ] },"
                + " { 'name': 'empty', 'alternatives': { } },"
                + " { 'name': 'negative', 'alternatives': { 'iron': -1 } }]");
        StructurePatternLoader loader = load();
        assertNull(loader.get("both"));
        assertNull(loader.get("empty"));
        assertNull(loader.get("negative"));
        assertEquals(
            3,
            loader.getErrors()
                .size());
    }
}
