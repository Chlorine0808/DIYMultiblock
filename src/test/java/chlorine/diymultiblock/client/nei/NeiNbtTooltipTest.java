package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import org.junit.jupiter.api.Test;

/**
 * An output's NBT in NEI (C3): the name and enchantments show the usual way, and only what is
 * left over is offered as raw NBT while Shift is held.
 */
class NeiNbtTooltipTest {

    @Test
    void aNameAndEnchantmentsLeaveNothingOver() {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagCompound display = new NBTTagCompound();
        display.setString("Name", "Forged Blade");
        tag.setTag("display", display);
        tag.setTag("ench", new NBTTagList());
        assertNull(NeiNbtTooltip.leftOver(tag));
    }

    @Test
    void otherKeysAreLeftOver() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("forgedAt", 3);
        tag.setTag("display", new NBTTagCompound());
        NBTTagCompound rest = NeiNbtTooltip.leftOver(tag);
        assertEquals(3, rest.getInteger("forgedAt"));
        assertTrue(!rest.hasKey("display"), "the name is shown already");
        assertTrue(tag.hasKey("display"), "the stack's own tag is not touched");
    }

    @Test
    void noTagLeavesNothingOver() {
        assertNull(NeiNbtTooltip.leftOver(null));
    }

    @Test
    void longNbtIsCutIntoLines() {
        List<String> lines = NeiNbtTooltip.split("abcdefghij", 4);
        assertEquals(3, lines.size());
        assertEquals("abcd", lines.get(0));
        assertEquals("ij", lines.get(2));
    }
}
