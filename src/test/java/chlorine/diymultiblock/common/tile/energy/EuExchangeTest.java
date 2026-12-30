package chlorine.diymultiblock.common.tile.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * IC2 hands a sink what a source offered, then asks the source to draw it. A port that offered its whole buffer but
 * drew no more than its RF rate made energy: an output port touching a bigger input port filled it at 2048 RF/t from
 * a Generator making 32. The ports themselves need IC2 on the classpath, so the selftest s-defaults-generator-* covers
 * them.
 */
class EuExchangeTest {

    private static final int RF_PER_EU = 4;

    @Test
    void offersNoMoreThanTheTransferRate() {
        assertEquals(32.0, EuExchange.offeredEu(2048, 128, RF_PER_EU));
        assertEquals(10.0, EuExchange.offeredEu(40, 128, RF_PER_EU));
    }

    @Test
    void drawsAllThatWasOffered() {
        assertEquals(128, EuExchange.drawnRf(EuExchange.offeredEu(2048, 128, RF_PER_EU), RF_PER_EU));
    }

    /** Rounding down would hand out the fraction for free, once per tick. */
    @Test
    void roundsAFractionAgainstThePort() {
        assertEquals(1, EuExchange.drawnRf(0.1, RF_PER_EU));
        assertEquals(0, EuExchange.drawnRf(0, RF_PER_EU));
    }
}
