package chlorine.diymultiblock.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
