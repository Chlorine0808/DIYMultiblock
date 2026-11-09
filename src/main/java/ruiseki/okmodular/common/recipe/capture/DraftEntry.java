package ruiseki.okmodular.common.recipe.capture;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** One input or output of a draft: the JSON to save, plus what edits need to remember. */
public final class DraftEntry {

    final JsonObject io;
    /** Below 1 the output is saved as its own bonus decorator. */
    double chance = 1;

    private DraftEntry(JsonObject io) {
        this.io = io;
    }

    /** Wraps a copy of the JSON an IO class wrote. The amount is always written, even when it is 1. */
    public static DraftEntry of(JsonObject io) {
        DraftEntry entry = new DraftEntry(copy(io));
        entry.setAmount(entry.amount());
        return entry;
    }

    /** Mana writes its amount under its own key. */
    String amountKey() {
        return io.has("mana") ? "mana" : "amount";
    }

    int amount() {
        String key = amountKey();
        return io.has(key) ? io.get(key)
            .getAsInt() : 1;
    }

    void setAmount(int amount) {
        io.addProperty(amountKey(), amount);
    }

    /** True when the two differ at most in amount, so they can be merged. */
    boolean sameExceptAmount(DraftEntry other) {
        JsonObject a = copy(io);
        a.remove(amountKey());
        JsonObject b = copy(other.io);
        b.remove(other.amountKey());
        return a.equals(b) && chance == other.chance;
    }

    public JsonObject json() {
        return copy(io);
    }

    static JsonObject copy(JsonObject source) {
        return new JsonParser().parse(source.toString())
            .getAsJsonObject();
    }
}
