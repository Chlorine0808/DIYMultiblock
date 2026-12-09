package chlorine.diymultiblock.client.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import codechicken.nei.NEIClientUtils;

/** The raw NBT of an output, under its tooltip while Shift is held (C3). */
public final class NeiNbtTooltip {

    private static final int LINE_LENGTH = 48;
    private static final int MAX_LINES = 12;

    private NeiNbtTooltip() {}

    public static void add(ItemStack stack, List<String> tip) {
        add(stack, tip, NEIClientUtils.shiftKey());
    }

    static void add(ItemStack stack, List<String> tip, boolean shift) {
        NBTTagCompound rest = leftOver(stack == null ? null : stack.getTagCompound());
        if (rest == null) return;
        if (!shift) {
            tip.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("diymultiblock.nei.nbt_hint"));
            return;
        }
        List<String> lines = split(rest.toString(), LINE_LENGTH);
        for (int i = 0; i < lines.size() && i < MAX_LINES; i++) tip.add(EnumChatFormatting.DARK_GRAY + lines.get(i));
        if (lines.size() > MAX_LINES) tip.add(EnumChatFormatting.DARK_GRAY + "...");
    }

    /** The tag without what the tooltip already shows (name, lore, enchantments); null for nothing left. */
    static NBTTagCompound leftOver(NBTTagCompound tag) {
        if (tag == null) return null;
        NBTTagCompound rest = (NBTTagCompound) tag.copy();
        rest.removeTag("display");
        rest.removeTag("ench");
        rest.removeTag("StoredEnchantments");
        return rest.hasNoTags() ? null : rest;
    }

    static List<String> split(String text, int length) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < text.length(); i += length)
            lines.add(text.substring(i, Math.min(text.length(), i + length)));
        return lines;
    }
}
