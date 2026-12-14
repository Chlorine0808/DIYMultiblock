package chlorine.diymultiblock.common.tile.redstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** An output port fed by both the structure's redstoneOutputs and a running recipe gives out the stronger. */
@DisplayName("構造体とレシピの赤石出力の重ね方")
public class RedstoneSourcesTest {

    @Test
    @DisplayName("強いほうを出し，その強さの持ち主の strong を使う")
    public void strongerWins() {
        RedstoneSources s = new RedstoneSources();
        s.feedMachine(4, true, 0);
        s.feedRecipe(9, false, 0);

        assertEquals(9, s.getLevel());
        assertFalse(s.isStrong());

        s.feedMachine(12, true, 1);
        assertEquals(12, s.getLevel());
        assertTrue(s.isStrong());
    }

    @Test
    @DisplayName("構造体が毎回 0 を送っても，レシピの信号は消えない")
    public void machineZeroDoesNotHideRecipe() {
        RedstoneSources s = new RedstoneSources();
        s.feedRecipe(7, false, 0);
        s.feedMachine(0, false, 2);

        assertEquals(7, s.getLevel());
    }

    @Test
    @DisplayName("完了時に 1 回送られたレシピの信号は，しばらくして消える")
    public void recipePulseExpires() {
        RedstoneSources s = new RedstoneSources();
        assertTrue(s.feedRecipe(15, false, 100));

        assertFalse(s.expire(100 + RedstoneSignal.EXPIRY_TICKS));
        assertEquals(15, s.getLevel());
        assertTrue(s.expire(101 + RedstoneSignal.EXPIRY_TICKS));
        assertEquals(0, s.getLevel());
    }
}
