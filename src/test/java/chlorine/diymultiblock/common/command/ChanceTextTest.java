package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** `chance` takes a fraction or a percentage (run/ingame_check_release_2026-12-06.md H3: `25` should mean 25%). */
class ChanceTextTest {

    @Test
    void aNumberAboveOneIsAPercentage() {
        assertEquals(0.25, ChanceText.parse("25"));
        assertEquals(0.025, ChanceText.parse("2.5"), 1e-12);
        assertEquals(1.0, ChanceText.parse("100"));
    }

    @Test
    void aPercentSignAlwaysMeansAPercentage() {
        assertEquals(0.25, ChanceText.parse("25%"));
        assertEquals(0.005, ChanceText.parse("0.5%"), 1e-12);
    }

    @Test
    void upToOneIsAFraction() {
        assertEquals(0.5, ChanceText.parse("0.5"));
        assertEquals(1.0, ChanceText.parse("1"));
    }

    @Test
    void refusesWhatIsNoChance() {
        for (String text : new String[] { "0", "0%", "-5", "101", "150%", "half", "" }) {
            assertThrows(IllegalArgumentException.class, () -> ChanceText.parse(text), text);
        }
    }
}
