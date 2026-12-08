package chlorine.diymultiblock.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Reads the config's list of multi port tank counts; each count is one block. */
public final class TankCounts {

    public static final int[] DEFAULT = { 1, 2, 4, 6, 8, 16 };
    public static final int MAX_TANKS = 16;
    public static final int MAX_COUNTS = 8;

    private TankCounts() {}

    public static int[] parse(String list) {
        Set<Integer> counts = new LinkedHashSet<>();
        if (list != null) {
            for (String part : list.split(",")) {
                if (counts.size() >= MAX_COUNTS) break;
                try {
                    int n = Integer.parseInt(part.trim());
                    if (n >= 1 && n <= MAX_TANKS) counts.add(n);
                } catch (NumberFormatException ignored) {
                    // Dropped, like any other unusable entry.
                }
            }
        }
        if (counts.isEmpty()) return DEFAULT.clone();
        return counts.stream()
            .mapToInt(Integer::intValue)
            .toArray();
    }

    /**
     * The crafting steps: {@code {tanks, previous, singles}} makes a port of {@code tanks} from the port of the next
     * smaller count ({@code previous}, 0 for none) and {@code singles} single ports. Steps over nine items are left
     * out.
     */
    public static int[][] upgrades(int[] counts) {
        int[] sorted = counts.clone();
        Arrays.sort(sorted);
        List<int[]> steps = new ArrayList<>();
        int previous = 0;
        for (int tanks : sorted) {
            int singles = tanks - previous;
            if (singles + (previous > 0 ? 1 : 0) <= 9) steps.add(new int[] { tanks, previous, singles });
            previous = tanks;
        }
        return steps.toArray(new int[0][]);
    }
}
