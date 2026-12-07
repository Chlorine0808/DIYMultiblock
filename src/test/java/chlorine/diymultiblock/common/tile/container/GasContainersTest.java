package chlorine.diymultiblock.common.tile.gas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.item.ItemFluidCanister;
import chlorine.diymultiblock.core.gas.SmartGasTank;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

/**
 * A gas port's canister slot (run/ingame_check_release_2026-12-06.md K-C4): an input port empties the canister into
 * its tank, an output port fills the canister from its tank. Nothing is made or lost on the way.
 */
class GasItemSlotTest {

    private static Gas hydrogen;
    private static Gas oxygen;

    private final ItemFluidCanister canister = new ItemFluidCanister();

    @BeforeAll
    static void registerGases() {
        hydrogen = GasRegistry.containsGas("dmbtest_h") ? GasRegistry.getGas("dmbtest_h")
            : GasRegistry.register(new Gas("dmbtest_h"));
        oxygen = GasRegistry.containsGas("dmbtest_o") ? GasRegistry.getGas("dmbtest_o")
            : GasRegistry.register(new Gas("dmbtest_o"));
    }

    private ItemStack holding(Gas gas, int amount) {
        ItemStack stack = new ItemStack(canister);
        canister.addGas(stack, new GasStack(gas, amount));
        return stack;
    }

    @Test
    void anInputPortEmptiesTheCanisterAsFarAsItsTankHasRoom() {
        SmartGasTank tank = new SmartGasTank(1000);
        tank.receive(new GasStack(hydrogen, 700), true);
        ItemStack stack = holding(hydrogen, 500);

        assertTrue(GasItemSlot.empty(stack, tank));

        assertEquals(1000, tank.getStored());
        assertEquals(200, canister.getGas(stack).amount);
        assertFalse(GasItemSlot.empty(stack, tank));
    }

    @Test
    void anInputPortRefusesAnotherGas() {
        SmartGasTank tank = new SmartGasTank(1000);
        tank.receive(new GasStack(hydrogen, 100), true);
        ItemStack stack = holding(oxygen, 500);

        assertFalse(GasItemSlot.empty(stack, tank));
        assertEquals(500, canister.getGas(stack).amount);
        assertEquals(100, tank.getStored());
    }

    @Test
    void anOutputPortFillsTheCanisterFromItsTank() {
        SmartGasTank tank = new SmartGasTank(4000);
        tank.receive(new GasStack(oxygen, 1500), true);
        ItemStack stack = new ItemStack(canister);

        assertTrue(GasItemSlot.fill(stack, tank));

        assertEquals(1000, canister.getGas(stack).amount);
        assertEquals(500, tank.getStored());
        assertFalse(GasItemSlot.fill(stack, tank));
    }

    @Test
    void nothingHappensWithoutAGasItem() {
        SmartGasTank tank = new SmartGasTank(1000);
        tank.receive(new GasStack(oxygen, 100), true);

        assertFalse(GasItemSlot.fill(null, tank));
        assertFalse(GasItemSlot.empty(null, tank));
    }
}
