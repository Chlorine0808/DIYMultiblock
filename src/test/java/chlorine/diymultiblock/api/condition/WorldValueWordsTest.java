package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.text.LangText;

/**
 * NR-13: a condition that compares one world value with a number reads as words in NEI and in
 * the machine's GUI ("夜" rather than {@code is_night == 1}). Anything else keeps the expression,
 * and {@code toString()} keeps it too, since NeiTierPreview reads the expression from there.
 */
class WorldValueWordsTest {

    /** Lists the keys a text asks for, in place of their translation. */
    private static final class KeyRecorder implements LangText.Translator {

        final List<String> keys = new ArrayList<>();

        @Override
        public String translate(String key, Object... args) {
            keys.add(key);
            return "<" + key + ">";
        }

        @Override
        public String itemName(String id, int meta) {
            return id;
        }
    }

    private static String words(String expression) {
        return ExpressionParser.parseCondition(expression)
            .describe()
            .resolve(new KeyRecorder());
    }

    @Test
    void aTrueOrFalseWorldValueIsNamed() {
        assertEquals("<diymultiblock.condition.world.is_night>", words("is_night == 1"));
        assertEquals("<diymultiblock.condition.world.is_night>", words("is_night != 0"));
        assertEquals("<diymultiblock.condition.world.is_raining.not>", words("is_raining == 0"));
        assertEquals("<diymultiblock.condition.world.is_raining.not>", words("is_raining != 1"));
    }

    @Test
    void theNumberMayStandOnTheLeft() {
        assertEquals("<diymultiblock.condition.world.is_day>", words("1 == is_day"));
        assertEquals("<diymultiblock.condition.world.time> > 13000", words("13000 < time"));
        assertEquals("<diymultiblock.condition.world.light> <= 7", words("7 >= light"));
    }

    @Test
    void aNumberWorldValueIsNamedAndTheComparisonKept() {
        assertEquals("<diymultiblock.condition.world.time> > 13000", words("time > 13000"));
        assertEquals("<diymultiblock.condition.world.moon_phase> == 0", words("moon == 0"));
        assertEquals("<diymultiblock.condition.world.temp> < 0.5", words("temp < 0.5"));
    }

    @Test
    void eachPartJoinedByAndOrOrIsWordedOnItsOwn() {
        assertEquals(
            "(<diymultiblock.condition.world.is_night>) <diymultiblock.condition.and> (<diymultiblock.condition.world.can_see_sky>)",
            words("is_night == 1 && can_see_sky == 1"));
        assertEquals(
            "(<diymultiblock.condition.world.is_day>) <diymultiblock.condition.or> (tier >= 2)",
            words("is_day == 1 || tier >= 2"));
    }

    @Test
    void anythingElseKeepsTheExpression() {
        // A true-or-false value against another number, or compared by size, has no plain wording
        assertEquals("is_night == 2", words("is_night == 2"));
        assertEquals("is_night > 0", words("is_night > 0"));
        // Two values, a function, and what the machine reads stay as written
        assertEquals("time > day", words("time > day"));
        assertEquals("abs(time) > 3", words("abs(time) > 3"));
        assertEquals("tier >= 2", words("tier >= 2"));
        assertEquals("redstone_signal > 0", words("redstone_signal > 0"));
    }

    @Test
    void theExpressionStaysInToString() {
        assertEquals(
            "is_night == 1",
            ExpressionParser.parseCondition("is_night == 1")
                .toString());
    }

    @Test
    void everyNamedWorldValueHasItsWordsInBothLanguages() throws IOException {
        List<String> asked = new ArrayList<>();
        for (String name : WorldValueWords.trueOrFalseNames()) {
            asked.addAll(keysOf(name + " == 1"));
            asked.addAll(keysOf(name + " == 0"));
        }
        for (String name : WorldValueWords.numberNames()) asked.addAll(keysOf(name + " > 1"));
        assertTrue(asked.size() > 20, "too few keys: " + asked);

        List<String> missing = new ArrayList<>();
        for (String language : new String[] { "en_US", "ja_JP" }) {
            Map<String, String> lang = load(language);
            for (String key : asked) {
                String value = lang.get(key);
                if (value == null || value.isEmpty()) missing.add(language + ": " + key);
            }
        }
        assertTrue(missing.isEmpty(), "missing words: " + missing);
    }

    private static List<String> keysOf(String expression) {
        KeyRecorder recorder = new KeyRecorder();
        ExpressionParser.parseCondition(expression)
            .describe()
            .resolve(recorder);
        assertEquals(1, recorder.keys.size(), expression + " named nothing");
        return recorder.keys;
    }

    private static Map<String, String> load(String language) throws IOException {
        Map<String, String> entries = new HashMap<>();
        for (String line : Files.readAllLines(
            Paths.get("src/main/resources/assets/diymultiblock/lang/" + language + ".lang"),
            StandardCharsets.UTF_8)) {
            int at = line.indexOf('=');
            if (at > 0 && !line.startsWith("#")) entries.put(line.substring(0, at), line.substring(at + 1));
        }
        return entries;
    }
}
