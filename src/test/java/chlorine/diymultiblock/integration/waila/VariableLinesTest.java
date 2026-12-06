package chlorine.diymultiblock.integration.waila;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** The controller's WAILA lines for its machine variables (run/ingame_check_release.md F5). */
class VariableLinesTest {

    @Test
    void wholeNumbersDropTheirDecimalsAndOthersKeepThree() {
        Map<String, Double> vars = new LinkedHashMap<>();
        vars.put("t", 12.0);
        vars.put("heat", 37.5);
        vars.put("ratio", 1.0 / 3);
        vars.put("cold", -2.0);

        assertEquals(List.of("  t = 12", "  heat = 37.5", "  ratio = 0.333", "  cold = -2"), VariableLines.lines(vars));
    }

    @Test
    void noVariablesNoLines() {
        assertEquals(List.of(), VariableLines.lines(new LinkedHashMap<>()));
    }

    /** run/ingame_check_release_2026-12-06.md K-V1: the list got in the way when not wanted. */
    @Test
    void theListShowsOnlyWhileSneakingAndAHintStandsInForIt() {
        Map<String, Double> vars = new LinkedHashMap<>();
        vars.put("t", 3.0);

        assertEquals(List.of("hint"), VariableLines.tooltip(vars, false, "Variables:", "hint"));
        assertEquals(List.of("Variables:", "  t = 3"), VariableLines.tooltip(vars, true, "Variables:", "hint"));
        assertEquals(List.of(), VariableLines.tooltip(new LinkedHashMap<>(), false, "Variables:", "hint"));
    }
}
