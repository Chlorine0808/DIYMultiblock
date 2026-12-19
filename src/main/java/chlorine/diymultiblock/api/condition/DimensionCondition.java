package chlorine.diymultiblock.api.condition;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import net.minecraftforge.common.DimensionManager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import chlorine.diymultiblock.api.text.LangText;

/**
 * Condition that checks the current dimension ID.
 */
public class DimensionCondition implements ICondition {

    private static IntFunction<String> namer;

    private final List<Integer> allowedDimensions;

    public DimensionCondition(List<Integer> allowedDimensions) {
        this.allowedDimensions = allowedDimensions;
    }

    public List<Integer> getAllowedDimensions() {
        return allowedDimensions;
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return allowedDimensions.contains(context.getWorld().provider.dimensionId);
    }

    @Override
    public LangText describe() {
        List<String> names = new ArrayList<>();
        for (int id : allowedDimensions) names.add(nameOf(id));
        return LangText.key("diymultiblock.condition.dimension", String.join(", ", names));
    }

    /** Puts a display namer in front of Forge's names (NEI's NEIdimensions.json); null restores Forge's. */
    public static void setNamer(IntFunction<String> namer) {
        DimensionCondition.namer = namer;
    }

    /** The namer's name, else Forge's, else "Dim N". */
    public static String nameOf(int id) {
        String name = namer != null ? namer.apply(id) : null;
        if (name == null) name = forgeName(id);
        return name != null ? name : "Dim " + id;
    }

    private static String forgeName(int id) {
        try {
            if (!DimensionManager.isDimensionRegistered(id)) return null;
            return DimensionManager.createProviderFor(id)
                .getDimensionName();
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public void write(JsonObject json) {
        json.addProperty("type", "dimension");
        JsonArray array = new JsonArray();
        for (Integer id : allowedDimensions) {
            array.add(new JsonPrimitive(id));
        }
        json.add("ids", array);
    }

    public static ICondition fromJson(JsonObject json) {
        List<Integer> ids = new ArrayList<>();
        // Shorthand for "dimension": [1, -1] or "dimension": 0
        if (json.has("dimension")) {
            JsonElement e = json.get("dimension");
            if (e.isJsonArray()) {
                for (JsonElement el : e.getAsJsonArray()) ids.add(el.getAsInt());
            } else {
                ids.add(e.getAsInt());
            }
        } else if (json.has("ids")) { // Original "ids" field
            JsonArray array = json.getAsJsonArray("ids");
            for (JsonElement e : array) {
                ids.add(e.getAsInt());
            }
        }
        return new DimensionCondition(ids);
    }
}
