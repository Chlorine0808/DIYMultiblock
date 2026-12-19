package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/**
 * A constant must be finite. NaN and the infinities have no digits, so a running recipe saved them as
 * "NaN" / "Infinity" and could not parse them back. They reached a constant only through a mistake: a JSON
 * number too large for a double (1e400), {"type":"constant","value":"NaN"}, a literal of 310 or more digits,
 * or a batch scaling a near-maximum constant. The first three are refused at load; the last saturates.
 */
class NonFiniteConstantRejectTest {

    private static IExpression parseJson(String text) {
        return ExpressionsParser.parse(new JsonParser().parse(text));
    }

    private static String digits(int count) {
        StringBuilder text = new StringBuilder("1");
        for (int i = 1; i < count; i++) text.append('0');
        return text.toString();
    }

    @Test
    void aJsonNumberTooLargeForADoubleIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> parseJson("1e400"));
        assertTrue(
            e.getMessage()
                .contains("finite"),
            e.getMessage());
    }

    @Test
    void aConstantObjectHoldingNaNOrInfinityIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> parseJson("{\"type\":\"constant\",\"value\":\"NaN\"}"));
        assertThrows(IllegalArgumentException.class, () -> parseJson("{\"type\":\"constant\",\"value\":\"Infinity\"}"));
        assertThrows(IllegalArgumentException.class, () -> parseJson("{\"value\":\"-Infinity\"}"));
    }

    @Test
    void aLiteralTooLongForADoubleIsRefused() {
        RuntimeException e = assertThrows(
            RuntimeException.class,
            () -> ExpressionParser.parseExpression(digits(310) + " + 1"));
        assertTrue(
            e.getMessage()
                .contains("finite"),
            e.getMessage());
    }

    @Test
    void finiteConstantsStillLoad() {
        assertEquals(1e300, parseJson("1e300").evaluateDouble(null));
        assertEquals(0.5, parseJson("{\"type\":\"constant\",\"value\":0.5}").evaluateDouble(null));
        assertDoesNotThrow(() -> ExpressionParser.parseExpression(digits(300)));
    }

    @Test
    void scalingANearMaximumConstantSaturatesInsteadOfBecomingInfinite() {
        IExpression scaled = ArithmeticExpression.scaled(new ConstantExpression(1e308), 10);
        assertEquals(Double.MAX_VALUE, scaled.evaluateDouble(null));

        IExpression negative = ArithmeticExpression.scaled(new ConstantExpression(-1e308), 10);
        assertEquals(-Double.MAX_VALUE, negative.evaluateDouble(null));
    }
}
