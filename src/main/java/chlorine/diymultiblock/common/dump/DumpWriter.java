package chlorine.diymultiblock.common.dump;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

/** Writes one dump file as pretty UTF-8 JSON, creating the folder as needed. */
public final class DumpWriter {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private DumpWriter() {}

    public static void write(File dir, String fileName, JsonObject json) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("cannot create " + dir);
        }
        Files.write(
            new File(dir, fileName).toPath(),
            GSON.toJson(json)
                .getBytes(StandardCharsets.UTF_8));
    }
}
