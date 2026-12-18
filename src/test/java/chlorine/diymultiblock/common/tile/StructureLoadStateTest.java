package chlorine.diymultiblock.common.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.tile.StructureLoadState.State;

class StructureLoadStateTest {

    private static BiPredicate<Integer, Integer> loaded(int... xz) {
        Set<Long> set = new HashSet<>();
        for (int i = 0; i < xz.length; i += 2) set.add(((long) xz[i] << 32) | (xz[i + 1] & 0xFFFFFFFFL));
        return (x, z) -> set.contains(((long) x << 32) | (z & 0xFFFFFFFFL));
    }

    @Test
    void aRecordedCellInAnUnloadedChunkIsUnloaded() {
        // 15 and 16 are in chunks 0 and 1; -1 is in chunk -1.
        List<ChunkCoordinates> cells = List.of(new ChunkCoordinates(15, 64, 0), new ChunkCoordinates(16, 64, 0));
        assertEquals(State.UNLOADED, StructureLoadState.of(cells, false, 15, 0, 0, loaded(0, 0)));
        assertEquals(State.LOADED, StructureLoadState.of(cells, false, 15, 0, 0, loaded(0, 0, 1, 0)));
        assertEquals(
            State.UNLOADED,
            StructureLoadState.of(List.of(new ChunkCoordinates(-1, 64, -1)), false, 0, 0, 0, loaded(0, 0)));
    }

    @Test
    void withoutCellsTheAreaAroundTheControllerStandsIn() {
        List<ChunkCoordinates> none = List.of();
        assertEquals(State.MAYBE_UNLOADED, StructureLoadState.of(none, true, 15, 8, 3, loaded(0, 0)));
        assertEquals(State.LOADED, StructureLoadState.of(none, true, 8, 8, 3, loaded(0, 0)));
        assertEquals(State.LOADED, StructureLoadState.of(none, false, 15, 8, 3, loaded(0, 0)));
    }
}
