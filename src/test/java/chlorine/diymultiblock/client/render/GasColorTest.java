package chlorine.diymultiblock.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

/**
 * A gas canister shows its gas's colour (run/ingame_check_release_2026-12-06.md K-C4). Mekanism's Gas has no colour,
 * so it is taken from the gas's fluid, then from its icon, and last made up from the name so gases still differ.
 */
class GasColorTest {

    @Test
    void averagesOnlyThePixelsThatShow() {
        int[] pixels = { 0xFFFF0000, 0xFF0000FF, 0x00FFFFFF };

        assertEquals(0x7F007F, GasColor.average(pixels));
    }

    @Test
    void anImageWithNothingShowingHasNoAverage() {
        assertEquals(GasColor.NONE, GasColor.average(new int[] { 0x00123456 }));
    }

    @Test
    void prefersTheFluidColourThenTheIconThenTheName() {
        assertEquals(0x00FF00, GasColor.pick(0x00FF00, 0x0000FF, "hydrogen"));
        assertEquals(0x0000FF, GasColor.pick(0xFFFFFF, 0x0000FF, "hydrogen"));
        assertEquals(GasColor.fromName("hydrogen"), GasColor.pick(0xFFFFFF, GasColor.NONE, "hydrogen"));
    }

    @Test
    void namesGiveStableDifferentColours() {
        assertEquals(GasColor.fromName("oxygen"), GasColor.fromName("oxygen"));
        assertNotEquals(GasColor.fromName("oxygen"), GasColor.fromName("chlorine"));
    }
}
