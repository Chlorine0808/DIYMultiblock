package chlorine.diymultiblock.structure;

import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Splits one click of a survival build into phases so that swapping standing blocks and placing into empty cells both
 * move (BG11-2). StructureLib walks the cells in one fixed order and stops at the click's budget, so a click could
 * spend all of it on whichever kind of cell the walk met first.
 * <p>
 * The phases: swaps alone, for up to half of the budget; then placing alone; then anything, with what is left.
 */
public final class SurvivalPhases {

    /** What the cell elements may do while a phase runs. */
    public enum Phase {
        ANY,
        SWAPS_ONLY,
        NO_SWAPS
    }

    private static final ThreadLocal<Phase> CURRENT = new ThreadLocal<>();

    private SurvivalPhases() {}

    /** The phase a build is in; {@link Phase#ANY} when none was started. */
    public static Phase current() {
        Phase phase = CURRENT.get();
        return phase == null ? Phase.ANY : phase;
    }

    /**
     * Runs {@code build} (one StructureLib build of at most the given number of elements) once per phase.
     *
     * @return the elements built over all phases; -1 when the structure is complete; 0 when a phase met a cell it
     *         could not place and nothing was built
     */
    public static int run(int budget, IntUnaryOperator build) {
        int total = 0;
        boolean stuck = false;
        for (Phase phase : new Phase[] { Phase.SWAPS_ONLY, Phase.NO_SWAPS, Phase.ANY }) {
            int left = budget - total;
            if (left <= 0) break;
            int phaseBudget = phase == Phase.SWAPS_ONLY ? Math.min(left, Math.max(1, budget / 2)) : left;
            int result = in(phase, () -> build.applyAsInt(phaseBudget));
            if (result > 0) total += result;
            if (result == 0) {
                stuck = true;
                // A cell that cannot be placed stops the walk; the next phase would stop at the same cell.
                if (phase != Phase.SWAPS_ONLY) break;
            }
        }
        if (total > 0) return total;
        return stuck ? 0 : -1;
    }

    private static int in(Phase phase, IntSupplier body) {
        Phase before = CURRENT.get();
        CURRENT.set(phase);
        try {
            return body.getAsInt();
        } finally {
            if (before == null) CURRENT.remove();
            else CURRENT.set(before);
        }
    }
}
