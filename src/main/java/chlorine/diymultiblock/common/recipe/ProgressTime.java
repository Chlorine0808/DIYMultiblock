package chlorine.diymultiblock.common.recipe;

import java.util.Locale;

/**
 * Recipe progress as "elapsed / required" seconds at the machine's current speed.
 * Progress counts work, and a machine at speed {@code s} does {@code s} work per tick.
 */
public final class ProgressTime {

    private static final int TICKS_PER_SECOND = 20;

    private ProgressTime() {}

    /** "1.5 / 10.0"; "- / -" when the speed is not positive, since the recipe never ends. */
    public static String text(long progress, int maxProgress, double speed) {
        if (!(speed > 0)) return "- / -";
        return seconds(progress, speed) + " / " + seconds(Math.max(0, maxProgress), speed);
    }

    private static String seconds(long work, double speed) {
        return String.format(Locale.ROOT, "%.1f", work / (TICKS_PER_SECOND * speed));
    }
}
