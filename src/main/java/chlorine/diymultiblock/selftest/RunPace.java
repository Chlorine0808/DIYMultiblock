package chlorine.diymultiblock.selftest;

import java.util.Locale;

/** The line that tells how long the scenarios took, for the report and the log. */
final class RunPace {

    /** Set by -Pselftest.realtime: leave the ticks to MinecraftServer.run() and its 20 a second. */
    static final String REAL_TIME_PROPERTY = "diymultiblock.selftest.realtime";

    private RunPace() {}

    static boolean realTime() {
        return "true".equals(System.getProperty(REAL_TIME_PROPERTY));
    }

    static String describe(boolean realTime, long ticks, long millis) {
        double seconds = millis / 1000.0;
        return String.format(
            Locale.ROOT,
            "pace=%s ticks=%d seconds=%.1f ticksPerSecond=%.1f",
            realTime ? "realtime" : "fast",
            ticks,
            seconds,
            millis > 0 ? ticks / seconds : 0.0);
    }
}
