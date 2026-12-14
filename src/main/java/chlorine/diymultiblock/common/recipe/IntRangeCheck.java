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

    /**
     * The path of the first decorator list, like {@code decorators[1].outputs}, whose weights add up past the int
     * range, or null. An entry without a weight counts as 1; a weight of 0 or less never wins and is not counted.
     */
    static String firstWeightOverflow(JsonObject recipe) {
        JsonElement decorators = recipe.get("decorators");
        if (decorators == null) return null;
        if (decorators.isJsonObject()) return firstWeightOverflowIn(decorators.getAsJsonObject(), "decorators.");
        if (!decorators.isJsonArray()) return null;
        JsonArray array = decorators.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            if (!array.get(i)
                .isJsonObject()) continue;
            String found = firstWeightOverflowIn(
                array.get(i)
                    .getAsJsonObject(),
                "decorators[" + i + "].");
            if (found != null) return found;
        }
        return null;
    }

    private static String firstWeightOverflowIn(JsonObject decorator, String prefix) {
        for (String list : new String[] { "outputs", "pool" }) {
            JsonElement element = decorator.get(list);
            if (element == null || !element.isJsonArray()) continue;
            BigDecimal total = BigDecimal.ZERO;
            for (JsonElement entry : element.getAsJsonArray()) {
                if (!entry.isJsonObject()) continue;
                BigDecimal weight = weightOf(entry.getAsJsonObject());
                if (weight.signum() > 0) total = total.add(weight);
            }
            if (total.compareTo(MAX) > 0) return prefix + list;
        }
        return null;
    }

    private static BigDecimal weightOf(JsonObject entry) {
        JsonElement weight = entry.get("weight");
        if (weight == null || !weight.isJsonPrimitive()
            || !weight.getAsJsonPrimitive()
                .isNumber())
            return BigDecimal.ONE;
        try {
            return new BigDecimal(weight.getAsString());
        } catch (NumberFormatException e) {
            return BigDecimal.ONE;
        }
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
