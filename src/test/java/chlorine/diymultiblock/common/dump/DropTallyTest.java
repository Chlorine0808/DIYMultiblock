package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

class DropTallyTest {

    private static DropTally.Drop drop(String id, int meta, int count) {
        return new DropTally.Drop(id, meta, count);
    }

    private static JsonObject only(JsonArray rows) {
        assertEquals(1, rows.size());
        return rows.get(0)
            .getAsJsonObject();
    }

    @Test
    void chanceIsTheShareOfTrialsThatDroppedIt() {
        DropTally tally = new DropTally();
        tally.trial(Collections.singletonList(drop("minecraft:bone", 0, 1)));
        tally.trial(Collections.<DropTally.Drop>emptyList());
        tally.trial(Collections.<DropTally.Drop>emptyList());
        tally.trial(Collections.singletonList(drop("minecraft:bone", 0, 2)));
        JsonObject row = only(tally.rows());
        assertEquals(
            0.5,
            row.get("chance")
                .getAsDouble(),
            1e-9);
        assertEquals(
            1,
            row.get("min")
                .getAsInt());
        assertEquals(
            2,
            row.get("max")
                .getAsInt());
    }

    @Test
    void stacksOfOneItemInOneTrialAreSummed() {
        DropTally tally = new DropTally();
        tally.trial(Arrays.asList(drop("minecraft:bone", 0, 1), drop("minecraft:bone", 0, 2)));
        JsonObject row = only(tally.rows());
        assertEquals(
            1.0,
            row.get("chance")
                .getAsDouble(),
            1e-9);
        assertEquals(
            3,
            row.get("min")
                .getAsInt());
        assertEquals(
            3,
            row.get("max")
                .getAsInt());
    }

    @Test
    void metasAreKeptApart() {
        DropTally tally = new DropTally();
        tally.trial(Arrays.asList(drop("minecraft:wool", 0, 1), drop("minecraft:wool", 14, 1)));
        JsonArray rows = tally.rows();
        assertEquals(2, rows.size());
        assertEquals(
            0,
            rows.get(0)
                .getAsJsonObject()
                .get("meta")
                .getAsInt());
        assertEquals(
            14,
            rows.get(1)
                .getAsJsonObject()
                .get("meta")
                .getAsInt());
    }

    @Test
    void rowsAreSortedByIdThenMeta() {
        DropTally tally = new DropTally();
        List<DropTally.Drop> drops = Arrays.asList(drop("b:x", 0, 1), drop("a:y", 3, 1), drop("a:y", 1, 1));
        tally.trial(drops);
        JsonArray rows = tally.rows();
        assertEquals(
            "a:y",
            rows.get(0)
                .getAsJsonObject()
                .get("id")
                .getAsString());
        assertEquals(
            1,
            rows.get(0)
                .getAsJsonObject()
                .get("meta")
                .getAsInt());
        assertEquals(
            "b:x",
            rows.get(2)
                .getAsJsonObject()
                .get("id")
                .getAsString());
    }

    @Test
    void noTrialsGiveNoRows() {
        assertEquals(
            0,
            new DropTally().rows()
                .size());
    }
}
