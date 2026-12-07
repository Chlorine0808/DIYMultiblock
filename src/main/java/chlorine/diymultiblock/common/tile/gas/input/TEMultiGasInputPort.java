package chlorine.diymultiblock.common.tile.gas.input;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.gas.AbstractMultiGasPortTE;

/** A gas input port with several tanks; the tank count comes from its block. Mekanism moves gas in and out itself. */
public class TEMultiGasInputPort extends AbstractMultiGasPortTE {

    public TEMultiGasInputPort() {}

    public TEMultiGasInputPort(int tier, int tankCount) {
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
        return "overlay_gasinput_multi_";
    }
}
