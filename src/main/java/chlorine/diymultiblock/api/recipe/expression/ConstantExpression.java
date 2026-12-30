package chlorine.diymultiblock.api.recipe.expression;

import java.math.BigDecimal;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * A constant numeric value.
 */
public class ConstantExpression implements IExpression {

    public static final ConstantExpression PI = new ConstantExpression(Math.PI);
    public static final ConstantExpression E = new ConstantExpression(Math.E);
    public static final ConstantExpression ZERO = new ConstantExpression(0);
    public static final ConstantExpression ONE = new ConstantExpression(1);

    private final double value;

    public ConstantExpression(double value) {
        this.value = value;
    }

    /**
     * A constant read from a recipe. NaN and the infinities are refused: they have no digits, so a running
     * recipe could save them but not parse them back.
     *
     * @param source what the value was read from, for the message
     */
    public static ConstantExpression finite(double value, Object source) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(
                "A number in a recipe has to be finite, but " + source + " reads as " + value + ".");
        }
        return new ConstantExpression(value);
    }

    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        return new EvaluationValue(value);
    }

    @Override
    public EvaluationValue evaluateSafe() {
        return new EvaluationValue(value);
    }

    /**
     * Written as plain digits, because a running recipe saves this text and parses it back, and the
     * parser reads no exponent: 0.0005 has to stay 0.0005, not 5.0E-4.
     * <p>
     * NaN and the infinities have no digits and are written as Java names them, which does not
     * parse back; {@link #finite} keeps them out of recipes.
     */
    @Override
    public String toString() {
        if (Double.isNaN(value) || Double.isInfinite(value)) return String.valueOf(value);
        return BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString();
    }

    public static IExpression fromJson(JsonObject json) {
        return finite(
            json.get("value")
                .getAsDouble(),
            json);
    }
}
