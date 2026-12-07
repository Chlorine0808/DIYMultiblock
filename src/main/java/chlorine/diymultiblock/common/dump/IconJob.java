package chlorine.diymultiblock.common.dump;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Progress, atlas cells and failures of one icon dump; knows nothing about GL. */
public final class IconJob {

    /** Most stacks rendered per client tick. */
    public static final int BATCH = 32;

    /** Render time one client tick may spend; slow renderers otherwise freeze the game. */
    public static final long TICK_BUDGET_NANOS = 15_000_000L;

    private final int total;
    private final List<String> ids = new ArrayList<>();
    private final List<String> failedIds = new ArrayList<>();
    private int lastMilestone;

    public IconJob(int total) {
        this.total = total;
    }

    public int total() {
        return total;
    }

    public int rendered() {
        return ids.size();
    }

    public int failed() {
        return failedIds.size();
    }

    public int processed() {
        return ids.size() + failedIds.size();
    }

    public boolean finished() {
        return processed() >= total;
    }

    public int batchSize() {
        return Math.min(BATCH, total - processed());
    }

    /** Whether this tick should render another stack: always one, then until the budget or the cap. */
    public boolean wantsMore(int renderedThisTick, long elapsedNanos) {
        if (finished()) return false;
        if (renderedThisTick == 0) return true;
        return renderedThisTick < BATCH && elapsedNanos < TICK_BUDGET_NANOS;
    }

    /** Records a rendered stack and returns its cell index. */
    public int success(String id) {
        ids.add(id);
        return ids.size() - 1;
    }

    public void fail(String id) {
        failedIds.add(id);
    }

    /** The newest multiple of 10 percent below 100 passed since the last call, or -1. */
    public int pollMilestone() {
        if (total == 0) return -1;
        int percent = processed() * 100 / total / 10 * 10;
        if (percent <= lastMilestone || percent >= 100) return -1;
        lastMilestone = percent;
        return percent;
    }

    public JsonObject toJson(String generated) {
        JsonObject root = new JsonObject();
        root.addProperty("generated", generated);
        root.addProperty("size", IconAtlas.SIZE);
        root.addProperty("columns", IconAtlas.COLUMNS);
        JsonArray entries = new JsonArray();
        for (int i = 0; i < ids.size(); i++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", ids.get(i));
            entry.addProperty("x", IconAtlas.x(i));
            entry.addProperty("y", IconAtlas.y(i));
            entries.add(entry);
        }
        root.add("entries", entries);
        root.add("failed", DumpFormat.stringArray(failedIds));
        return root;
    }
}
