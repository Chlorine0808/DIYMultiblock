package chlorine.diymultiblock.common.configcheck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

/**
 * The client compares the server's list with its own and has to say which way each file is off, since the fix
 * differs: a file only on the server is missing, one only on the client is extra, one in both was edited.
 */
class ConfigDiffTest {

    private static Map<String, Long> list(Object... pathAndHash) {
        Map<String, Long> m = new TreeMap<>();
        for (int i = 0; i < pathAndHash.length; i += 2) {
            m.put((String) pathAndHash[i], ((Number) pathAndHash[i + 1]).longValue());
        }
        return m;
    }

    @Test
    void sameListsMatch() {
        ConfigDiff d = ConfigDiff.between(list("a.json", 1, "b.json", 2), list("b.json", 2, "a.json", 1));
        assertTrue(d.isEmpty());
        assertEquals(0, d.size());
    }

    @Test
    void sortsEachFileIntoItsKind() {
        ConfigDiff d = ConfigDiff.between(
            list("same.json", 1, "edited.json", 2, "missing.json", 3, "general.cfg#itemPortSlots", 4),
            list("same.json", 1, "edited.json", 9, "extra.json", 5, "general.cfg#itemPortSlots", 7));
        assertFalse(d.isEmpty());
        assertEquals(Collections.singletonList("missing.json"), d.onlyOnServer());
        assertEquals(Collections.singletonList("extra.json"), d.onlyOnClient());
        assertEquals(Arrays.asList("edited.json", "general.cfg#itemPortSlots"), d.differs());
        assertEquals(4, d.size());
    }

    @Test
    void entriesComeServerOnlyThenClientOnlyThenDifferentEachSortedByPath() {
        ConfigDiff d = ConfigDiff.between(
            list("z.json", 1, "y.json", 1, "d2.json", 1, "d1.json", 1),
            list("c.json", 1, "d2.json", 2, "d1.json", 2));
        List<ConfigDiff.Entry> all = d.entries();
        assertEquals(5, all.size());
        assertEquals(ConfigDiff.Kind.SERVER_ONLY, all.get(0).kind);
        assertEquals("y.json", all.get(0).path);
        assertEquals("z.json", all.get(1).path);
        assertEquals(ConfigDiff.Kind.CLIENT_ONLY, all.get(2).kind);
        assertEquals("c.json", all.get(2).path);
        assertEquals(ConfigDiff.Kind.DIFFERENT, all.get(3).kind);
        assertEquals("d1.json", all.get(3).path);
        assertEquals("d2.json", all.get(4).path);
    }
}
