package chlorine.diymultiblock.common.tile.gas.output;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.common.tile.gas.AbstractMultiGasPortTE;

/** A gas output port with several tanks; the tank count comes from its block. Mekanism moves gas in and out itself. */
public class TEMultiGasOutputPort extends AbstractMultiGasPortTE {

    public TEMultiGasOutputPort() {}

    public TEMultiGasOutputPort(int tier, int tankCount) {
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
        return "overlay_gasoutput_multi_";
    }
}
