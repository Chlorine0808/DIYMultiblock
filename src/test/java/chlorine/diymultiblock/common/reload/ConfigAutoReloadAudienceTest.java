package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConfigAutoReloadAudienceTest {

    @Test
    void onADedicatedServerOnlyOperatorsHearUnlessEveryoneIsAsked() {
        assertTrue(ConfigAutoReload.receivesAnnouncement(false, true, false));
        assertFalse(ConfigAutoReload.receivesAnnouncement(false, false, false));
        assertTrue(ConfigAutoReload.receivesAnnouncement(true, false, false));
    }

    @Test
    void aSinglePlayerHostHearsEvenWithoutCheats() {
        assertTrue(ConfigAutoReload.receivesAnnouncement(false, false, true));
    }
}
