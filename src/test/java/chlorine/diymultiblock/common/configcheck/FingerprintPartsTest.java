package chlorine.diymultiblock.common.configcheck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * Forge 10.13.4.1614 writes a custom payload's length as a short and does not split it, so a server-to-client
 * packet holds at most 32767 bytes. A pack with a few hundred recipe files passes that, so the list goes in parts
 * and the client puts them back together. A part from an older send (a reload right after the login) must not be
 * mixed into a newer one.
 */
class FingerprintPartsTest {

    private static Map<String, Long> many(int n) {
        Map<String, Long> m = new TreeMap<>();
        for (int i = 0; i < n; i++)
            m.put(String.format("recipes/group_%04d/some_long_recipe_file_name.json", i), (long) i);
        return m;
    }

    @Test
    void everyPartStaysUnderTheBudget() {
        List<Map<String, Long>> parts = FingerprintParts.split(many(2000), 4000);
        assertTrue(parts.size() > 1);
        int total = 0;
        for (Map<String, Long> part : parts) {
            assertTrue(FingerprintParts.bytes(part) <= 4000, "part of " + FingerprintParts.bytes(part) + " bytes");
            total += part.size();
        }
        assertEquals(2000, total);
    }

    @Test
    void anEmptyListIsStillOnePart() {
        assertEquals(
            1,
            FingerprintParts.split(new TreeMap<>(), 4000)
                .size());
    }

    @Test
    void partsOfOneSendComeBackWhole() {
        Map<String, Long> all = many(500);
        List<Map<String, Long>> parts = FingerprintParts.split(all, 4000);
        FingerprintParts.Assembler a = new FingerprintParts.Assembler();
        Map<String, Long> done = null;
        for (int i = 0; i < parts.size(); i++) {
            assertNull(done);
            done = a.accept(7, i, parts.size(), parts.get(i));
        }
        assertEquals(all, done);
    }

    @Test
    void aNewSendDropsTheUnfinishedOldOne() {
        Map<String, Long> old = many(500), fresh = many(3);
        List<Map<String, Long>> oldParts = FingerprintParts.split(old, 4000);
        FingerprintParts.Assembler a = new FingerprintParts.Assembler();
        assertNull(a.accept(1, 0, oldParts.size(), oldParts.get(0)));
        assertEquals(fresh, a.accept(2, 0, 1, fresh));
        // The rest of the old send arrives late and completes nothing.
        for (int i = 1; i < oldParts.size(); i++) assertNull(a.accept(1, i, oldParts.size(), oldParts.get(i)));
    }
}
