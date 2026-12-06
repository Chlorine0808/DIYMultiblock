package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.common.recipe.MachineryJsonReader;

/** 旧 ID の読み替えが、ファイルを読む入口でかかっていることの検証。 */
@DisplayName("旧 ID の読み替えの配線")
class LegacyIdsWiringTest {

    @Test
    @DisplayName("レシピのファイルを読むと旧 ID が新 ID になっている")
    void recipeFilesAreUpgradedOnRead(@TempDir Path dir) throws IOException {
        Files
            .write(
                dir.resolve("old.json"),
                ("{\"group\":\"g\",\"inputs\":[{\"block\":\"okmodular:modular_item_input:0\"}],"
                    + "\"outputs\":[{\"item\":\"omoshiroikamo:modular_energy_input\"}]}")
                        .getBytes(StandardCharsets.UTF_8));

        List<JsonObject> recipes = new MachineryJsonReader(dir.toFile()).read();

        assertEquals(1, recipes.size());
        String text = recipes.get(0)
            .toString();
        assertTrue(text.contains("\"diymultiblock:item_input:0\""), text);
        assertTrue(text.contains("\"diymultiblock:energy_input\""), text);
        String onDisk = new String(Files.readAllBytes(dir.resolve("old.json")), StandardCharsets.UTF_8);
        assertTrue(onDisk.contains("\"diymultiblock:item_input:0\""), "the file itself is rewritten: " + onDisk);
    }
}
