package chlorine.diymultiblock.integration.waila;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** The filled slots of an ME item port, carried from the server to its WAILA lines. */
public final class MeSlotLines {

    public static final int MAX_ENTRIES = 8;
    private static final String SLOTS = "meSlots";
    private static final String MORE = "meSlotsMore";
    private static final String COUNT = "n";

    private MeSlotLines() {}

    public static void write(NBTTagCompound tag, IInventory inv) {
        NBTTagList list = new NBTTagList();
        int more = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack == null || stack.stackSize <= 0) continue;
            if (list.tagCount() >= MAX_ENTRIES) {
                more++;
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            stack.writeToNBT(entry);
            entry.setInteger(COUNT, stack.stackSize);
            list.appendTag(entry);
        }
        tag.setTag(SLOTS, list);
        tag.setInteger(MORE, more);
    }

    /** One line per filled slot, then a line with the number left out. Nothing sent gives no lines. */
    public static List<String> lines(NBTTagCompound tag) {
        List<String> lines = new ArrayList<>();
        if (tag == null) return lines;
        NBTTagList list = tag.getTagList(SLOTS, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            ItemStack stack = ItemStack.loadItemStackFromNBT(entry);
            String name = stack == null ? "?" : stack.getDisplayName();
            lines.add(name + " x" + entry.getInteger(COUNT));
        }
        int more = tag.getInteger(MORE);
        if (more > 0) lines.add("+" + more);
        return lines;
    }
}
