package chlorine.diymultiblock.structure.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** The name NEI's Structure IO page shows for a pattern (NR-15). */
class PatternDisplayNameTest {

    private static StructurePattern parse(String json) {
        return StructurePatternParser.parse(
            new JsonParser().parse(json.replace('\'', '"'))
                .getAsJsonObject(),
            "test.json");
    }

    @Test
    void aDisplayNameIsShown() {
        assertEquals(
            "Clear above",
            parse("{ 'name': 'lab_clear', 'displayName': 'Clear above', 'layers': [ ['_'] ] }").getDisplayName());
    }

    @Test
    void withoutOneTheNameIsShown() {
        assertEquals("lab_clear", parse("{ 'name': 'lab_clear', 'layers': [ ['_'] ] }").getDisplayName());
    }

    @Test
    void aPatternOfAlternativesReadsOneToo() {
        assertEquals(
            "Either",
            parse("{ 'name': 'pick', 'displayName': 'Either', 'alternatives': { 'a': 1, 'b': 1 } }").getDisplayName());
    }
}
