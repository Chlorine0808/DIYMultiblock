package chlorine.diymultiblock.client.nei;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;

/**
 * The icon and name NEI shows for a dimension (N2), in the shape of OmoshiroiKamo's
 * NEIdimensions.json. Built in for the vanilla three; a pack only writes the file to change them.
 */
public final class NeiDimensionIcons {

    public static final String FILE_NAME = "NEIdimensions.json";

    /** Stands for a dimension with no icon of its own. A map would read as a biome beside a name alone. */
    public static final String UNKNOWN = "minecraft:ender_eye";

    private final Map<Integer, String> icons = new HashMap<>();
    private final Map<Integer, String> names = new HashMap<>();

    private NeiDimensionIcons() {}

    public static NeiDimensionIcons builtIn() {
        NeiDimensionIcons icons = new NeiDimensionIcons();
        icons.put(0, "Overworld", "minecraft:grass:0");
        icons.put(-1, "Nether", "minecraft:netherrack:0");
        icons.put(1, "The End", "minecraft:end_stone:0");
        return icons;
    }

    /** The built-in icons with the file's entries on top; the built-in ones alone when it will not parse. */
    public static NeiDimensionIcons parse(String json) {
        NeiDimensionIcons icons = builtIn();
        try {
            JsonObject root = new JsonParser().parse(json)
                .getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("dimensions")) {
                JsonObject dim = element.getAsJsonObject();
                int id = dim.get("id")
                    .getAsInt();
                String name = dim.has("name") ? dim.get("name")
                    .getAsString() : null;
                String item = dim.has("catalystItem") ? dim.get("catalystItem")
                    .getAsString() : null;
                int meta = dim.has("catalystMeta") ? dim.get("catalystMeta")
                    .getAsInt() : 0;
                icons.put(id, name, item == null ? null : withMeta(item, meta));
            }
        } catch (RuntimeException e) {
            Logger.warn("Could not read {}: {}", FILE_NAME, e.getMessage());
            return builtIn();
        }
        return icons;
    }

    public static NeiDimensionIcons load(File configDir) {
        File file = new File(configDir, FILE_NAME);
        if (!file.isFile()) return builtIn();
        try {
            return parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        } catch (IOException e) {
            Logger.warn("Could not read {}: {}", ShownPath.forLog(file), e.getMessage());
            return builtIn();
        }
    }

    /** {@code modid:name:meta}, or null for a dimension with no icon (drawn as {@link #UNKNOWN}). */
    public String icon(int dimension) {
        return icons.get(dimension);
    }

    public String name(int dimension) {
        return name(dimension, null);
    }

    /** The file's own name for a dimension, else null. */
    public String fileName(int dimension) {
        return names.get(dimension);
    }

    /** The file's name, else {@code fallback}'s (Forge's name for the dimension), else "Dim N". */
    public String name(int dimension, IntFunction<String> fallback) {
        String name = names.get(dimension);
        if (name == null && fallback != null) name = fallback.apply(dimension);
        return name != null ? name : "Dim " + dimension;
    }

    private void put(int id, String name, String icon) {
        if (name != null) names.put(id, name);
        if (icon != null) icons.put(id, icon);
    }

    /** A numeric third part of the name is the meta, as in OmoshiroiKamo; otherwise catalystMeta. */
    private static String withMeta(String item, int meta) {
        String[] parts = item.split(":");
        if (parts.length >= 3 && parts[2].matches("-?\\d+")) return item;
        return item + ":" + meta;
    }
}
