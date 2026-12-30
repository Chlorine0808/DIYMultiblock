package chlorine.diymultiblock.common.tile.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import mekanism.api.gas.GasTankInfo;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.IGasTankInfoProvider;

/**
 * AU20 and AU25: a Mekanism machine implements Mekanism's IGasHandler, not DMB's, so the proxy must delegate to that
 * type. The side search must not hand a machine a null gas, which some of them cannot take.
 * <p>
 * TC2: Mekanism's own gas tank answers every drawGas with null - it only pushes gas out of its ejecting sides - while
 * canDrawGas says yes. An INPUT gas tank behind the proxy gave a recipe nothing. The tank hands out its GasTank through
 * getTankInfo, and the proxy draws from that when the handler draws nothing.
 */
class ExternalGasProxyTest {

    private static Gas hydrogen;

    @BeforeAll
    static void registerGas() {
        hydrogen = GasRegistry.containsGas("dmbtest_proxy_h") ? GasRegistry.getGas("dmbtest_proxy_h")
            : GasRegistry.register(new Gas("dmbtest_proxy_h"));
    }

    /** Takes hydrogen on the east side only, and throws on a null gas the way a careless machine would. */
    static class EastOnlyMachine extends TileEntity implements IGasHandler {

        int received;
        boolean sawNull;

        @Override
        public int receiveGas(ForgeDirection side, GasStack stack, boolean doTransfer) {
            if (side != ForgeDirection.EAST) return 0;
            if (doTransfer) received += stack.amount;
            return stack.amount;
        }

        @Override
        public int receiveGas(ForgeDirection side, GasStack stack) {
            return receiveGas(side, stack, true);
        }

        @Override
        public GasStack drawGas(ForgeDirection side, int amount, boolean doTransfer) {
            return side == ForgeDirection.EAST ? new GasStack(hydrogen, amount) : null;
        }

        @Override
        public GasStack drawGas(ForgeDirection side, int amount) {
            return drawGas(side, amount, true);
        }

        @Override
        public boolean canReceiveGas(ForgeDirection side, Gas gas) {
            if (gas == null) {
                sawNull = true;
                throw new NullPointerException("gas");
            }
            return side == ForgeDirection.EAST;
        }

        @Override
        public boolean canDrawGas(ForgeDirection side, Gas gas) {
            if (gas == null) {
                sawNull = true;
                throw new NullPointerException("gas");
            }
            return side == ForgeDirection.EAST;
        }
    }

    /** Mekanism's TileEntityGasTank as it behaves: drawGas gives nothing, canDrawGas asks the tank. */
    static class MekanismGasTank extends TileEntity implements IGasHandler, IGasTankInfoProvider {

        final GasTank gasTank = new GasTank(64000);

        @Override
        public int receiveGas(ForgeDirection side, GasStack stack, boolean doTransfer) {
            return gasTank.receive(stack, doTransfer);
        }

        @Override
        public int receiveGas(ForgeDirection side, GasStack stack) {
            return receiveGas(side, stack, true);
        }

        @Override
        public GasStack drawGas(ForgeDirection side, int amount, boolean doTransfer) {
            return null;
        }

        @Override
        public GasStack drawGas(ForgeDirection side, int amount) {
            return drawGas(side, amount, true);
        }

        @Override
        public boolean canDrawGas(ForgeDirection side, Gas type) {
            return gasTank.canDraw(type);
        }

        @Override
        public boolean canReceiveGas(ForgeDirection side, Gas type) {
            return gasTank.canReceive(type);
        }

        @Override
        public GasTankInfo[] getTankInfo() {
            return new GasTankInfo[] { gasTank };
        }
    }

    private static ExternalGasProxy proxyOf(TileEntity machine) {
        ExternalGasProxy proxy = new ExternalGasProxy(null, new ChunkCoordinates(0, 0, 0), EnumIO.BOTH);
        proxy.setTargetTileEntity(machine);
        return proxy;
    }

    @Test
    void aMekanismMachineIsReachedThroughTheProxy() {
        EastOnlyMachine machine = new EastOnlyMachine();
        ExternalGasProxy proxy = proxyOf(machine);

        assertTrue(proxy.canReceiveGas(ForgeDirection.UNKNOWN, hydrogen));
        assertEquals(500, proxy.receiveGas(ForgeDirection.UNKNOWN, new GasStack(hydrogen, 500), true));
        assertEquals(500, machine.received);
        assertTrue(proxy.canDrawGas(ForgeDirection.UNKNOWN, hydrogen));
    }

    @Test
    void theSideSearchNeverHandsTheMachineANullGas() {
        EastOnlyMachine machine = new EastOnlyMachine();
        ExternalGasProxy proxy = proxyOf(machine);

        proxy.receiveGas(ForgeDirection.UNKNOWN, new GasStack(hydrogen, 10), false);
        proxy.canReceiveGas(ForgeDirection.UNKNOWN, hydrogen);
        proxy.canDrawGas(ForgeDirection.UNKNOWN, hydrogen);

        assertFalse(machine.sawNull);
    }

    @Test
    void aDrawWithNoGasNamedSkipsTheSideThatThrows() {
        EastOnlyMachine machine = new EastOnlyMachine();
        ExternalGasProxy proxy = proxyOf(machine);

        GasStack drawn = proxy.drawGas(ForgeDirection.UNKNOWN, 100, false);

        assertEquals(100, drawn.amount);
    }

    @Test
    void aMekanismGasTankThatOnlyPushesIsStillDrawnFrom() {
        MekanismGasTank tank = new MekanismGasTank();
        tank.gasTank.setGas(new GasStack(hydrogen, 3000));
        ExternalGasProxy proxy = proxyOf(tank);

        GasStack simulated = proxy.drawGas(ForgeDirection.UNKNOWN, 1000, false);
        assertEquals(1000, simulated.amount);
        assertEquals(3000, tank.gasTank.getStored(), "a simulated draw leaves the tank alone");

        GasStack drawn = proxy.drawGas(ForgeDirection.UNKNOWN, 1000, true);
        assertEquals(hydrogen, drawn.getGas());
        assertEquals(1000, drawn.amount);
        assertEquals(2000, tank.gasTank.getStored());
    }

    @Test
    void anEmptyMekanismGasTankGivesNothing() {
        ExternalGasProxy proxy = proxyOf(new MekanismGasTank());

        assertNull(proxy.drawGas(ForgeDirection.UNKNOWN, 1000, false));
    }
}
