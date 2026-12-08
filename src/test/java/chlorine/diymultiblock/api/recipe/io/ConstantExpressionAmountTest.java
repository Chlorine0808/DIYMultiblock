package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A capture writes a sum past the int range as a constant expression. Without a machine to evaluate in, the amount
 * fell back to the reader's default, so NEI showed 1000 mB (run/long_amounts_2026-12-08.md L3).
 */
class ConstantExpressionAmountTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    @Test
    void anInputReadsAConstantExpressionWithoutAMachine() {
        IModularRecipeInput input = GasInput.fromJson(json("{\"gas\":\"oxygen\",\"amount\":\"4000000000\"}"));

        assertEquals(4_000_000_000L, input.getRequiredAmount());
    }

    @Test
    void anOutputReadsAConstantExpressionWithoutAMachine() {
        IRecipeOutput output = EssentiaOutput.fromJson(json("{\"essentia\":\"ignis\",\"amount\":\"4000000000\"}"));

        assertEquals(4_000_000_000L, output.getRequiredAmount());
    }
}
