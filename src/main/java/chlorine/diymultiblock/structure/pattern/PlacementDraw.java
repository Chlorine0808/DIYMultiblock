package chlorine.diymultiblock.structure.pattern;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import chlorine.diymultiblock.api.recipe.expression.SeedMixer;

/**
 * Decides the block for every cell of one placement, counting what capped mappings put down.
 * <p>
 * A capped mapping draws its cells in ticket order rather than drawing order, so the cap does
 * not keep the first layer and drop the rest.
 */
public final class PlacementDraw {

    private PlacementDraw() {}

    /**
     * @param world the world position of each cell, parallel to {@code cells}; a null entry is
     *              a cell with nowhere to go
     * @param seed  the machine's evaluation seed
     * @return the block for each cell, parallel to {@code cells}; null leaves the cell alone
     */
    public static String[] blocksFor(List<StructurePattern.Cell> cells, List<int[]> world,
        Map<CellMapping, CellMapping.Resolved> settled, long seed) {
        String[] blocks = new String[cells.size()];
        Map<CellMapping, List<Integer>> capped = new IdentityHashMap<>();

        for (int i = 0; i < cells.size(); i++) {
            StructurePattern.Cell cell = cells.get(i);
            int[] pos = world.get(i);
            if (pos == null) continue;
            if (cell.mapping.isCapped()) {
                capped.computeIfAbsent(cell.mapping, m -> new ArrayList<>())
                    .add(i);
            } else {
                blocks[i] = settled.get(cell.mapping)
                    .blockFor(pos[0], pos[1], pos[2], cell.cellX, cell.cellY, cell.cellZ);
            }
        }

        for (Map.Entry<CellMapping, List<Integer>> entry : capped.entrySet()) {
            drawCapped(cells, world, settled.get(entry.getKey()), entry.getValue(), seed, blocks);
        }
        return blocks;
    }

    private static void drawCapped(List<StructurePattern.Cell> cells, List<int[]> world, CellMapping.Resolved resolved,
        List<Integer> indices, long seed, String[] blocks) {
        indices.sort(Comparator.comparingDouble(i -> ticket(seed, world.get(i))));

        int[] caps = resolved.entryCaps();
        int[] used = new int[caps.length];
        boolean[] exhausted = new boolean[caps.length];
        for (int k = 0; k < caps.length; k++) exhausted[k] = caps[k] <= 0;
        int placed = 0;

        for (int i : indices) {
            if (placed >= resolved.totalCap()) return;
            StructurePattern.Cell cell = cells.get(i);
            int[] pos = world.get(i);
            int k = resolved.drawIndex(pos[0], pos[1], pos[2], cell.cellX, cell.cellY, cell.cellZ, exhausted);
            if (k < 0) continue;

            blocks[i] = resolved.choiceAt(k);
            if (blocks[i] != null) placed++;
            if (++used[k] >= caps[k]) exhausted[k] = true;
        }
    }

    private static double ticket(long seed, int[] pos) {
        return SeedMixer
            .toUnitInterval(SeedMixer.forPosition(seed, pos[0], pos[1], pos[2]), SeedMixer.PATTERN_CELL_CAP);
    }
}
