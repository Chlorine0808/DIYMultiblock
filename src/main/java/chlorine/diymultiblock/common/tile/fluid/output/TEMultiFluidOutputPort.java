package chlorine.diymultiblock.common.tile.fluid.output;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.fluid.AbstractMultiFluidPortTE;
import chlorine.diymultiblock.core.fluid.FluidTransfer;

/** A fluid output port with several tanks; the tank count comes from its block. */
public class TEMultiFluidOutputPort extends AbstractMultiFluidPortTE {

    public TEMultiFluidOutputPort() {}

    public TEMultiFluidOutputPort(int tier, int tankCount) {
        super(tier, tankCount);
    }

    @Override
    public EnumIO getIOLimit() {
        return EnumIO.OUTPUT;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    @Override
    protected String overlayPrefix() {
        return "overlay_fluidoutput_multi_";
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        if (isRedstoneActive()) {
            FluidTransfer transfer = new FluidTransfer();
            for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
                if (!getSideIO(direction).canOutput()) continue;
                TileEntity sink = getPos().offset(direction)
                    .getTileEntity(worldObj);
                transfer.push(this, direction, sink);
                transfer.transfer();
            }
        }
        return super.processTasks(redstoneCheckPassed);
    }
}
