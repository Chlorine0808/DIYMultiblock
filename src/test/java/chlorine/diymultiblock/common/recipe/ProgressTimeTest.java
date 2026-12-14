package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Recipe progress shown as "elapsed seconds / required seconds" next to the percentage.
 * <p>
 * Progress counts work, not ticks: a machine at speed {@code s} does {@code s} work per
 * tick. The seconds are therefore work divided by {@code 20 * s}, so both numbers follow
 * the speed the machine runs at now. A machine at speed 0 never finishes and shows no time.
 */
class ProgressTimeTest {

    @Test
    @DisplayName("At speed 1, 20 work is one second")
    void speedOne() {
        assertEquals("1.5 / 10.0", ProgressTime.text(30, 200, 1.0));
    }

    @Test
    @DisplayName("At speed 2 the same work takes half the time")
    void speedTwo() {
        assertEquals("0.8 / 5.0", ProgressTime.text(30, 200, 2.0));
    }

    @Test
    @DisplayName("At speed 0.5 it takes twice the time")
    void speedHalf() {
        assertEquals("3.0 / 20.0", ProgressTime.text(30, 200, 0.5));
    }

    @Test
    @DisplayName("A stalled machine shows no time")
    void stalled() {
        assertEquals("- / -", ProgressTime.text(30, 200, 0.0));
        assertEquals("- / -", ProgressTime.text(30, 200, -1.0));
    }

    @Test
    @DisplayName("No recipe length shows zero")
    void noLength() {
        assertEquals("0.0 / 0.0", ProgressTime.text(0, 0, 1.0));
    }

    @Test
    @DisplayName("Decimal point is a dot whatever the locale")
    void localeIndependent() {
        java.util.Locale saved = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY);
            assertEquals("1.5 / 10.0", ProgressTime.text(30, 200, 1.0));
        } finally {
            java.util.Locale.setDefault(saved);
        }
    }
}
