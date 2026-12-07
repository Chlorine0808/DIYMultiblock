package chlorine.diymultiblock.api.structure.core;

import com.google.gson.JsonObject;

/**
 * A layer's {@code "repeat": { "min": m, "max": n }}: the layer may stand m to n times in a row.
 * Range checks live in {@code StructureSlices.problems}, so a bad range is reported, not thrown.
 */
public final class LayerRepeat {

    /**
     * The most times one layer may repeat. Each count is a piece of its own and an unformed machine
     * checks them all, so a typo such as 100000 must not load.
     */
    public static final int MAX_LIMIT = 256;

    private final int min;
    private final int max;

    public LayerRepeat(int min, int max) {
        this.min = min;
        this.max = max;
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }

    /** Reads {@code {min, max}}; a missing min is 1 and a missing max equals min. */
    public static LayerRepeat fromJson(JsonObject json) {
        int min = json.has("min") ? json.get("min")
            .getAsInt() : 1;
        int max = json.has("max") ? json.get("max")
            .getAsInt() : min;
        return new LayerRepeat(min, max);
    }

    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("min", min);
        json.addProperty("max", max);
        return json;
    }
}
