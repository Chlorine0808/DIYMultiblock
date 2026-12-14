package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;

/**
 * A recipe condition that cannot be read stops the recipe and reaches the error list.
 *
 * It used to be dropped with a log line only, so the recipe ran with fewer conditions than
 * written, and neither errors.txt, load_errors.json nor the reload chat said so.
 */
class RecipeConditionErrorTest {

    @BeforeAll
    static void registerConditions() {
        Conditions.registerDefaults();
    }

    @ParameterizedTest
    @ValueSource(
        strings = { "[ { \"nonsense\": 1 } ]", "{ \"expression\": \"1 +\" }", "[ { \"weather\": \"RAIN\" }, \"rain\" ]",
            "{ \"type\": \"comparison\", \"left\": 1 }" })
    void anUnreadableConditionIsReported(String conditions) {
        JsonObject recipe = new JsonParser().parse(
            "{ \"registryName\": \"broken\", \"group\": \"g\", \"duration\": 20, \"conditions\": " + conditions + " }")
            .getAsJsonObject();
        recipe.addProperty(MachineryJsonReader.SOURCE_PATH_KEY, "broken.json");
        recipe.addProperty(MachineryJsonReader.SOURCE_INDEX_KEY, 0);
        int before = RecipeLoader.getInstance()
            .getErrorEntries()
            .size();

        List<JsonObject> jsons = new ArrayList<>();
        jsons.add(recipe);
        List<IModularRecipe> loaded = MachineryRecipeLoader.load(jsons);

        assertTrue(loaded.isEmpty(), "the recipe must not run without the condition it was written with");
        List<LoadErrorEntry> entries = RecipeLoader.getInstance()
            .getErrorEntries();
        assertEquals(before + 1, entries.size());
        LoadErrorEntry entry = entries.get(entries.size() - 1);
        assertEquals("recipes/broken.json", entry.file);
        assertEquals("conditions", entry.key);
    }
}
