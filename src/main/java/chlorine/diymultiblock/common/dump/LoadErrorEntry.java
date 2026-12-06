package chlorine.diymultiblock.common.dump;

import java.io.File;
import java.nio.file.Path;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.structure.StructureException;

/** One load error with where it is, as an entry of dump/load_errors.json. Null fields are unknown. */
public final class LoadErrorEntry {

    public static final String KIND_STRUCTURE = "structure";
    public static final String KIND_RECIPE = "recipe";
    public static final String KIND_PATTERN = "pattern";

    /** Relative to the config root, forward slashes. */
    public final String file;
    public final String kind;
    /** A structure or pattern name or registryName (String), or a recipe's index in its file (Integer). */
    public final Object object;
    /** A JSON key path inside the object, such as "inputs[0].item". */
    public final String key;
    public final String message;

    public LoadErrorEntry(String file, String kind, Object object, String key, String message) {
        this.file = file;
        this.kind = kind;
        this.object = object;
        this.key = key;
        this.message = message;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("file", file);
        json.addProperty("kind", kind);
        if (object instanceof Number) json.addProperty("object", (Number) object);
        else if (object != null) json.addProperty("object", object.toString());
        if (key != null) json.addProperty("key", key);
        json.addProperty("message", message);
        return json;
    }

    /** {@code file} under {@code base}, with forward slashes whatever the platform. */
    public static String relativePath(Path base, Path file) {
        return base.relativize(file)
            .toString()
            .replace(File.separatorChar, '/');
    }

    /**
     * The entry for an exception a structure or pattern loader collected, or null when it names no file.
     *
     * @param folder the config folder the file sits in, used when the exception only knows a bare file name
     */
    public static LoadErrorEntry fromStructureException(String kind, String folder, StructureException e) {
        String file = e.getLocationFile();
        if (file == null && e.getFileName() != null
            && !e.getFileName()
                .startsWith("custom:")
            && e.getFileName()
                .endsWith(".json")) {
            file = folder + "/" + e.getFileName();
        }
        if (file == null) return null;
        String object = e.getLocationObject();
        String message = e.getMessage();
        if (object != null && message != null && message.startsWith("[" + object + "] ")) {
            message = message.substring(object.length() + 3);
        }
        return new LoadErrorEntry(file, kind, object, e.getLocationKey(), message);
    }
}
