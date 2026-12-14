package chlorine.diymultiblock.core.gas;

import net.minecraftforge.common.util.ForgeDirection;

import mekanism.api.gas.GasStack;

/** A gas handler holding several gases at once, which can be asked for one of them. */
public interface IMultiGasHandler {

    /** Draws up to {@code resource.amount} of {@code resource}'s gas, from every tank holding it. */
    GasStack drawGas(ForgeDirection from, GasStack resource, boolean doTransfer);
}
