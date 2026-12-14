package chlorine.diymultiblock.core.energy.capability.dmb;

import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.core.energy.IDMBEnergySource;
import chlorine.diymultiblock.core.energy.capability.EnergySource;

public class DMBEnergySource implements EnergySource {

    private final IDMBEnergySource provider;
    private final ForgeDirection side;

    public DMBEnergySource(IDMBEnergySource provider, ForgeDirection side) {
        this.provider = provider;
        this.side = side;
    }

    @Override
    public int extract(int amount, boolean simulate) {
        if (!canConnect()) {
            return 0;
        }
        return provider.extractEnergy(side, amount, simulate);
    }

    @Override
    public boolean canConnect() {
        return provider.canConnectEnergy(side);
    }
}
