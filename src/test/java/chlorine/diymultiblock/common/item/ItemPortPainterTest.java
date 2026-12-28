package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.PortColor;

/** The port painter keeps one colour, or washing, and paints with it (run/ingame_check_release.md D2). */
class ItemPortPainterTest {

    private final ItemPortPainter painter = new ItemPortPainter();

    @Test
    void aNewPainterHoldsWhite() {
        assertEquals(PortColor.WHITE, ItemPortPainter.colorOf(new ItemStack(painter)));
    }

    /** run/ingame_check_release_2026-12-06.md K-P2: the colour grid picks any dye or washing. */
    @Test
    void picksAnyColourOrWashing() {
        ItemStack stack = new ItemStack(painter);

        ItemPortPainter.select(stack, PortColor.RED);
        assertEquals(PortColor.RED, ItemPortPainter.colorOf(stack));
        assertEquals(PortColor.RED.toColorIndex(), ItemPortPainter.paintIndex(stack, false));

        ItemPortPainter.select(stack, PortColor.NONE);
        assertEquals(PortColor.NONE, ItemPortPainter.colorOf(stack));
        assertEquals(PortColor.NONE.toColorIndex(), ItemPortPainter.paintIndex(stack, false));
    }

    @Test
    void sneakingAlwaysWashes() {
        ItemStack stack = new ItemStack(painter);
        ItemPortPainter.select(stack, PortColor.BLUE);

        assertEquals(PortColor.NONE.toColorIndex(), ItemPortPainter.paintIndex(stack, true));
    }

    /**
     * IC2 reads recolourBlock's colour as 15 minus it, and keeps 0 (black wool) as its plain cable. Washing with
     * the shared NONE index came out as 15, a white cable (run/ingame_check_release.html D-3).
     */
    @Test
    void washingAnIc2CableHandsItBlack() {
        ItemStack stack = new ItemStack(painter);

        assertEquals(PortColor.BLACK.toColorIndex(), ItemPortPainter.paintIndex(stack, true, "IC2:blockCable"));
        ItemPortPainter.select(stack, PortColor.NONE);
        assertEquals(PortColor.BLACK.toColorIndex(), ItemPortPainter.paintIndex(stack, false, "IC2:blockCable"));
    }

    @Test
    void paintingAnIc2CableKeepsTheColour() {
        ItemStack stack = new ItemStack(painter);
        ItemPortPainter.select(stack, PortColor.RED);

        assertEquals(PortColor.RED.toColorIndex(), ItemPortPainter.paintIndex(stack, false, "IC2:blockCable"));
    }

    /** The server reads the open grid's colour every tick, also on the tick the painter leaves its slot. */
    @Test
    void anEmptySlotReadsAsWhiteAndTakesNoColour() {
        assertEquals(PortColor.WHITE, ItemPortPainter.colorOf(null));
        assertDoesNotThrow(() -> ItemPortPainter.select(null, PortColor.RED));
    }
}
