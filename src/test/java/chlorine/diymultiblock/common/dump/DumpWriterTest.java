package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

class DumpWriterTest {

    @TempDir
    File tmp;

    @Test
    void createsTheFolderAndKeepsNonAsciiNames() throws Exception {
        File dir = new File(tmp, "config/dump");
        JsonObject row = new JsonObject();
        row.addProperty("name", "鉄インゴット <x>");
        DumpWriter.write(dir, "a.json", DumpFormat.file("t", java.util.Collections.singletonList(row)));
        String text = new String(Files.readAllBytes(new File(dir, "a.json").toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("鉄インゴット <x>"));
    }
}
