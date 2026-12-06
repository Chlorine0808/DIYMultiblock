package chlorine.diymultiblock.api.structure.core;

import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.api.recipe.expression.IExpression;

/** One {@code redstoneOutputs} entry: which ports it applies to and the strength it gives them. */
public final class RedstoneOutputRule {

    private final IExpression signal;
    private final Integer index;
    private final PortColor color;
    private final boolean strong;

    public RedstoneOutputRule(IExpression signal, Integer index, PortColor color, boolean strong) {
        this.signal = signal;
        this.index = index;
        this.color = color;
        this.strong = strong;
    }

    public IExpression getSignal() {
        return signal;
    }

    /** The mapping {@code index} the port must carry, or null for any. */
    public Integer getIndex() {
        return index;
    }

    /** The colour the port must be painted, or null for any. */
    public PortColor getColor() {
        return color;
    }

    public boolean isStrong() {
        return strong;
    }

    public boolean appliesTo(int portIndex, PortColor portColor) {
        return (index == null || index == portIndex) && (color == null || color == portColor);
    }
}
