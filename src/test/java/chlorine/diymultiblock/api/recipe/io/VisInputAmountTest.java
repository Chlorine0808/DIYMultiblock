package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** An input without an amount used to ask for 0, so the recipe ran with no vis in the port. */
class VisInputAmountTest {

    private static VisInput parse(String rest) {
        return VisInput.fromJson(
            new JsonParser().parse("{\"vis\":\"ignis\"" + rest + "}")
                .getAsJsonObject());
    }

    @Test
    void anOmittedAmountIsTenCentiVisPerTick() {
        VisInput input = parse("");
        assertEquals(10, input.getRequiredAmount(null));
        assertTrue(input.isPerTick());
        assertFalse(parse(",\"perTick\":false").isPerTick());
    }

    @Test
    void aWrittenAmountIsStillTakenOnce() {
        VisInput input = parse(",\"amount\":3");
        assertEquals(3, input.getRequiredAmount(null));
        assertFalse(input.isPerTick());
    }

    @Test
    void anAmountThatAsksForNothingIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> parse(",\"amount\":0"));
        assertThrows(IllegalArgumentException.class, () -> parse(",\"amount\":-4"));
    }
}
