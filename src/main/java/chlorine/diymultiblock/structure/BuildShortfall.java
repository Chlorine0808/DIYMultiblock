package chlorine.diymultiblock.structure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a survival build still lacks for the cells it has not filled (SH2). */
public final class BuildShortfall {

    /** The carried items, handed out one at a time; a copy, so taking from it changes nothing in the world. */
    @FunctionalInterface
    public interface Stock<K> {

        /** Takes one of {@code item}; false when none is left. */
        boolean take(K item);
    }

    private BuildShortfall() {}

    /**
     * Each open cell takes the first of its candidates the stock still holds, in walk order, as StructureLib places;
     * a cell that finds none counts its first candidate as missing.
     *
     * @param cells the candidates of each open cell, best first; a cell without candidates is skipped
     * @return item to how many more are needed, in the order first met
     */
    public static <K> Map<K, Integer> of(List<? extends List<K>> cells, Stock<K> stock) {
        Map<K, Integer> out = new LinkedHashMap<>();
        for (List<K> candidates : cells) {
            if (candidates.isEmpty()) continue;
            boolean placed = false;
            for (K item : candidates) {
                if (stock.take(item)) {
                    placed = true;
                    break;
                }
            }
            if (!placed) out.merge(candidates.get(0), 1, Integer::sum);
        }
        return out;
    }
}
