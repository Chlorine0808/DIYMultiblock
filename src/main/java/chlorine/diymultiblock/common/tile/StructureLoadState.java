package chlorine.diymultiblock.common.tile;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiPredicate;

import net.minecraft.util.ChunkCoordinates;

/**
 * Whether the chunks a formed structure stands in are all loaded. StructureLib's check skips unloaded cells, so
 * a check made while one is missing sees too few ports and unforms the machine; the caller keeps its last state.
 */
final class StructureLoadState {

    enum State {
        /** Every chunk is loaded. */
        LOADED,
        /** A chunk of a recorded cell is not loaded. */
        UNLOADED,
        /** No cell is known to be unloaded, but a chunk of the area it may cover is. */
        MAYBE_UNLOADED
    }

    private StructureLoadState() {}

    /**
     * @param cells       the cells of the last successful check; may be empty right after a world load
     * @param useArea     whether to also test the square of {@code radius} around the controller, for cells that
     *                    are not recorded (an empty list, or side structures)
     * @param chunkLoaded takes a chunk's x and z
     */
    static State of(Collection<ChunkCoordinates> cells, boolean useArea, int controllerX, int controllerZ, int radius,
        BiPredicate<Integer, Integer> chunkLoaded) {
        Set<Long> seen = new HashSet<>();
        for (ChunkCoordinates c : cells) {
            int cx = c.posX >> 4, cz = c.posZ >> 4;
            if (seen.add(pack(cx, cz)) && !chunkLoaded.test(cx, cz)) return State.UNLOADED;
        }
        if (useArea) {
            for (int cx = (controllerX - radius) >> 4; cx <= (controllerX + radius) >> 4; cx++) {
                for (int cz = (controllerZ - radius) >> 4; cz <= (controllerZ + radius) >> 4; cz++) {
                    if (seen.add(pack(cx, cz)) && !chunkLoaded.test(cx, cz)) return State.MAYBE_UNLOADED;
                }
            }
        }
        return State.LOADED;
    }

    private static long pack(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }
}
