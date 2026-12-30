package chlorine.diymultiblock.selftest;

import java.util.function.BooleanSupplier;

/**
 * Ticks the server without the 50 ms wait of MinecraftServer.run(), or at that pace while asked to. It runs inside the
 * END event of one outer tick, the last thing MinecraftServer.tick() does, so its ticks follow each other as run()'s do
 * and never nest deeper than that one.
 */
final class TickLoop {

    static final long TICK_MILLIS = 50;
    /** As in MinecraftServer.run(): ticks lost to a longer stall are skipped, not caught up. */
    static final long MAX_BEHIND_MILLIS = 2000;

    /** The real clock, or a test's. */
    interface Clock {

        long millis();

        void sleep(long millis) throws InterruptedException;
    }

    static final Clock REAL = new Clock() {

        @Override
        public long millis() {
            return System.nanoTime() / 1_000_000L;
        }

        @Override
        public void sleep(long millis) throws InterruptedException {
            Thread.sleep(millis);
        }
    };

    private final Clock clock;
    private boolean active;

    TickLoop(Clock clock) {
        this.clock = clock;
    }

    boolean isActive() {
        return active;
    }

    /**
     * Calls {@code tick} until {@code running} is false; a call from within a tick returns at once.
     *
     * @param realTime asked once before each tick: whether that one keeps to 20 a second
     */
    void run(BooleanSupplier running, BooleanSupplier realTime, Runnable tick) {
        if (active) return;
        active = true;
        try {
            long due = clock.millis();
            while (running.getAsBoolean()) {
                long now = clock.millis();
                if (realTime.getAsBoolean()) {
                    due = Math.max(due + TICK_MILLIS, now - MAX_BEHIND_MILLIS);
                    if (due > now) clock.sleep(due - now);
                } else {
                    due = now;
                }
                tick.run();
            }
        } catch (InterruptedException e) {
            // Back to run(), whose own sleep then ends the server as it always has.
            Thread.currentThread()
                .interrupt();
        } finally {
            active = false;
        }
    }
}
