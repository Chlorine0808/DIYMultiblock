package chlorine.diymultiblock.integration.waila;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;

import chlorine.diymultiblock.common.tile.me.MeOutbox;
import chlorine.diymultiblock.util.LangHelpers;

/** What an ME output port could not hand to its network, carried from the server to its WAILA lines. */
public final class MeWaitingLines {

    public static final int MAX_ENTRIES = 4;
    private static final String WAITING = "meWaiting";
    private static final String MORE = "meWaitingMore";
    private static final String COUNT = "n";
    private static final String FLUID = "fluid";

    private MeWaitingLines() {}

    public static void writeItems(NBTTagCompound tag, MeOutbox<ItemStack> outbox) {
        outbox.forEach((kind, amount) -> append(tag, kind.writeToNBT(new NBTTagCompound()), amount));
    }

    public static void writeFluids(NBTTagCompound tag, MeOutbox<FluidStack> outbox) {
        outbox.forEach((kind, amount) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag(FLUID, kind.writeToNBT(new NBTTagCompound()));
            append(tag, entry, amount);
        });
    }

    private static void append(NBTTagCompound tag, NBTTagCompound entry, long amount) {
        NBTTagList list = tag.getTagList(WAITING, 10);
        if (list.tagCount() >= MAX_ENTRIES) {
            tag.setInteger(MORE, tag.getInteger(MORE) + 1);
            return;
        }
        entry.setLong(COUNT, amount);
        list.appendTag(entry);
        tag.setTag(WAITING, list);
    }

    /** One line per kind, then a line with the number left out. Nothing sent gives no lines. */
    public static List<String> lines(NBTTagCompound tag) {
        List<String> lines = new ArrayList<>();
        if (tag == null) return lines;
        NBTTagList list = tag.getTagList(WAITING, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            lines.add("§e" + LangHelpers.localize("waila.me.waiting", describe(list.getCompoundTagAt(i))));
        }
        int more = tag.getInteger(MORE);
        if (more > 0) lines.add("§e+" + more);
        return lines;
    }

    private static String describe(NBTTagCompound entry) {
        long amount = entry.getLong(COUNT);
        if (entry.hasKey(FLUID)) {
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(entry.getCompoundTag(FLUID));
            return (fluid == null ? "?" : fluid.getLocalizedName()) + " " + amount + " mB";
        }
        ItemStack stack = ItemStack.loadItemStackFromNBT(entry);
        return (stack == null ? "?" : stack.getDisplayName()) + " x" + amount;
    }
}
