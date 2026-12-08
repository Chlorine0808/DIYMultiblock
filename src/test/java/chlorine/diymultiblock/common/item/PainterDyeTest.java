package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.PortColor;

/** The port painter spends stored dye, refilled from dye items or dye fluid (run/painter_dye_2026-12-08.md). */
class PainterDyeTest {

    private final ItemStack stack = new ItemStack(new ItemPortPainter());

    @Test
    void aNewPainterHoldsNoDye() {
        assertEquals(0, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void fillsEachColourUpToItsCapacity() {
        assertEquals(PainterDye.CAPACITY, PainterDye.fill(stack, PortColor.RED, PainterDye.CAPACITY + 50, true));
        assertEquals(0, PainterDye.fill(stack, PortColor.RED, 1, true));
        assertEquals(PainterDye.CAPACITY, PainterDye.amount(stack, PortColor.RED));
        assertEquals(0, PainterDye.amount(stack, PortColor.BLUE));
    }

    @Test
    void simulatedFillKeepsTheStore() {
        assertEquals(100, PainterDye.fill(stack, PortColor.RED, 100, false));
        assertEquals(0, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void drainsOnlyWhatIsStored() {
        PainterDye.fill(stack, PortColor.RED, 30, true);

        assertEquals(30, PainterDye.drain(stack, PortColor.RED, 100, true));
        assertEquals(0, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void readyWithEnoughStoredDoesNotPull() {
        PainterDye.fill(stack, PortColor.RED, PainterDye.PER_PAINT, true);

        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> { throw new AssertionError("pulled a dye"); }));
    }

    @Test
    void readyPullsADyeItemWhenShort() {
        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> true));
        assertEquals(PainterDye.PER_DYE_ITEM, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void notReadyWithoutStoreOrDye() {
        assertFalse(PainterDye.ready(stack, PortColor.RED, () -> false));
    }

    @Test
    void spendTakesOnePaint() {
        PainterDye.fill(stack, PortColor.RED, 100, true);

        PainterDye.spend(stack, PortColor.RED);

        assertEquals(100 - PainterDye.PER_PAINT, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void namesADyeFluidPerColour() {
        assertEquals("dye_light_blue", PainterDye.fluidName(PortColor.LIGHT_BLUE));
        assertEquals(PortColor.LIGHT_BLUE, PainterDye.colourOfFluid("dye_light_blue"));
        assertNull(PainterDye.colourOfFluid("water"));
        assertNull(PainterDye.colourOfFluid("dye_none"));
        assertNull(PainterDye.fluidName(PortColor.NONE));
    }
}
