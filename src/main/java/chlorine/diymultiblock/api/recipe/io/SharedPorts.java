package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;

/**
 * Checks inputs, or outputs, that are served together against the same ports.
 * <p>
 * Asked one at a time, two outputs both find the one free slot, and two inputs both find the one
 * item. These checks let each see only what the ones before it left.
 */
public final class SharedPorts {

    private SharedPorts() {}

    /** An input or output, and how many times over it is wanted. */
    public static final class Need<T> {

        final T io;
        final int times;

        public Need(T io, int times) {
            this.io = io;
            this.times = times;
        }
    }

    /** The order to draw inputs in, or the input the ports cannot serve along with the rest. */
    public static final class InputPlan {

        private final List<Need<IModularRecipeInput>> order;
        private final IModularRecipeInput missing;

        private InputPlan(List<Need<IModularRecipeInput>> order, IModularRecipeInput missing) {
            this.order = order;
            this.missing = missing;
        }

        /** Null when every input can be drawn. */
        public IModularRecipeInput getMissing() {
            return missing;
        }

        public void draw(List<IModularPort> ports, ConditionContext context) {
            for (Need<IModularRecipeInput> need : order) {
                need.io.process(ports, need.times, false, context);
            }
        }
    }

    /**
     * Plans the draw in the order the recipe lists its inputs. When that falls short, the inputs
     * with the least to spare go first: "any ingot" must not take the only iron ingot from an
     * input that accepts nothing else.
     * <p>
     * Whether each input is there on its own is the caller's check; this one adds the sharing.
     */
    public static InputPlan planInputs(List<IModularPort> ports, List<Need<IModularRecipeInput>> needs,
        ConditionContext context) {
        List<Need<IModularRecipeInput>> sharing = new ArrayList<>();
        Set<IPortType.Type> types = EnumSet.noneOf(IPortType.Type.class);
        boolean contended = false;
        for (Need<IModularRecipeInput> need : needs) {
            // One that consumes nothing leaves its item for the others.
            if (need.io instanceof AbstractModularRecipeInput && need.io.isConsume()) {
                sharing.add(need);
                contended |= !types.add(need.io.getPortType());
            }
        }
        if (!contended) return new InputPlan(needs, null);

        IModularRecipeInput missing = firstMissing(ports, sharing, context);
        if (missing == null) return new InputPlan(needs, null);

        List<Need<IModularRecipeInput>> tightest = new ArrayList<>(sharing);
        tightest.sort(Comparator.comparingLong(need -> spare(ports, need, context)));
        if (firstMissing(ports, tightest, context) != null) return new InputPlan(needs, missing);

        List<Need<IModularRecipeInput>> order = new ArrayList<>(needs);
        order.removeAll(sharing);
        order.addAll(tightest);
        return new InputPlan(order, null);
    }

    private static IModularRecipeInput firstMissing(List<IModularPort> ports, List<Need<IModularRecipeInput>> needs,
        ConditionContext context) {
        PortClaims claims = new PortClaims();
        for (Need<IModularRecipeInput> need : needs) {
            if (!((AbstractModularRecipeInput) need.io).claim(ports, need.times, context, claims)) return need.io;
        }
        return null;
    }

    private static long spare(List<IModularPort> ports, Need<IModularRecipeInput> need, ConditionContext context) {
        return ((AbstractModularRecipeInput) need.io).available(ports, context)
            - need.io.getRequiredAmount(context) * need.times;
    }

    /**
     * @return the first output with no room left by the ones before it, or null when all fit. As with
     *         the inputs, whether each fits on its own is the caller's check.
     */
    public static IModularRecipeOutput firstWithoutRoom(List<IModularPort> ports,
        List<Need<IModularRecipeOutput>> needs, ConditionContext context) {
        Set<IPortType.Type> types = EnumSet.noneOf(IPortType.Type.class);
        boolean contended = false;
        for (Need<IModularRecipeOutput> need : needs) {
            if (need.io instanceof AbstractModularRecipeOutput) contended |= !types.add(need.io.getPortType());
        }
        if (!contended) return null;

        PortClaims claims = new PortClaims();
        for (Need<IModularRecipeOutput> need : needs) {
            if (need.io instanceof AbstractModularRecipeOutput output
                && !output.claim(ports, need.times, context, claims)) return need.io;
        }
        return null;
    }
}
