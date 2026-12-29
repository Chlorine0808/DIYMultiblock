package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** An input without an amount used to ask for 0, so the recipe ran with nothing in the port. */
class EssentiaInputAmountTest {

    private static EssentiaInput parse(String amount) {
        return EssentiaInput.fromJson(
            new JsonParser().parse("{\"essentia\":\"ignis\"" + amount + "}")
                .getAsJsonObject());
    }

    @Test
    void anOmittedAmountIsEight() {
        assertEquals(8, parse("").getRequiredAmount(null));
        assertEquals(3, parse(",\"amount\":3").getRequiredAmount(null));
    }

    @Test
    void anAmountThatAsksForNothingIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> parse(",\"amount\":0"));
        assertThrows(IllegalArgumentException.class, () -> parse(",\"amount\":-4"));
    }
}
