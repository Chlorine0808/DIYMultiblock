package chlorine.diymultiblock.common.tile.gas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.gas.input.TEMultiGasInputPort;
import chlorine.diymultiblock.common.tile.gas.output.TEMultiGasOutputPort;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

/**
 * A multi gas port (2026-12-07 decisions 1 and 3): gases take a tank each, one gas may spread over tanks, a recipe can
 * ask for one gas by name, and the tanks survive a save. Tier 1 tanks hold 1000 each.
 */
class MultiGasPortTest {

    private static final ForgeDirection ANY = ForgeDirection.UNKNOWN;
    private static Gas hydrogen;
    private static Gas oxygen;

    @BeforeAll
    static void registerGases() {
        hydrogen = GasRegistry.containsGas("dmbtest_h") ? GasRegistry.getGas("dmbtest_h")
            : GasRegistry.register(new Gas("dmbtest_h"));
        oxygen = GasRegistry.containsGas("dmbtest_o") ? GasRegistry.getGas("dmbtest_o")
            : GasRegistry.register(new Gas("dmbtest_o"));
    }

    private static String contents(AbstractMultiGasPortTE port) {
        StringBuilder sb = new StringBuilder();
        for (GasTankInfo info : port.getTankInfo(ANY)) {
            GasStack g = info.gas;
            sb.append(g == null || g.amount <= 0 ? "-" : g.getGas() == hydrogen ? "H" + g.amount : "O" + g.amount)
                .append(' ');
        }
        return sb.toString()
            .trim();
    }

    @Test
    void gasesTakeATankEachAndOneGasSpreads() {
        TEMultiGasInputPort port = new TEMultiGasInputPort(0, 3);

        assertEquals(300, port.receiveGas(ANY, new GasStack(oxygen, 300), true));
        assertEquals(1500, port.receiveGas(ANY, new GasStack(hydrogen, 1500), true));

        assertEquals("O300 H1000 H500", contents(port));
    }

    @Test
    void aRecipeDrawsTheGasItNamesFromEveryTankHoldingIt() {
        TEMultiGasInputPort port = new TEMultiGasInputPort(0, 3);
        port.receiveGas(ANY, new GasStack(hydrogen, 1500), true);
        port.receiveGas(ANY, new GasStack(oxygen, 300), true);

        GasStack drawn = port.drawGas(ANY, new GasStack(hydrogen, 1200), true);

        assertSame(hydrogen, drawn.getGas());
        assertEquals(1200, drawn.amount);
        assertEquals("- H300 O300", contents(port));
        assertEquals(300, port.drawGas(ANY, new GasStack(oxygen, 1000), false).amount);
    }

    @Test
    void aGasThatFitsNoTankIsRefused() {
        TEMultiGasInputPort port = new TEMultiGasInputPort(0, 1);
        port.receiveGas(ANY, new GasStack(hydrogen, 100), true);

        assertEquals(0, port.receiveGas(ANY, new GasStack(oxygen, 100), true));
    }

    @Test
    void anOutputPortHandsOutThePickedTank() {
        TEMultiGasOutputPort port = new TEMultiGasOutputPort(0, 2);
        port.internalReceiveGas(new GasStack(hydrogen, 400), true);
        port.internalReceiveGas(new GasStack(oxygen, 600), true);

        assertSame(
            hydrogen,
            port.internalDrawGas(100, false)
                .getGas());
        port.setSelectedTank(1);
        assertSame(
            oxygen,
            port.internalDrawGas(100, false)
                .getGas());
    }

    @Test
    void theTanksSurviveASave() {
        TEMultiGasInputPort port = new TEMultiGasInputPort(0, 3);
        port.receiveGas(ANY, new GasStack(oxygen, 300), true);
        port.receiveGas(ANY, new GasStack(hydrogen, 1500), true);
        NBTTagCompound tag = new NBTTagCompound();
        port.writeCommon(tag);

        TEMultiGasInputPort loaded = new TEMultiGasInputPort();
        loaded.readCommon(tag);

        assertEquals(3, loaded.getTankCount());
        assertEquals("O300 H1000 H500", contents(loaded));
    }
}
