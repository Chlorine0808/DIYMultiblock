package chlorine.diymultiblock.common.recipe.capture;

import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.recipe.io.EssentiaInput;
import chlorine.diymultiblock.api.recipe.io.EssentiaOutput;
import chlorine.diymultiblock.api.recipe.io.GasInput;
import chlorine.diymultiblock.api.recipe.io.GasOutput;
import chlorine.diymultiblock.api.recipe.io.ManaInput;
import chlorine.diymultiblock.api.recipe.io.ManaOutput;
import chlorine.diymultiblock.api.recipe.io.VisInput;
import chlorine.diymultiblock.api.recipe.io.VisOutput;

/** Entries for the kinds the add command can put in a draft by hand, written by the IO classes. */
public final class ResourceEntries {

    /** Kinds that take a name; mana takes none. */
    public static final List<String> NAMED_KINDS = Arrays.asList("gas", "essentia", "vis");

    private ResourceEntries() {}

    /**
     * @param name ignored for mana
     * @throws IllegalArgumentException for an unknown kind or a non-positive amount
     */
    public static JsonObject json(String kind, String name, int amount, boolean perTick, boolean output) {
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive: " + amount);
        JsonObject json = new JsonObject();
        switch (kind) {
            case "mana":
                if (output) new ManaOutput(amount).write(json);
                else new ManaInput(amount).write(json);
                break;
            case "gas":
                if (output) new GasOutput(name, amount).write(json);
                else new GasInput(name, amount).write(json);
                break;
            case "essentia":
                if (output) new EssentiaOutput(name, amount).write(json);
                else new EssentiaInput(name, amount).write(json);
                break;
            case "vis":
                if (output) new VisOutput(name, amount).write(json);
                else new VisInput(name, amount).write(json);
                break;
            default:
                throw new IllegalArgumentException("unknown kind: " + kind);
        }
        if (perTick) json.addProperty("perTick", 1);
        return json;
    }
}
