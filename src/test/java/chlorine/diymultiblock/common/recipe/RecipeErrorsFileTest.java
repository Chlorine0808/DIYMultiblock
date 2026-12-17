package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;
import chlorine.diymultiblock.structure.StructureManager;

// Recipe errors went to OKCore's json_errors.txt at the config root, and only /diymultiblock reload
// wrote it, so a mistake in a recipe was invisible after a plain server start (selftest
// s5.5-structure-input-rejected). Every load now writes recipes/errors.txt.
class RecipeErrorsFileTest {

    @TempDir
    File configDir;

    @AfterEach
    void tearDown() {
        RecipeLoader.getInstance()
            .clearGroup("errors_file_test");
    }

    private File write(String name, String json) throws IOException {
        File recipes = new File(configDir, "recipes");
        recipes.mkdirs();
        File f = new File(recipes, name);
        Files.write(f.toPath(), json.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    @DisplayName("読み込みで捨てたレシピを recipes/errors.txt に書く")
    void aFailedRecipeIsReportedBesideTheRecipes() throws IOException {
        write(
            "broken.json",
            "{\"group\":\"errors_file_test\",\"recipes\":[{\"registryName\":\"errors_file_broken\","
                + "\"duration\":20,\"inputs\":[{\"type\":\"no_such_input\"}],\"outputs\":[]}]}");

        RecipeLoader.getInstance()
            .loadAll(configDir);

        File errors = new File(configDir, "recipes/errors.txt");
        assertTrue(errors.isFile(), "recipes/errors.txt was not written");
        String text = new String(Files.readAllBytes(errors.toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("errors_file_broken"), text);
    }

    /** The list is emptied on every load, so a reload neither doubles the warning nor keeps it once it is fixed. */
    @Test
    @DisplayName("slice_count の名前間違いは 1 回だけ警告し，直すと消える")
    void aMisspelledSliceNameWarnsOncePerLoad() throws Exception {
        Field field = StructureManager.class.getDeclaredField("customStructures");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, IStructureEntry> structures = (Map<String, IStructureEntry>) field
            .get(StructureManager.getInstance());
        String machine = "{\"name\":\"slice_warn\",\"recipeGroup\":\"errors_file_test\",\"layers\":["
            + "{\"name\":\"body\",\"rows\":[\"A\"],\"repeat\":{\"max\":3}},{\"rows\":[\"Q\"]}]}";
        structures.put(
            "slice_warn",
            StructureJsonReader.readFile(new JsonParser().parse(machine)).structures.get("slice_warn"));
        try {
            String recipe = "{\"group\":\"errors_file_test\",\"recipes\":[{\"registryName\":\"slice_{m}\","
                + "\"forEach\":{\"m\":[\"A\",\"B\"]},\"duration\":\"20 * slice_count('NAME')\","
                + "\"inputs\":[{\"energy\":10}],\"outputs\":[]}]}";
            write("slices.json", recipe.replace("NAME", "bdy"));
            RecipeLoader loader = RecipeLoader.getInstance();
            for (int load = 0; load < 2; load++) {
                loader.reload(configDir);
                assertEquals(
                    2,
                    loader.getRecipes("errors_file_test")
                        .size(),
                    "still registered");
                assertEquals(
                    1,
                    loader.getErrors()
                        .size(),
                    loader.getErrors()
                        .toString());
                assertTrue(
                    loader.getErrors()
                        .get(0)
                        .contains("slice_count('bdy')"));
            }
            write("slices.json", recipe.replace("NAME", "body"));
            loader.reload(configDir);
            assertEquals(
                0,
                loader.getErrors()
                    .size(),
                loader.getErrors()
                    .toString());
        } finally {
            structures.remove("slice_warn");
        }
    }

    @Test
    @DisplayName("直った後の読み込みは古い errors.txt を消す")
    void aCleanLoadRemovesTheOldFile() throws IOException {
        File recipes = new File(configDir, "recipes");
        recipes.mkdirs();
        File stale = new File(recipes, "errors.txt");
        Files.write(stale.toPath(), "old".getBytes(StandardCharsets.UTF_8));

        RecipeLoader.getInstance()
            .loadAll(configDir);

        assertFalse(stale.exists());
    }
}
