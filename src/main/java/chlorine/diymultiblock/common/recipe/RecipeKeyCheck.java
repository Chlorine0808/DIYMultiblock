package chlorine.diymultiblock.common.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.common.dump.LoadErrorEntry;

/**
 * The keys the loader reads as plain text or a flag before it parses a recipe. A null, an object or an array
 * there made getAsString throw, which stopped every recipe from loading.
 */
final class RecipeKeyCheck {

    private static final String[] KEYS = { "group", "name", "registryName", "parent", "abstract" };

    private RecipeKeyCheck() {}

    /** @return the first of the keys that is present but not a plain value, or null */
    static String firstBadKey(JsonObject json) {
        for (String key : KEYS) {
            if (json.has(key) && !json.get(key)
                .isJsonPrimitive()) return key;
        }
        return null;
    }

    /** The key's text, or null when it is missing or not a plain value. */
    static String textOrNull(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key)
            .isJsonPrimitive()) return null;
        return json.get(key)
            .getAsString();
    }

    static String describe(JsonElement value) {
        if (value.isJsonNull()) return "null";
        return value.isJsonArray() ? "an array" : "an object";
    }

    /** Same shape as the parse failures: file, position and key. {@code position} counts from 1. */
    static String message(String file, int position, String key, JsonElement value, String outcome) {
        return String.format(
            "Failed to parse recipe #%d in %s: '%s' must be a string, number or true/false, not %s. %s",
            position,
            file,
            key,
            describe(value),
            outcome);
    }

    static LoadErrorEntry entry(String relativePath, Object index, String key, String message) {
        return new LoadErrorEntry("recipes/" + relativePath, LoadErrorEntry.KIND_RECIPE, index, key, message);
    }
}
