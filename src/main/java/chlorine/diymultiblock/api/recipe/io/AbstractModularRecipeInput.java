package chlorine.diymultiblock.api.recipe.io;

import java.util.List;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.IExpression;

/**
 * Abstract base class for recipe inputs that work with the Modular Port system.
 * Extends AbstractRecipeInput with Modular Port-specific processing logic.
 */
public abstract class AbstractModularRecipeInput extends AbstractRecipeInput implements IModularRecipeInput {

    protected int index = -1;
    protected int amount;
    protected IExpression amountExpr;

    @Override
    public boolean process(List<IModularPort> ports, int multiplier, boolean simulate, ConditionContext context) {
        long remaining = Amounts.times(getRequiredAmount(context), multiplier);
        boolean actualSimulate = simulate || !consume;

        for (IModularPort port : ports) {
            if (port.getPortType() != getPortType()) continue;
            if (port.getPortDirection() != IPortType.Direction.INPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;

            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;

            if (!isCorrectPort(port)) {
                throw new IllegalStateException(
                    getPortType() + " INPUT port must be compatible implementation, got: "
                        + port.getClass()
                            .getName());
            }

            remaining -= consume(port, remaining, actualSimulate, context);

            if (remaining <= 0) break;
        }

        return remaining <= 0;
    }

    private boolean drawsFrom(IModularPort port) {
        return port.getPortType() == getPortType()
            && (port.getPortDirection() == IPortType.Direction.INPUT
                || port.getPortDirection() == IPortType.Direction.BOTH)
            && (getIndex() == -1 || port.getAssignedIndex() == getIndex())
            && isCorrectPort(port);
    }

    /** Claims what this input would take. False when the claims before it left too little. */
    boolean claim(List<IModularPort> ports, int multiplier, ConditionContext context, PortClaims claims) {
        long remaining = Amounts.times(getRequiredAmount(context), multiplier);
        for (IModularPort port : ports) {
            if (remaining <= 0) break;
            if (drawsFrom(port)) remaining -= claimFrom(port, remaining, context, claims);
        }
        return remaining <= 0;
    }

    /** All the ports hold that this input accepts. */
    long available(List<IModularPort> ports, ConditionContext context) {
        long total = 0;
        for (IModularPort port : ports) {
            if (drawsFrom(port)) total = Amounts.plus(total, consume(port, Long.MAX_VALUE, true, context));
        }
        return total;
    }

    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        return claims.claim(port, claimKind(port), consume(port, Long.MAX_VALUE, true, context), wanted);
    }

    /** What this input draws from the port; inputs of different kinds do not compete there. */
    Object claimKind(IModularPort port) {
        return null;
    }

    /**
     * Check if the port is of the correct type and instance for this input.
     */
    protected abstract boolean isCorrectPort(IModularPort port);

    /**
     * Consume from a single port and return the amount consumed.
     */
    protected abstract long consume(IModularPort port, long remaining, boolean simulate, ConditionContext context);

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
     * Every subclass used to spell this as {@code amount > 0}, which is wrong the moment the
     * amount is an expression: the readers park the expression in {@code amountExpr} and
     * leave {@code amount} at zero, so {@code fromJson} returned null and <b>the whole input
     * disappeared from the recipe</b> with no error and no log. A recipe meant to draw energy
     * every tick simply ran for free.
     * <p>
     * The rule is that validation rejects only what it can prove unusable. An expression
     * cannot be judged here - it has no value until a machine evaluates it.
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
