package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.structure.SurvivalPhases.Phase;

/**
 * BG11-2: one click swaps and places both, whichever kind of cell StructureLib's walk meets first.
 */
class SurvivalPhasesTest {

    /** A build that logs the phase and budget it ran with and answers from a script. */
    private static IntUnaryOperator scripted(List<String> log, int... answers) {
        int[] next = { 0 };
        return budget -> {
            log.add(SurvivalPhases.current() + ":" + budget);
            return answers[next[0]++];
        };
    }

    @Test
    void swapsGetHalfTheBudgetAndPlacingTheRest() {
        List<String> log = new ArrayList<>();
        int total = SurvivalPhases.run(25, scripted(log, 12, 13));
        assertEquals(25, total);
        assertEquals(Arrays.asList("SWAPS_ONLY:12", "NO_SWAPS:13"), log);
    }

    @Test
    void whatPlacingLeavesUnusedGoesToAnyKind() {
        List<String> log = new ArrayList<>();
        int total = SurvivalPhases.run(25, scripted(log, 12, 3, 10));
        assertEquals(25, total);
        assertEquals(Arrays.asList("SWAPS_ONLY:12", "NO_SWAPS:13", "ANY:10"), log);
    }

    @Test
    void aFinishedStructureStaysFinished() {
        List<String> log = new ArrayList<>();
        assertEquals(-1, SurvivalPhases.run(25, scripted(log, -1, -1, -1)));
    }

    @Test
    void aCellThatCannotBePlacedReportsStuckWhenNothingWasBuilt() {
        List<String> log = new ArrayList<>();
        assertEquals(0, SurvivalPhases.run(25, scripted(log, -1, 0)));
        assertEquals(Arrays.asList("SWAPS_ONLY:12", "NO_SWAPS:25"), log);
    }

    @Test
    void aStuckSwapDoesNotStopThePlacing() {
        List<String> log = new ArrayList<>();
        assertEquals(7, SurvivalPhases.run(25, scripted(log, 0, 7, -1)));
    }

    @Test
    void theBudgetIsNeverExceeded() {
        List<String> log = new ArrayList<>();
        assertEquals(1, SurvivalPhases.run(1, scripted(log, 1)));
        assertEquals(Arrays.asList("SWAPS_ONLY:1"), log);
    }

    @Test
    void theHugeBudgetOfTheSelftestsDoesNotOverflow() {
        List<String> log = new ArrayList<>();
        assertEquals(30, SurvivalPhases.run(Integer.MAX_VALUE, scripted(log, 10, 20, -1)));
        assertEquals(Phase.ANY, SurvivalPhases.current());
    }
}
