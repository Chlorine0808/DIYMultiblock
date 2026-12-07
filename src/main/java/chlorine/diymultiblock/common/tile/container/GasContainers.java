package chlorine.diymultiblock.common.tile.container;

import net.minecraft.item.ItemStack;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasItem;

/**
 * Moves a gas item's whole contents into a tank, or fills a gas item to the brim from a tank, in one step whatever the
 * item's transfer rate. An item that does not fit, or a tank that cannot fill it, is left alone.
 */
public final class GasContainers {

    /** Bounds the rate-limited loops; a sane item never comes near it. */
    private static final int MAX_CALLS = 10_000;

    private GasContainers() {}

    /** The tank an input port empties items into. */
    public interface Sink {

        int receive(GasStack stack, boolean doReceive);
    }

    /** The tank an output port fills items from. */
    public interface Source {

        GasStack peek();

        GasStack draw(int amount, boolean doDraw);
    }

    public static boolean isContainer(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IGasItem;
    }

    public static ContainerSlots.Moved emptyInto(ItemStack one, Sink sink, boolean doTransfer) {
        if (!isContainer(one)) return null;
        IGasItem item = (IGasItem) one.getItem();
        ItemStack container = one.copy();
        GasStack held = item.getGas(container);
        if (held == null || held.amount <= 0 || sink.receive(held.copy(), false) < held.amount) return null;
        int removed = 0;
        for (int i = 0; i < MAX_CALLS && removed < held.amount; i++) {
            GasStack taken = item.removeGas(container, held.amount - removed);
            if (taken == null || taken.amount <= 0) break;
            removed += taken.amount;
        }
        if (removed < held.amount) return null;
        if (doTransfer) sink.receive(new GasStack(held.getGas(), removed), true);
        return new ContainerSlots.Moved(container);
    }

    public static ContainerSlots.Moved fillFrom(ItemStack one, Source source, boolean doTransfer) {
        GasStack available = source.peek();
        if (!isContainer(one) || available == null || available.amount <= 0) return null;
        IGasItem item = (IGasItem) one.getItem();
        ItemStack container = one.copy();
        Gas gas = available.getGas();
        if (!item.canReceiveGas(container, gas)) return null;
        GasStack held = item.getGas(container);
        if (held != null && held.amount > 0 && held.getGas() != gas) return null;
        int need = item.getMaxGas(container) - (held == null ? 0 : held.amount);
        if (need <= 0 || available.amount < need) return null;
        int added = 0;
        for (int i = 0; i < MAX_CALLS && added < need; i++) {
            int step = item.addGas(container, new GasStack(gas, need - added));
            if (step <= 0) break;
            added += step;
        }
        if (added < need) return null;
        GasStack drawn = source.draw(need, false);
        if (drawn == null || drawn.amount < need) return null;
        if (doTransfer) source.draw(need, true);
        return new ContainerSlots.Moved(container);
    }
}
