package chlorine.diymultiblock.common.recipe.capture;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/** One input or output of a draft: the JSON to save, plus what edits need to remember. */
public final class DraftEntry {

    final JsonObject io;
    /** Below 1 the output is saved as its own bonus decorator. */
    double chance = 1;
    /** The captured item and meta, to come back to from an ore name; null for anything but an item. */
    private JsonObject itemKeys;
    /** The captured NBT as assignment scripts; null when there was none or it had no script form. */
    private List<String> nbt;
    private boolean nbtUnwritable;
    private List<String> oreNames = Collections.emptyList();
    private String nbtMode = "ignore";

    private DraftEntry(JsonObject io) {
        this.io = io;
    }

    /**
     * An item with what ore and NBT edits need. Captured NBT is matched exactly by default.
     *
     * @param nbt        the captured NBT as scripts, null or empty when there is nothing to write
     * @param unwritable true when the item had NBT that has no script form
     */
    public static DraftEntry item(JsonObject io, List<String> nbt, boolean unwritable, List<String> oreNames) {
        DraftEntry entry = of(io);
        entry.itemKeys = new JsonObject();
        for (String key : new String[] { "item", "meta" }) {
            if (io.has(key)) entry.itemKeys.add(key, io.get(key));
        }
        entry.nbt = nbt == null || nbt.isEmpty() ? null : List.copyOf(nbt);
        entry.nbtUnwritable = unwritable;
        entry.oreNames = List.copyOf(oreNames);
        entry.nbtMode = entry.nbt != null ? "exact" : "ignore";
        entry.applyNbt();
        return entry;
    }

    boolean isItem() {
        return itemKeys != null;
    }

    String ore() {
        return io.has("ore") ? io.get("ore")
            .getAsString() : null;
    }

    /** @param name null to go back to the captured item and its NBT */
    void setOre(String name) {
        if (!isItem()) throw new IllegalArgumentException("only an item can become an ore name");
        io.remove("item");
        io.remove("meta");
        io.remove("ore");
        if (name == null) {
            for (Map.Entry<String, JsonElement> e : itemKeys.entrySet()) {
                io.add(e.getKey(), e.getValue());
            }
        } else {
            io.addProperty("ore", name);
        }
        applyNbt();
    }

    /** @param mode exact, ignore or none; none only for an input, exact only with captured NBT */
    void setNbtMode(String mode, boolean output) {
        if (!isItem()) throw new IllegalArgumentException("only an item has NBT");
        if (ore() != null) throw new IllegalArgumentException("an ore name matches no NBT");
        switch (mode) {
            case "exact":
                if (nbtUnwritable) {
                    throw new IllegalArgumentException(
                        "this item's NBT (such as enchantments, a list of compounds) cannot be written in a recipe");
                }
                if (nbt == null) throw new IllegalArgumentException("no NBT was captured for this entry");
                break;
            case "none":
                if (output) throw new IllegalArgumentException("none is for inputs only");
                break;
            case "ignore":
                break;
            default:
                throw new IllegalArgumentException("unknown NBT mode: " + mode);
        }
        nbtMode = mode;
        applyNbt();
    }

    /** Writes nbt and nbtMatch from the mode; an ore name carries neither. */
    private void applyNbt() {
        io.remove("nbt");
        io.remove("nbtMatch");
        if (ore() != null) return;
        if (nbtMode.equals("exact")) {
            JsonArray scripts = new JsonArray();
            for (String script : nbt) scripts.add(new JsonPrimitive(script));
            io.add("nbt", scripts);
        }
        if (!nbtMode.equals("ignore")) io.addProperty("nbtMatch", nbtMode);
    }

    String nbtMode() {
        return nbtMode;
    }

    boolean hasCapturedNbt() {
        return nbt != null;
    }

    boolean nbtUnwritable() {
        return nbtUnwritable;
    }

    List<String> oreNames() {
        return oreNames;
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

    /** The amount, read from a number or from the string a sum past the int range was written as. */
    long amount() {
        String key = amountKey();
        return io.has(key) ? Long.parseLong(
            io.get(key)
                .getAsString())
            : 1;
    }

    /** Writes a number, or a string expression past the int range: the readers take a number with getAsInt. */
    void setAmount(long amount) {
        if (amount <= Integer.MAX_VALUE) io.addProperty(amountKey(), amount);
        else io.addProperty(amountKey(), Long.toString(amount));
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
