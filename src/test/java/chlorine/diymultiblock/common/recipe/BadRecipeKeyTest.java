package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;

// A group/name/registryName/parent/abstract that is null, an object or an array drops that recipe only.
class BadRecipeKeyTest {

    @TempDir
    File dir;

    @BeforeAll
    static void conditions() {
        Conditions.registerDefaults();
    }

    private static final String BODY = ",\"duration\":20,\"inputs\":[{\"item\":\"minecraft:stone\",\"amount\":1}],\"outputs\":[{\"item\":\"minecraft:dirt\",\"amount\":1}]";

    private static String recipe(String name, String extra) {
        return "{\"registryName\":\"" + name + "\"" + BODY + (extra == null ? "" : "," + extra) + "}";
    }

    private List<IModularRecipe> run(String json) throws Exception {
        File recipes = new File(dir, "recipes");
        recipes.mkdirs();
        Files.write(new File(recipes, "r.json").toPath(), json.getBytes(StandardCharsets.UTF_8));
        RecipeLoader loader = RecipeLoader.getInstance();
        loader.loadAll(dir);
        return loader.getAllRecipes();
    }

    private static Map<String, String> names(List<IModularRecipe> list) {
        Map<String, String> out = new TreeMap<>();
        for (IModularRecipe r : list) out.put(r.getRegistryName(), r.getRecipeGroup());
        return out;
    }

    @Test
    void badKeysSkipOnlyThatRecipeAndSayWhere() throws Exception {
        String json = "[" + recipe("ok", null)
            + ","
            + recipe("g", "\"group\":null")
            + ","
            + recipe("n", "\"name\":{}")
            + ","
            + recipe("p", "\"parent\":[]")
            + ","
            + recipe("a", "\"abstract\":{}")
            + ","
            + "{\"registryName\":[1]"
            + BODY
            + "}"
            + "]";
        Map<String, String> loaded = names(run(json));

        assertEquals(List.of("ok"), List.copyOf(loaded.keySet()));
        List<String> errors = RecipeLoader.getInstance()
            .getErrors();
        assertEquals(5, errors.size(), errors.toString());
        assertTrue(
            errors.get(0)
                .contains("r.json")
                && errors.get(0)
                    .contains("#2")
                && errors.get(0)
                    .contains("'group'"));
        assertTrue(
            errors.get(1)
                .contains("#3")
                && errors.get(1)
                    .contains("'name'"));
        assertEquals(
            5,
            RecipeLoader.getInstance()
                .getErrorEntries()
                .size());
    }

    @Test
    void aBadHeaderGroupIsTreatedAsMissing() throws Exception {
        Map<String, String> loaded = names(run("{\"group\":{},\"recipes\":[" + recipe("a", null) + "]}"));

        assertEquals("default", loaded.get("a"));
        List<String> errors = RecipeLoader.getInstance()
            .getErrors();
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(
            errors.get(0)
                .contains("r.json")
                && errors.get(0)
                    .contains("'group'"));
    }

    @Test
    void scanGroupNamesSurvivesOneBadGroup() throws Exception {
        File recipes = new File(dir, "recipes");
        recipes.mkdirs();
        Files.write(
            new File(recipes, "r.json").toPath(),
            ("[" + recipe("x", "\"group\":{}") + "," + recipe("y", "\"group\":\"fine\"") + "]")
                .getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("fine"), RecipeLoader.scanGroupNames(dir));
    }
}
