package chlorine.diymultiblock.selftest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

// A hold must end on the reload it waits for, not on one that ran before, and must end by itself when none comes.
class RealTimeHoldTest {

    private int reloads = 3;
    private final RealTimeHold hold = new RealTimeHold(() -> reloads);

    @Test
    void holdsUntilTheNextReload() {
        assertFalse(hold.holds());
        hold.begin();
        for (int i = 0; i < 11; i++) assertTrue(hold.holds());
        reloads++;
        assertFalse(hold.holds());
        assertFalse(hold.holds());
    }

    @Test
    void givesUpWhenNoReloadComes() {
        hold.begin();
        int held = 0;
        while (hold.holds()) held++;
        assertEquals(RealTimeHold.LIMIT_TICKS - 1, held);
        hold.begin();
        assertTrue(hold.holds());
    }
}
