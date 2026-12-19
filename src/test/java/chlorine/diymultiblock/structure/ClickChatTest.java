package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

/**
 * SH2 (2026-12-16): one Shift + right-click printed the same "Missing block" line for every cell and every phase of
 * the build, the whole set three times over. Within one click each line is now said once, and StructureLib's per-cell
 * missing lines give way to the blueprint's own list.
 */
class ClickChatTest {

    private static Consumer<String> filter(List<String> out) {
        return ClickChat.filter(out::add, Function.identity(), m -> m.startsWith("missing"));
    }

    @Test
    void aLineIsSaidOncePerClick() {
        List<String> said = new ArrayList<>();
        ClickChat.during(() -> {
            Consumer<String> chat = filter(said);
            chat.accept("too far");
            chat.accept("too far");
            filter(said).accept("too far");
            return 0;
        });
        assertEquals(Arrays.asList("too far"), said);
    }

    @Test
    void theNextClickMaySayItAgain() {
        List<String> said = new ArrayList<>();
        ClickChat.during(() -> {
            filter(said).accept("too far");
            return 0;
        });
        ClickChat.during(() -> {
            filter(said).accept("too far");
            return 0;
        });
        assertEquals(Arrays.asList("too far", "too far"), said);
    }

    @Test
    void droppedLinesAreNotSaidDuringAClick() {
        List<String> said = new ArrayList<>();
        ClickChat.during(() -> {
            filter(said).accept("missing glass");
            return 0;
        });
        assertEquals(Arrays.asList(), said);
    }

    @Test
    void outsideAClickEverythingPasses() {
        List<String> said = new ArrayList<>();
        Consumer<String> chat = filter(said);
        chat.accept("missing glass");
        chat.accept("missing glass");
        assertEquals(Arrays.asList("missing glass", "missing glass"), said);
    }

    @Test
    void aNestedClickSharesTheOuterOne() {
        List<String> said = new ArrayList<>();
        ClickChat.during(() -> {
            filter(said).accept("too far");
            ClickChat.during(() -> {
                filter(said).accept("too far");
                return 0;
            });
            filter(said).accept("too far");
            return 0;
        });
        assertEquals(Arrays.asList("too far"), said);
    }
}
