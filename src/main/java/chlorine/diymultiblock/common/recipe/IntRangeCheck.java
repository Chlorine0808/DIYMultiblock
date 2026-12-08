package chlorine.diymultiblock.common.recipe;

import java.math.BigDecimal;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * Finds a number past the int range in a recipe's own keys or in its inputs' and outputs' keys. The readers take
 * them with getAsInt, which wraps such a number silently.
 */
final class IntRangeCheck {

    private static final BigDecimal MIN = BigDecimal.valueOf(Integer.MIN_VALUE);
    private static final BigDecimal MAX = BigDecimal.valueOf(Integer.MAX_VALUE);

    private IntRangeCheck() {}

    /** The path of the first such number, like {@code inputs[1].amount}, or null when there is none. */
    static String firstOverflow(JsonObject recipe) {
        String found = firstIn(recipe, "");
        if (found != null) return found;
        for (String list : new String[] { "inputs", "outputs" }) {
            JsonElement element = recipe.get(list);
            if (element == null || !element.isJsonArray()) continue;
            JsonArray array = element.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                if (!array.get(i)
                    .isJsonObject()) continue;
                found = firstIn(
                    array.get(i)
                        .getAsJsonObject(),
                    list + "[" + i + "].");
                if (found != null) return found;
            }
        }
        return null;
    }

    private static String firstIn(JsonObject object, String prefix) {
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (pastInt(entry.getValue())) return prefix + entry.getKey();
        }
        return null;
    }

    private static boolean pastInt(JsonElement element) {
        if (!element.isJsonPrimitive()) return false;
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isNumber()) return false;
        BigDecimal value;
        try {
            value = new BigDecimal(primitive.getAsString());
        } catch (NumberFormatException e) {
            return false;
        }
        return value.compareTo(MIN) < 0 || value.compareTo(MAX) > 0;
    }
}
