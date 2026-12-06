package chlorine.diymultiblock.structure.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.structure.StructureException;

// The editor marks a pattern error on the key the parser named, so the parser has to name it.
class PatternErrorKeyTest {

    private static StructureException failure(String json) {
        return assertThrows(
            StructureException.class,
            () -> StructurePatternParser.parse(
                new JsonParser().parse(json)
                    .getAsJsonObject(),
                "p.json"));
    }

    @Test
    void aBadMappingEntryNamesItsKey() {
        StructureException e = failure("{\"name\":\"p\",\"layers\":[[\"QX\"]],\"mappings\":{\"X\":{\"chance\":0.5}}}");

        assertEquals("mappings.X", e.getLocationKey());
        assertEquals("p", e.getLocationObject());
    }

    @Test
    void aMultiCharacterAnchorNamesAnchor() {
        StructureException e = failure("{\"name\":\"p\",\"anchor\":\"ab\",\"layers\":[[\"ab\"]]}");

        assertEquals("anchor", e.getLocationKey());
    }

    @Test
    void aBadShapeTypeNamesShapeType() {
        StructureException e = failure("{\"name\":\"p\",\"shape\":{\"type\":\"nope\"}}");

        assertEquals("shape.type", e.getLocationKey());
    }
}
