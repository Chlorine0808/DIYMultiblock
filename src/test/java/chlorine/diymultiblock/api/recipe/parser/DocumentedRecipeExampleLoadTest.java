package chlorine.diymultiblock.api.recipe.parser;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.common.recipe.MachineryJsonReader;
import chlorine.diymultiblock.common.recipe.MachineryRecipeLoader;
import chlorine.diymultiblock.common.recipe.RecipeForEach;
import chlorine.diymultiblock.testsupport.JavaSource;

/**
 * Every complete recipe example in docs/ loads through the real reader and loader.
 *
 * DocumentedJsonExampleTest only checks syntax. The loader drops a recipe it cannot parse and
 * silently ignores a top-level key it does not know, so a stale example still parses as JSON.
 * Here each example must load to as many recipes as it declares, use only registered top-level
 * keys, and not trigger an old-key warning.
 */
public class DocumentedRecipeExampleLoadTest {

    private static final Path DOCS = Paths.get("docs");

    /** Keys MachineryRecipeLoader reads itself instead of through RecipeParserRegistry. */
    private static final List<String> LOADER_KEYS = Arrays
        .asList("registryName", "parent", "abstract", "forEach", "except", "overrides");

    /** The ore dictionary the forEach examples of JSON_FORMAT.md describe. */
    private static final List<String> DOC_ORES = Arrays
        .asList("ingotIron", "ingotGold", "ingotCopper", "plateGold", "plateCopper");

    @TempDir
    Path tmp;

    private final List<String> warnings = new ArrayList<>();
    private Consumer<String> savedSink;

    @BeforeAll
    public static void setUpAll() {
        Conditions.registerDefaults();
    }

    @BeforeEach
    public void captureWarnings() {
        savedSink = JsonKeyRenames.sink;
        JsonKeyRenames.sink = warnings::add;
        JsonKeyRenames.resetWarnings();
    }

    @AfterEach
    public void restoreSink() {
        JsonKeyRenames.sink = savedSink;
        JsonKeyRenames.resetWarnings();
    }

    @Test
    public void everyCompleteRecipeExampleLoads() throws IOException {
        List<String> failures = new ArrayList<>();
        int checked = 0;

        for (Path file : markdownFiles()) {
            int index = 0;
            for (String block : jsonBlocksOf(JavaSource.read(file))) {
                index++;
                JsonObject pack = asRecipeFile(block);
                if (pack == null) continue;
                checked++;
                String where = DOCS.relativize(file) + " block " + index;

                warnings.clear();
                JsonKeyRenames.resetWarnings();
                List<IModularRecipe> loaded = load("ex" + checked, pack);
                int expected = concreteRecipes(pack);
                if (loaded.size() != expected) {
                    failures.add(where + ": loaded " + loaded.size() + " of " + expected + " recipes");
                }
                for (String key : unknownKeys(pack)) failures.add(where + ": unknown top-level key '" + key + "'");
                for (String warning : warnings) failures.add(where + ": " + warning);
            }
        }

        assertTrue(checked >= 10, "found only " + checked + " complete recipe examples; the scan is broken");
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    private List<IModularRecipe> load(String name, JsonObject pack) throws IOException {
        Path dir = Files.createDirectory(tmp.resolve(name));
        Files.write(
            dir.resolve("pack.json"),
            pack.toString()
                .getBytes(StandardCharsets.UTF_8));
        return MachineryRecipeLoader.load(new MachineryJsonReader(dir.toFile()).read(), () -> DOC_ORES);
    }

    /**
     * A block counts as a complete example when it is a whole recipe file (has "recipes") or a
     * whole recipe (has "inputs" and "outputs" and no "type"). Fragments are left to
     * DocumentedJsonExampleTest.
     *
     * @return the block as a recipe file, or null when it is not a complete example
     */
    private static JsonObject asRecipeFile(String block) {
        if (block.contains("...")) return null;
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(block);
        } catch (RuntimeException e) {
            return null;
        }
        if (!parsed.isJsonObject()) return null;
        JsonObject object = parsed.getAsJsonObject();
        if (object.has("recipes") && object.get("recipes")
            .isJsonArray()) return object;
        // A decorator example has "outputs" and a "type"; an outputs-only block shows one expression
        if (!object.has("type") && object.has("inputs") && object.has("outputs")) {
            JsonObject pack = new JsonObject();
            pack.addProperty("group", "docs");
            JsonArray recipes = new JsonArray();
            recipes.add(object);
            pack.add("recipes", recipes);
            return pack;
        }
        return null;
    }

    private static int concreteRecipes(JsonObject pack) {
        int count = 0;
        for (JsonElement recipe : pack.getAsJsonArray("recipes")) {
            JsonObject object = recipe.getAsJsonObject();
            boolean isAbstract = object.has("abstract") && object.get("abstract")
                .getAsBoolean();
            if (isAbstract) continue;
            count += object.has("forEach") ? RecipeForEach.expand(object, () -> DOC_ORES).recipes.size() : 1;
        }
        return count;
    }

    private static List<String> unknownKeys(JsonObject pack) {
        List<String> unknown = new ArrayList<>();
        for (JsonElement recipe : pack.getAsJsonArray("recipes")) {
            for (Map.Entry<String, JsonElement> entry : recipe.getAsJsonObject()
                .entrySet()) {
                String key = entry.getKey();
                if (LOADER_KEYS.contains(key)) continue;
                if (RecipeParserRegistry.getParser(key) == null && !unknown.contains(key)) unknown.add(key);
            }
        }
        return unknown;
    }

    private static List<String> jsonBlocksOf(String markdown) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inside = false;

        for (String line : markdown.split("\r?\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                if (inside) {
                    blocks.add(current.toString());
                    current.setLength(0);
                    inside = false;
                } else {
                    inside = trimmed.substring(3)
                        .trim()
                        .equalsIgnoreCase("json");
                }
                continue;
            }
            if (inside) current.append(line)
                .append('\n');
        }
        return blocks;
    }

    private static List<Path> markdownFiles() {
        List<Path> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(DOCS.resolve("en"))) {
            files.filter(
                p -> p.toString()
                    .endsWith(".md"))
                .forEach(found::add);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot walk " + DOCS, e);
        }
        try (Stream<Path> files = Files.walk(DOCS.resolve("jp"))) {
            files.filter(
                p -> p.toString()
                    .endsWith(".md"))
                .forEach(found::add);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot walk " + DOCS, e);
        }
        Collections.sort(found);
        return found;
    }
}
