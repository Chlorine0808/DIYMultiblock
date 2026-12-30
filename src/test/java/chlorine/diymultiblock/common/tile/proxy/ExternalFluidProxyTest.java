package chlorine.diymultiblock.common.tile.proxy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;

/** AU25: the side search must not hand a tank a null fluid, which some of them cannot take. */
class ExternalFluidProxyTest {

    static class EastOnlyTank extends TileEntity implements IFluidHandler {

        boolean sawNull;

        @Override
        public int fill(ForgeDirection side, FluidStack resource, boolean doFill) {
            return side == ForgeDirection.EAST ? resource.amount : 0;
        }

        @Override
        public FluidStack drain(ForgeDirection side, FluidStack resource, boolean doDrain) {
            return null;
        }

        @Override
        public FluidStack drain(ForgeDirection side, int maxDrain, boolean doDrain) {
            return null;
        }

        @Override
        public boolean canFill(ForgeDirection side, Fluid fluid) {
            if (fluid == null) {
                sawNull = true;
                throw new NullPointerException("fluid");
            }
            return side == ForgeDirection.EAST;
        }

        @Override
        public boolean canDrain(ForgeDirection side, Fluid fluid) {
            if (fluid == null) {
                sawNull = true;
                throw new NullPointerException("fluid");
            }
            return false;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection side) {
            return new FluidTankInfo[0];
        }
    }

    @Test
    void theSideSearchFindsTheSideWithoutANullFluid() {
        EastOnlyTank tank = new EastOnlyTank();
        ExternalFluidProxy proxy = new ExternalFluidProxy(null, new ChunkCoordinates(0, 0, 0), EnumIO.BOTH);
        proxy.setTargetTileEntity(tank);
        Fluid water = new Fluid("dmbtest_proxy_water");

        assertTrue(proxy.canFill(ForgeDirection.UNKNOWN, water));
        assertFalse(proxy.canDrain(ForgeDirection.UNKNOWN, water));
        assertFalse(tank.sawNull);
    }
}
