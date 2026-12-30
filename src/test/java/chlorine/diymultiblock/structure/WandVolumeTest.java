package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.ChunkCoordinates;

import org.junit.jupiter.api.Test;

/**
 * A wand area's volume is counted in long. In int, 3,000 x 250 x 3,000 wraps to a negative number and slips under
 * the scan limit (AU11).
 */
class WandVolumeTest {

    @Test
    void aVolumePastIntRangeIsOverTheLimit() {
        WandSelectionManager.PendingScan scan = new WandSelectionManager.PendingScan(
            new ChunkCoordinates(0, 0, 0),
            new ChunkCoordinates(2999, 249, 2999),
            0);

        assertEquals(2_250_000_000L, scan.getBlockCount());
        assertTrue(scan.getBlockCount() > StructureConstants.MAX_WAND_SCAN_BLOCKS);
    }

    @Test
    void theCornersMayComeInEitherOrder() {
        assertEquals(2_250_000_000L, WandSelectionManager.volume(2999, 249, 2999, 0, 0, 0));
    }
}
