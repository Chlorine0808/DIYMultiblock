package chlorine.diymultiblock.api.recipe.expression;

import java.util.List;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IPortType;

/**
 * Expression for querying item port states with filters and directions.
 */
public class ItemFunctionExpression implements IExpression {

    public enum FunctionType {
        SLOT_COUNT,
        SLOT_EMPTY
    }

    private final String functionName;
    private final FunctionType type;
    /** The direction the name itself fixes, as item_slot_in does; null when the arguments choose. */
    private final IPortType.Direction fixedDirection;
    private final List<IExpression> arguments;

    /**
     * @param functionName   the name the call was written with, so that it is written back the same way
     * @param fixedDirection the direction the name fixes, or null to read it from the arguments
     */
    public ItemFunctionExpression(String functionName, FunctionType type, IPortType.Direction fixedDirection,
        List<IExpression> arguments) {
        this.functionName = functionName;
        this.type = type;
        this.fixedDirection = fixedDirection;
        this.arguments = arguments;
    }

    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        if (context == null || context.getRecipeContext() == null
            || context.getRecipeContext()
                .getMachineState() == null) {
            return EvaluationValue.ZERO;
        }

        IPortType.Direction direction = fixedDirection != null ? fixedDirection : directionFromArguments(context);

        var state = context.getRecipeContext()
            .getMachineState();
        switch (type) {
            case SLOT_COUNT:
                return new EvaluationValue((double) state.getItemSlotCount(direction, false));
            case SLOT_EMPTY:
                return new EvaluationValue((double) state.getItemSlotCount(direction, true));
            default:
                return EvaluationValue.ZERO;
        }
    }

    /** The last of input / output / both among the arguments; anything else is ignored. */
    private IPortType.Direction directionFromArguments(ConditionContext context) {
        IPortType.Direction direction = IPortType.Direction.BOTH;
        for (IExpression arg : arguments) {
            String val = arg.evaluate(context)
                .asString();
            if (val == null || val.isEmpty()) continue;

            if (val.equalsIgnoreCase("input")) {
                direction = IPortType.Direction.INPUT;
            } else if (val.equalsIgnoreCase("output")) {
                direction = IPortType.Direction.OUTPUT;
            } else if (val.equalsIgnoreCase("both")) {
                direction = IPortType.Direction.BOTH;
            }
        }
        return direction;
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(functionName).append('(');
        for (int i = 0; i < arguments.size(); i++) {
            if (i > 0) text.append(", ");
            text.append(arguments.get(i));
        }
        return text.append(')')
            .toString();
    }
}
