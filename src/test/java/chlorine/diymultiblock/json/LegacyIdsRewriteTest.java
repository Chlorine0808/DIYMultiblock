package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A config file with ids from before the rename is rewritten in place (run/ingame_check_release.md A4:
 * reading alone warned on every load). Only the ids change; the layout and any other bytes stay, and the
 * original is kept beside it.
 */
class LegacyIdsRewriteTest {

    @TempDir
    Path dir;

    private final List<String> messages = new ArrayList<>();

    @BeforeEach
    void capture() {
        LegacyIds.resetWarnings();
        LegacyIds.sink = messages::add;
    }

    @AfterEach
    void restore() {
        LegacyIds.resetWarnings();
    }

    @Test
    void oldIdsAreRewrittenAndTheOriginalKept() throws IOException {
        String original = "{\n  // casing\n  \"C\": \"okmodular:modular_machine_casing:*\",\n  \"name\": \"焼き窯\"\n}\n";
        File file = write("old.json", original.getBytes(StandardCharsets.UTF_8));

        assertTrue(LegacyIds.rewriteFile(file));

        assertEquals(
            "{\n  // casing\n  \"C\": \"diymultiblock:casing_plain:*\",\n  \"name\": \"焼き窯\"\n}\n",
            new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        assertEquals(
            original,
            new String(Files.readAllBytes(dir.resolve("old.json.pre-rename")), StandardCharsets.UTF_8));
        assertEquals(1, messages.size(), "one message naming the file: " + messages);
        assertTrue(
            messages.get(0)
                .contains("old.json"));
    }

    @Test
    void bytesThatAreNotUtf8SurviveTheRewrite() throws IOException {
        byte[] sjis = "\"name\": \"焦\"".getBytes("MS932");
        byte[] head = "{\"C\": \"okmodular:wrench\", ".getBytes(StandardCharsets.US_ASCII);
        byte[] all = new byte[head.length + sjis.length + 1];
        System.arraycopy(head, 0, all, 0, head.length);
        System.arraycopy(sjis, 0, all, head.length, sjis.length);
        all[all.length - 1] = '}';
        File file = write("sjis.json", all);

        LegacyIds.rewriteFile(file);

        byte[] newHead = "{\"C\": \"diymultiblock:wrench\", ".getBytes(StandardCharsets.US_ASCII);
        byte[] got = Files.readAllBytes(file.toPath());
        byte[] tail = new byte[got.length - newHead.length];
        System.arraycopy(got, newHead.length, tail, 0, tail.length);
        byte[] wantTail = new byte[sjis.length + 1];
        System.arraycopy(sjis, 0, wantTail, 0, sjis.length);
        wantTail[sjis.length] = '}';
        assertArrayEquals(wantTail, tail);
    }

    @Test
    void aFileWithoutOldIdsIsLeftAlone() throws IOException {
        File file = write("new.json", "{\"C\": \"diymultiblock:casing_plain:0\"}".getBytes(StandardCharsets.UTF_8));
        long before = file.lastModified();

        assertFalse(LegacyIds.rewriteFile(file));

        assertEquals(before, file.lastModified());
        assertFalse(Files.exists(dir.resolve("new.json.pre-rename")));
        assertEquals(List.of(), messages);
    }

    @Test
    void anEarlierBackupIsNotOverwritten() throws IOException {
        File file = write("old.json", "\"okmodular:wrench\"".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("old.json.pre-rename"), "first".getBytes(StandardCharsets.UTF_8));

        LegacyIds.rewriteFile(file);

        assertEquals(
            "first",
            new String(Files.readAllBytes(dir.resolve("old.json.pre-rename")), StandardCharsets.UTF_8));
    }

    /** run/ingame_check_release.html K-A2: the next start and /dmb reload must find nothing left to do. */
    @Test
    void aSecondLoadChangesNothingAndSaysNothing() throws IOException {
        File file = write("old.json", "{\"C\": \"okmodular:wrench\"}".getBytes(StandardCharsets.UTF_8));
        LegacyIds.rewriteFile(file);
        byte[] rewritten = Files.readAllBytes(file.toPath());
        byte[] backup = Files.readAllBytes(dir.resolve("old.json.pre-rename"));
        messages.clear();
        LegacyIds.resetWarnings();

        assertFalse(LegacyIds.rewriteFile(file));

        assertArrayEquals(rewritten, Files.readAllBytes(file.toPath()));
        assertArrayEquals(backup, Files.readAllBytes(dir.resolve("old.json.pre-rename")));
        try (java.util.stream.Stream<Path> files = Files.list(dir)) {
            assertEquals(2, files.count(), "no second backup");
        }
        assertEquals(List.of(), messages);
    }

    private File write(String name, byte[] bytes) throws IOException {
        Path path = dir.resolve(name);
        Files.write(path, bytes);
        return path.toFile();
    }
}
