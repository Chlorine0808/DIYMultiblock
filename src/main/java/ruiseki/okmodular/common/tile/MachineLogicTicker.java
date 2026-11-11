package ruiseki.okmodular.common.tile;

import java.util.function.Supplier;

import ruiseki.okmodular.api.condition.ConditionContext;
import ruiseki.okmodular.api.recipe.expression.VariableActions;
import ruiseki.okmodular.api.structure.core.MachineLogic;

/**
 * Runs a structure's {@code periodic} assignments while the machine is formed.
 * <p>
 * Kept free of the World so it can be tested. The context is built only on a tick where
 * something is due.
 */
public final class MachineLogicTicker {

    /** Ticks spent formed. Not saved: a reload only shifts the phase of each interval. */
    private long formedTicks = 0;

    /** Call once per formed tick. */
    public void tick(MachineLogic logic, Supplier<ConditionContext> contextSupplier) {
        formedTicks++;
        if (logic.getPeriodic()
            .isEmpty()) return;

        ConditionContext context = null;
        for (MachineLogic.Periodic periodic : logic.getPeriodic()) {
            if (formedTicks % periodic.getInterval() != 0) continue;
            if (context == null) context = contextSupplier.get();
            VariableActions.run(periodic.getActions(), context);
        }
    }

    public long getFormedTicks() {
        return formedTicks;
    }
}
