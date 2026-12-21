package chlorine.diymultiblock.common.tile.proxy;

import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IGasHandler;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import mekanism.api.gas.IGasTankInfoProvider;
import mekanism.api.gas.ITubeConnection;

/**
 * External Gas Port Proxy.
 * Adapts an external gas handler (Mekanism) to be used as a modular port.
 *
 * Design Pattern: Adapter Pattern
 * - Implements IGasHandler and ITubeConnection by delegating to the target TileEntity
 * - Uses AbstractExternalProxy for common proxy functionality
 */
public class ExternalGasProxy extends AbstractExternalProxy implements IGasHandler, ITubeConnection {

    public ExternalGasProxy(TEMachineController controller, ChunkCoordinates targetPosition, EnumIO ioMode) {
        super(controller, targetPosition, ioMode);
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.GAS;
    }

    // ========== IGasHandler Implementation (Delegated) ==========
    // The target is a Mekanism handler: a Mekanism machine does not implement DMB's own IGasHandler (it adds
    // getTankInfo, which only DMB ports have).

    @Override
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        mekanism.api.gas.IGasHandler handler = getTargetAs(mekanism.api.gas.IGasHandler.class);
        if (handler == null) return 0;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findReceiveSide(handler, gasOf(stack)) : from;
        return handler.receiveGas(targetSide, stack, doTransfer);
    }

    @Override
    public GasStack drawGas(ForgeDirection from, int amount, boolean doDraw) {
        mekanism.api.gas.IGasHandler handler = getTargetAs(mekanism.api.gas.IGasHandler.class);
        if (handler == null) return null;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findDrawSide(handler, null) : from;
        GasStack drawn = handler.drawGas(targetSide, amount, doDraw);
        if (drawn != null && drawn.amount > 0) return drawn;
        return drawFromOnlyTank(handler, amount, doDraw);
    }

    /**
     * Mekanism's gas tank draws nothing through drawGas: it only pushes gas out of its ejecting sides. It does say
     * canDrawGas and hands out its one GasTank in getTankInfo, so that tank is drawn from directly.
     */
    private GasStack drawFromOnlyTank(mekanism.api.gas.IGasHandler handler, int amount, boolean doDraw) {
        if (!(handler instanceof IGasTankInfoProvider provider)) return null;
        mekanism.api.gas.GasTankInfo[] tanks = provider.getTankInfo();
        if (tanks == null || tanks.length != 1 || !(tanks[0] instanceof GasTank tank)) return null;
        GasStack stored = tank.getGas();
        if (stored == null || stored.getGas() == null) return null;
        if (findDrawSide(handler, stored.getGas()) == ForgeDirection.UNKNOWN) return null;

        GasStack drawn = tank.draw(amount, doDraw);
        if (doDraw && drawn != null && targetTileEntity != null) targetTileEntity.markDirty();
        return drawn;
    }

    @Override
    public boolean canReceiveGas(ForgeDirection from, Gas gas) {
        mekanism.api.gas.IGasHandler handler = getTargetAs(mekanism.api.gas.IGasHandler.class, true);
        if (handler == null) return false;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findReceiveSide(handler, gas) : from;
        return handler.canReceiveGas(targetSide, gas);
    }

    @Override
    public boolean canDrawGas(ForgeDirection from, Gas gas) {
        mekanism.api.gas.IGasHandler handler = getTargetAs(mekanism.api.gas.IGasHandler.class, true);
        if (handler == null) return false;

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findDrawSide(handler, gas) : from;
        return handler.canDrawGas(targetSide, gas);
    }

    /** A Mekanism machine reports no tanks; only a DMB port behind the proxy can. */
    @Override
    public GasTankInfo[] getTankInfo(ForgeDirection from) {
        IGasHandler handler = getTargetAs(IGasHandler.class, true);
        if (handler == null) return new GasTankInfo[0];

        ForgeDirection targetSide = (from == ForgeDirection.UNKNOWN) ? findFunctionalSide(handler) : from;
        return handler.getTankInfo(targetSide);
    }

    private static Gas gasOf(GasStack stack) {
        return stack == null ? null : stack.getGas();
    }

    /**
     * Finds a side that can receive the gas. A side that throws for the gas (some machines do not expect null when the
     * gas is not known yet) is skipped.
     */
    private ForgeDirection findReceiveSide(mekanism.api.gas.IGasHandler handler, Gas gas) {
        if (cachedSide != ForgeDirection.UNKNOWN && canReceiveOn(handler, cachedSide, gas)) return cachedSide;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (canReceiveOn(handler, dir, gas)) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    /**
     * Finds a side that can draw the gas, skipping a side that throws.
     */
    private ForgeDirection findDrawSide(mekanism.api.gas.IGasHandler handler, Gas gas) {
        if (cachedSide != ForgeDirection.UNKNOWN && canDrawOn(handler, cachedSide, gas)) return cachedSide;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (canDrawOn(handler, dir, gas)) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    private static boolean canReceiveOn(mekanism.api.gas.IGasHandler handler, ForgeDirection dir, Gas gas) {
        try {
            return handler.canReceiveGas(dir, gas);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean canDrawOn(mekanism.api.gas.IGasHandler handler, ForgeDirection dir, Gas gas) {
        if (gas == null) {
            // No gas named: ask by a simulated draw instead of passing null.
            try {
                GasStack probe = handler.drawGas(dir, 1, false);
                return probe != null && probe.amount > 0;
            } catch (RuntimeException e) {
                return false;
            }
        }
        try {
            return handler.canDrawGas(dir, gas);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Finds any functional side for status queries.
     */
    private ForgeDirection findFunctionalSide(IGasHandler handler) {
        if (cachedSide != ForgeDirection.UNKNOWN) return cachedSide;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            GasTankInfo[] info = handler.getTankInfo(dir);
            if (info != null && info.length > 0) {
                cachedSide = dir;
                return cachedSide;
            }
        }
        return ForgeDirection.UNKNOWN;
    }

    // ========== ITubeConnection Implementation (Delegated) ==========

    @Override
    public boolean canTubeConnect(ForgeDirection side) {
        return delegate(ITubeConnection.class, tube -> tube.canTubeConnect(side), false);
    }
}
