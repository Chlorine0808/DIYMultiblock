package chlorine.diymultiblock.common.tile.container;

import java.util.function.Predicate;

import net.minecraft.item.ItemStack;

/**
 * A port's two container slots: containers go in {@link #IN}, are handled one at a time, and come out in {@link #OUT}.
 * The stacks live in the port's item handler, reached through {@link Storage}.
 */
public final class ContainerSlots {

    public static final int IN = 0;
    public static final int OUT = 1;
    private static final int[] BOTH = { IN, OUT };

    /** Moves the contents of one container; returns null when it cannot. */
    public interface Transfer {

        Moved apply(ItemStack one, boolean doTransfer);
    }

    /** What a handled container became; a null product means the container was used up. */
    public static final class Moved {

        public final ItemStack product;

        public Moved(ItemStack product) {
            this.product = product;
        }
    }

    /** Where the two stacks are kept. */
    public interface Storage {

        ItemStack get(int slot);

        void set(int slot, ItemStack stack);
    }

    private final Predicate<ItemStack> accepts;
    private final Storage storage;

    public ContainerSlots(Predicate<ItemStack> accepts, Storage storage) {
        this.accepts = accepts;
        this.storage = storage;
    }

    public ItemStack getStackInSlot(int slot) {
        ItemStack stack = storage.get(slot);
        return stack == null || stack.stackSize <= 0 ? null : stack;
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        storage.set(slot, stack == null || stack.stackSize <= 0 ? null : stack);
    }

    public boolean accepts(ItemStack stack) {
        return stack != null && accepts.test(stack);
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == IN && accepts(stack);
    }

    /** Handles the first container in {@link #IN}; returns true when it moved anything. */
    public boolean step(Transfer transfer) {
        ItemStack in = getStackInSlot(IN);
        if (in == null) return false;
        ItemStack one = in.copy();
        one.stackSize = 1;
        Moved simulated = transfer.apply(one.copy(), false);
        if (simulated == null || !fitsOut(simulated.product)) return false;
        Moved moved = transfer.apply(one.copy(), true);
        if (moved == null) return false;
        ItemStack rest = in.copy();
        rest.stackSize--;
        setStackInSlot(IN, rest);
        putOut(moved.product);
        return true;
    }

    private boolean fitsOut(ItemStack product) {
        if (product == null) return true;
        ItemStack out = getStackInSlot(OUT);
        if (out == null) return true;
        return sameKind(out, product) && out.stackSize + product.stackSize <= out.getMaxStackSize();
    }

    private void putOut(ItemStack product) {
        if (product == null) return;
        ItemStack out = getStackInSlot(OUT);
        if (out == null) {
            setStackInSlot(OUT, product.copy());
            return;
        }
        ItemStack grown = out.copy();
        grown.stackSize += product.stackSize;
        setStackInSlot(OUT, grown);
    }

    private static boolean sameKind(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }

    // ========== ISidedInventory helpers for the owning tile entity ==========

    public int[] accessibleSlots() {
        return BOTH;
    }

    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValid(slot, stack);
    }

    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot == OUT;
    }

    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || amount <= 0) return null;
        ItemStack taken = stack.copy();
        taken.stackSize = Math.min(amount, stack.stackSize);
        ItemStack rest = stack.copy();
        rest.stackSize -= taken.stackSize;
        setStackInSlot(slot, rest);
        return taken;
    }
}
