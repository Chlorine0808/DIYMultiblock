package chlorine.diymultiblock.integration.waila;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

/** The controller's WAILA progress line: percentage and seconds, as in the GUI (C13). */
class ProgressLineTest {

    @Test
    void aRunningRecipeGivesThePercentageAndTheSeconds() {
        NBTTagCompound tag = new NBTTagCompound();
        ProgressLine.write(tag, 30, 200, 2.0);

        assertArrayEquals(new Object[] { 15, "0.8 / 5.0" }, ProgressLine.args(tag));
    }

    @Test
    void noRecipeLengthIsZeroPercent() {
        NBTTagCompound tag = new NBTTagCompound();
        ProgressLine.write(tag, 0, 0, 1.0);

        assertArrayEquals(new Object[] { 0, "0.0 / 0.0" }, ProgressLine.args(tag));
    }

    @Test
    void nothingWrittenNoLine() {
        assertNull(ProgressLine.args(new NBTTagCompound()));
        assertNull(ProgressLine.args(null));
    }
}
