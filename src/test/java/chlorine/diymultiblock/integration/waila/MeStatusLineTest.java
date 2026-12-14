package chlorine.diymultiblock.integration.waila;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

/**
 * MF7: WAILA said "connected" on an ME port that was on no network, because the port sent whether its proxy had been
 * set up instead of whether the grid had it.
 */
class MeStatusLineTest {

    private static NBTTagCompound sent(boolean active, boolean powered) {
        NBTTagCompound tag = new NBTTagCompound();
        MeStatusLine.write(tag, active, powered);
        return tag;
    }

    @Test
    void aPortOnAGridWithAChannelIsOnline() {
        assertEquals("waila.me.online", MeStatusLine.langKey(sent(true, true)));
    }

    @Test
    void aPoweredPortWithoutAChannelSaysSo() {
        assertEquals("waila.me.no_channel", MeStatusLine.langKey(sent(false, true)));
    }

    @Test
    void aPortOnNoNetworkIsOffline() {
        assertEquals("waila.me.offline", MeStatusLine.langKey(sent(false, false)));
    }

    @Test
    void noDataFromTheServerIsOfflineNotOnline() {
        assertEquals("waila.me.offline", MeStatusLine.langKey(new NBTTagCompound()));
        assertEquals("waila.me.offline", MeStatusLine.langKey(null));
    }
}
