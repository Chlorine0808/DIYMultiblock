package chlorine.diymultiblock.common.tile.container;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.item.ItemFluidCanister;
import chlorine.diymultiblock.core.gas.SmartGasTank;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

/**
 * A gas port's container slots move a gas item's whole contents or nothing (run/ingame_check 1-13): an input port
 * empties a full canister into its tank, an output port fills an empty one from its tank. The item's transfer rate
 * does not split a container over several steps.
 */
class GasContainersTest {

    private static Gas hydrogen;
    private static Gas oxygen;

    private final ItemFluidCanister canister = new ItemFluidCanister();

    /** A canister that moves at most 100 per call, as Mekanism's tanks do. */
    private final ItemFluidCanister slowCanister = new ItemFluidCanister() {

        @Override
        public int getRate(ItemStack container) {
            return 100;
        }
    };

    @BeforeAll
    static void registerGases() {
        hydrogen = GasRegistry.containsGas("dmbtest_h") ? GasRegistry.getGas("dmbtest_h")
            : GasRegistry.register(new Gas("dmbtest_h"));
        oxygen = GasRegistry.containsGas("dmbtest_o") ? GasRegistry.getGas("dmbtest_o")
            : GasRegistry.register(new Gas("dmbtest_o"));
    }

    private ItemStack holding(ItemFluidCanister item, Gas gas, int amount) {
        ItemStack stack = new ItemStack(item);
        item.addGas(stack, new GasStack(gas, amount));
        return stack;
    }

    private static SmartGasTank tankOf(Gas gas, int amount, int capacity) {
        SmartGasTank tank = new SmartGasTank(capacity);
        if (gas != null) tank.receive(new GasStack(gas, amount), true);
        return tank;
    }

    private static GasContainers.Source sourceOf(SmartGasTank tank) {
        return new GasContainers.Source() {

            @Override
            public GasStack peek() {
                return tank.getGas();
            }

            @Override
            public GasStack draw(int amount, boolean doDraw) {
                return tank.draw(amount, doDraw);
            }
        };
    }

    @Test
    void anInputPortEmptiesTheWholeCanister() {
        SmartGasTank tank = tankOf(null, 0, 4000);

        ContainerSlots.Moved moved = GasContainers.emptyInto(holding(canister, hydrogen, 500), tank::receive, true);

        assertNotNull(moved);
        assertNull(canister.getGas(moved.product));
        assertEquals(500, tank.getStored());
    }

    @Test
    void aSimulationLeavesBothSidesAlone() {
        SmartGasTank tank = tankOf(null, 0, 4000);
        ItemStack stack = holding(canister, hydrogen, 500);

        assertNotNull(GasContainers.emptyInto(stack, tank::receive, false));

        assertEquals(0, tank.getStored());
        assertEquals(500, canister.getGas(stack).amount);
    }

    @Test
    void anInputPortWaitsWhenTheWholeContentsDoNotFit() {
        SmartGasTank tank = tankOf(hydrogen, 700, 1000);

        assertNull(GasContainers.emptyInto(holding(canister, hydrogen, 500), tank::receive, true));
        assertEquals(700, tank.getStored());
    }

    @Test
    void anInputPortRefusesAnotherGas() {
        SmartGasTank tank = tankOf(hydrogen, 100, 1000);

        assertNull(GasContainers.emptyInto(holding(canister, oxygen, 500), tank::receive, true));
        assertEquals(100, tank.getStored());
    }

    @Test
    void aSlowItemIsStillEmptiedInOneStep() {
        SmartGasTank tank = tankOf(null, 0, 4000);

        ContainerSlots.Moved moved = GasContainers.emptyInto(holding(slowCanister, oxygen, 450), tank::receive, true);

        assertNull(slowCanister.getGas(moved.product));
        assertEquals(450, tank.getStored());
    }

    @Test
    void anOutputPortFillsTheCanisterToTheBrim() {
        SmartGasTank tank = tankOf(oxygen, 1500, 4000);

        ContainerSlots.Moved moved = GasContainers.fillFrom(new ItemStack(canister), sourceOf(tank), true);

        assertEquals(1000, canister.getGas(moved.product).amount);
        assertEquals(500, tank.getStored());
    }

    @Test
    void aSlowItemIsStillFilledInOneStep() {
        SmartGasTank tank = tankOf(oxygen, 1500, 4000);

        ContainerSlots.Moved moved = GasContainers.fillFrom(new ItemStack(slowCanister), sourceOf(tank), true);

        assertEquals(1000, slowCanister.getGas(moved.product).amount);
        assertEquals(500, tank.getStored());
    }

    @Test
    void anOutputPortWaitsUntilItHasAFullCanistersWorth() {
        SmartGasTank tank = tankOf(oxygen, 999, 4000);

        assertNull(GasContainers.fillFrom(new ItemStack(canister), sourceOf(tank), true));
        assertEquals(999, tank.getStored());
    }

    @Test
    void anOutputPortLeavesACanisterOfAnotherGas() {
        SmartGasTank tank = tankOf(oxygen, 1500, 4000);

        assertNull(GasContainers.fillFrom(holding(canister, hydrogen, 100), sourceOf(tank), true));
        assertEquals(1500, tank.getStored());
    }

    @Test
    void nothingHappensWithoutAGasItem() {
        SmartGasTank tank = tankOf(oxygen, 100, 1000);

        assertNull(GasContainers.fillFrom(null, sourceOf(tank), true));
        assertNull(GasContainers.emptyInto(null, tank::receive, true));
    }
}
