package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.MachineLogic;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;
import chlorine.diymultiblock.api.structure.visitor.StructureValidationVisitor;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.testsupport.JavaSource;

/**
 * Every structure JSON and pattern example in docs/ loads through the real reader.
 *
 * DocumentedJsonExampleTest only checks syntax, and the readers drop what they cannot use: an
 * unknown requirement type is logged and ignored, a bad machine condition is left out, a pattern
 * with an unmapped symbol is refused into errors.txt. Outside the game nobody reads those logs,
 * so a stale example would pass every other test and still fail the first person who copies it.
 *
 * Which examples are read:
 * - docs/{en,jp}/structures/format.md as structure JSON, structure-io.md as patterns.
 * - A block holding "..." is left out, the same mark DocumentedJsonExampleTest uses. It is an
 * outline, not something a reader can load.
 * - A block with "inputs", "outputs" or a top-level "type" is a recipe-side example (how a
 * recipe names a pattern); the recipe tests own those.
 * - A block that starts at a key rather than a brace is a fragment. It is merged into a minimal
 * valid structure (or pattern) so that only the fragment is under test. A fragment whose keys
 * are all single characters is a list of symbol mappings and goes under "mappings".
 *
 * Symbols a structure example draws without mapping them are given a stand-in mapping, as the
 * bundled default mappings do in the game, so the examples do not each have to repeat them.
 */
public class DocumentedStructureExampleLoadTest {

    private static final Path DOCS = Paths.get("docs");
    private static final String[] LANGUAGES = { "en", "jp" };

    @TempDir
    Path tmp;

    @BeforeAll
    public static void setUpAll() {
        Conditions.registerDefaults();
    }

    @AfterAll
    public static void clearPatterns() {
        StructurePatternLoader.getInstance()
            .clear();
    }

    @Test
    public void everyStructureExampleLoads() {
        List<String> failures = new ArrayList<>();
        int checked = 0;

        for (String language : LANGUAGES) {
            Path file = DOCS.resolve(language)
                .resolve("structures")
                .resolve("format.md");
            int index = 0;
            for (String block : jsonBlocksOf(JavaSource.read(file))) {
                index++;
                if (!isLoadable(block)) continue;
                checked++;
                String problem = problemWithStructure(block);
                if (problem != null) failures.add(DOCS.relativize(file) + " block " + index + ": " + problem);
            }
        }

        assertTrue(checked >= 30, "found only " + checked + " structure examples; the scan is broken");
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    public void everyPatternExampleLoads() throws IOException {
        List<String> failures = new ArrayList<>();
        int checked = 0;

        for (String language : LANGUAGES) {
            Path file = DOCS.resolve(language)
                .resolve("structures")
                .resolve("structure-io.md");
            int index = 0;
            for (String block : jsonBlocksOf(JavaSource.read(file))) {
                index++;
                if (!isLoadable(block) || isRecipeSide(block)) continue;
                checked++;
                String problem = problemWithPattern(block, tmp.resolve(language + index));
                if (problem != null) failures.add(DOCS.relativize(file) + " block " + index + ": " + problem);
            }
        }

        assertTrue(checked >= 14, "found only " + checked + " pattern examples; the scan is broken");
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    // ========== structures ==========

    /** @return what is wrong with the example, or null when it loads cleanly */
    private static String problemWithStructure(String block) {
        JsonElement root = asRoot(block);
        if (root == null) return "is not a JSON object, an array or a list of keys";

        // A whole file is an array of entries (a machine and the side structures it names).
        List<JsonObject> entries = new ArrayList<>();
        if (root.isJsonArray()) {
            for (JsonElement element : root.getAsJsonArray()) entries.add(element.getAsJsonObject());
        } else if (root.getAsJsonObject()
            .has("layers")) {
                entries.add(root.getAsJsonObject());
            } else {
                entries.add(merged(baseStructure(), fragmentOf(root.getAsJsonObject())));
            }

        JsonObject defaults = new JsonObject();
        defaults.addProperty("name", "default");
        JsonObject standIns = new JsonObject();
        JsonArray file = new JsonArray();
        file.add(defaults);
        for (JsonObject entry : entries) {
            if (!entry.has("name")) entry.addProperty("name", "doc_example");
            for (Map.Entry<String, JsonElement> mapping : standInMappings(entry).entrySet()) {
                standIns.add(mapping.getKey(), mapping.getValue());
            }
            file.add(entry);
        }
        defaults.add("mappings", standIns);

        StructureJsonReader.FileData data = StructureJsonReader.readFile(file);
        if (!data.failures.isEmpty()) return "could not be read: " + data.failures.get(0);

        List<String> problems = new ArrayList<>();
        for (JsonObject entry : entries) {
            String name = entry.get("name")
                .getAsString();
            IStructureEntry read = data.structures.get(name);
            if (read == null) {
                problems.add(" + name +  was not loaded as a structure");
                continue;
            }

            StructureValidationVisitor validator = new StructureValidationVisitor();
            validator.setExternalMappings(data.defaultMappings);
            validator.setSideStructures(StructureValidationVisitor.sideStructureNames(data.structures.values()));
            read.accept(validator);
            problems.addAll(validator.getErrors());

            MachineLogic.fromJson(entry, problems::add);

            // What the reader dropped without a word: an unknown requirement type, a condition it
            // could not read, an offsets entry without a target.
            countMatches(problems, entry, "requirements", read.getRequirements());
            countMatches(problems, entry, "conditions", read.getConditions());
            countMatches(problems, entry, "tierStructures", read.getTierStructures());
            MachineLogic logic = read.getMachineLogic();
            countMatches(
                problems,
                entry,
                "variables",
                new ArrayList<Object>(
                    logic.getVariables()
                        .keySet()));
            countMatches(problems, entry, "periodic", logic.getPeriodic());
            countMatches(problems, entry, "redstoneOutputs", logic.getRedstoneOutputs());
            // inputOnly and the like add to the external ports, so the declared ones must all be there.
            if (entry.has("externalPorts")) {
                for (JsonElement port : entry.getAsJsonArray("externalPorts")) {
                    if (!read.getExternalPorts()
                        .contains(
                            port.getAsString()
                                .charAt(0)))
                        problems.add("external port " + port + " was not read");
                }
            }
        }

        return problems.isEmpty() ? null : problems.toString();
    }

    /** The reader must keep as many items as the example declares for {@code key}. */
    private static void countMatches(List<String> problems, JsonObject entry, String key, List<?> read) {
        if (!entry.has(key)) return;
        JsonElement value = entry.get(key);
        int declared = value.isJsonArray() ? value.getAsJsonArray()
            .size()
            : value.isJsonObject() ? value.getAsJsonObject()
                .entrySet()
                .size() : 1;
        if (key.equals("periodic") && value.isJsonObject()) declared = 1;
        if (key.equals("conditions") && value.isJsonObject()) declared = 1;
        if (read.size() != declared)
            problems.add("'" + key + "' declares " + declared + " but " + read.size() + " were read");
    }

    private static JsonObject baseStructure() {
        JsonObject base = new JsonObject();
        base.addProperty("name", "doc_example");
        base.add("layers", parse("[{\"rows\":[\"Q\"]}]"));
        return base;
    }

    /** Symbols the example draws but does not map, which the default mappings would supply in game. */
    private static JsonObject standInMappings(JsonObject entry) {
        Set<Character> symbols = new LinkedHashSet<>();
        collectSymbols(entry.get("layers"), symbols);
        JsonObject own = entry.has("mappings") ? entry.getAsJsonObject("mappings") : new JsonObject();
        JsonObject mappings = new JsonObject();
        for (char symbol : symbols) {
            if (symbol == 'Q' || symbol == '_' || symbol == ' ' || own.has(String.valueOf(symbol))) continue;
            mappings.addProperty(String.valueOf(symbol), "minecraft:stone");
        }
        return mappings;
    }

    private static void collectSymbols(JsonElement layers, Set<Character> into) {
        if (layers == null || !layers.isJsonArray()) return;
        for (JsonElement layer : layers.getAsJsonArray()) {
            if (layer.isJsonPrimitive()) {
                for (char c : layer.getAsString()
                    .toCharArray()) into.add(c);
            } else if (layer.isJsonArray()) {
                collectSymbols(layer, into);
            } else if (layer.isJsonObject()) {
                JsonObject object = layer.getAsJsonObject();
                if (object.has("rows")) collectSymbols(object.get("rows"), into);
                if (object.has("layers")) collectSymbols(object.get("layers"), into);
            }
        }
    }

    // ========== patterns ==========

    /** @return what is wrong with the example, or null when it loads cleanly */
    private String problemWithPattern(String block, Path dir) throws IOException {
        JsonElement parsed = asRoot(block);
        if (parsed == null) return "is not a JSON object, an array or a list of keys";

        List<JsonObject> patterns = new ArrayList<>();
        if (parsed.isJsonArray()) {
            for (JsonElement element : parsed.getAsJsonArray()) patterns.add(element.getAsJsonObject());
        } else if (parsed.getAsJsonObject()
            .has("patterns")) {
                for (JsonElement element : parsed.getAsJsonObject()
                    .getAsJsonArray("patterns")) patterns.add(element.getAsJsonObject());
            } else if (parsed.getAsJsonObject()
                .has("layers")
                || parsed.getAsJsonObject()
                    .has("shape")
                || parsed.getAsJsonObject()
                    .has("alternatives")) {
                        patterns.add(parsed.getAsJsonObject());
                    } else {
                        JsonObject fragment = fragmentOf(parsed.getAsJsonObject());
                        patterns.add(merged(basePattern(fragment), fragment));
                    }

        JsonArray file = new JsonArray();
        Set<String> expected = new LinkedHashSet<>();
        Set<String> targets = new LinkedHashSet<>();
        for (JsonObject pattern : patterns) {
            if (!pattern.has("name")) pattern.addProperty("name", "doc_example");
            expected.add(
                pattern.get("name")
                    .getAsString());
            if (pattern.has("alternatives")) targets.addAll(keysOf(pattern.getAsJsonObject("alternatives")));
            file.add(pattern);
        }
        // An alternatives example names patterns the document does not show; stand-ins keep it loadable.
        for (String target : targets) {
            if (expected.contains(target)) continue;
            JsonObject stub = new JsonObject();
            stub.addProperty("name", target);
            stub.add("layers", parse("[[\"Q\"]]"));
            file.add(stub);
        }

        Files.createDirectories(dir);
        Files.write(
            dir.resolve("example.json"),
            file.toString()
                .getBytes(StandardCharsets.UTF_8));
        StructurePatternLoader loader = StructurePatternLoader.getInstance();
        loader.loadFrom(dir.toFile());

        if (!loader.getErrors()
            .isEmpty()) {
            return "was refused: " + loader.getErrors()
                .get(0)
                .getFormattedMessage();
        }
        for (String name : expected) {
            if (loader.get(name) == null) return "'" + name + "' was not loaded as a pattern";
        }
        return null;
    }

    /** A pattern that draws one cell of every symbol the fragment maps, so the mappings are used. */
    private static JsonObject basePattern(JsonObject fragment) {
        JsonObject base = new JsonObject();
        base.addProperty("name", "doc_example");
        if (fragment.has("shape")) return base;

        StringBuilder row = new StringBuilder("Q");
        if (fragment.has("mappings")) {
            for (Map.Entry<String, JsonElement> entry : fragment.getAsJsonObject("mappings")
                .entrySet()) {
                if (!entry.getKey()
                    .equals("Q")) row.append(entry.getKey());
            }
        }
        JsonArray layers = new JsonArray();
        JsonArray rows = new JsonArray();
        rows.add(new com.google.gson.JsonPrimitive(row.toString()));
        layers.add(rows);
        base.add("layers", layers);
        return base;
    }

    // ========== reading the blocks ==========

    private static boolean isLoadable(String block) {
        return !block.contains("...");
    }

    private static boolean isRecipeSide(String block) {
        JsonElement root = asRoot(block);
        if (root == null || !root.isJsonObject()) return false;
        JsonObject object = root.getAsJsonObject();
        return object.has("inputs") || object.has("outputs") || object.has("type");
    }

    /** A key-only fragment becomes an object; one whose keys are all single symbols is a mappings list. */
    private static JsonObject fragmentOf(JsonObject object) {
        if (object.entrySet()
            .isEmpty()) return object;
        for (String key : keysOf(object)) {
            if (key.length() != 1) return object;
        }
        JsonObject wrapped = new JsonObject();
        wrapped.add("mappings", object);
        return wrapped;
    }

    private static JsonObject merged(JsonObject base, JsonObject fragment) {
        JsonObject result = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : base.entrySet()) result.add(entry.getKey(), entry.getValue());
        for (Map.Entry<String, JsonElement> entry : fragment.entrySet()) result.add(entry.getKey(), entry.getValue());
        return result;
    }

    /** The block as an object or array; a block that starts at a key is wrapped in braces first. */
    private static JsonElement asRoot(String block) {
        String text = block.replaceAll("(?m)^\\s*>\\s?", "")
            .trim();
        if (text.isEmpty()) return null;
        if (!text.startsWith("{") && !text.startsWith("[")) text = "{" + text.replaceAll(",\\s*$", "") + "}";
        try {
            return new JsonParser().parse(text);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static List<String> keysOf(JsonObject object) {
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) keys.add(entry.getKey());
        return keys;
    }

    private static JsonElement parse(String json) {
        return new JsonParser().parse(json);
    }

    private static List<String> jsonBlocksOf(String markdown) {
        List<String> blocks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inside = false;

        for (String line : markdown.split("\r?\n")) {
            String trimmed = line.trim()
                .replaceFirst("^>\\s?", "");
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
}
