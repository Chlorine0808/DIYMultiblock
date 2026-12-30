package chlorine.diymultiblock.integration.waila;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.item.output.TEItemOutputPortME;

/**
 * TB1: WAILA shows what an ME item port holds from what the server sent, since the client's slots are not synced
 * while nothing changes. Only filled slots go in, with their real count, and a long list is cut short with the
 * number left out.
 */
class MeSlotLinesTest {

    private static final Item ITEM = new Item();

    /** The slot count of a real port comes from the config; the test sets its own. */
    private static IInventory port(int... counts) {
        ItemStack[] stacks = new ItemStack[counts.length];
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) stacks[i] = new ItemStack(ITEM, counts[i]);
        }
        return new TEItemOutputPortME() {

            @Override
            public int getSizeInventory() {
                return stacks.length;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return stacks[slot];
            }
        };
    }

    private static NBTTagList entries(NBTTagCompound tag) {
        return tag.getTagList("meSlots", 10);
    }

    @Test
    void onlyFilledSlotsAreWrittenWithTheirCounts() {
        NBTTagCompound tag = new NBTTagCompound();

        MeSlotLines.write(tag, port(0, 5, 0, 64));

        assertEquals(2, entries(tag).tagCount());
        assertEquals(
            5,
            entries(tag).getCompoundTagAt(0)
                .getInteger("n"));
        assertEquals(
            64,
            entries(tag).getCompoundTagAt(1)
                .getInteger("n"));
        assertEquals(0, tag.getInteger("meSlotsMore"));
    }

    @Test
    void aLongListIsCutAndCountsTheRest() {
        int[] counts = new int[MeSlotLines.MAX_ENTRIES + 3];
        java.util.Arrays.fill(counts, 1);
        NBTTagCompound tag = new NBTTagCompound();

        MeSlotLines.write(tag, port(counts));

        assertEquals(MeSlotLines.MAX_ENTRIES, entries(tag).tagCount());
        assertEquals(3, tag.getInteger("meSlotsMore"));
    }
}
