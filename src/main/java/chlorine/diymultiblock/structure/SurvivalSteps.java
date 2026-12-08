package chlorine.diymultiblock.structure;

import java.util.List;
import java.util.function.IntSupplier;

/** Joins a machine's survival build round with its side structures' rounds. */
public final class SurvivalSteps {

    private SurvivalSteps() {}

    /**
     * The sides are built only once the machine is complete. The result is the blocks placed, -1 when
     * all is complete, or the first stuck result when nothing could be placed.
     */
    public static int combine(int machine, List<IntSupplier> sides) {
        if (machine != -1) return machine;
        int placed = 0;
        Integer stuck = null;
        for (IntSupplier side : sides) {
            int r = side.getAsInt();
            if (r > 0) placed += r;
            else if (r != -1 && stuck == null) stuck = r;
        }
        if (placed > 0) return placed;
        return stuck != null ? stuck : -1;
    }
}
