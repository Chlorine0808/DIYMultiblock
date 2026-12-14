package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;

class DumpFormatTest {

    @Test
    void fileWrapsEntriesWithTheTimestamp() {
        JsonObject file = DumpFormat.file("2026-12-06T10:00:00", Collections.singletonList(new JsonObject()));
        assertEquals(
            "2026-12-06T10:00:00",
            file.get("generated")
                .getAsString());
        assertEquals(
            1,
            file.getAsJsonArray("entries")
                .size());
    }

    @Test
    void metasAreSortedAndDeduplicated() {
        assertEquals(Arrays.asList(0, 3, 15), DumpFormat.collapseMetas(Arrays.asList(15, 0, 3, 3, 0)));
    }

    @Test
    void noMetasMeansMetaZero() {
        assertEquals(Collections.singletonList(0), DumpFormat.collapseMetas(new ArrayList<Integer>()));
    }

    @Test
    void wildcardMetaIsWrittenAsStar() {
        assertEquals("minecraft:wool:*", DumpFormat.oreEntry("minecraft:wool", DumpFormat.WILDCARD_META));
        assertEquals("minecraft:wool:4", DumpFormat.oreEntry("minecraft:wool", 4));
    }

    @Test
    void modIsThePrefixOfTheRegistryName() {
        assertEquals("thaumcraft", DumpFormat.modOf("thaumcraft:ItemShard"));
        assertEquals("minecraft", DumpFormat.modOf("bare"));
    }

    @Test
    void oreEntriesAreSorted() {
        JsonObject row = DumpFormat.oreRow("logWood", Arrays.asList("b:x:0", "a:y:*"));
        assertEquals(
            "a:y:*",
            row.getAsJsonArray("entries")
                .get(0)
                .getAsString());
    }

    @Test
    void timestampIsIsoLocalDateTime() {
        assertTrue(
            DumpFormat.timestamp(new java.util.Date())
                .matches("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d:\\d\\d"));
    }
}
