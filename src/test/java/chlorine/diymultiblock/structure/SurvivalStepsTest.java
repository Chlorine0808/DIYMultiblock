package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntSupplier;

import org.junit.jupiter.api.Test;

/**
 * One survival build round of a machine with side structures (C6 P4). StructureLib counts a round as
 * the blocks placed (> 0), -1 when the structure is complete, anything else when it is stuck.
 */
class SurvivalStepsTest {

    private final List<String> ran = new ArrayList<>();

    private IntSupplier side(String name, int result) {
        return () -> {
            ran.add(name);
            return result;
        };
    }

    @Test
    void sidesWaitWhileTheMachineIsStillBeingBuilt() {
        assertEquals(5, SurvivalSteps.combine(5, Arrays.asList(side("a", 3))));
        assertEquals(Arrays.asList(), ran);
    }

    @Test
    void sidesWaitWhileTheMachineIsStuck() {
        assertEquals(-2, SurvivalSteps.combine(-2, Arrays.asList(side("a", 3))));
        assertEquals(Arrays.asList(), ran);
    }

    @Test
    void aCompleteMachineBuildsItsSidesAndCountsTheirBlocks() {
        assertEquals(4, SurvivalSteps.combine(-1, Arrays.asList(side("a", 3), side("b", 1))));
        assertEquals(Arrays.asList("a", "b"), ran);
    }

    @Test
    void everythingStandingIsComplete() {
        assertEquals(-1, SurvivalSteps.combine(-1, Arrays.asList(side("a", -1), side("b", -1))));
        assertEquals(-1, SurvivalSteps.combine(-1, Arrays.asList()));
    }

    @Test
    void aStuckSideWithNothingPlacedIsStuck() {
        assertEquals(-2, SurvivalSteps.combine(-1, Arrays.asList(side("a", -1), side("b", -2))));
    }
}
