package chlorine.diymultiblock.common.lang;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * The pack author's lang files in config/diymultiblock/lang/ (L2) lie over the mod's own.
 * Their current-language file wins outright; their en_US file only fills keys nobody
 * translated, so a pack that writes English alone does not push the mod's Japanese aside.
 */
class PackLangTest {

    private static Map<String, String> entries(String... pairs) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return map;
    }

    private static Map<String, Map<String, String>> files(Object... langAndEntries) {
        Map<String, Map<String, String>> map = new HashMap<>();
        for (int i = 0; i < langAndEntries.length; i += 2) {
            @SuppressWarnings("unchecked")
            Map<String, String> e = (Map<String, String>) langAndEntries[i + 1];
            map.put((String) langAndEntries[i], e);
        }
        return map;
    }

    @Test
    void linesAreKeyEqualsValueAndCommentsAreSkipped() {
        assertEquals(
            entries("a", "x=y", "b", ""),
            PackLang.parse(Arrays.asList("# note", "", "a=x=y", "b=", "no equals sign")));
    }

    @Test
    void theCurrentLanguageWinsOverWhatIsAlreadyTranslated() {
        Set<String> translated = new HashSet<>(Collections.singletonList("gui.status.idle"));
        Map<String, String> out = PackLang
            .overlay(files("ja_JP", entries("gui.status.idle", "待機")), "ja_JP", translated::contains);
        assertEquals(entries("gui.status.idle", "待機"), out);
    }

    @Test
    void englishOnlyFillsKeysNobodyTranslated() {
        Set<String> translated = new HashSet<>(Collections.singletonList("gui.status.idle"));
        Map<String, String> out = PackLang.overlay(
            files("en_US", entries("gui.status.idle", "Waiting", "mypack.rain", "Needs rain")),
            "ja_JP",
            translated::contains);
        assertEquals(entries("mypack.rain", "Needs rain"), out);
    }

    @Test
    void theCurrentLanguageBeatsEnglishForTheSameKey() {
        Map<String, String> out = PackLang.overlay(
            files("en_US", entries("mypack.rain", "Needs rain"), "ja_JP", entries("mypack.rain", "雨が要る")),
            "ja_JP",
            key -> false);
        assertEquals(entries("mypack.rain", "雨が要る"), out);
    }

    @Test
    void anEnglishClientTakesTheEnglishFileOutright() {
        Map<String, String> out = PackLang
            .overlay(files("en_US", entries("gui.status.idle", "Waiting")), "en_US", key -> true);
        assertEquals(entries("gui.status.idle", "Waiting"), out);
    }

    @Test
    void fileNamesMatchTheLanguageWhateverTheirCase() {
        Map<String, String> out = PackLang
            .overlay(files("ja_jp", entries("k", "v"), "EN_us", entries("e", "w")), "ja_JP", key -> false);
        assertEquals(entries("k", "v", "e", "w"), out);
    }

    @Test
    void noFilesMeansNothingToLayOver() {
        assertFalse(
            PackLang.overlay(Collections.emptyMap(), "ja_JP", key -> false)
                .size() > 0);
    }
}
