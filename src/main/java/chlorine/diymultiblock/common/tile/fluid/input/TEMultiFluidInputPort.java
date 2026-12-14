package chlorine.diymultiblock.common.tile.fluid.input;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.fluid.AbstractMultiFluidPortTE;
import chlorine.diymultiblock.core.fluid.FluidTransfer;

/** A fluid input port with several tanks; the tank count comes from its block. */
public class TEMultiFluidInputPort extends AbstractMultiFluidPortTE {

    public TEMultiFluidInputPort() {}

    public TEMultiFluidInputPort(int tier, int tankCount) {
        super(tier, tankCount);
    }

    @Override
    public EnumIO getIOLimit() {
        return EnumIO.INPUT;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.INPUT;
    }

    @Override
    protected String overlayPrefix() {
        return "overlay_fluidinput_multi_";
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        if (isRedstoneActive()) {
            FluidTransfer transfer = new FluidTransfer();
            for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
                if (!getSideIO(direction).canInput()) continue;
                TileEntity source = getPos().offset(direction)
                    .getTileEntity(worldObj);
                transfer.pull(this, direction, source);
                transfer.transfer();
            }
        }
        return super.processTasks(redstoneCheckPassed);
    }
}
