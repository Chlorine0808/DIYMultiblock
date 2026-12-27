package chlorine.diymultiblock.common.tile.container;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

/**
 * Moves a fluid container's whole contents into a tank, or fills a container to the brim from a tank. A container
 * that does not fit, or a tank that cannot fill it, is left alone.
 */
public final class FluidContainers {

    private FluidContainers() {}

    /** The tank an input port empties containers into. */
    public interface Sink {

        int fill(FluidStack resource, boolean doFill);
    }

    /** The tank an output port fills containers from. */
    public interface Source {

        FluidStack peek();

        FluidStack drain(FluidStack resource, boolean doDrain);
    }

    public static boolean isContainer(ItemStack stack) {
        return stack != null
            && (stack.getItem() instanceof IFluidContainerItem || FluidContainerRegistry.isContainer(stack));
    }

    public static ContainerSlots.Moved emptyInto(ItemStack one, Sink sink, boolean doTransfer) {
        if (one == null) return null;
        if (one.getItem() instanceof IFluidContainerItem item) {
            ItemStack container = one.copy();
            FluidStack held = item.getFluid(container);
            if (held == null || held.amount <= 0 || sink.fill(held, false) < held.amount) return null;
            FluidStack drained = item.drain(container, held.amount, true);
            if (drained == null || drained.amount < held.amount) return null;
            if (doTransfer) sink.fill(drained, true);
            return new ContainerSlots.Moved(container);
        }
        FluidStack held = FluidContainerRegistry.getFluidForFilledItem(one);
        if (held == null || held.amount <= 0 || sink.fill(held, false) < held.amount) return null;
        if (doTransfer) sink.fill(held, true);
        return new ContainerSlots.Moved(FluidContainerRegistry.drainFluidContainer(one));
    }

    public static ContainerSlots.Moved fillFrom(ItemStack one, Source source, boolean doTransfer) {
        FluidStack available = source.peek();
        if (one == null || available == null || available.amount <= 0) return null;
        if (one.getItem() instanceof IFluidContainerItem item) {
            ItemStack container = one.copy();
            FluidStack held = item.getFluid(container);
            if (held != null && !held.isFluidEqual(available)) return null;
            int need = item.getCapacity(container) - (held == null ? 0 : held.amount);
            if (need <= 0 || available.amount < need) return null;
            FluidStack wanted = new FluidStack(available, need);
            if (item.fill(container, wanted, true) < need) return null;
            return take(source, wanted, doTransfer) ? new ContainerSlots.Moved(container) : null;
        }
        if (!FluidContainerRegistry.isEmptyContainer(one)) return null;
        ItemStack filled = FluidContainerRegistry.fillFluidContainer(available, one);
        if (filled == null) return null;
        FluidStack wanted = FluidContainerRegistry.getFluidForFilledItem(filled);
        if (wanted == null) return null;
        return take(source, wanted, doTransfer) ? new ContainerSlots.Moved(filled) : null;
    }

    /** Like {@link #emptyInto}, but an item that can hold any amount pours in what fits. */
    public static ContainerSlots.Moved pourInto(ItemStack one, Sink sink) {
        if (one == null || !(one.getItem() instanceof IFluidContainerItem item)) return emptyInto(one, sink, true);
        ItemStack container = one.copy();
        FluidStack held = item.getFluid(container);
        if (held == null || held.amount <= 0) return null;
        int fits = sink.fill(held, false);
        if (fits <= 0) return null;
        FluidStack drained = item.drain(container, fits, true);
        if (drained == null || drained.amount <= 0 || drained.amount > fits) return null;
        sink.fill(drained, true);
        return new ContainerSlots.Moved(container);
    }

    /** Like {@link #fillFrom}, but an item that can hold any amount takes what is there. */
    public static ContainerSlots.Moved scoopFrom(ItemStack one, Source source) {
        if (one == null || !(one.getItem() instanceof IFluidContainerItem item)) return fillFrom(one, source, true);
        FluidStack available = source.peek();
        if (available == null || available.amount <= 0) return null;
        ItemStack container = one.copy();
        int filled = item.fill(container, available.copy(), true);
        if (filled <= 0) return null;
        return take(source, new FluidStack(available, filled), true) ? new ContainerSlots.Moved(container) : null;
    }

    private static boolean take(Source source, FluidStack wanted, boolean doTransfer) {
        FluidStack drained = source.drain(wanted, false);
        if (drained == null || drained.amount < wanted.amount) return false;
        if (doTransfer) source.drain(wanted, true);
        return true;
    }
}
