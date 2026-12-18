package chlorine.diymultiblock.common.recipe;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.recipe.parser.JsonKeyRenames;
import chlorine.diymultiblock.common.dump.LoadErrorEntry;
import chlorine.diymultiblock.json.AbstractJsonReader;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * Reader for Modular Machinery recipes.
 */
public class MachineryJsonReader extends AbstractJsonReader<List<JsonObject>> {

    /** Key under which each recipe carries the name of the file it came from. */
    public static final String SOURCE_FILE_KEY = "_sourceFile";

    /** Key under which each recipe carries its file's path below the recipes folder, with forward slashes. */
    public static final String SOURCE_PATH_KEY = "_sourcePath";

    /** Key under which each recipe carries its position in its file's recipes array. */
    public static final String SOURCE_INDEX_KEY = "_sourceIndex";

    public MachineryJsonReader(File path) {
        super(path);
    }

    @Override
    public List<JsonObject> read() throws IOException {
        List<JsonObject> materials = new ArrayList<>();
        Logger.info("[MachineryJsonReader] Starting scan at: " + ShownPath.forLog(path));
        if (path.isDirectory()) {
            List<File> files = listJsonFiles(path);
            Logger.info("[MachineryJsonReader] Found " + files.size() + " JSON files");
            for (File file : files) {
                materials.addAll(readFile(file));
            }
        } else if (path.exists()) {
            materials.addAll(readFile(path));
        }
        Logger.info("[MachineryJsonReader] Total materials read: " + materials.size());
        this.cache = materials;
        return materials;
    }

    @Override
    protected List<JsonObject> readFile(JsonElement root, File file) {
        List<JsonObject> list = new ArrayList<>();
        Logger.debug("[MachineryJsonReader] Reading file: " + file.getName());

        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("recipes") && obj.get("recipes")
                .isJsonArray()) {
                // Header format: { "group": "...", "recipes": [...] }
                JsonKeyRenames.upgrade(obj, JsonKeyRenames.Scope.RECIPE);
                String group = RecipeKeyCheck.textOrNull(obj, "group");
                if (obj.has("group") && group == null) {
                    String message = String.format(
                        "Failed to read 'group' of %s: it must be a string, not %s. The file is read as if it had no group.",
                        file.getName(),
                        RecipeKeyCheck.describe(obj.get("group")));
                    Logger.error(message);
                    RecipeLoader.getInstance()
                        .recordError(message, RecipeKeyCheck.entry(pathBelowRoot(file), null, "group", message));
                }

                JsonArray recipesArr = obj.getAsJsonArray("recipes");
                Logger.debug(
                    "[MachineryJsonReader] Found nested recipes array with " + recipesArr.size()
                        + " entries in "
                        + file.getName());

                for (int i = 0; i < recipesArr.size(); i++) {
                    JsonObject m = parseEntry(recipesArr.get(i), file, i);
                    if (m != null) {
                        // A recipe's own group wins; a header without one leaves the recipe to "default".
                        // addProperty with null would stamp a JSON null that later reads fail on.
                        if (group != null && !m.has("group")) {
                            m.addProperty("group", group);
                        }
                        list.add(m);
                    }
                }
            } else {
                JsonObject m = parseEntry(obj, file, 0);
                if (m != null) {
                    list.add(m);
                }
            }
        } else if (root.isJsonArray()) {
            JsonArray arr = root.getAsJsonArray();
            Logger.debug(
                "[MachineryJsonReader] Found top-level recipes array with " + arr.size()
                    + " entries in "
                    + file.getName());
            for (int i = 0; i < arr.size(); i++) {
                JsonObject m = parseEntry(arr.get(i), file, i);
                if (m != null) {
                    list.add(m);
                }
            }
        }

        if (list.size() > 0) {
            Logger
                .debug("[MachineryJsonReader] Successfully loaded " + list.size() + " recipes from " + file.getName());
        }
        return list;
    }

    private JsonObject parseEntry(JsonElement e, File source, int index) {
        if (!e.isJsonObject()) return null;
        JsonObject m = e.getAsJsonObject();
        // MachineryRecipeLoader receives every file's recipes flattened into one
        // list, so the origin has to travel with the recipe or its parse errors
        // cannot name a file.
        m.addProperty(SOURCE_FILE_KEY, source.getName());
        // The editor's error list needs the folder and the position too.
        m.addProperty(SOURCE_PATH_KEY, pathBelowRoot(source));
        m.addProperty(SOURCE_INDEX_KEY, index);
        // Upgrade here too so readers of the cached list (scanGroupNames) see the new keys.
        JsonKeyRenames.upgrade(m, JsonKeyRenames.Scope.RECIPE);
        return m;
    }

    private String pathBelowRoot(File source) {
        return path.isDirectory() ? LoadErrorEntry.relativePath(path.toPath(), source.toPath()) : source.getName();
    }
}
