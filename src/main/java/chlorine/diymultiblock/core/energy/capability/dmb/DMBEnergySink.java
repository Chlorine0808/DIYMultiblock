package chlorine.diymultiblock.core.energy.capability.dmb;

import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.core.energy.IDMBEnergySink;
import chlorine.diymultiblock.core.energy.capability.EnergySink;

public class DMBEnergySink implements EnergySink {

    private final IDMBEnergySink receiver;
    private final ForgeDirection side;

    public DMBEnergySink(IDMBEnergySink receiver, ForgeDirection side) {
        this.receiver = receiver;
        this.side = side;
    }

    @Override
    public int insert(int amount, boolean simulate) {
        if (!canConnect()) {
            return 0;
        }
        return receiver.receiveEnergy(side, amount, simulate);
    }

    @Override
    public boolean canConnect() {
        return receiver.canConnectEnergy(side);
    }
}
