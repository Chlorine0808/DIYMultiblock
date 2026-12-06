package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

class IconJobTest {

    @Test
    void batchesAreCappedAndTheLastOneIsTheRemainder() {
        IconJob job = new IconJob(IconJob.BATCH + 5);
        assertEquals(IconJob.BATCH, job.batchSize());
        for (int i = 0; i < IconJob.BATCH; i++) job.success("a:" + i);
        assertEquals(5, job.batchSize());
        for (int i = 0; i < 5; i++) job.success("b:" + i);
        assertTrue(job.finished());
        assertEquals(0, job.batchSize());
    }

    @Test
    void failedStacksTakeNoCell() {
        IconJob job = new IconJob(3);
        assertEquals(0, job.success("a:a"));
        job.fail("a:bad:3");
        assertEquals(1, job.success("a:c"));
        assertEquals(2, job.rendered());
        assertEquals(1, job.failed());
        assertTrue(job.finished());
    }

    @Test
    void milestonesFireOncePerTenPercentAndNeverAtTheEnd() {
        IconJob job = new IconJob(100);
        assertEquals(-1, job.pollMilestone());
        for (int i = 0; i < 25; i++) job.success("a:" + i);
        assertEquals(20, job.pollMilestone());
        assertEquals(-1, job.pollMilestone());
        for (int i = 25; i < 95; i++) job.success("a:" + i);
        assertEquals(90, job.pollMilestone());
        for (int i = 95; i < 100; i++) job.success("a:" + i);
        assertEquals(-1, job.pollMilestone());
    }

    @Test
    void emptyJobIsFinishedAndHasNoMilestone() {
        IconJob job = new IconJob(0);
        assertTrue(job.finished());
        assertEquals(-1, job.pollMilestone());
    }

    @Test
    void jsonListsCellsAndFailures() {
        IconJob job = new IconJob(66);
        for (int i = 0; i < 64; i++) job.success("m:i" + i);
        job.success("m:wool:14");
        job.fail("m:bad:3");
        JsonObject json = job.toJson("2026-12-06T10:00:00");
        assertEquals(
            "2026-12-06T10:00:00",
            json.get("generated")
                .getAsString());
        assertEquals(
            32,
            json.get("size")
                .getAsInt());
        assertEquals(
            64,
            json.get("columns")
                .getAsInt());
        JsonObject last = json.getAsJsonArray("entries")
            .get(64)
            .getAsJsonObject();
        assertEquals(
            "m:wool:14",
            last.get("id")
                .getAsString());
        assertEquals(
            0,
            last.get("x")
                .getAsInt());
        assertEquals(
            32,
            last.get("y")
                .getAsInt());
        assertEquals(
            "m:bad:3",
            json.getAsJsonArray("failed")
                .get(0)
                .getAsString());
    }
}
