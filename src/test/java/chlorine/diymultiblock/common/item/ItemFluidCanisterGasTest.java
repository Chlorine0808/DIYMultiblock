package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

/** The canister carries one Mekanism gas instead of a fluid (run/ingame_check_release.md C3). */
class ItemFluidCanisterGasTest {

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

    @Test
    void fillsUpToOneBucket() {
        ItemStack stack = new ItemStack(canister);

        assertEquals(1000, canister.addGas(stack, new GasStack(hydrogen, 1500)));

        assertEquals(1000, canister.getGas(stack).amount);
        assertEquals(0, canister.addGas(stack, new GasStack(hydrogen, 1)));
    }

    @Test
    void keepsToOneGasAndNeverMixesWithAFluid() {
        ItemStack gas = new ItemStack(canister);
        canister.addGas(gas, new GasStack(hydrogen, 100));
        assertFalse(canister.canReceiveGas(gas, oxygen));
        assertEquals(0, canister.addGas(gas, new GasStack(oxygen, 100)));

        ItemStack fluid = new ItemStack(canister);
        fluid.setTagCompound(new NBTTagCompound());
        fluid.stackTagCompound.setTag("Fluid", new NBTTagCompound());
        assertEquals(0, canister.addGas(fluid, new GasStack(hydrogen, 100)));
    }

    @Test
    void refusesToFillAStackOfEmptyCanisters() {
        ItemStack stack = new ItemStack(canister, 3);

        assertEquals(0, canister.addGas(stack, new GasStack(hydrogen, 100)));
    }

    @Test
    void drainingTheLastGasLeavesAnEmptyCanister() {
        ItemStack stack = new ItemStack(canister);
        canister.addGas(stack, new GasStack(hydrogen, 300));

        GasStack taken = canister.removeGas(stack, 500);

        assertEquals(300, taken.amount);
        assertTrue(taken.isGasEqual(new GasStack(hydrogen, 1)));
        assertNull(canister.getGas(stack));
        assertNull(stack.stackTagCompound);
    }

    @Test
    void otherModsCannotDrawGasFromAStack() {
        ItemStack one = new ItemStack(canister);
        canister.addGas(one, new GasStack(hydrogen, 500));
        ItemStack stack = one.copy();
        stack.stackSize = 2;

        assertNull(canister.removeGas(stack, 100));
        assertEquals(500, canister.getGas(stack).amount);
    }
}
