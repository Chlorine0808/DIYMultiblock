package chlorine.diymultiblock.integration.waila;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The ME link state of an ME port, carried from the server (where the AE2 grid lives) to its WAILA line. The client's
 * tile entity has no grid, so the line reads what the server sent, never the client tile.
 */
public final class MeStatusLine {

    private static final String ACTIVE = "meActive";
    private static final String POWERED = "mePowered";

    private MeStatusLine() {}

    public static void write(NBTTagCompound tag, boolean active, boolean powered) {
        tag.setBoolean(ACTIVE, active);
        tag.setBoolean(POWERED, powered);
    }

    /** True when the port is on a grid and has its channel. */
    public static boolean online(NBTTagCompound tag) {
        return tag != null && tag.getBoolean(ACTIVE);
    }

    /** The lang key of the line: online, powered but without a channel, or offline. Nothing sent counts as offline. */
    public static String langKey(NBTTagCompound tag) {
        if (online(tag)) return "waila.me.online";
        if (tag != null && tag.getBoolean(POWERED)) return "waila.me.no_channel";
        return "waila.me.offline";
    }
}
