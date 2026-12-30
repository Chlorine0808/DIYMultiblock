package chlorine.diymultiblock.selftest;

import java.util.function.IntSupplier;

import chlorine.diymultiblock.common.reload.ConfigAutoReload;
import chlorine.diymultiblock.config.MachineryConfig;

/**
 * Keeps the ticks at 20 a second until the auto-reload that follows a config write has run. It waits for the files to
 * be quiet for half a second of real time, which without this is hundreds of ticks: the reload would land in a later
 * scenario.
 */
final class RealTimeHold {

    /** Ten times the quiet period; a write that changes no watched file brings no reload at all. */
    static final int LIMIT_TICKS = 100;

    static final RealTimeHold AUTO_RELOAD = new RealTimeHold(ConfigAutoReload::runs);

    private final IntSupplier reloads;
    private int before, left;

    RealTimeHold(IntSupplier reloads) {
        this.reloads = reloads;
    }

    /** Called just before a step writes a config file. */
    static void untilAutoReload() {
        if (MachineryConfig.autoReload) AUTO_RELOAD.begin();
    }

    void begin() {
        before = reloads.getAsInt();
        left = LIMIT_TICKS;
    }

    /** Asked once before each tick; ends by itself after LIMIT_TICKS. */
    boolean holds() {
        if (left == 0) return false;
        if (reloads.getAsInt() != before) left = 0;
        else if (--left == 0) SelfTest.LOG.warn("selftest: no auto-reload came after a config write");
        return left > 0;
    }
}
