package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

/**
 * Empty canisters stack (run/ingame_check_release.md C3); a filled one does not. Filling through
 * IFluidContainerItem refuses a stack, but FluidStack needs the fluid registry, so that part is
 * left to the game.
 */
class ItemFluidCanisterStackTest {

    private final ItemFluidCanister canister = new ItemFluidCanister();

    @Test
    void emptyCanistersStackButFilledOnesDoNot() {
        ItemStack empty = new ItemStack(canister);
        ItemStack filled = new ItemStack(canister);
        filled.setTagCompound(new NBTTagCompound());
        filled.stackTagCompound.setTag("Fluid", new NBTTagCompound());

        assertEquals(ItemFluidCanister.EMPTY_STACK_SIZE, canister.getItemStackLimit(empty));
        assertEquals(1, canister.getItemStackLimit(filled));
    }

    @Test
    void takeOneLeavesTheRestOfTheStack() {
        ItemStack stack = new ItemStack(canister, 4);

        ItemStack one = ItemFluidCanister.takeOne(stack);

        assertEquals(1, one.stackSize);
        assertEquals(3, stack.stackSize);
    }
}
