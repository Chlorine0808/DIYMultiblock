package chlorine.diymultiblock.common.recipe;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.parser.JsonKeyRenames;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;
import chlorine.diymultiblock.util.ErrorsFile;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

public class RecipeLoader {

    private static RecipeLoader instance;

    private final Map<String, List<IModularRecipe>> recipesByGroup = new HashMap<>();

    private MachineryJsonReader reader;

    private final List<String> errors = new ArrayList<>();
    private final List<LoadErrorEntry> errorEntries = new ArrayList<>();

    private int recipeVersion = 0;

    private RecipeLoader() {}

    public static RecipeLoader getInstance() {
        if (instance == null) {
            instance = new RecipeLoader();
        }
        return instance;
    }

    public int getRecipeVersion() {
        return recipeVersion;
    }

    public void loadAll(File configDir) {
        File recipesDir = new File(configDir, "recipes");
        Logger.info("Loading recipes from: " + ShownPath.forLog(recipesDir));
        if (!recipesDir.exists()) {
            recipesDir.mkdirs();
            Logger.info("Created recipe directory: {}", ShownPath.forLog(recipesDir));
        }

        recipesByGroup.clear();
        errors.clear();
        errorEntries.clear();

        RecipeMigration.migrateAll(recipesDir);

        if (reader == null || !reader.getPath()
            .equals(recipesDir)) {
            reader = new MachineryJsonReader(recipesDir);
        }

        List<IModularRecipe> recipes = JSONLoader.loadRecipes(reader);
        for (IModularRecipe recipe : recipes) {
            String group = recipe.getRecipeGroup()
                .toLowerCase();
            recipesByGroup.computeIfAbsent(group, k -> new ArrayList<>())
                .add(recipe);
        }

        // Sort each group
        for (List<IModularRecipe> list : recipesByGroup.values()) {
            Collections.sort(list);
        }

        Logger.info("Loaded {} recipes in {} groups", recipes.size(), recipesByGroup.size());
        ErrorsFile.write(recipesDir, "DIY Multiblock! Recipe Errors", errors);
    }

    /** Called for each recipe the parser drops; the load writes them to recipes/errors.txt. */
    void recordError(String message, LoadErrorEntry entry) {
        errors.add(message);
        if (entry != null) errorEntries.add(entry);
    }

    /** What the last load dropped, with where each one is; recipes that name no file are left out. */
    public List<LoadErrorEntry> getErrorEntries() {
        return Collections.unmodifiableList(errorEntries);
    }

    /** What the last load dropped. */
    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public void reload(File configDir) {
        Logger.info("Reloading recipes...");
        // Warnings reset per reload, not per loadAll: at startup scanGroupNames has already
        // read the files, and loadAll resetting would make every old key warn a second time.
        JsonKeyRenames.resetWarnings();
        recipeVersion++;
        loadAll(configDir);
    }

    public List<IModularRecipe> getRecipes(String... groups) {
        List<IModularRecipe> result = new ArrayList<>();
        for (String group : groups) {
            List<IModularRecipe> list = recipesByGroup.get(group.toLowerCase());
            if (list != null) {
                result.addAll(list);
            }
        }
        Collections.sort(result);
        return result;
    }

    public List<IModularRecipe> getAllRecipes() {
        List<IModularRecipe> result = new ArrayList<>();
        for (List<IModularRecipe> list : recipesByGroup.values()) {
            result.addAll(list);
        }
        Collections.sort(result);
        return result;
    }

    /**
     * The first recipe whose inputs are there and which {@code canStart} accepts. When every
     * input match refuses, the first of them comes back anyway, so the machine can report the
     * condition that failed rather than a missing input.
     */
    public IModularRecipe findMatch(String[] groups, List<IModularPort> inputPorts, ConditionContext context,
        Predicate<IModularRecipe> canStart) {
        IModularRecipe firstRefused = null;
        for (IModularRecipe recipe : getRecipes(groups)) {
            if (!recipe.matchesInput(inputPorts, context)) continue;
            if (canStart.test(recipe)) return recipe;
            if (firstRefused == null) firstRefused = recipe;
        }
        return firstRefused;
    }

    public IModularRecipe getRecipeByRegistryName(String registryName) {
        if (registryName == null || registryName.isEmpty()) return null;
        for (List<IModularRecipe> list : recipesByGroup.values()) {
            for (IModularRecipe recipe : list) {
                if (registryName.equals(recipe.getRegistryName())) {
                    return recipe;
                }
            }
        }
        return null;
    }

    public void addRecipe(String group, IModularRecipe recipe) {
        List<IModularRecipe> list = recipesByGroup.computeIfAbsent(group, k -> new ArrayList<>());
        list.add(recipe);
        Collections.sort(list);
    }

    public void clearGroup(String group) {
        recipesByGroup.remove(group);
    }

    /**
     * Scan recipe JSON files to collect group names.
     * Uses the internal reader and its cache if available.
     */
    public static List<String> scanGroupNames(File configDir) {
        RecipeLoader instance = getInstance();
        File recipesDir = new File(configDir, "recipes");

        // The first read of a startup; loadAll continues the same warning round
        JsonKeyRenames.resetWarnings();

        if (instance.reader == null || !instance.reader.getPath()
            .equals(recipesDir)) {
            instance.reader = new MachineryJsonReader(recipesDir);
        }

        List<String> groups = new ArrayList<>();
        try {
            // Use existing cache if available, otherwise read
            List<JsonObject> materials = instance.reader.getData();
            if (materials == null) {
                materials = instance.reader.read();
            }

            for (JsonObject mat : materials) {
                String group = mat.has("group") ? RecipeKeyCheck.textOrNull(mat, "group")
                    : (mat.has("parent") ? null : "default");
                if (group != null && !groups.contains(group)) {
                    groups.add(group);
                }
            }
        } catch (Exception e) {
            Logger.warn("[scanGroupNames] Failed to scan group names via reader: {}", e.getMessage());
        }

        return groups;
    }
}
