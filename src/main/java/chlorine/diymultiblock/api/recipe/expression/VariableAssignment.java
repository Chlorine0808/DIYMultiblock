package chlorine.diymultiblock.api.recipe.expression;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.core.MachineVariables;

/**
 * {@code var('name') op value}: writes one of the machine's variables. Does nothing without a machine.
 * <p>
 * {@code /=} by zero keeps the value, as {@code nbt('k') /= 0} does.
 */
public class VariableAssignment implements IAction, IExpression {

    private final String name;
    private final IExpression value;
    private final String operation;

    public VariableAssignment(String name, IExpression value, String operation) {
        this.name = name;
        this.value = value;
        this.operation = operation;
    }

    public String getName() {
        return name;
    }

    @Override
    public void execute(ConditionContext context) {
        MachineVariables variables = VariableExpression.variablesOf(context);
        if (variables == null) return;

        double operand = value.evaluateDouble(context);
        if (operation.equals("=")) {
            variables.set(name, operand);
            return;
        }

        double current = variables.get(name);
        switch (operation) {
            case "+=" -> variables.set(name, current + operand);
            case "-=" -> variables.set(name, current - operand);
            case "*=" -> variables.set(name, current * operand);
            case "/=" -> variables.set(name, operand != 0 ? current / operand : current);
            default -> throw new IllegalStateException("Unknown assignment operator: " + operation);
        }
    }

    /** As an expression it is the value being assigned, the way {@link NBTAssignmentExpression} answers. */
    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        return value.evaluate(context);
    }

    @Override
    public String toString() {
        return "var('" + name + "') " + operation + " " + value;
    }
}
