package chlorine.diymultiblock.common.dump;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IconAtlasTest {

    @Test
    void cellsFillARowLeftToRightThenWrap() {
        assertEquals(0, IconAtlas.x(0));
        assertEquals(32, IconAtlas.x(1));
        assertEquals(63 * 32, IconAtlas.x(63));
        assertEquals(0, IconAtlas.x(64));
        assertEquals(0, IconAtlas.y(63));
        assertEquals(32, IconAtlas.y(64));
        assertEquals(64, IconAtlas.y(128));
    }

    @Test
    void rowsAreRoundedUp() {
        assertEquals(0, IconAtlas.rows(0));
        assertEquals(1, IconAtlas.rows(1));
        assertEquals(1, IconAtlas.rows(64));
        assertEquals(2, IconAtlas.rows(65));
    }

    @Test
    void idOmitsMetaZeroOnly() {
        assertEquals("minecraft:wool", IconAtlas.id("minecraft:wool", 0));
        assertEquals("minecraft:wool:14", IconAtlas.id("minecraft:wool", 14));
    }

    @Test
    void nonItemIdsCannotCollideWithItems() {
        assertEquals("#fluid:water", IconAtlas.kindId("fluid", "water"));
        assertEquals("#aspect:ignis", IconAtlas.kindId("aspect", "ignis"));
    }
}
