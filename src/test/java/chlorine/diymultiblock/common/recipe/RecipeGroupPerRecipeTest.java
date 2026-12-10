package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

// docs/*/recipes/JSON_FORMAT.md: a recipe's own "group" wins, then the file's, then "default",
// in all three file shapes: a header object, a bare array, and a header object whose recipes mix.
class RecipeGroupPerRecipeTest {

    @TempDir
    File dir;

    @BeforeAll
    static void conditions() {
        Conditions.registerDefaults();
    }

    private static final String A = "{\"registryName\":\"a\",\"duration\":20,\"inputs\":[{\"item\":\"minecraft:stone\",\"amount\":1}],\"outputs\":[{\"item\":\"minecraft:dirt\",\"amount\":1}]";

    private Map<String, String> groups(String json) throws Exception {
        Files.write(new File(dir, "r.json").toPath(), json.getBytes(StandardCharsets.UTF_8));
        List<IModularRecipe> recipes = JSONLoader.loadRecipes(new MachineryJsonReader(dir));
        Map<String, String> out = new TreeMap<>();
        for (IModularRecipe r : recipes) out.put(r.getRegistryName(), r.getRecipeGroup());
        return out;
    }

    private static String recipe(String name, String group) {
        return A.replace("\"a\"", "\"" + name + "\"") + (group == null ? "" : ",\"group\":\"" + group + "\"") + "}";
    }

    @Test
    void aRecipeGroupOverridesTheFileGroupInAHeaderFile() throws Exception {
        Map<String, String> g = groups(
            "{\"group\":\"File\",\"recipes\":[" + recipe("a", null) + "," + recipe("b", "Own") + "]}");
        assertEquals("File", g.get("a"));
        assertEquals("Own", g.get("b"));
    }

    @Test
    void aBareArrayFallsBackToDefault() throws Exception {
        Map<String, String> g = groups("[" + recipe("a", null) + "," + recipe("b", "Own") + "]");
        assertEquals("default", g.get("a"));
        assertEquals("Own", g.get("b"));
    }

    @Test
    void aHeaderObjectWithoutAGroupFallsBackToDefault() throws Exception {
        // The header's missing group used to be stamped onto each recipe as JSON null.
        Map<String, String> g = groups("{\"recipes\":[" + recipe("a", null) + "," + recipe("b", "Own") + "]}");
        assertEquals("default", g.get("a"));
        assertEquals("Own", g.get("b"));
    }
}
