package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

/**
 * Canisters stack to 64, filled ones too as long as they hold the same (run/ingame_check_release_2026-12-06.md K-C1;
 * Minecraft only merges stacks whose NBT is equal). Other mods filling or draining through IFluidContainerItem must not
 * touch a stack, or one fill would land in every canister. FluidStack needs the fluid registry, so filling is left to
 * the game.
 */
class ItemFluidCanisterStackTest {

    private final ItemFluidCanister canister = new ItemFluidCanister();

    private static ItemStack filled(ItemFluidCanister canister, int size) {
        ItemStack filled = new ItemStack(canister, size);
        filled.setTagCompound(new NBTTagCompound());
        filled.stackTagCompound.setTag("Fluid", new NBTTagCompound());
        return filled;
    }

    @Test
    void emptyAndFilledCanistersBothStackTo64() {
        assertEquals(64, canister.getItemStackLimit(new ItemStack(canister)));
        assertEquals(64, canister.getItemStackLimit(filled(canister, 1)));
    }

    @Test
    void otherModsCannotDrainAStack() {
        ItemStack stack = filled(canister, 2);

        assertNull(canister.drain(stack, 1000, true));
        assertEquals(2, stack.stackSize);
    }

    @Test
    void takeOneLeavesTheRestOfTheStack() {
        ItemStack stack = new ItemStack(canister, 4);

        ItemStack one = ItemFluidCanister.takeOne(stack);

        assertEquals(1, one.stackSize);
        assertEquals(3, stack.stackSize);
    }
}
