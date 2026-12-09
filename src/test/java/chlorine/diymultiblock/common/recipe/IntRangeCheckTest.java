package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Gson's getAsInt wraps a number past the int range into another one, and a negative amount drops the input without
 * a word (run/long_amounts_2026-12-08.md L2).
 */
class IntRangeCheckTest {

    private static JsonObject recipe(String json) {
        return new JsonParser().parse(json)
            .getAsJsonObject();
    }

    @Test
    void namesAnAmountPastTheIntRange() {
        JsonObject json = recipe(
            "{\"inputs\":[{\"fluid\":\"water\",\"amount\":1000},{\"fluid\":\"lava\",\"amount\":3000000000}]}");

        assertEquals("inputs[1].amount", IntRangeCheck.firstOverflow(json));
    }

    @Test
    void namesARecipeKeyPastTheIntRange() {
        assertEquals("duration", IntRangeCheck.firstOverflow(recipe("{\"duration\":-2147483649}")));
    }

    @Test
    void acceptsTheIntLimitsAndNonIntegers() {
        JsonObject json = recipe(
            "{\"duration\":2147483647,\"outputs\":[{\"item\":\"x\",\"amount\":-2147483648,\"chance\":0.5,"
                + "\"energy\":\"3000000000 * 2\"}]}");

        assertNull(IntRangeCheck.firstOverflow(json));
    }

    @Test
    void namesANumberWrittenWithAnExponent() {
        assertEquals("outputs[0].count", IntRangeCheck.firstOverflow(recipe("{\"outputs\":[{\"count\":1e12}]}")));
    }

    /** An NBT pattern may hold a long tag. */
    @Test
    void leavesNestedObjectsAlone() {
        assertNull(IntRangeCheck.firstOverflow(recipe("{\"inputs\":[{\"item\":\"x\",\"nbt\":{\"t\":9000000000}}]}")));
    }

    // Weighted draws sum their weights in int (run/long_amounts_2026-12-08.md L12).

    @Test
    void namesWeightsThatAddUpPastTheIntRange() {
        JsonObject json = recipe(
            "{\"decorators\":[{\"type\":\"chance\",\"chance\":0.5},{\"type\":\"weighted_random\",\"outputs\":["
                + "{\"weight\":2000000000,\"item\":\"a\"},{\"weight\":2000000000,\"item\":\"b\"}]}]}");

        assertEquals("decorators[1].outputs", IntRangeCheck.firstWeightOverflow(json));
    }

    @Test
    void countsAnEntryWithoutAWeightAsOne() {
        JsonObject json = recipe(
            "{\"decorators\":{\"symbol\":\"L\",\"outputs\":[{\"weight\":2147483647,\"block\":\"a\"},"
                + "{\"block\":\"b\"}]}}");

        assertEquals("decorators.outputs", IntRangeCheck.firstWeightOverflow(json));
    }

    @Test
    void readsTheOlderPoolShape() {
        JsonObject json = recipe("{\"decorators\":[{\"pool\":[{\"weight\":3000000000,\"output\":{\"item\":\"a\"}}]}]}");

        assertEquals("decorators[0].pool", IntRangeCheck.firstWeightOverflow(json));
    }

    @Test
    void acceptsWeightsThatFitAndSkipsWeightsThatNeverWin() {
        JsonObject json = recipe(
            "{\"decorators\":[{\"outputs\":[{\"weight\":2147483646,\"item\":\"a\"},{\"item\":\"b\"},"
                + "{\"weight\":0,\"item\":\"c\"},{\"weight\":-5,\"item\":\"d\"}]}]}");

        assertNull(IntRangeCheck.firstWeightOverflow(json));
    }
}
