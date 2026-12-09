package chlorine.diymultiblock.api.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * Condition text crosses the network as a lang key and its arguments, and the client puts
 * it into words. These pin the two halves: what a text resolves to against a translator,
 * and that the wire form comes back as the same text.
 */
class LangTextTest {

    /** A translator with a fixed table: an unknown key comes back as itself, as StatCollector does. */
    private static LangText.Translator table(String... pairs) {
        Map<String, String> entries = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) entries.put(pairs[i], pairs[i + 1]);
        return new LangText.Translator() {

            @Override
            public String translate(String key, Object... args) {
                String format = entries.get(key);
                return format == null ? key : String.format(format, args);
            }

            @Override
            public String itemName(String id, int meta) {
                return "<" + id + "@" + meta + ">";
            }
        };
    }

    @Test
    void aKeyIsTranslatedWithItsArguments() {
        LangText text = LangText.key("cond.block", "x", 3);
        assertEquals("Requires x (3)", text.resolve(table("cond.block", "Requires %s (%s)")));
    }

    @Test
    void aNestedTextIsTranslatedBeforeItFillsTheFormat() {
        LangText text = LangText.key("status.paused", LangText.key("weather.RAIN"));
        assertEquals("Paused: Rain", text.resolve(table("status.paused", "Paused: %s", "weather.RAIN", "Rain")));
    }

    @Test
    void anItemArgumentIsNamedByTheTranslator() {
        LangText text = LangText.key("cond.block", LangText.item("minecraft:stone", 1));
        assertEquals("Requires <minecraft:stone@1>", text.resolve(table("cond.block", "Requires %s")));
    }

    @Test
    void partsAreJoinedInOrderAndPlainStringsStayAsWritten() {
        LangText text = LangText.concat("(", LangText.key("a"), ") ", LangText.key("and"), " (b)");
        assertEquals("(A) und (b)", text.resolve(table("a", "A", "and", "und")));
    }

    @Test
    void anAuthorDescriptionIsShownAsWritten() {
        assertEquals(LangText.literal("Needs rain"), LangText.author("Needs rain"));
    }

    @Test
    void anAuthorDescriptionStartingWithAtIsALangKey() {
        assertEquals(LangText.key("mypack.cond.rain"), LangText.author("@mypack.cond.rain"));
    }

    @Test
    void aDoubledAtWritesOneAtLiterally() {
        assertEquals(LangText.literal("@home"), LangText.author("@@home"));
    }

    @Test
    void theWireFormComesBackAsTheSameText() {
        LangText text = LangText.concat(
            LangText.key("cond.block", LangText.item("minecraft:wool", 14), 2, 0.5, "raw"),
            " ",
            LangText.author("@pack.x"));
        assertEquals(text, LangText.fromWire(text.toWire()));
    }

    @Test
    void noTextTravelsAsAnEmptyString() {
        assertEquals("", LangText.toWire(null));
        assertNull(LangText.fromWire(""));
        assertNull(LangText.fromWire(null));
    }

    @Test
    void numbersKeepTheirShapeAcrossTheWire() {
        LangText back = LangText.fromWire(
            LangText.key("k", 3, 2.5)
                .toWire());
        assertEquals("3 2.5", back.resolve(table("k", "%s %s")));
    }
}
