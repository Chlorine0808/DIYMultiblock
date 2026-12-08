package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The draw behind {@code "pick": "random"}.
 * <p>
 * It has to be a function of the seed alone: the capacity check and the write each ask for the
 * anchors separately, and if they disagreed the machine would promise one spot and fill another.
 */
@DisplayName("Seeded sample without replacement")
public class SeededSampleTest {

    private static final List<String> FOUR = Arrays.asList("a", "b", "c", "d");

    @Test
    @DisplayName("Nothing to draw from gives nothing")
    public void testEmpty() {
        assertTrue(
            SeededSample.take(Collections.<String>emptyList(), 3, 1L)
                .isEmpty());
    }

    @Test
    @DisplayName("A limit at or above the size takes every candidate once")
    public void testLimitAboveSize() {
        List<String> taken = SeededSample.take(FOUR, 9, 42L);
        assertEquals(4, taken.size());
        assertEquals(new HashSet<>(FOUR), new HashSet<>(taken));
    }

    @Test
    @DisplayName("A limit of zero or less takes nothing")
    public void testNonPositiveLimit() {
        assertTrue(
            SeededSample.take(FOUR, 0, 42L)
                .isEmpty());
        assertTrue(
            SeededSample.take(FOUR, -1, 42L)
                .isEmpty());
    }

    @Test
    @DisplayName("The same seed draws the same list, and the input is left as it was")
    public void testStable() {
        List<String> input = new ArrayList<>(FOUR);
        assertEquals(SeededSample.take(input, 2, 7L), SeededSample.take(input, 2, 7L));
        assertEquals(FOUR, input);
    }

    @Test
    @DisplayName("No candidate is drawn twice")
    public void testDistinct() {
        for (long seed = 0; seed < 200; seed++) {
            List<String> taken = SeededSample.take(FOUR, 3, seed);
            assertEquals(3, new HashSet<>(taken).size(), "seed " + seed + " drew " + taken);
        }
    }

    @Test
    @DisplayName("Picking 1 of 4 over 4000 seeds lands near 1000 on each")
    public void testUniform() {
        int[] counts = new int[4];
        for (long seed = 0; seed < 4000; seed++) {
            counts[FOUR.indexOf(
                SeededSample.take(FOUR, 1, seed)
                    .get(0))]++;
        }
        for (int i = 0; i < 4; i++) {
            assertTrue(Math.abs(counts[i] - 1000) <= 120, "counts " + Arrays.toString(counts));
        }
    }
}
