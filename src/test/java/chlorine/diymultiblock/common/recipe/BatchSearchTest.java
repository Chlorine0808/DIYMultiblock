package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntPredicate;

import org.junit.jupiter.api.Test;

/**
 * The batch a recipe starts with is the largest one whose inputs and outputs both fit. That used
 * to be found by trying batchMax, batchMax - 1, ... one at a time, so a structure with a batchMax
 * of two billion and inputs for one run sat in that loop for the whole tick and the server hung.
 * Whether a batch fits only gets harder as the batch grows, which is what lets it be bisected.
 */
class BatchSearchTest {

    private static final int HUGE = 2_000_000_000;

    private static IntPredicate counting(AtomicInteger probes, int largestThatFits) {
        return b -> {
            probes.incrementAndGet();
            return b <= largestThatFits;
        };
    }

    @Test
    void inputsForOneRunFindOneInAFewProbes() {
        AtomicInteger probes = new AtomicInteger();

        assertEquals(1, BatchSearch.largest(1, HUGE, counting(probes, 1)));
        assertTrue(probes.get() <= 40, "probed " + probes.get() + " times");
    }

    @Test
    void theLargestBatchThatFitsIsChosen() {
        AtomicInteger probes = new AtomicInteger();

        assertEquals(37, BatchSearch.largest(1, HUGE, counting(probes, 37)));
        assertTrue(probes.get() <= 40, "probed " + probes.get() + " times");
    }

    @Test
    void whenTheSmallestBatchDoesNotFitOneProbeSettlesIt() {
        AtomicInteger probes = new AtomicInteger();

        assertEquals(-1, BatchSearch.largest(5, HUGE, counting(probes, 4)));
        assertEquals(1, probes.get());
    }

    @Test
    void everyBatchFittingChoosesTheMaximum() {
        assertEquals(HUGE, BatchSearch.largest(1, HUGE, b -> true));
        assertEquals(Integer.MAX_VALUE, BatchSearch.largest(1, Integer.MAX_VALUE, b -> true));
        assertEquals(3, BatchSearch.largest(3, 3, b -> true));
    }
}
