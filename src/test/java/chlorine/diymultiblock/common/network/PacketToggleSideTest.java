package chlorine.diymultiblock.common.network;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("面の切り替えパケットの確認")
public class PacketToggleSideTest {

    @Test
    @DisplayName("面の番号は 0 から 5 だけ通す")
    void sideRange() {
        assertFalse(PacketToggleSide.isPlausible(-1, 1));
        assertTrue(PacketToggleSide.isPlausible(0, 1));
        assertTrue(PacketToggleSide.isPlausible(5, 1));
        assertFalse(PacketToggleSide.isPlausible(6, 1));
    }

    @Test
    @DisplayName("8 マスより遠いものは断る")
    void distance() {
        assertTrue(PacketToggleSide.isPlausible(2, 64));
        assertFalse(PacketToggleSide.isPlausible(2, 64.5));
    }
}
