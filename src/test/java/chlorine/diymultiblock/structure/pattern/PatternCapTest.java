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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * {@code max} caps how many blocks one placement of a mapping, or one entry of its weight
 * table, puts down. The cells that keep their block are chosen by a seeded ticket, not by the
 * order they were drawn in.
 */
@DisplayName("Pattern caps")
public class PatternCapTest {

    @TempDir
    File dir;

    private static final String ROW = "DDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDX";

    private StructurePattern load(String mapping) {
        String json = "{ 'name': 'p', 'anchor': 'X', 'mappings': { 'D': " + mapping
            + " }, 'layers': [ ['"
            + ROW
            + "'] ] }";
        try {
            Files.write(
                new File(dir, "p.json").toPath(),
                json.replace('\'', '"')
                    .getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        StructurePatternLoader loader = StructurePatternLoader.getInstance();
        loader.loadFrom(dir);
        return loader.get("p");
    }

    private static String[] draw(StructurePattern pattern, long seed) {
        ConditionContext machine = new ConditionContext(null, 0, 0, 0, null, seed);
        List<StructurePattern.Cell> cells = pattern.cellsFor(null);
        List<int[]> world = new ArrayList<>();
        for (StructurePattern.Cell cell : cells) world.add(new int[] { 100 + cell.a, 64 + cell.b, cell.c });
        Map<CellMapping, CellMapping.Resolved> settled = StructurePattern.settle(cells, machine);
        return PlacementDraw.blocksFor(cells, world, settled, seed);
    }

    private static int count(String[] blocks, String block) {
        int n = 0;
        for (String b : blocks) if (block == null ? b != null : block.equals(b)) n++;
        return n;
    }

    @Test
    @DisplayName("A mapping max of 3 places exactly 3 of 50 cells")
    public void testMappingMax() {
        StructurePattern p = load("{ 'block': 'minecraft:stone', 'max': 3 }");
        assertEquals(
            50,
            p.cellsFor(null)
                .size());
        for (long seed = 0; seed < 20; seed++) assertEquals(3, count(draw(p, seed), null));
    }

    @Test
    @DisplayName("A max of 0 places nothing, and a max equal to the cells places all")
    public void testZeroAndFull() {
        assertEquals(0, count(draw(load("{ 'block': 'minecraft:stone', 'max': 0 }"), 1), null));
        assertEquals(50, count(draw(load("{ 'block': 'minecraft:stone', 'max': 50 }"), 1), null));
    }

    @Test
    @DisplayName("An entry max of 2 caps diamond and the rest draws stone")
    public void testEntryMax() {
        StructurePattern p = load(
            "{ 'weights': { 'minecraft:diamond_ore': { 'weight': 100, 'max': 2 }, 'minecraft:stone': 1 } }");
        for (long seed = 0; seed < 20; seed++) {
            String[] blocks = draw(p, seed);
            assertEquals(2, count(blocks, "minecraft:diamond_ore"));
            assertEquals(48, count(blocks, "minecraft:stone"));
        }
    }

    @Test
    @DisplayName("When every entry is used up the remaining cells are left alone")
    public void testAllExhausted() {
        StructurePattern p = load(
            "{ 'weights': { 'minecraft:diamond_ore': { 'weight': 1, 'max': 2 },"
                + " 'minecraft:emerald_ore': { 'max': 2 } } }");
        String[] blocks = draw(p, 9);
        assertEquals(2, count(blocks, "minecraft:diamond_ore"));
        assertEquals(2, count(blocks, "minecraft:emerald_ore"));
        assertEquals(46, blocks.length - count(blocks, null));
    }

    @Test
    @DisplayName("The kept cells are spread over the row, not the first ones drawn")
    public void testSpread() {
        StructurePattern p = load("{ 'block': 'minecraft:stone', 'max': 3 }");
        List<StructurePattern.Cell> cells = p.cellsFor(null);
        int low = 0;
        int high = 0;
        for (long seed = 0; seed < 200; seed++) {
            String[] blocks = draw(p, seed);
            for (int i = 0; i < blocks.length; i++) {
                if (blocks[i] == null) continue;
                if (i < cells.size() / 2) low++;
                else high++;
            }
        }
        assertTrue(low > 200 && high > 200, "low " + low + ", high " + high);
    }

    @Test
    @DisplayName("An uncapped mapping draws exactly what blockFor draws")
    public void testUncappedUnchanged() {
        StructurePattern p = load("{ 'block': 'minecraft:stone', 'chance': 0.5 }");
        List<StructurePattern.Cell> cells = p.cellsFor(null);
        ConditionContext machine = new ConditionContext(null, 0, 0, 0, null, 7L);
        CellMapping.Resolved resolved = StructurePattern.settle(cells, machine)
            .get(cells.get(0).mapping);
        String[] blocks = draw(p, 7L);
        for (int i = 0; i < cells.size(); i++) {
            StructurePattern.Cell c = cells.get(i);
            assertEquals(resolved.blockFor(100 + c.a, 64 + c.b, c.c, c.cellX, c.cellY, c.cellZ), blocks[i]);
        }
    }

    @Test
    @DisplayName("A capped mapping is not deterministic, and an unknown entry key is a load error")
    public void testLoad() {
        assertFalse(load("{ 'block': 'minecraft:stone', 'max': 50 }").isDeterministic());
        assertNull(load("{ 'weights': { 'minecraft:stone': { 'weight': 1, 'cap': 2 } } }"));
        assertNotNull(load("{ 'weights': { 'minecraft:stone': { 'weight': 1 } } }"));
    }
}
