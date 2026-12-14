package chlorine.diymultiblock.common.dump;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.TreeSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** The pure parts of the registry dump: file shape, meta collapsing and oredict entry text. */
public final class DumpFormat {

    /** Marks "any meta" in an oredict entry; Forge's wildcard value is 32767. */
    public static final int WILDCARD_META = 32767;

    private DumpFormat() {}

    public static String timestamp(Date when) {
        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(when);
    }

    /** {"generated": ..., "entries": [...]}. */
    public static JsonObject file(String generated, List<JsonObject> entries) {
        JsonObject root = new JsonObject();
        root.addProperty("generated", generated);
        JsonArray array = new JsonArray();
        for (JsonObject entry : entries) {
            array.add(entry);
        }
        root.add("entries", array);
        return root;
    }

    /** Sorted and de-duplicated; an empty input collapses to {0}, the meta a plain item has. */
    public static List<Integer> collapseMetas(List<Integer> metas) {
        TreeSet<Integer> sorted = new TreeSet<>(metas);
        if (sorted.isEmpty()) sorted.add(0);
        return new ArrayList<>(sorted);
    }

    /** "modid:name:meta", with {@code *} for the wildcard meta. */
    public static String oreEntry(String registryName, int meta) {
        return registryName + ":" + (meta == WILDCARD_META ? "*" : String.valueOf(meta));
    }

    /** The part of a registry name before the first colon; "minecraft" when there is none. */
    public static String modOf(String registryName) {
        int colon = registryName.indexOf(':');
        return colon < 0 ? "minecraft" : registryName.substring(0, colon);
    }

    public static JsonArray intArray(List<Integer> values) {
        JsonArray array = new JsonArray();
        for (Integer value : values) {
            array.add(new com.google.gson.JsonPrimitive(value));
        }
        return array;
    }

    public static JsonArray stringArray(List<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(new com.google.gson.JsonPrimitive(value));
        }
        return array;
    }

    public static JsonObject itemRow(String id, int meta, String displayName, String mod) {
        JsonObject row = new JsonObject();
        row.addProperty("id", id);
        row.addProperty("meta", meta);
        row.addProperty("name", displayName);
        row.addProperty("mod", mod);
        return row;
    }

    public static JsonObject blockRow(String id, List<Integer> metas, String displayName, String mod) {
        JsonObject row = new JsonObject();
        row.addProperty("id", id);
        row.add("metas", intArray(collapseMetas(metas)));
        row.addProperty("name", displayName);
        row.addProperty("mod", mod);
        return row;
    }

    public static JsonObject oreRow(String name, List<String> entries) {
        JsonObject row = new JsonObject();
        row.addProperty("name", name);
        List<String> sorted = new ArrayList<>(entries);
        Collections.sort(sorted);
        row.add("entries", stringArray(sorted));
        return row;
    }
}
