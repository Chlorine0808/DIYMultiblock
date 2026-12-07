package chlorine.diymultiblock.common.dump;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Adds up repeated kills of one mob into per-item chance and count range. */
final class DropTally {

    /** One stack a kill produced. */
    static final class Drop {

        final String id;
        final int meta;
        final int count;

        Drop(String id, int meta, int count) {
            this.id = id;
            this.meta = meta;
            this.count = count;
        }
    }

    private static final class Seen {

        final String id;
        final int meta;
        int trials;
        int min = Integer.MAX_VALUE;
        int max;

        Seen(String id, int meta) {
            this.id = id;
            this.meta = meta;
        }
    }

    private final Map<String, Seen> seen = new TreeMap<>();
    private int trials;

    void trial(Iterable<Drop> drops) {
        trials++;
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Drop drop : drops) {
            String key = key(drop);
            counts.merge(key, drop.count, Integer::sum);
            seen.computeIfAbsent(key, k -> new Seen(drop.id, drop.meta));
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            Seen s = seen.get(e.getKey());
            s.trials++;
            s.min = Math.min(s.min, e.getValue());
            s.max = Math.max(s.max, e.getValue());
        }
    }

    /** id, meta, chance (0 to 1), min and max over the kills that dropped it. Sorted by id, then meta. */
    JsonArray rows() {
        JsonArray rows = new JsonArray();
        for (Seen s : seen.values()) {
            JsonObject row = new JsonObject();
            row.addProperty("id", s.id);
            row.addProperty("meta", s.meta);
            row.addProperty("chance", (double) s.trials / trials);
            row.addProperty("min", s.min);
            row.addProperty("max", s.max);
            rows.add(row);
        }
        return rows;
    }

    /** Zero-padded meta so the TreeMap orders 3 before 14. */
    private static String key(Drop drop) {
        return drop.id + "@" + String.format("%05d", drop.meta);
    }
}
