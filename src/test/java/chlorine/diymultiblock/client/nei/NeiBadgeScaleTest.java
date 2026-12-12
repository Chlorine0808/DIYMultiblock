package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Badge text stays inside the slot (NR-6, NR-11). */
class NeiBadgeScaleTest {

    @Test
    void shortTextGetsTheFullBadgeScale() {
        assertEquals(0.75f, NeiBadgeScale.fitted(6, 16));
    }

    @Test
    void wideTextShrinksUntilItFitsTheSlot() {
        assertEquals(0.5f, NeiBadgeScale.fitted(32, 16), "16 / 32 is the floor");
        assertEquals(16f / 24f, NeiBadgeScale.fitted(24, 16), 1e-6);
    }

    @Test
    void textTooWideEvenAtTheFloorStaysAtTheFloor() {
        assertEquals(0.5f, NeiBadgeScale.fitted(80, 16));
    }
}
