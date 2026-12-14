package chlorine.diymultiblock.api.recipe.expression;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.core.MachineVariables;

/**
 * {@code var('name')}: reads one of the machine's variables. Zero where there is no machine.
 * <p>
 * Not cached in the context, because an assignment earlier in the same context may have moved it.
 */
public class VariableExpression implements IExpression {

    private final String name;

    public VariableExpression(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        MachineVariables variables = variablesOf(context);
        return variables == null ? EvaluationValue.ZERO : new EvaluationValue(variables.get(name));
    }

    static MachineVariables variablesOf(ConditionContext context) {
        if (context == null || context.getRecipeContext() == null) return null;
        return context.getRecipeContext()
            .getVariables();
    }

    @Override
    public String toString() {
        return "var('" + name + "')";
    }
}
