package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.PortColor;

/**
 * Vanilla's recolourBlock paints only wool, so the painter repaints the other dyed blocks itself
 * (run/ingame_check_release.html D-2).
 */
class DyedBlockPaintTest {

    private static final int RED = PortColor.RED.toColorIndex();
    private static final int NONE = PortColor.NONE.toColorIndex();

    @Test
    void paintingADyedBlockChangesItsMetadata() {
        assertEquals(
            new DyedBlockPaint.Result("minecraft:stained_hardened_clay", RED),
            DyedBlockPaint.repaint("minecraft:stained_hardened_clay", 0, RED));
    }

    @Test
    void paintingAPlainBlockDyesIt() {
        assertEquals(
            new DyedBlockPaint.Result("minecraft:stained_glass_pane", RED),
            DyedBlockPaint.repaint("minecraft:glass_pane", 0, RED));
    }

    @Test
    void washingADyedBlockWithAPlainFormMakesItPlain() {
        assertEquals(
            new DyedBlockPaint.Result("minecraft:glass", 0),
            DyedBlockPaint.repaint("minecraft:stained_glass", RED, NONE));
    }

    @Test
    void washingADyedBlockWithoutAPlainFormLeavesIt() {
        assertNull(DyedBlockPaint.repaint("minecraft:carpet", RED, NONE));
    }

    @Test
    void washingAPlainBlockLeavesIt() {
        assertNull(DyedBlockPaint.repaint("minecraft:glass", 0, NONE));
    }

    @Test
    void theSameColourLeavesIt() {
        assertNull(DyedBlockPaint.repaint("etfuturum:concrete", RED, RED));
    }

    @Test
    void otherBlocksAreLeftToRecolourBlock() {
        assertNull(DyedBlockPaint.repaint("minecraft:wool", 0, RED));
        assertNull(DyedBlockPaint.repaint(null, 0, RED));
    }
}
