package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.parser.InputParserRegistry;
import chlorine.diymultiblock.api.recipe.parser.OutputParserRegistry;

/** NEI reads an amount written as an expression to evaluate it at the tier the player picks. */
class AmountExpressionTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    @Test
    void anEnergyAmountWrittenAsAnExpressionIsReadable() {
        IRecipeInput in = InputParserRegistry.parse(json("{\"energy\": \"tier * 100\", \"perTick\": true}"));
        assertEquals("(tier * 100)", String.valueOf(in.getAmountExpression()));
    }

    @Test
    void aPlainNumberHasNoExpression() {
        assertNull(
            InputParserRegistry.parse(json("{\"energy\": 100}"))
                .getAmountExpression());
        assertNull(
            InputParserRegistry.parse(json("{\"mana\": 100}"))
                .getAmountExpression());
    }

    @Test
    void anOutputAmountWrittenAsAnExpressionIsReadable() {
        IRecipeOutput out = OutputParserRegistry.parse(json("{\"mana\": \"tier + 1\"}"));
        assertEquals("(tier + 1)", String.valueOf(out.getAmountExpression()));
    }
}
