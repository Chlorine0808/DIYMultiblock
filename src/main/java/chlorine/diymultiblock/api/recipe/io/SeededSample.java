package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import chlorine.diymultiblock.api.recipe.expression.SeedMixer;

/** Draws distinct elements from a list as a function of the seed alone. */
final class SeededSample {

    private SeededSample() {}

    /**
     * Up to {@code limit} distinct elements of {@code candidates}, in the order drawn.
     * The input is not changed.
     */
    static <T> List<T> take(List<T> candidates, int limit, long seed) {
        int count = Math.min(limit, candidates.size());
        if (count <= 0) return Collections.emptyList();

        List<T> pool = new ArrayList<>(candidates);
        for (int i = 0; i < count; i++) {
            double roll = SeedMixer.toUnitInterval(SeedMixer.forDraw(seed, i), SeedMixer.STRUCTURE_PICK);
            int j = i + (int) (roll * (pool.size() - i));
            Collections.swap(pool, i, j);
        }
        return new ArrayList<>(pool.subList(0, count));
    }
}
