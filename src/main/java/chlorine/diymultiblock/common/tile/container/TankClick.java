package chlorine.diymultiblock.common.tile.container;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import chlorine.diymultiblock.core.fluid.SmartTank;

/** A container held on the cursor and clicked on a tank: one container moves whole in either direction, or none. */
public final class TankClick {

    private TankClick() {}

    /** The container the clicked one turned into. */
    public static final class Result {

        public final ItemStack product;

        Result(ItemStack product) {
            this.product = product;
        }
    }

    /** Null when nothing moved. A full container is emptied first; an empty one is filled from the tank. */
    public static Result apply(ItemStack held, SmartTank tank) {
        if (held == null) return null;
        ItemStack one = held.copy();
        one.stackSize = 1;
        ContainerSlots.Moved moved = FluidContainers.emptyInto(one.copy(), tank::fill, true);
        if (moved == null) moved = FluidContainers.fillFrom(one.copy(), new TankSource(tank), true);
        return moved == null ? null : new Result(moved.product);
    }

    private static final class TankSource implements FluidContainers.Source {

        private final SmartTank tank;

        TankSource(SmartTank tank) {
            this.tank = tank;
        }

        @Override
        public FluidStack peek() {
            return tank.getFluidAmount() > 0 ? tank.getFluid() : null;
        }

        @Override
        public FluidStack drain(FluidStack resource, boolean doDrain) {
            return tank.drain(resource, doDrain);
        }
    }
}
