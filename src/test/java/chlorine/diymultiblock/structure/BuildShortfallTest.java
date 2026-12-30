package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * SH2 (2026-12-16): after a click the blueprint named what the whole machine needs minus what the player carries, so
 * it listed shortages for blocks already standing, even once the machine had formed. The shortfall now looks only at
 * the cells still to fill, and a cell takes the first of its candidates the player holds, as StructureLib does.
 */
class BuildShortfallTest {

    private static BuildShortfall.Stock<String> stock(Map<String, Integer> held) {
        Map<String, Integer> left = new HashMap<>(held);
        return item -> {
            int n = left.getOrDefault(item, 0);
            if (n <= 0) return false;
            left.put(item, n - 1);
            return true;
        };
    }

    private static Map<String, Integer> map(Object... kv) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) out.put((String) kv[i], (Integer) kv[i + 1]);
        return out;
    }

    @SafeVarargs
    private static List<List<String>> cells(List<String>... cells) {
        return Arrays.asList(cells);
    }

    @Test
    void noOpenCellsLackNothing() {
        assertTrue(
            BuildShortfall.of(Collections.<List<String>>emptyList(), stock(map()))
                .isEmpty());
    }

    @Test
    void eachOpenCellUsesOneCarriedItem() {
        List<String> glass = Collections.singletonList("glass");
        assertEquals(map("glass", 1), BuildShortfall.of(cells(glass, glass, glass), stock(map("glass", 2))));
    }

    @Test
    void aCellTakesItsFirstCandidateThePlayerHolds() {
        List<String> port = Arrays.asList("item_port", "casing");
        // Casing stands in for the port, so the second cell finds no casing left.
        assertEquals(
            map("casing", 1),
            BuildShortfall.of(cells(port, Collections.singletonList("casing")), stock(map("casing", 1))));
    }

    @Test
    void aCellWithNoneOfItsCandidatesCountsTheFirstOnce() {
        List<String> port = Arrays.asList("item_port", "casing");
        assertEquals(map("item_port", 2), BuildShortfall.of(cells(port, port), stock(map())));
    }

    @Test
    void cellsWithoutCandidatesAreSkipped() {
        assertTrue(
            BuildShortfall.of(cells(Collections.<String>emptyList()), stock(map()))
                .isEmpty());
    }
}
