package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;

// The loader expands forEach after inheritance and reports a failed expansion where it was written.
class RecipeForEachLoadTest {

    private static final Supplier<List<String>> ORES = () -> Arrays.asList("ingotIron", "ingotGold");

    private static JsonObject obj(String json) {
        return new JsonParser().parse(json.replace('\'', '"'))
            .getAsJsonObject();
    }

    @Test
    void aForEachOnAnAbstractParentExpandsInEachChildUnderTheChildsName() {
        List<JsonObject> in = new ArrayList<>();
        in.add(obj("{ 'registryName': 'base', 'abstract': true, 'forEach': { 'm': { 'material': 'ingot*' } } }"));
        in.add(obj("{ 'registryName': 'melt', 'parent': 'base', 'group': 'g', 'duration': 20 }"));
        in.add(obj("{ 'registryName': 'press', 'parent': 'base', 'group': 'g', 'duration': 40 }"));

        List<String> names = MachineryRecipeLoader.load(in, ORES)
            .stream()
            .map(IModularRecipe::getRegistryName)
            .sorted()
            .collect(Collectors.toList());

        assertEquals(Arrays.asList("melt_gold", "melt_iron", "press_gold", "press_iron"), names);
    }

    @Test
    void aFailedExpansionIsReportedAtTheKeyInItsFile() {
        JsonObject recipe = obj(
            "{ 'registryName': 'r', 'group': 'g', 'duration': 20, 'forEach': { 'm': ['A'] }, 'name': 'x{q}' }");
        recipe.addProperty(MachineryJsonReader.SOURCE_PATH_KEY, "each.json");
        recipe.addProperty(MachineryJsonReader.SOURCE_INDEX_KEY, 2);
        int before = RecipeLoader.getInstance()
            .getErrorEntries()
            .size();
        List<JsonObject> in = new ArrayList<>();
        in.add(recipe);

        assertTrue(
            MachineryRecipeLoader.load(in, ORES)
                .isEmpty());
        List<LoadErrorEntry> entries = RecipeLoader.getInstance()
            .getErrorEntries();
        assertEquals(before + 1, entries.size());
        LoadErrorEntry entry = entries.get(entries.size() - 1);
        assertEquals("recipes/each.json", entry.file);
        assertEquals(2, entry.object);
        assertEquals("name", entry.key);
    }
}
