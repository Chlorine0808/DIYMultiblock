package chlorine.diymultiblock.api.recipe.expression;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.core.IMachineState;

/**
 * {@code slice_count('body')}: how many times the named repeat stood, read from the start-of-recipe
 * copy when the context carries one. A name the structure does not have reads 0.
 */
public class SliceCountExpression implements IExpression {

    private final String slice;

    public SliceCountExpression(String slice) {
        this.slice = slice;
    }

    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        if (context == null) return EvaluationValue.ZERO;
        if (context.getPerformance() != null) {
            return new EvaluationValue(
                context.getPerformance()
                    .getSliceCount(slice));
        }
        if (context.getRecipeContext() == null) return EvaluationValue.ZERO;
        IMachineState state = context.getRecipeContext()
            .getMachineState();
        if (state == null) return EvaluationValue.ZERO;
        return new EvaluationValue(
            state.getSliceCounts()
                .getOrDefault(slice, 0));
    }

    @Override
    public String toString() {
        return "slice_count(" + StringLiteralExpression.quoted(slice, '\'') + ")";
    }
}
