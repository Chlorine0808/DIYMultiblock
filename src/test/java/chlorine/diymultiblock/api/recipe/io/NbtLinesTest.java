package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.StubMachineContext;

/**
 * A comparison answers a boolean, and only a numeric 0 used to refuse, so no comparison and no has_nbt on an
 * input ever did. Reading a real block needs a World: selftest sNB-key-absent.
 */
class NbtLinesTest {

    static IExpression parse(String line) {
        return ExpressionParser.parseExpression(line);
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        quoteCharacter = '"',
        value = { "nbt('a') == 14 | false", "nbt('a') == 0 | true", "has_nbt('a') | false", "!has_nbt('a') | true",
            "0 | false", "5s | true", "0s | false", "nbt('a') = 0 | true", "nbt('a') = 0s | true",
            "nbt('a') -= 5 | true" })
    void aLineHoldsUnlessItIsFalseOrZero(String line, boolean holds) {
        assertEquals(holds, NbtLines.holds(parse(line), StubMachineContext.withMachine()));
    }
}
