package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Tanks as fluids and gases share them, which a real port cannot show outside the game. */
class PortClaimsTest {

    private static PortClaims.Tank tank(Object content, long amount) {
        return new PortClaims.Tank(content, amount, 1000);
    }

    @Test
    void aSecondKindFindsTheEmptyTankTaken() {
        List<PortClaims.Tank> one = Arrays.asList(tank(null, 0));

        assertEquals(100, PortClaims.pour(one, "water", 100));
        assertEquals(0, PortClaims.pour(one, "lava", 100));
        assertEquals(900, PortClaims.pour(one, "water", 2000));
    }

    @Test
    void aKindFillsItsOwnTankBeforeAnEmptyOne() {
        List<PortClaims.Tank> two = Arrays.asList(tank(null, 0), tank("water", 500));

        assertEquals(500, PortClaims.pour(two, "water", 500));
        assertEquals(1000, PortClaims.pour(two, "lava", 1000));
    }
}
