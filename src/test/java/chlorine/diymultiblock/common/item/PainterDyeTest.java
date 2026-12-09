package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.ItemStack;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.config.MachineryConfig;

/** The port painter spends stored dye, refilled from dye items or dye fluid (run/painter_dye_2026-12-08.md). */
class PainterDyeTest {

    private final ItemStack stack = new ItemStack(new ItemPortPainter());

    private final int savedCapacity = MachineryConfig.painterDyeCapacity;
    private final int savedPerPaint = MachineryConfig.painterDyePerPaint;
    private final int savedPerDyeItem = MachineryConfig.painterDyePerDyeItem;

    @AfterEach
    void restoreConfig() {
        MachineryConfig.painterDyeCapacity = savedCapacity;
        MachineryConfig.painterDyePerPaint = savedPerPaint;
        MachineryConfig.painterDyePerDyeItem = savedPerDyeItem;
    }

    @Test
    void aNewPainterHoldsNoDye() {
        assertEquals(0, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void fillsEachColourUpToItsCapacity() {
        assertEquals(PainterDye.capacity(), PainterDye.fill(stack, PortColor.RED, PainterDye.capacity() + 50, true));
        assertEquals(0, PainterDye.fill(stack, PortColor.RED, 1, true));
        assertEquals(PainterDye.capacity(), PainterDye.amount(stack, PortColor.RED));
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
        PainterDye.fill(stack, PortColor.RED, PainterDye.perPaint(), true);

        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> { throw new AssertionError("pulled a dye"); }));
    }

    @Test
    void readyPullsADyeItemWhenShort() {
        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> true));
        assertEquals(PainterDye.perDyeItem(), PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void notReadyWithoutStoreOrDye() {
        assertFalse(PainterDye.ready(stack, PortColor.RED, () -> false));
    }

    @Test
    void spendTakesOnePaint() {
        PainterDye.fill(stack, PortColor.RED, 100, true);

        PainterDye.spend(stack, PortColor.RED);

        assertEquals(100 - PainterDye.perPaint(), PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void namesADyeFluidPerColour() {
        assertEquals("dye_light_blue", PainterDye.fluidName(PortColor.LIGHT_BLUE));
        assertEquals(PortColor.LIGHT_BLUE, PainterDye.colourOfFluid("dye_light_blue"));
        assertNull(PainterDye.colourOfFluid("water"));
        assertNull(PainterDye.colourOfFluid("dye_none"));
        assertNull(PainterDye.fluidName(PortColor.NONE));
    }

    // The three amounts come from the config (run/prompt_fix_2026-12-09.md 8).

    @Test
    void theConfigSetsTheCapacity() {
        MachineryConfig.painterDyeCapacity = 150;

        assertEquals(150, PainterDye.fill(stack, PortColor.RED, 1000, true));
    }

    @Test
    void theConfigSetsWhatADyeItemAddsAndAPaintSpends() {
        MachineryConfig.painterDyePerDyeItem = 100;
        MachineryConfig.painterDyePerPaint = 10;

        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> true));
        PainterDye.spend(stack, PortColor.RED);

        assertEquals(90, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void aDyeItemNeverOverfillsASmallerCapacity() {
        MachineryConfig.painterDyeCapacity = 50;
        MachineryConfig.painterDyePerDyeItem = 200;

        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> true));
        assertEquals(50, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void zeroPerPaintPaintsForFree() {
        MachineryConfig.painterDyePerPaint = 0;

        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> { throw new AssertionError("pulled a dye"); }));
        PainterDye.spend(stack, PortColor.RED);

        assertEquals(0, PainterDye.amount(stack, PortColor.RED));
    }

    @Test
    void aStoreAboveALoweredCapacityTakesNothingAndStillPaints() {
        PainterDye.fill(stack, PortColor.RED, 1000, true);
        MachineryConfig.painterDyeCapacity = 100;

        assertEquals(0, PainterDye.fill(stack, PortColor.RED, 50, true));
        assertTrue(PainterDye.ready(stack, PortColor.RED, () -> false));
    }
}
