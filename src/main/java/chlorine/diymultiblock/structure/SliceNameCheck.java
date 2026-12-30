package chlorine.diymultiblock.structure;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.IStructureLayer;
import chlorine.diymultiblock.api.structure.core.StructureSymbols;

/**
 * Finds {@code slice_count('name')} calls whose name no repeat goes by. Such a call reads 0 without a
 * word, so a misspelled name looks like a machine that never grows.
 */
public final class SliceNameCheck {

    private static final Pattern CALL = Pattern.compile("\\bslice_count\\(\\s*(['\"])([^'\"]*)\\1\\s*\\)");

    private SliceNameCheck() {}

    /** Names read by a recipe that no structure running its group repeats under, each with the key it stands in. */
    public static Map<String, String> unknownInRecipe(JsonObject recipe, String group,
        Collection<IStructureEntry> structures) {
        Map<String, String> read = namesRead(recipe);
        if (read.isEmpty()) return read;
        boolean anyMachine = false;
        for (IStructureEntry structure : structures) {
            if (!runs(structure, group) || !hasController(structure)) continue;
            anyMachine = true;
            read.keySet()
                .removeAll(repeatNames(structure));
        }
        if (!anyMachine) read.clear();
        return read;
    }

    /** Names a structure's own expressions read that it does not repeat under, each with the key it stands in. */
    public static Map<String, String> unknownInStructure(IStructureEntry structure) {
        Map<String, String> read = namesRead(structure.serialize());
        read.keySet()
            .removeAll(repeatNames(structure));
        return read;
    }

    private static Set<String> repeatNames(IStructureEntry structure) {
        Set<String> names = new HashSet<>();
        for (StructureSlices.Slice slice : StructureSlices.slices(structure.getLayers())) names.add(slice.name);
        return names;
    }

    /** Recipes are looked up by group without regard to case, and a structure without a group runs "default". */
    private static boolean runs(IStructureEntry structure, String group) {
        List<String> groups = structure.getRecipeGroup();
        if (groups == null || groups.isEmpty()) return "default".equalsIgnoreCase(group);
        for (String own : groups) {
            if (own.equalsIgnoreCase(group)) return true;
        }
        return false;
    }

    /** A side structure without one runs no recipes, whatever its group says. */
    private static boolean hasController(IStructureEntry structure) {
        for (IStructureLayer layer : structure.getLayers()) {
            for (String row : layer.getRows()) {
                if (row.indexOf(StructureSymbols.CONTROLLER) >= 0) return true;
            }
        }
        return false;
    }

    private static Map<String, String> namesRead(JsonObject json) {
        Map<String, String> found = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String key = entry.getKey();
            // Text for people, where a mention of slice_count is no call
            if (key.startsWith("_") || key.equals("name") || key.equals("displayName")) continue;
            collect(entry.getValue(), key, found);
        }
        return found;
    }

    private static void collect(JsonElement element, String at, Map<String, String> found) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject()
                .entrySet()) {
                if (entry.getKey()
                    .startsWith("_")
                    || entry.getKey()
                        .equals("description"))
                    continue;
                collect(entry.getValue(), at + "." + entry.getKey(), found);
            }
        } else if (element.isJsonArray()) {
            for (int i = 0; i < element.getAsJsonArray()
                .size(); i++) {
                collect(
                    element.getAsJsonArray()
                        .get(i),
                    at + "[" + i + "]",
                    found);
            }
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive()
            .isString()) {
                Matcher call = CALL.matcher(element.getAsString());
                while (call.find()) found.putIfAbsent(call.group(2), at);
            }
    }
}
