package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class ChangeBatchTest {

    @Test
    void nothingIsDueWithoutAChange() {
        assertNull(new ChangeBatch(500).drain(10_000));
    }

    @Test
    void aBurstIsDueOnceAfterTheQuietPeriodWithEveryName() {
        ChangeBatch batch = new ChangeBatch(500);
        batch.mark("b.json", 1000);
        batch.mark("a.json", 1100);
        batch.mark("b.json", 1200);

        assertNull(batch.drain(1600));
        assertEquals(Arrays.asList("a.json", "b.json"), batch.drain(1700));
        assertNull(batch.drain(5000));
    }

    @Test
    void aLaterChangeStartsTheNextBatch() {
        ChangeBatch batch = new ChangeBatch(500);
        batch.mark("a.json", 0);
        batch.drain(600);
        batch.mark("c.json", 700);

        assertNull(batch.drain(1100));
        assertEquals(Arrays.asList("c.json"), batch.drain(1200));
    }

    @Test
    void lostEventsStillTriggerAReloadWithoutNames() {
        ChangeBatch batch = new ChangeBatch(500);
        batch.mark(null, 0);

        assertEquals(Arrays.<String>asList(), batch.drain(500));
    }
}
