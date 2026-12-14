package chlorine.diymultiblock.common.tile.redstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The signal a redstone output port holds, and its fall to 0 when no one feeds it. Spec §4.4. */
@DisplayName("出力ポートの信号")
public class RedstoneSignalTest {

    @Test
    @DisplayName("0〜15 に収め，変わったときだけ true")
    public void clampsAndReportsChange() {
        RedstoneSignal signal = new RedstoneSignal();
        assertTrue(signal.feed(20, false, 0));
        assertEquals(15, signal.getLevel());
        assertFalse(signal.feed(15, false, 2));
        assertTrue(signal.feed(-3, false, 4));
        assertEquals(0, signal.getLevel());
        assertTrue(signal.feed(0, true, 6), "強弱だけ変わっても通知する");
    }

    @Test
    @DisplayName("10 tick 渡されなければ 0 に落ちる")
    public void expiresWhenNotFed() {
        RedstoneSignal signal = new RedstoneSignal();
        signal.feed(9, true, 100);
        assertFalse(signal.expire(110));
        assertEquals(9, signal.getLevel());
        assertTrue(signal.expire(111));
        assertEquals(0, signal.getLevel());
        assertFalse(signal.isStrong());
        assertFalse(signal.expire(200), "既に 0 なら変化なし");
    }

    @Test
    @DisplayName("読み込んだ信号はすぐには落ちず，そこから 10 tick で落ちる")
    public void loadedSignalStartsItsClockOnFirstTick() {
        RedstoneSignal signal = new RedstoneSignal();
        signal.load(7, false);
        assertFalse(signal.expire(5000));
        assertEquals(7, signal.getLevel());
        assertTrue(signal.expire(5011));
    }
}
