package chlorine.diymultiblock.common.tile;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.port.IRedstoneOutputPort;
import chlorine.diymultiblock.api.recipe.expression.VariableActions;
import chlorine.diymultiblock.api.structure.core.MachineLogic;
import chlorine.diymultiblock.api.structure.core.RedstoneOutputRule;

/**
 * Runs a structure's {@code periodic} assignments and hands its redstone output ports their
 * strength, while the machine is formed.
 * <p>
 * Kept free of the World so it can be tested. The context is built only on a tick where
 * something is due.
 */
public final class MachineLogicTicker {

    /** Signals are re-evaluated every redstone tick. */
    public static final int SIGNAL_INTERVAL = 2;

    /** Ticks spent formed. Not saved: a reload only shifts the phase of each interval. */
    private long formedTicks = 0;

    /**
     * Call once per formed tick. Assignments run before the signals, so a signal sees this tick's
     * values.
     *
     * @param redstonePorts the machine's redstone output ports
     */
    public void tick(MachineLogic logic, Supplier<ConditionContext> contextSupplier,
        List<? extends IModularPort> redstonePorts) {
        formedTicks++;
        ConditionContext context = null;

        for (MachineLogic.Periodic periodic : logic.getPeriodic()) {
            if (formedTicks % periodic.getInterval() != 0) continue;
            if (context == null) context = contextSupplier.get();
            VariableActions.run(periodic.getActions(), context);
        }

        if (redstonePorts.isEmpty() || formedTicks % SIGNAL_INTERVAL != 0) return;
        // Copied first: a port that changes notifies its neighbours, the controller among them, and
        // the structure check that triggers rebuilds the very list being walked.
        List<IModularPort> ports = new ArrayList<>();
        for (IModularPort port : redstonePorts) {
            if (port instanceof IRedstoneOutputPort) ports.add(port);
        }
        for (IModularPort port : ports) {
            IRedstoneOutputPort output = (IRedstoneOutputPort) port;
            RedstoneOutputRule rule = ruleFor(logic.getRedstoneOutputs(), port);
            if (rule == null) {
                output.setRedstoneLevel(0, false);
                continue;
            }
            if (context == null) context = contextSupplier.get();
            output.setRedstoneLevel(
                strength(
                    rule.getSignal()
                        .evaluateDouble(context)),
                rule.isStrong());
        }
    }

    private static RedstoneOutputRule ruleFor(List<RedstoneOutputRule> rules, IModularPort port) {
        for (RedstoneOutputRule rule : rules) {
            if (rule.appliesTo(port.getAssignedIndex(), port.getPortColor())) return rule;
        }
        return null;
    }

    private static int strength(double value) {
        if (Double.isNaN(value)) return 0;
        return (int) Math.max(0, Math.min(15, Math.floor(value)));
    }
}
