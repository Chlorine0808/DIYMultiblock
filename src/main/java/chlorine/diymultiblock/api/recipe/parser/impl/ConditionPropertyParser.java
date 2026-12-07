package chlorine.diymultiblock.api.recipe.parser.impl;

import com.google.gson.JsonElement;

import chlorine.diymultiblock.api.condition.ConditionParserRegistry;
import chlorine.diymultiblock.api.condition.ICondition;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.parser.IRecipePropertyParser;

/**
 * Reads a recipe's <code>conditions</code>. A condition that cannot be read stops the recipe, so
 * the load error list names it instead of the recipe running without it.
 */
public class ConditionPropertyParser implements IRecipePropertyParser {

    @Override
    public void parse(ModularRecipe.Builder builder, JsonElement element) {
        if (element.isJsonNull()) return;
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) {
                builder.addCondition(read(e));
            }
        } else {
            builder.addCondition(read(element));
        }
    }

    private static ICondition read(JsonElement element) {
        ICondition condition = element.isJsonObject() ? ConditionParserRegistry.parse(element.getAsJsonObject()) : null;
        if (condition == null) {
            throw new IllegalArgumentException("Could not read the condition " + element);
        }
        return condition;
    }
}
