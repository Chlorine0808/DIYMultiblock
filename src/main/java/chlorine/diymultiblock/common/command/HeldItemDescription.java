package chlorine.diymultiblock.common.command;

import net.minecraft.nbt.NBTTagCompound;

/**
 * How {@code /diymultiblock nbt hand} and {@code nbt look} write out an item or a block, in the spelling a
 * recipe uses.
 */
final class HeldItemDescription {

    private HeldItemDescription() {}

    static String itemLine(String registryName, int meta, int count) {
        return registryName + ":" + meta + " x" + count;
    }

    static String blockLine(String registryName, int meta, int x, int y, int z) {
        return registryName + ":" + meta + " at " + x + ", " + y + ", " + z;
    }

    /** @return the tag as text, or null when there is no tag or it is empty */
    static String nbtLine(NBTTagCompound tag) {
        if (tag == null || tag.hasNoTags()) return null;
        return tag.toString();
    }
}
