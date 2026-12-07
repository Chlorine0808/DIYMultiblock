package chlorine.diymultiblock.integration.waila;

import net.minecraft.nbt.NBTTagCompound;

import chlorine.diymultiblock.common.recipe.ProgressTime;

/** Carries a running recipe's progress from the server to the controller's WAILA line. */
public final class ProgressLine {

    private static final String KEY = "recipeProgress";

    private ProgressLine() {}

    public static void write(NBTTagCompound tag, long progress, int maxProgress, double speed) {
        NBTTagCompound p = new NBTTagCompound();
        p.setLong("progress", progress);
        p.setInteger("max", maxProgress);
        p.setDouble("speed", speed);
        tag.setTag(KEY, p);
    }

    /** The percentage and the seconds text for the lang entry, or null when no recipe runs. */
    public static Object[] args(NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(KEY)) return null;
        NBTTagCompound p = tag.getCompoundTag(KEY);
        long progress = p.getLong("progress");
        int max = p.getInteger("max");
        int percent = max > 0 ? (int) (progress * 100 / max) : 0;
        return new Object[] { percent, ProgressTime.text(progress, max, p.getDouble("speed")) };
    }
}
