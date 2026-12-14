package chlorine.diymultiblock.api.recipe.parser.impl;

import com.google.gson.JsonElement;

import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.parser.IRecipePropertyParser;
import chlorine.diymultiblock.api.recipe.parser.InputParserRegistry;

public class InputPropertyParser implements IRecipePropertyParser {

    @Override
    public void parse(ModularRecipe.Builder builder, JsonElement element) {
        if (element.isJsonArray()) {
            for (JsonElement e : element.getAsJsonArray()) {
                if (e.isJsonObject()) {
                    IRecipeInput input = InputParserRegistry.parse(e.getAsJsonObject());
                    if (input != null) builder.addInput(input);
                }
            }
        } else if (element.isJsonObject()) {
            IRecipeInput input = InputParserRegistry.parse(element.getAsJsonObject());
            if (input != null) builder.addInput(input);
        }
    }
}
