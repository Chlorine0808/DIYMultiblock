package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

/** The loader skips comments, as docs/jp/recipes/JSON_FORMAT.md says; only a captured save refuses them. */
@DisplayName("読み込みは JSON のコメントを読み飛ばす")
class JsonCommentsTest {

    @Test
    @DisplayName("// と /* */ のコメントがあってもレシピを読む")
    void recipeFileWithCommentsLoads(@TempDir Path dir) throws IOException {
        Files.write(
            dir.resolve("commented.json"),
            ("// メモ\n{\"group\":\"g\", /* tuned */\n\"outputs\":[{\"item\":\"minecraft:stone\"}]}\n")
                .getBytes(StandardCharsets.UTF_8));

        List<JsonObject> recipes = new MachineryJsonReader(dir.toFile()).read();

        assertEquals(1, recipes.size());
        assertEquals(
            "g",
            recipes.get(0)
                .get("group")
                .getAsString());
    }
}
