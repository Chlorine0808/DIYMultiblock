package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The whole file path of an amount past the int range: file, reader, loader, errors.txt (check PD10). */
class RecipeAmountPastIntLoadTest {

    @TempDir
    File configDir;

    @AfterEach
    void tearDown() {
        RecipeLoader.getInstance()
            .clearGroup("pd10_test");
    }

    private String loadAndReadErrors(String json) throws IOException {
        File recipes = new File(configDir, "recipes");
        recipes.mkdirs();
        Files.write(new File(recipes, "check_pd10.json").toPath(), json.getBytes(StandardCharsets.UTF_8));
        RecipeLoader.getInstance()
            .loadAll(configDir);
        File errors = new File(recipes, "errors.txt");
        return errors.isFile() ? new String(Files.readAllBytes(errors.toPath()), StandardCharsets.UTF_8) : "";
    }

    @Test
    void aFlatRecipeFileReportsTheAmount() throws IOException {
        String text = loadAndReadErrors(
            "{\"recipes\":[{\"group\":\"pd10_test\",\"registryName\":\"check_pd10\",\"duration\":20,"
                + "\"inputs\":[{\"fluid\":\"water\",\"amount\":3000000000}],"
                + "\"outputs\":[{\"item\":\"minecraft:stone\",\"amount\":1}]}]}");

        assertTrue(text.contains("inputs[0].amount is past the largest number"), text);
    }

    /** What the editor wrote before it learned to tell a whole file from one recipe. */
    @Test
    void aRecipeWrappedInAnotherRecipesListIsReported() throws IOException {
        String text = loadAndReadErrors(
            "{\"group\":\"pd10_test\",\"recipes\":[{\"recipes\":[{\"group\":\"pd10_test\","
                + "\"registryName\":\"check_pd10\",\"duration\":20,"
                + "\"inputs\":[{\"fluid\":\"water\",\"amount\":3000000000}],"
                + "\"outputs\":[{\"item\":\"minecraft:stone\",\"amount\":1}]}]}]}");

        assertTrue(text.contains("cannot hold a \"recipes\" list"), text);
    }
}
