package chlorine.diymultiblock.common.tile.container;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

/**
 * The two container slots of a fluid or gas port (run/ingame_check 1-13): a container goes in one slot, is handled one
 * at a time, and what comes out lands in the other slot, stacking there. Nothing moves when the result has nowhere to
 * go.
 */
class ContainerSlotsTest {

    private final Item full = new Item();
    private final Item empty = new Item();
    private final ItemStack[] stacks = new ItemStack[2];
    private final ContainerSlots slots = new ContainerSlots(
        stack -> stack.getItem() == full,
        new ContainerSlots.Storage() {

            @Override
            public ItemStack get(int slot) {
                return stacks[slot];
            }

            @Override
            public void set(int slot, ItemStack stack) {
                stacks[slot] = stack;
            }
        });

    /** Turns one full container into one empty container and counts the real transfers. */
    private final class Emptier implements ContainerSlots.Transfer {

        int done;
        boolean refuse;

        @Override
        public ContainerSlots.Moved apply(ItemStack one, boolean doTransfer) {
            assertEquals(1, one.stackSize);
            if (refuse) return null;
            if (doTransfer) done++;
            return new ContainerSlots.Moved(new ItemStack(empty));
        }
    }

    @Test
    void oneContainerOfAStackIsHandledPerStep() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 3));
        Emptier emptier = new Emptier();

        assertTrue(slots.step(emptier));

        assertEquals(1, emptier.done);
        assertEquals(2, slots.getStackInSlot(ContainerSlots.IN).stackSize);
        assertSame(
            empty,
            slots.getStackInSlot(ContainerSlots.OUT)
                .getItem());
        assertEquals(1, slots.getStackInSlot(ContainerSlots.OUT).stackSize);
    }

    @Test
    void resultsStackInTheOutSlotUntilTheInSlotRunsOut() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 2));
        Emptier emptier = new Emptier();

        assertTrue(slots.step(emptier));
        assertTrue(slots.step(emptier));
        assertFalse(slots.step(emptier));

        assertNull(slots.getStackInSlot(ContainerSlots.IN));
        assertEquals(2, slots.getStackInSlot(ContainerSlots.OUT).stackSize);
    }

    @Test
    void nothingMovesWhenTheOutSlotHoldsSomethingElse() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 1));
        slots.setStackInSlot(ContainerSlots.OUT, new ItemStack(full, 1));
        Emptier emptier = new Emptier();

        assertFalse(slots.step(emptier));

        assertEquals(0, emptier.done);
        assertEquals(1, slots.getStackInSlot(ContainerSlots.IN).stackSize);
    }

    @Test
    void nothingMovesWhenTheOutSlotIsFull() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 1));
        slots.setStackInSlot(ContainerSlots.OUT, new ItemStack(empty, 64));
        Emptier emptier = new Emptier();

        assertFalse(slots.step(emptier));
        assertEquals(0, emptier.done);
    }

    @Test
    void nothingMovesWhenTheTransferRefuses() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 1));
        Emptier emptier = new Emptier();
        emptier.refuse = true;

        assertFalse(slots.step(emptier));
        assertEquals(1, slots.getStackInSlot(ContainerSlots.IN).stackSize);
        assertNull(slots.getStackInSlot(ContainerSlots.OUT));
    }

    @Test
    void aContainerUsedUpLeavesNothingBehind() {
        slots.setStackInSlot(ContainerSlots.IN, new ItemStack(full, 1));

        assertTrue(slots.step((one, doTransfer) -> new ContainerSlots.Moved(null)));

        assertNull(slots.getStackInSlot(ContainerSlots.IN));
        assertNull(slots.getStackInSlot(ContainerSlots.OUT));
    }

    @Test
    void automationPutsOnlyIntoTheInSlotAndTakesOnlyFromTheOutSlot() {
        ItemStack fullStack = new ItemStack(full);

        assertTrue(slots.canInsertItem(ContainerSlots.IN, fullStack, 0));
        assertFalse(slots.canInsertItem(ContainerSlots.IN, new ItemStack(empty), 0));
        assertFalse(slots.canInsertItem(ContainerSlots.OUT, fullStack, 0));
        assertTrue(slots.canExtractItem(ContainerSlots.OUT, fullStack, 0));
        assertFalse(slots.canExtractItem(ContainerSlots.IN, fullStack, 0));
    }
}
