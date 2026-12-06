package chlorine.diymultiblock.common.item;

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
}
