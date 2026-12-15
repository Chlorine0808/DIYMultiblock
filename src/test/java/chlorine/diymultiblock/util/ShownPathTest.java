package chlorine.diymultiblock.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// Forge hands the config folder over as an absolute path; showing it in chat would tell operators the
// server machine's user name and folder layout. Decided 2026-12-09 with the user: chat names a file from
// the game folder, and a file outside it by its name alone.
class ShownPathTest {

    private static final File GAME = new File("game").getAbsoluteFile();

    @Test
    @DisplayName("ゲームのフォルダの中は，そこからの相対パスを / でつないで出す")
    void namesAFileFromTheGameFolder() {
        assertEquals(
            "config/diymultiblock/recipes/captured/foo.json",
            ShownPath.relative(GAME, new File(GAME, "config/diymultiblock/recipes/captured/foo.json")));
    }

    @Test
    @DisplayName(". と .. は畳んでから比べる")
    void foldsDotsBeforeComparing() {
        assertEquals(
            "config/diymultiblock/recipes/errors.txt",
            ShownPath.relative(GAME, new File(GAME, "./config/../config/diymultiblock/recipes/errors.txt")));
    }

    @Test
    @DisplayName("ゲームのフォルダの外は名前だけを出す")
    void namesAFileOutsideTheGameFolderByItsNameAlone() {
        File outside = new File("elsewhere/shared/diymultiblock/recipes/errors.txt").getAbsoluteFile();

        assertEquals("errors.txt", ShownPath.relative(GAME, outside));
    }

    @Test
    @DisplayName("ログに出す名前は，Forge の準備前なら絶対パスを出さず名前だけにする")
    void aLogLineNeverShowsTheAbsolutePath() {
        File file = new File(GAME, "config/diymultiblock/recipes");

        assertEquals("recipes", ShownPath.forLog(file));
    }

    @Test
    @DisplayName("名前の頭が同じだけの隣のフォルダは外として扱う")
    void treatsASiblingWithTheSamePrefixAsOutside() {
        File sibling = new File(GAME.getPath() + "2", "config/foo.json");

        assertEquals("foo.json", ShownPath.relative(GAME, sibling));
    }

    // A launcher may keep the config folder away from the game folder. Naming such a file by its name alone
    // made the three errors.txt files read alike, so it is named from the config folder instead.
    // Decided 2026-12-16 (run/prompt_night_t1_paths, E8).
    private static final File CONFIG = new File("elsewhere/pack/config/diymultiblock").getAbsoluteFile();

    @Test
    @DisplayName("config がゲームのフォルダの外にあるときは，config フォルダからの相対パスを出す")
    void namesAFileInAConfigFolderOutsideTheGameFolderFromConfig() {
        assertEquals(
            "config/diymultiblock/recipes/errors.txt",
            ShownPath.relative(GAME, CONFIG, new File(CONFIG, "recipes/errors.txt")));
    }

    @Test
    @DisplayName("config がゲームのフォルダの中にあるときは，今まで通りゲームのフォルダからの相対パスを出す")
    void keepsTheGameFolderPathWhenConfigIsInsideIt() {
        File inside = new File(GAME, "config/diymultiblock");

        assertEquals(
            "config/diymultiblock/recipes/errors.txt",
            ShownPath.relative(GAME, inside, new File(inside, "recipes/errors.txt")));
    }

    @Test
    @DisplayName("どちらの外でもあるファイルは名前だけを出す")
    void aFileOutsideBothIsNamedByItsNameAlone() {
        File other = new File("somewhere/else/errors.txt").getAbsoluteFile();

        assertEquals("errors.txt", ShownPath.relative(GAME, CONFIG, other));
        assertEquals("errors.txt", ShownPath.relative(GAME, null, other));
    }

    // The message of NoSuchFileException and AccessDeniedException is the file's absolute path, and
    // /dmb errors would print it. Decided 2026-12-16 (run/prompt_night_t1_paths, P5): chat gets the class
    // name and the shortened file name; the log keeps the full text.
    @Test
    @DisplayName("I/O の失敗は，絶対パスを含む本文を捨てて，クラス名と縮めたファイル名にする")
    void anIoFailureShowsItsClassAndTheShortNameNotItsMessage() {
        File file = new File(GAME, "config/diymultiblock/structure_io/a.json");
        Exception failure = new java.nio.file.NoSuchFileException(file.getPath());

        String note = ShownPath.ioNote(failure, "config/diymultiblock/structure_io/a.json");

        assertEquals("NoSuchFileException (config/diymultiblock/structure_io/a.json)", note);
        assertFalse(note.contains(GAME.getPath()));
    }

    @Test
    @DisplayName("原因の鎖に I/O の失敗があれば同じ扱いにする（Gson は包んで投げる）")
    void anIoFailureInTheCauseChainCounts() {
        Exception wrapped = new RuntimeException(new java.io.IOException(GAME.getPath()));

        assertEquals("IOException (a.json)", ShownPath.ioNote(wrapped, "a.json"));
    }

    @Test
    @DisplayName("I/O でない失敗は null を返し，呼び手が本文をそのまま使う")
    void aNonIoFailureIsLeftToTheCaller() {
        assertNull(ShownPath.ioNote(new IllegalStateException("bad key"), "a.json"));
    }

    // Gson wraps a syntax error in JsonSyntaxException around a MalformedJsonException or EOFException, both
    // IOExceptions; they say line and column and no path, so chat keeps them. Review fix 2026-12-16.
    @Test
    @DisplayName("JSON の構文エラーは I/O 扱いにせず，行と列の入った本文を残す")
    void aJsonSyntaxErrorIsNotAnIoFailure() {
        Exception malformed = parseFailure("{\"a\" 1}");
        Exception truncated = parseFailure("{\"a\": [1, 2");

        assertNull(ShownPath.ioNote(malformed, "a.json"));
        assertNull(ShownPath.ioNote(truncated, "a.json"));
    }

    private static Exception parseFailure(String json) {
        try {
            new com.google.gson.JsonParser().parse(json);
        } catch (RuntimeException e) {
            return e;
        }
        throw new AssertionError("expected a syntax error");
    }

    @Test
    @DisplayName("読み込み中の I/O 失敗を Gson が JsonIOException に包んでも I/O 扱いにする")
    void aReadFailureWrappedByGsonIsStillIo() {
        Exception wrapped = new com.google.gson.JsonIOException(new java.io.IOException(GAME.getPath()));

        assertEquals("IOException (a.json)", ShownPath.ioNote(wrapped, "a.json"));
    }
}
