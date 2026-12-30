package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.function.IntFunction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * A dimension condition names its dimensions, also inside "or" and "not" where NEI shows describe() as is
 * (SH4 on 2026-12-20 saw "[-1]"). A dimension the namer does not know falls back to "Dim N".
 */
class DimensionDescriptionTest {

    private static final IntFunction<String> FAKE = id -> id == -1 ? "Nether" : null;

    @AfterEach
    void restoreNamer() {
        DimensionCondition.setNamer(null);
    }

    @Test
    void namesKnownDimensionsAndNumbersTheRest() {
        DimensionCondition.setNamer(FAKE);
        String text = String.valueOf(
            new DimensionCondition(Arrays.asList(-1, 7)).describe()
                .getArgs()
                .get(0));
        assertEquals("Nether, Dim 7", text);
    }

    @Test
    void withoutANamerForgeNamesTheVanillaDimensions() {
        String text = String.valueOf(
            new DimensionCondition(Arrays.asList(0, -1, 77)).describe()
                .getArgs()
                .get(0));
        assertEquals("Overworld, Nether, Dim 77", text);
    }
}
