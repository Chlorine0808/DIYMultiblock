package chlorine.diymultiblock.common.item;

import java.util.Locale;
import java.util.function.BooleanSupplier;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.config.MachineryConfig;

/** The dye a port painter stores, in mB per colour. */
final class PainterDye {

    private static final String DYE = "dye";
    private static final String FLUID_PREFIX = "dye_";

    private PainterDye() {}

    /** The amounts come from the config; by default one dye item paints eight times, as it dyes eight glass blocks. */
    static int capacity() {
        return Math.max(1, MachineryConfig.painterDyeCapacity);
    }

    static int perPaint() {
        return Math.max(0, MachineryConfig.painterDyePerPaint);
    }

    static int perDyeItem() {
        return Math.max(1, MachineryConfig.painterDyePerDyeItem);
    }

    static int amount(ItemStack stack, PortColor color) {
        NBTTagCompound store = store(stack, false);
        return store == null ? 0 : store.getInteger(color.name());
    }

    /** Adds up to {@code amount} mB; answers what fits. */
    static int fill(ItemStack stack, PortColor color, int amount, boolean doFill) {
        if (!color.isColored() || amount <= 0) return 0;
        int held = amount(stack, color);
        int accepted = Math.max(0, Math.min(amount, capacity() - held));
        if (doFill && accepted > 0) set(stack, color, held + accepted);
        return accepted;
    }

    static int drain(ItemStack stack, PortColor color, int max, boolean doDrain) {
        int held = amount(stack, color);
        int drained = Math.min(Math.max(max, 0), held);
        if (doDrain && drained > 0) set(stack, color, held - drained);
        return drained;
    }

    /**
     * Whether one paint is stored, pulling a dye item into the store when it is short. {@code pullDyeItem} takes one
     * dye of this colour from somewhere and answers whether it found one.
     */
    static boolean ready(ItemStack stack, PortColor color, BooleanSupplier pullDyeItem) {
        if (amount(stack, color) >= perPaint()) return true;
        if (!pullDyeItem.getAsBoolean()) return false;
        set(stack, color, (int) Math.min(capacity(), (long) amount(stack, color) + perDyeItem()));
        return amount(stack, color) >= perPaint();
    }

    static void spend(ItemStack stack, PortColor color) {
        drain(stack, color, perPaint(), true);
    }

    /** The registry name of the dye fluid of this colour, or null for {@link PortColor#NONE}. */
    static String fluidName(PortColor color) {
        return color.isColored() ? FLUID_PREFIX + color.name()
            .toLowerCase(Locale.ROOT) : null;
    }

    /** The colour of a dye fluid, or null when the fluid is not one. */
    static PortColor colourOfFluid(String fluidName) {
        if (fluidName == null || !fluidName.startsWith(FLUID_PREFIX)) return null;
        PortColor color = PortColor.fromName(
            fluidName.substring(FLUID_PREFIX.length())
                .toUpperCase(Locale.ROOT));
        return color.isColored() ? color : null;
    }

    private static NBTTagCompound store(ItemStack stack, boolean create) {
        NBTTagCompound tag = stack.stackTagCompound;
        if (tag == null) {
            if (!create) return null;
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        if (!tag.hasKey(DYE) && create) tag.setTag(DYE, new NBTTagCompound());
        return tag.hasKey(DYE) ? tag.getCompoundTag(DYE) : null;
    }

    private static void set(ItemStack stack, PortColor color, int amount) {
        store(stack, true).setInteger(color.name(), amount);
    }
}
