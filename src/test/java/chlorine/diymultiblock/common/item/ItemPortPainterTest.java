package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.PortColor;

/** The port painter keeps one dye colour and steps through the sixteen (run/ingame_check_release.md D2). */
class ItemPortPainterTest {

    private final ItemPortPainter painter = new ItemPortPainter();

    @Test
    void aNewPainterHoldsWhite() {
        assertEquals(PortColor.WHITE, ItemPortPainter.colorOf(new ItemStack(painter)));
    }

    @Test
    void stepsForwardAndBackAndWrapsAround() {
        ItemStack stack = new ItemStack(painter);

        ItemPortPainter.step(stack, 1);
        assertEquals(PortColor.ORANGE, ItemPortPainter.colorOf(stack));

        ItemPortPainter.step(stack, -2);
        assertEquals(PortColor.BLACK, ItemPortPainter.colorOf(stack));

        ItemPortPainter.step(stack, 1);
        assertEquals(PortColor.WHITE, ItemPortPainter.colorOf(stack));
    }

    @Test
    void neverHoldsUnpainted() {
        ItemStack stack = new ItemStack(painter);
        for (int i = 0; i < 40; i++) {
            ItemPortPainter.step(stack, 1);
            assertEquals(
                true,
                ItemPortPainter.colorOf(stack)
                    .isColored());
        }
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

    @Test
    void steppingFromWashingLandsOnADye() {
        ItemStack stack = new ItemStack(painter);
        ItemPortPainter.select(stack, PortColor.NONE);

        ItemPortPainter.step(stack, 1);

        assertEquals(PortColor.WHITE, ItemPortPainter.colorOf(stack));
    }
}
