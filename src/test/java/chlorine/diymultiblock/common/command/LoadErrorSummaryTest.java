package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// What the login notice and /dmb errors say, kept apart from chat and Forge.
// Decided 2026-12-09 (run/future_roadmap.md, post-release 10 E1-E3): a count, about five errors in
// chat, then where errors.txt is, relative to the game folder so a server never shows its own path.
class LoadErrorSummaryTest {

    private static final File GAME = new File("game").getAbsoluteFile();

    private static File file(String path) {
        return new File(GAME, path);
    }

    @Test
    @DisplayName("件数は全フォルダの合計で，エラーの無いフォルダは場所の一覧に出さない")
    void countsEveryFolderAndListsOnlyThoseWithErrors() {
        LoadErrorSummary summary = new LoadErrorSummary(GAME)
            .add(file("config/diymultiblock/structures/errors.txt"), Arrays.asList("s1", "s2"))
            .add(file("config/diymultiblock/structure_io/errors.txt"), Collections.<String>emptyList())
            .add(file("config/diymultiblock/recipes/errors.txt"), Collections.singletonList("r1"));

        assertEquals(3, summary.total());
        assertEquals(
            Arrays.asList(
                "config/diymultiblock/structures/errors.txt (2)",
                "config/diymultiblock/recipes/errors.txt (1)"),
            summary.files());
    }

    @Test
    @DisplayName("チャットには先頭の 5 件だけを，フォルダの順に出し，残りの件数を返す")
    void showsTheFirstFiveInFolderOrder() {
        LoadErrorSummary summary = new LoadErrorSummary(GAME)
            .add(file("config/diymultiblock/structures/errors.txt"), Arrays.asList("s1", "s2", "s3"))
            .add(file("config/diymultiblock/recipes/errors.txt"), Arrays.asList("r1", "r2", "r3", "r4"));

        assertEquals(Arrays.asList("s1", "s2", "s3", "r1", "r2"), summary.shown());
        assertEquals(2, summary.hidden());
    }

    @Test
    @DisplayName("5 件以下なら全部出し，残りは 0")
    void showsEverythingWhenThereAreFewErrors() {
        LoadErrorSummary summary = new LoadErrorSummary(GAME)
            .add(file("config/diymultiblock/recipes/errors.txt"), Arrays.asList("r1", "r2"));

        assertEquals(Arrays.asList("r1", "r2"), summary.shown());
        assertEquals(0, summary.hidden());
    }

    @Test
    @DisplayName("複数行のエラーは 1 行目だけ，長い行は切ってチャットに出す")
    void keepsEachChatLineShort() {
        String longLine = String.join("", Collections.nCopies(30, "abcdefghij"));
        LoadErrorSummary summary = new LoadErrorSummary(GAME)
            .add(file("config/diymultiblock/recipes/errors.txt"), Arrays.asList("first\nsecond", longLine));

        List<String> shown = summary.shown();
        assertEquals("first", shown.get(0));
        assertEquals(
            LoadErrorSummary.MAX_LINE,
            shown.get(1)
                .length());
        assertEquals(
            "...",
            shown.get(1)
                .substring(LoadErrorSummary.MAX_LINE - 3));
    }

    @Test
    @DisplayName("場所はゲームのフォルダからの相対パスで，区切りは / にする")
    void namesTheFileRelativeToTheGameFolder() {
        assertEquals(
            "config/diymultiblock/recipes/errors.txt",
            LoadErrorSummary.relativePath(GAME, file("config/diymultiblock/recipes/errors.txt")));
        assertEquals(
            "config/diymultiblock/recipes/errors.txt",
            LoadErrorSummary.relativePath(GAME, new File(GAME, "./config/../config/diymultiblock/recipes/errors.txt")));
    }

    @Test
    @DisplayName("ゲームのフォルダの外にある config は，絶対パスでなく末尾の 3 つだけを出す")
    void neverShowsAnAbsolutePath() {
        File outside = new File("elsewhere/shared/diymultiblock/recipes/errors.txt").getAbsoluteFile();

        assertEquals("diymultiblock/recipes/errors.txt", LoadErrorSummary.relativePath(GAME, outside));
    }
}
