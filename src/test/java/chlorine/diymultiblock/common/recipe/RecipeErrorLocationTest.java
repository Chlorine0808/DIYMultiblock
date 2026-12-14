package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.common.dump.LoadErrorEntry;

// A recipe error has to name the file and the position the editor opens, not only the registry name.
class RecipeErrorLocationTest {

    @TempDir
    File dir;

    @Test
    void theReaderStampsThePathBelowTheFolderAndThePositionInTheArray() throws Exception {
        File sub = new File(dir, "captured");
        sub.mkdirs();
        Files.write(
            new File(sub, "x.json").toPath(),
            "{\"group\":\"g\",\"recipes\":[{\"name\":\"a\"},{\"name\":\"b\"}]}".getBytes(StandardCharsets.UTF_8));

        List<JsonObject> read = new MachineryJsonReader(dir).read();

        assertEquals(2, read.size());
        JsonObject second = read.get(1);
        assertEquals(
            "captured/x.json",
            second.get(MachineryJsonReader.SOURCE_PATH_KEY)
                .getAsString());
        assertEquals(
            1,
            second.get(MachineryJsonReader.SOURCE_INDEX_KEY)
                .getAsInt());
    }

    @Test
    void theEntryNamesTheRecipesFolderThePositionAndTheKey() {
        JsonObject json = new JsonParser()
            .parse("{\"_sourcePath\":\"captured/x.json\",\"_sourceIndex\":3,\"registryName\":\"r\"}")
            .getAsJsonObject();

        LoadErrorEntry entry = MachineryRecipeLoader.entryFor(json, "duration", "bad");

        assertEquals("recipes/captured/x.json", entry.file);
        assertEquals("recipe", entry.kind);
        assertEquals(3, entry.object);
        assertEquals("duration", entry.key);
    }

    @Test
    void withoutAPositionTheRegistryNameStandsIn() {
        JsonObject json = new JsonParser().parse("{\"_sourcePath\":\"x.json\",\"registryName\":\"r\"}")
            .getAsJsonObject();

        assertEquals("r", MachineryRecipeLoader.entryFor(json, null, "bad").object);
    }

    @Test
    void aRecipeWithoutAFileGivesNoEntry() {
        assertNull(MachineryRecipeLoader.entryFor(new JsonObject(), null, "bad"));
    }
}
