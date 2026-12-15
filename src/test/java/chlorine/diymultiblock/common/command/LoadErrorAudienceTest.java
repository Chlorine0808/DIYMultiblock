package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// Opening a single player world to LAN with cheats allowed gives every guest operator rights, and 1.7.10
// answers "operator" for them. Load errors, /dmb errors and /dmb reload show the machine's config folder,
// so on a world with an owner only the owner may have them. A dedicated server has no owner and keeps
// asking for operator. Decided 2026-12-16 (run/prompt_night_t1_paths, P3).
class LoadErrorAudienceTest {

    @Test
    @DisplayName("専用サーバーでは OP だけが読める")
    void onADedicatedServerOperatorsRead() {
        assertTrue(LoadErrorAudience.mayRead(true, null, "admin", true));
        assertFalse(LoadErrorAudience.mayRead(true, null, "player", false));
    }

    @Test
    @DisplayName("専用サーバーでは持ち主の名前が偶然同じでも OP でなければ読めない")
    void aDedicatedServerHasNoOwner() {
        assertFalse(LoadErrorAudience.mayRead(true, "host", "host", false));
    }

    @Test
    @DisplayName("シングルの持ち主は，チートの有無によらず読める")
    void theOwnerOfASinglePlayerWorldReadsWithOrWithoutCheats() {
        assertTrue(LoadErrorAudience.mayRead(false, "host", "host", false));
        assertTrue(LoadErrorAudience.mayRead(false, "host", "host", true));
    }

    @Test
    @DisplayName("LAN の客は，チートで OP 相当でも読めない")
    void aLanGuestWithCheatsCannotRead() {
        assertFalse(LoadErrorAudience.mayRead(false, "host", "guest", true));
        assertFalse(LoadErrorAudience.mayRead(false, "host", "guest", false));
    }

    @Test
    @DisplayName("/dmb reload は OP であることも求め，シングルの持ち主はチートが無ければ今まで通り断られる")
    void reloadStillNeedsOperatorRights() {
        assertTrue(LoadErrorAudience.mayReload(true, null, "admin", true));
        assertFalse(LoadErrorAudience.mayReload(true, null, "player", false));
        assertTrue(LoadErrorAudience.mayReload(false, "host", "host", true));
        assertFalse(LoadErrorAudience.mayReload(false, "host", "host", false));
        assertFalse(LoadErrorAudience.mayReload(false, "host", "guest", true));
    }

    // A guest of a LAN world with cheats can place a command block, which counts as an operator and is no
    // player, and read /dmb errors from its Last Output. Review fix 2026-12-16.
    @Test
    @DisplayName("持ち主のいる世界では，プレイヤーでない送り手はサーバー自身しか通らない")
    void inAWorldWithAnOwnerOnlyTheServerItselfPasses() {
        assertFalse(LoadErrorAudience.mayReadFromNonPlayer(false, false, true));
        assertTrue(LoadErrorAudience.mayReadFromNonPlayer(false, true, true));
        assertFalse(LoadErrorAudience.mayReloadFromNonPlayer(false, false, true));
        assertTrue(LoadErrorAudience.mayReloadFromNonPlayer(false, true, true));
    }

    @Test
    @DisplayName("専用サーバーのコンソール・RCON・コマンドブロックは今まで通り OP で判定する")
    void aDedicatedServerKeepsTheOperatorCheckForNonPlayers() {
        assertTrue(LoadErrorAudience.mayReadFromNonPlayer(true, false, true));
        assertFalse(LoadErrorAudience.mayReadFromNonPlayer(true, false, false));
        assertTrue(LoadErrorAudience.mayReloadFromNonPlayer(true, false, true));
        assertFalse(LoadErrorAudience.mayReloadFromNonPlayer(true, false, false));
    }
}
