package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.common.command.LoadErrorReport;

// A world opened to LAN is still "single player", so asking only that told every LAN guest which config
// files changed. Decided 2026-12-09 with the user: the same readers as LoadErrorReport.mayRead.
class ConfigAutoReloadAudienceTest {

    @Test
    void onlyOperatorsHearUnlessEveryoneIsAsked() {
        assertTrue(ConfigAutoReload.receivesAnnouncement(false, true, false));
        assertFalse(ConfigAutoReload.receivesAnnouncement(false, false, false));
        assertTrue(ConfigAutoReload.receivesAnnouncement(true, false, false));
    }

    @Test
    void theWorldOwnerHearsEvenWithoutCheats() {
        assertTrue(
            ConfigAutoReload
                .receivesAnnouncement(false, false, LoadErrorReport.isWorldOwner(true, true, "host", "host")));
    }

    @Test
    void aLanGuestDoesNotHear() {
        assertFalse(
            ConfigAutoReload
                .receivesAnnouncement(false, false, LoadErrorReport.isWorldOwner(true, true, "guest", "host")));
    }

    @Test
    void nobodyOwnsADedicatedServer() {
        assertFalse(LoadErrorReport.isWorldOwner(false, true, "host", "host"));
    }

    @Test
    void theConsoleIsNotTheOwnerEvenUnderTheOwnersName() {
        assertFalse(LoadErrorReport.isWorldOwner(true, false, "host", "host"));
    }
}
