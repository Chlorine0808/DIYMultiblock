package chlorine.diymultiblock.common.command;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.Reference;

/** The file {@code /dmb nbt hand save} writes into config/diymultiblock/nbt/. */
final class HeldNbtFile {

    static final String DIR_NAME = "nbt";

    private HeldNbtFile() {}

    /** The registry name, and the meta when not 0, with anything unsafe in a file name as {@code _}. */
    static String baseName(String registryName, int meta) {
        String base = registryName.replaceAll("[^A-Za-z0-9_-]", "_");
        return meta != 0 ? base + "_" + meta : base;
    }

    /** The first {@code <base>_<n>.json} from 1 up that is not there yet. */
    static File nextFree(File dir, String base) {
        for (int n = 1;; n++) {
            File file = new File(dir, base + "_" + n + ".json");
            if (!file.exists()) return file;
        }
    }

    static JsonObject content(String registryName, int meta, int count, String snbt) {
        JsonObject json = new JsonObject();
        json.addProperty("item", registryName + ":" + meta);
        json.addProperty("count", count);
        json.addProperty("nbt", snbt);
        return json;
    }

    /** Relative to the game folder, so a server never shows its absolute path. */
    static String shownPath(String fileName) {
        return "config/" + Reference.MOD_ID + "/" + DIR_NAME + "/" + fileName;
    }

    /** @return the file written */
    static File write(File configDir, String registryName, int meta, int count, String snbt) throws IOException {
        File dir = new File(configDir, DIR_NAME);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir.getName());
        File file = nextFree(dir, baseName(registryName, meta));
        try (Writer out = new OutputStreamWriter(Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8)) {
            new GsonBuilder().disableHtmlEscaping()
                .setPrettyPrinting()
                .create()
                .toJson(content(registryName, meta, count, snbt), out);
        }
        return file;
    }
}
