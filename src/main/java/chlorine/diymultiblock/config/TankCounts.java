package chlorine.diymultiblock.config;

import java.util.LinkedHashSet;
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
}
