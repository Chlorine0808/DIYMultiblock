package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.common.tile.proxy.ExternalGasProxy;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasHandler;

/**
 * AU20: a Mekanism machine reports no tanks, so the room for an output into it comes from a simulated receive, not
 * from tank info.
 */
class GasOutputExternalTest {

    private static final String NAME = "dmbtest_out_h";

    @BeforeAll
    static void registerGas() {
        if (!GasRegistry.containsGas(NAME)) GasRegistry.register(new Gas(NAME));
    }

    /** Has room for 300 on every side and holds what it is given. */
    static class Machine extends TileEntity implements IGasHandler {

        int held;

        @Override
        public int receiveGas(ForgeDirection side, GasStack stack, boolean doTransfer) {
            int taken = Math.min(300 - held, stack.amount);
            if (doTransfer) held += taken;
            return taken;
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
            return null;
        }

        @Override
        public boolean canReceiveGas(ForgeDirection side, Gas gas) {
            return true;
        }

        @Override
        public boolean canDrawGas(ForgeDirection side, Gas gas) {
            return false;
        }
    }

    private static List<IModularPort> portOf(Machine machine) {
        ExternalGasProxy proxy = new ExternalGasProxy(null, new ChunkCoordinates(0, 0, 0), EnumIO.OUTPUT);
        proxy.setTargetTileEntity(machine);
        return Collections.singletonList(proxy);
    }

    @Test
    void theRoomOfAMachineWithoutTankInfoComesFromASimulatedReceive() {
        List<IModularPort> ports = portOf(new Machine());

        assertTrue(new GasOutput(NAME, 300).checkCapacity(ports, 1, null));
        assertFalse(new GasOutput(NAME, 301).checkCapacity(ports, 1, null));
    }

    @Test
    void applyFillsTheMachine() {
        Machine machine = new Machine();

        new GasOutput(NAME, 120).apply(portOf(machine), 1, null);

        assertTrue(machine.held == 120);
    }

    @Test
    void theClaimSeesTheSameRoom() {
        List<IModularPort> ports = portOf(new Machine());
        PortClaims claims = new PortClaims();

        assertTrue(new GasOutput(NAME, 300).claim(ports, 1, null, claims));
        assertFalse(new GasOutput(NAME, 1).claim(ports, 1, null, claims));
    }
}
