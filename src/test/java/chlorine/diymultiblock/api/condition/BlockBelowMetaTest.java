package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** block_below reads data as block does; it used to honour only data -1 (run/docs_audit_2026-12-07.md DC5). */
class BlockBelowMetaTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    @Test
    void dataPicksTheMeta() {
        assertEquals(14, BlockBelowCondition.metaOf(json("{ \"name\": \"minecraft:wool\", \"data\": 14 }"), 0));
    }

    @Test
    void dataMinusOneMatchesAnyMeta() {
        assertEquals(-1, BlockBelowCondition.metaOf(json("{ \"name\": \"minecraft:wool\", \"data\": -1 }"), 0));
    }

    @Test
    void withoutDataTheItemMetaStands() {
        assertEquals(3, BlockBelowCondition.metaOf(json("{ \"name\": \"minecraft:wool\" }"), 3));
    }
}
