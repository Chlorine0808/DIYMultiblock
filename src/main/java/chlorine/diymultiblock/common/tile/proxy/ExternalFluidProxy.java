package chlorine.diymultiblock.common.tile.proxy;

import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.common.tile.TEMachineController;

/**
 * External Fluid Port Proxy.
 * Adapts an external IFluidHandler (like tanks) to be used as a modular port.
 *
 * Design Pattern: Adapter Pattern
 * - Implements IFluidHandler by delegating all calls to the target TileEntity
 * - Uses AbstractExternalProxy for common proxy functionality
 */
public class ExternalFluidProxy extends AbstractExternalProxy implements IFluidHandler {

    public ExternalFluidProxy(TEMachineController controller, ChunkCoordinates targetPosition, EnumIO ioMode) {
        super(controller, targetPosition, ioMode);
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.FLUID;
    }

    // ========== IFluidHandler Implementation (Delegated) ==========

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class);
        if (handler == null) return 0;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findFillSide(handler, fluidOf(resource)) : from;
        return handler.fill(targetSide, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class);
        if (handler == null) return null;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findDrainSide(handler, fluidOf(resource)) : from;
        return handler.drain(targetSide, resource, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class);
        if (handler == null) return null;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findDrainSide(handler, null) : from;
        return handler.drain(targetSide, maxDrain, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class, true);
        if (handler == null) return false;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findFillSide(handler, fluid) : from;
        return handler.canFill(targetSide, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class, true);
        if (handler == null) return false;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findDrainSide(handler, fluid) : from;
        return handler.canDrain(targetSide, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        IFluidHandler handler = getTargetAs(IFluidHandler.class, true);
        if (handler == null) return new FluidTankInfo[0];

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findFunctionalSide(handler) : from;
        return handler.getTankInfo(targetSide);
    }

    private static Fluid fluidOf(FluidStack stack) {
        return stack == null ? null : stack.getFluid();
    }

    /**
     * Finds a side that can fill the fluid. A side that throws for the fluid is skipped.
     */
    private ForgeDirection findFillSide(IFluidHandler handler, Fluid fluid) {
        if (cachedSide != ForgeDirection.UNKNOWN && canFillOn(handler, cachedSide, fluid)) return cachedSide;
        if (canFillOn(handler, ForgeDirection.UNKNOWN, fluid)) {
            cachedSide = ForgeDirection.UNKNOWN;
            return cachedSide;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (canFillOn(handler, dir, fluid)) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    /**
     * Finds a side that can drain the fluid. With no fluid named, a simulated drain stands in for the null that some
     * tanks cannot take.
     */
    private ForgeDirection findDrainSide(IFluidHandler handler, Fluid fluid) {
        if (cachedSide != ForgeDirection.UNKNOWN && canDrainOn(handler, cachedSide, fluid)) return cachedSide;
        if (canDrainOn(handler, ForgeDirection.UNKNOWN, fluid)) {
            cachedSide = ForgeDirection.UNKNOWN;
            return cachedSide;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (canDrainOn(handler, dir, fluid)) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    private static boolean canFillOn(IFluidHandler handler, ForgeDirection dir, Fluid fluid) {
        if (fluid == null) return false;
        try {
            return handler.canFill(dir, fluid);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean canDrainOn(IFluidHandler handler, ForgeDirection dir, Fluid fluid) {
        try {
            if (fluid == null) {
                FluidStack probe = handler.drain(dir, 1, false);
                return probe != null && probe.amount > 0;
            }
            return handler.canDrain(dir, fluid);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Finds any functional side for status queries.
     */
    private ForgeDirection findFunctionalSide(IFluidHandler handler) {
        if (cachedSide != ForgeDirection.UNKNOWN) return cachedSide;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            FluidTankInfo[] info = handler.getTankInfo(dir);
            if (info != null && info.length > 0) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }
}
