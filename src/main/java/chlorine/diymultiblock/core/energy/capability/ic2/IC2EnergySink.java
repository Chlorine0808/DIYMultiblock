package chlorine.diymultiblock.core.energy.capability.ic2;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.energy.capability.EnergyIO;
import ic2.api.energy.tile.IEnergySink;

public class IC2EnergySink implements EnergyIO {

    /** Keeps a double's rounding error from being charged as another RF. */
    private static final double ROUNDING_ERROR = 1e-6;

    private final TileEntity tile;
    private final ForgeDirection side;

    public IC2EnergySink(TileEntity tile, ForgeDirection side) {
        this.tile = tile;
        this.side = side;
    }

    @Override
    public int insert(int amount, boolean simulate) {
        if (!(tile instanceof IEnergySink sink) || !canConnect()) {
            return 0;
        }
        // IC2's storages swallow a whole packet once they have any room, so only what they ask for is offered.
        int offered = (int) Math.min(amount, sink.getDemandedEnergy() * MachineryConfig.rftToEU);
        if (offered <= 0) {
            return 0;
        }
        if (simulate) {
            return offered;
        }
        double eu = (double) offered / MachineryConfig.rftToEU;
        // injectEnergy returns what did NOT fit.
        double placed = eu - sink.injectEnergy(side, eu, 0);
        // A part of an RF counts as a whole one, so the rounding never makes energy.
        int used = (int) Math.ceil(placed * MachineryConfig.rftToEU - ROUNDING_ERROR);
        return Math.max(0, Math.min(offered, used));
    }

    @Override
    public boolean canConnect() {
        if (!(tile instanceof IEnergySink sink)) {
            return false;
        }
        return sink.acceptsEnergyFrom(tile, side);
    }

    @Override
    public int extract(int amount, boolean simulate) {
        return 0;
    }
}
