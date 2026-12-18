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
     * parse back.
     */
    @Override
    public String toString() {
        if (Double.isNaN(value) || Double.isInfinite(value)) return String.valueOf(value);
        return BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString();
    }

    public static IExpression fromJson(JsonObject json) {
        return new ConstantExpression(
            json.get("value")
                .getAsDouble());
    }
}
