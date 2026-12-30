package chlorine.diymultiblock.api.recipe.io;

import java.util.List;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.IExpression;

/**
 * Abstract base class for recipe outputs that work with the Modular Port system.
 * Extends AbstractRecipeOutput with Modular Port-specific capacity checking logic.
 */
public abstract class AbstractModularRecipeOutput extends AbstractRecipeOutput implements IModularRecipeOutput {

    protected int index = -1;
    protected int amount;
    protected IExpression amountExpr;

    @Override
    public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
        long totalCapacity = 0;

        for (IModularPort port : ports) {
            // Common check for all outputs
            if (port.getPortDirection() != IPortType.Direction.OUTPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;

            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;

            if (isCorrectPort(port)) {
                totalCapacity = Amounts.plus(totalCapacity, getPortCapacity(port, context));
            }
        }

        return totalCapacity >= Amounts.times(getRequiredAmount(context), multiplier);
    }

    /** Claims the room this output would take. False when the claims before it left too little. */
    boolean claim(List<IModularPort> ports, int multiplier, ConditionContext context, PortClaims claims) {
        long remaining = Amounts.times(getRequiredAmount(context), multiplier);
        for (IModularPort port : ports) {
            if (remaining <= 0) break;
            if (port.getPortDirection() != IPortType.Direction.OUTPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;
            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;
            if (isCorrectPort(port)) remaining -= claimFrom(port, remaining, context, claims);
        }
        return remaining <= 0;
    }

    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        return claims.claim(port, claimKind(), getPortCapacity(port, context), wanted);
    }

    /** What this output puts in a port; outputs of different kinds do not compete there. */
    Object claimKind() {
        return null;
    }

    /**
     * Check if the port is of the correct type and instance for this output.
     * Also checks IPortType.Type.
     */
    protected abstract boolean isCorrectPort(IModularPort port);

    /**
     * Calculate the capacity of a single valid port for this output type.
     */
    protected abstract long getPortCapacity(IModularPort port);

    /** Like {@link #getPortCapacity(IModularPort)}, for an output whose shape depends on the running machine. */
    protected long getPortCapacity(IModularPort port, ConditionContext context) {
        return getPortCapacity(port);
    }

    @Override
    public IExpression getAmountExpression() {
        return amountExpr instanceof ConstantExpression ? null : amountExpr;
    }

    @Override
    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    /**
     * Evaluates the dynamic amount expression with the given context.
     * Falls back to the static amount if no expression is defined.
     *
     * @param context The condition context for evaluation
     * @return The evaluated amount (always >= 0)
     */
    @Override
    public void resolveAmount(ConditionContext context, int draws) {
        if (amountExpr == null) {
            settleAmount(Amounts.times(amount, draws));
            return;
        }
        long total = 0;
        for (int i = 0; i < draws; i++) {
            total = Amounts.plus(total, evaluateAmount(context.forDraw(i)));
        }
        settleAmount(total);
    }

    /** Fixes the amount, held at the end of the int range. An output that can pay out more overrides this. */
    void settleAmount(long total) {
        this.amount = Amounts.toInt(total);
        this.amountExpr = null;
    }

    /** What carries an amount the int beside it cannot: a constant, which counts in long. Null when the int will do. */
    static IExpression pastInt(long total) {
        return total > Integer.MAX_VALUE ? new ConstantExpression(total) : null;
    }

    protected long evaluateAmount(ConditionContext context) {
        // A constant needs no machine; a capture writes a sum past the int range as one.
        if (amountExpr != null && (context != null || amountExpr instanceof ConstantExpression)) {
            double evaluated = amountExpr.evaluateDouble(context);
            return (long) Math.max(0, evaluated);
        }
        return amount;
    }

    /**
     * Whether an amount was given at all, for {@code validate()} to build on.
     * <p>
     * See {@link AbstractModularRecipeInput#hasAmount()} - the same {@code amount > 0} was
     * written out in every subclass, and it silently dropped any output whose amount was an
     * expression.
     */
    protected boolean hasAmount() {
        return amount > 0 || amountExpr != null;
    }

    /*
     * There were readCommonAmountFields / writeCommonAmountFields here, offering an
     * "amountExpr" key alongside "amount". Nothing ever called them, so the key was
     * unreachable: writing "amountExpr" in a recipe did nothing at all.
     * The working form was always to put the expression in the ordinary key's own value -
     * "amount": "tier * 10 + 5", "energy": "1000 * tier" - which every subclass reads for
     * itself. Two spellings for one idea, and the documented-looking one was the dead one.
     */
}
