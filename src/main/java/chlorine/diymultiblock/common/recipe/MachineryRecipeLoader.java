package chlorine.diymultiblock.common.recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.parser.DecoratorParser;
import chlorine.diymultiblock.api.recipe.parser.JsonKeyRenames;
import chlorine.diymultiblock.api.recipe.parser.RecipeParserRegistry;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;
import chlorine.diymultiblock.json.ParsingContext;
import chlorine.diymultiblock.structure.SliceNameCheck;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.util.Logger;

/**
 * Loader class that converts JSON objects into ModularRecipe instances.
 * Uses RecipeParserRegistry for extensible property parsing.
 */
public class MachineryRecipeLoader {

    public static List<IModularRecipe> load(List<JsonObject> recipeJsons) {
        return load(recipeJsons, MachineryRecipeLoader::registeredOreNames);
    }

    /** @param oreNames the ore dictionary names a recipe's {@code forEach} may run over */
    public static List<IModularRecipe> load(List<JsonObject> recipeJsons,
        Supplier<? extends Collection<String>> oreNames) {
        List<IModularRecipe> recipes = new ArrayList<>();
        Map<String, JsonObject> recipeMap = new HashMap<>();

        // 0. Bring old key spellings up to date before anything reads a key. Parent and child
        // are both upgraded here, ahead of the merge, so a child using "group" and a parent
        // using "machine" (or the reverse) end up with one "group".
        for (JsonObject json : recipeJsons) {
            JsonKeyRenames.upgrade(json, JsonKeyRenames.Scope.RECIPE);
        }

        recipeJsons = skipBadKeys(recipeJsons);

        // 1. Index recipes by registryName and validate basic info
        assignRegistryNames(recipeJsons);
        for (JsonObject json : recipeJsons) {
            recipeMap.put(
                json.get("registryName")
                    .getAsString(),
                json);
        }

        // 2. Resolve inheritance
        Set<String> resolved = new HashSet<>();
        for (String name : recipeMap.keySet()) {
            resolveInheritance(name, recipeMap, resolved, new HashSet<>());
        }

        // 3. Expand forEach. After inheritance, so a forEach written on an abstract parent
        // expands in each child under the child's name; abstract recipes stay templates.
        List<JsonObject> concrete = new ArrayList<>();
        for (JsonObject json : recipeJsons) {
            if (json.has("abstract") && json.get("abstract")
                .getAsBoolean()) {
                continue;
            }
            if (RecipeForEach.has(json)) {
                concrete.addAll(expandForEach(json, oreNames));
            } else {
                concrete.add(json);
            }
        }

        // 4. Parse JSONs to recipes
        Set<String> warned = new HashSet<>();
        for (JsonObject json : concrete) {
            IModularRecipe recipe = parseRecipe(json);
            if (recipe != null) {
                recipes.add(recipe);
                warnUnknownSlices(json, recipe, warned);
            }
        }

        return recipes;
    }

    /** Drops the recipes whose group, name, registryName, parent or abstract is not a plain value, saying so. */
    private static List<JsonObject> skipBadKeys(List<JsonObject> recipeJsons) {
        List<JsonObject> kept = new ArrayList<>(recipeJsons.size());
        for (JsonObject json : recipeJsons) {
            String key = RecipeKeyCheck.firstBadKey(json);
            if (key == null) {
                kept.add(json);
                continue;
            }
            int index = json.has(MachineryJsonReader.SOURCE_INDEX_KEY) ? json.get(MachineryJsonReader.SOURCE_INDEX_KEY)
                .getAsInt() : -1;
            String message = RecipeKeyCheck
                .message(resolveFileName(json), index + 1, key, json.get(key), "Skipping this recipe.");
            Logger.error(message);
            collectQuietly(message, entryFor(json, key, message));
        }
        return kept;
    }

    /**
     * Gives every recipe a registryName: its own, its name made safe (letters of any script are kept), or else
     * {@code <group>_<position in the group>}, moved past any name already taken.
     */
    static void assignRegistryNames(List<JsonObject> recipeJsons) {
        Set<String> taken = new HashSet<>();
        String[] names = new String[recipeJsons.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = givenName(recipeJsons.get(i));
            if (names[i] != null) taken.add(names[i]);
        }
        Map<String, Integer> positions = new HashMap<>();
        for (int i = 0; i < names.length; i++) {
            JsonObject json = recipeJsons.get(i);
            String group = json.has("group") ? json.get("group")
                .getAsString() : "recipe";
            int position = positions.merge(group, 1, Integer::sum);
            if (names[i] == null) {
                String base = group + "_" + position;
                String name = base;
                for (int n = 2; taken.contains(name); n++) name = base + "_" + n;
                taken.add(name);
                names[i] = name;
            }
            json.addProperty("registryName", names[i]);
        }
    }

    private static String givenName(JsonObject json) {
        if (json.has("registryName")) {
            return json.get("registryName")
                .getAsString();
        }
        if (!json.has("name")) return null;
        String name = json.get("name")
            .getAsString()
            .toLowerCase()
            .replaceAll("\\s+", "_")
            .replaceAll("[^\\p{L}\\p{N}_]", "");
        return name.isEmpty() ? null : name;
    }

    private static void resolveInheritance(String name, Map<String, JsonObject> map, Set<String> resolved,
        Set<String> resolving) {
        if (resolved.contains(name)) return;

        JsonObject json = map.get(name);
        if (json == null || !json.has("parent")) {
            resolved.add(name);
            return;
        }

        String parentName = json.get("parent")
            .getAsString();
        if (resolving.contains(name)) {
            Logger.error("Circular inheritance detected for recipe: {}", name);
            return;
        }

        JsonObject parentJson = map.get(parentName);
        if (parentJson != null) {
            resolving.add(name);
            resolveInheritance(parentName, map, resolved, resolving);
            RecipeJsonMergeUtil.merge(json, parentJson);
            json.remove("parent"); // Mark as merged
        } else {
            Logger.warn("Recipe {} has missing parent: {}", name, parentName);
        }
        resolved.add(name);
    }

    private static List<JsonObject> expandForEach(JsonObject json, Supplier<? extends Collection<String>> oreNames) {
        String registryName = json.get("registryName")
            .getAsString();
        RecipeForEach.Result result = RecipeForEach.expand(json, oreNames);
        for (RecipeForEach.Problem problem : result.errors) {
            String message = String.format(
                "Failed to expand forEach of recipe '%s' in %s: %s",
                registryName,
                resolveFileName(json),
                problem.message);
            Logger.error(message);
            collectQuietly(message, entryFor(json, problem.key, problem.message));
        }
        for (String skipped : result.skipped) {
            Logger.info("forEach skipped {}", skipped);
        }
        Logger.info("Recipe '{}' expanded into {} recipes", registryName, result.recipes.size());
        return result.recipes;
    }

    /** Ore names that hold at least one item. */
    private static Collection<String> registeredOreNames() {
        List<String> names = new ArrayList<>();
        for (String name : OreDictionary.getOreNames()) {
            if (!OreDictionary.getOres(name, false)
                .isEmpty()) names.add(name);
        }
        return names;
    }

    private static IModularRecipe parseRecipe(JsonObject json) {
        String registryName = json.has("registryName") ? json.get("registryName")
            .getAsString() : "unknown";
        String currentKey = null;
        try {
            ModularRecipe.Builder builder = ModularRecipe.builder();

            // Set default recipeGroup (required by builder)
            builder.recipeGroup("default");

            // A recipe holding a recipes list is a whole file pasted inside one recipe. Its keys are never read,
            // so it would load as an empty recipe and hide everything inside it.
            if (json.has("recipes")) {
                currentKey = "recipes";
                throw new IllegalArgumentException(
                    "a recipe cannot hold a \"recipes\" list; it belongs at the top of the file, around the recipes");
            }

            currentKey = IntRangeCheck.firstOverflow(json);
            if (currentKey != null) {
                throw new IllegalArgumentException(
                    currentKey + " is past the largest number a recipe can hold, " + Integer.MAX_VALUE);
            }
            currentKey = IntRangeCheck.firstWeightOverflow(json);
            if (currentKey != null) {
                throw new IllegalArgumentException(
                    "the weights in " + currentKey
                        + " add up past the largest number a recipe can hold, "
                        + Integer.MAX_VALUE);
            }

            // Use registry to parse all properties
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                currentKey = entry.getKey();
                RecipeParserRegistry.parse(builder, entry.getKey(), entry.getValue());
            }

            currentKey = null;
            IModularRecipe recipe = builder.build();

            // Validate outputs — catch typos in item/block names before they silently break at runtime
            for (int i = 0; i < recipe.getOutputs()
                .size(); i++) {
                IRecipeOutput output = recipe.getOutputs()
                    .get(i);
                if (!output.validate()) {
                    String fileName = resolveFileName(json);
                    String warnMsg = String.format(
                        "Recipe '%s' in %s has an invalid output (%s). Skipping.",
                        registryName,
                        fileName,
                        output.getClass()
                            .getSimpleName());
                    Logger.warn(warnMsg);
                    collectQuietly(warnMsg, entryFor(json, "outputs[" + i + "]", warnMsg));
                    return null;
                }
            }

            // Apply decorators (decorators usually wrap the recipe instance)
            if (json.has("decorators")) {
                currentKey = "decorators";
                recipe = DecoratorParser.parse(recipe, json.get("decorators"));
            }

            return recipe;
        } catch (Exception e) {
            String fileName = resolveFileName(json);
            String errorMsg = String
                .format("Failed to parse recipe '%s' in %s: %s", registryName, fileName, e.getMessage());
            Logger.error(errorMsg);
            collectQuietly(errorMsg, entryFor(json, currentKey, e.getMessage()));
            return null;
        }
    }

    /**
     * Warns about a slice_count('name') that no machine of the recipe's group can answer. The recipe loads
     * all the same. The structures are read by now: at startup in preInit, on a reload one step earlier.
     *
     * @param warned what this load has said already, so the recipes of one forEach warn once
     */
    private static void warnUnknownSlices(JsonObject json, IModularRecipe recipe, Set<String> warned) {
        Map<String, String> unknown = SliceNameCheck.unknownInRecipe(
            json,
            recipe.getRecipeGroup(),
            StructureManager.getInstance()
                .getCustomStructures());
        for (Map.Entry<String, String> name : unknown.entrySet()) {
            String detail = String.format(
                "slice_count('%s') names no repeat of any structure in group '%s' and reads 0",
                name.getKey(),
                recipe.getRecipeGroup());
            LoadErrorEntry entry = entryFor(json, name.getValue(), detail);
            if (entry != null && !warned.add(entry.file + "|" + entry.object + "|" + detail)) continue;
            String message = String
                .format("Recipe '%s' in %s: %s", recipe.getRegistryName(), resolveFileName(json), detail);
            Logger.warn(message);
            collectQuietly(message, entry);
        }
    }

    /** Records a message for recipes/errors.txt. The message has already reached the log. */
    private static void collectQuietly(String message, LoadErrorEntry entry) {
        RecipeLoader.getInstance()
            .recordError(message, entry);
    }

    /**
     * Where a recipe's error is, for the editor: its file under config/diymultiblock, its position in
     * that file (its registryName when the position is unknown) and the key being read.
     *
     * @return null when the recipe does not say which file it came from
     */
    static LoadErrorEntry entryFor(JsonObject json, String key, String message) {
        if (!json.has(MachineryJsonReader.SOURCE_PATH_KEY)) return null;
        Object object = null;
        if (json.has(MachineryJsonReader.SOURCE_INDEX_KEY)) {
            object = json.get(MachineryJsonReader.SOURCE_INDEX_KEY)
                .getAsInt();
        } else if (json.has("registryName")) {
            object = json.get("registryName")
                .getAsString();
        }
        return new LoadErrorEntry(
            "recipes/" + json.get(MachineryJsonReader.SOURCE_PATH_KEY)
                .getAsString(),
            LoadErrorEntry.KIND_RECIPE,
            object,
            key,
            message);
    }

    /**
     * Names the file a recipe came from.
     * <p>
     * {@link MachineryJsonReader} stamps each recipe with its origin because this
     * loader is handed every file's recipes already flattened into one list.
     * {@link ParsingContext} is the fallback for recipes built by other callers.
     */
    private static String resolveFileName(JsonObject json) {
        if (json.has(MachineryJsonReader.SOURCE_FILE_KEY)) {
            return json.get(MachineryJsonReader.SOURCE_FILE_KEY)
                .getAsString();
        }
        return ParsingContext.getCurrentFileName();
    }
}
