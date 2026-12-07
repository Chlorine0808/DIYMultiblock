package chlorine.diymultiblock.integration.waila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

/** The controller's WAILA tier and repeat lines (A4: booster's tier showed nowhere). */
class TierLineTest {

    @Test
    void tiersAreListedByComponentName() {
        Map<String, Integer> tiers = new HashMap<>();
        tiers.put("casing", 3);
        tiers.put("booster", 2);
        NBTTagCompound tag = new NBTTagCompound();
        TierLine.write(tag, tiers, 0);

        assertEquals("booster 2, casing 3", TierLine.tiers(tag));
        assertNull(TierLine.slices(tag));
    }

    @Test
    void aRepeatingStructureGivesItsSliceCount() {
        NBTTagCompound tag = new NBTTagCompound();
        TierLine.write(tag, new HashMap<>(), 4);

        assertNull(TierLine.tiers(tag));
        assertEquals(Integer.valueOf(4), TierLine.slices(tag));
    }

    @Test
    void nothingWrittenNoLine() {
        assertNull(TierLine.tiers(new NBTTagCompound()));
        assertNull(TierLine.slices(new NBTTagCompound()));
        assertNull(TierLine.tiers(null));
    }
}
