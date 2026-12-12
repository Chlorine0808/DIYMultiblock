package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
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

/**
 * Config JSON is UTF-8 whatever the JVM's default charset is. FileReader used the default, which is
 * MS932 on a Japanese Windows, so a recipe named "鉄の板" came out garbled (FR9).
 * <p>
 * Only meaningful when the test JVM's default charset is not UTF-8, as it is with the project's
 * {@code JAVA_TOOL_OPTIONS=-Dfile.encoding=MS932}.
 */
@DisplayName("設定の JSON は UTF-8 で読み書きする")
class JsonFileCharsetTest {

    @Test
    @DisplayName("UTF-8 のレシピ名を化けずに読む")
    void readsUtf8RecipeName(@TempDir Path dir) throws IOException {
        Files.write(
            dir.resolve("names.json"),
            "{\"group\":\"g\",\"name\":\"鉄の板\",\"outputs\":[{\"item\":\"minecraft:stone\"}]}"
                .getBytes(StandardCharsets.UTF_8));

        List<JsonObject> recipes = new MachineryJsonReader(dir.toFile()).read();

        assertEquals(
            "鉄の板",
            recipes.get(0)
                .get("name")
                .getAsString());
    }

    @Test
    @DisplayName("書き出しも UTF-8")
    void writesUtf8(@TempDir Path dir) throws IOException {
        File target = dir.resolve("out.json")
            .toFile();
        JsonObject json = new JsonObject();
        json.addProperty("name", "鉄の板");

        new AbstractJsonWriter<Object>(target) {}.writeObjectToFile(target, json);

        String text = new String(Files.readAllBytes(target.toPath()), StandardCharsets.UTF_8);
        assertEquals(true, text.contains("鉄の板"), text);
    }
}
