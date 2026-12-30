package chlorine.diymultiblock.selftest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// The loop stands in for MinecraftServer.run() inside one tick event: a tick that starts it again must not nest, and
// real-time spans (a config write, the multiplayer check) must keep run()'s pace, its catch-up and its 2 s limit.
class TickLoopTest {

    private static final class FakeClock implements TickLoop.Clock {

        long now = 1000;
        final List<Long> sleeps = new ArrayList<>();

        @Override
        public long millis() {
            return now;
        }

        @Override
        public void sleep(long millis) {
            sleeps.add(millis);
            now += millis;
        }
    }

    private final FakeClock clock = new FakeClock();
    private final TickLoop loop = new TickLoop(clock);
    private int ticks;

    @Test
    @DisplayName("fast ticks never sleep and stop as soon as the server does")
    void fastTicksNeverSleep() {
        loop.run(() -> ticks < 500, () -> false, () -> ticks++);
        assertEquals(500, ticks);
        assertTrue(clock.sleeps.isEmpty());
        assertFalse(loop.isActive());
    }

    @Test
    @DisplayName("a tick that starts the loop again gets nothing from it")
    void doesNotNest() {
        loop.run(() -> ticks < 3, () -> false, () -> {
            ticks++;
            assertTrue(loop.isActive());
            loop.run(() -> true, () -> false, () -> { throw new AssertionError("nested"); });
        });
        assertEquals(3, ticks);
    }

    @Test
    @DisplayName("real-time ticks start 50 ms apart whatever each one takes")
    void realTimeKeepsThePace() {
        List<Long> starts = new ArrayList<>();
        loop.run(() -> starts.size() < 4, () -> true, () -> {
            starts.add(clock.now);
            clock.now += 20;
        });
        assertEquals(List.of(1050L, 1100L, 1150L, 1200L), starts);
    }

    @Test
    @DisplayName("a real-time span after fast ticks owes the clock only for the last of them")
    void realTimeStartsFromNow() {
        List<Long> starts = new ArrayList<>();
        loop.run(() -> starts.size() < 6, () -> starts.size() >= 4, () -> {
            starts.add(clock.now);
            clock.now += 300;
        });
        // The 4th tick starts at 1900 and ends at 2200; the 5th is already late, so it does not wait.
        assertEquals(2200L, starts.get(4));
        assertTrue(clock.sleeps.isEmpty());
    }

    @Test
    @DisplayName("after a stall at most 2 s of ticks are caught up")
    void catchesUpAtMostTwoSeconds() {
        loop.run(() -> clock.sleeps.isEmpty(), () -> true, () -> {
            // The first tick has slept once already, so forget that sleep and stall.
            if (ticks++ == 0) {
                clock.sleeps.clear();
                clock.now += 60_000;
            }
        });
        // One stalled tick, the ones due from 2000 ms ago up to now, and the first that waits again.
        assertEquals(1 + 41 + 1, ticks);
    }

    @Test
    @DisplayName("a crash in a tick reaches the caller and leaves the loop free")
    void crashEndsTheLoop() {
        IllegalStateException crash = new IllegalStateException("tick");
        assertEquals(
            crash,
            assertThrows(IllegalStateException.class, () -> loop.run(() -> true, () -> false, () -> { throw crash; })));
        assertFalse(loop.isActive());
    }
}
