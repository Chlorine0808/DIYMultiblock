package chlorine.diymultiblock.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The config's list of multi port tank counts (2026-12-07 decision 2): each count becomes a block, so a bad entry is
 * dropped instead of stopping the game, and a list with nothing usable falls back to the default.
 */
class TankCountsTest {

    @Test
    void theDefaultListIsRead() {
        assertArrayEquals(new int[] { 1, 2, 4, 6, 8, 16 }, TankCounts.parse("1,2,4,6,8,16"));
    }

    @Test
    void spacesAreIgnoredAndTheOrderIsKept() {
        assertArrayEquals(new int[] { 3, 1 }, TankCounts.parse(" 3 , 1 "));
    }

    @Test
    void unusableEntriesAreDropped() {
        assertArrayEquals(new int[] { 2, 16 }, TankCounts.parse("0,2,abc,17,-1,16,2"));
    }

    @Test
    void atMostEightCountsAreKept() {
        assertArrayEquals(new int[] { 1, 2, 3, 4, 5, 6, 7, 8 }, TankCounts.parse("1,2,3,4,5,6,7,8,9,10"));
    }

    @Test
    void anEmptyOrUnusableListFallsBackToTheDefault() {
        assertArrayEquals(TankCounts.DEFAULT, TankCounts.parse(""));
        assertArrayEquals(TankCounts.DEFAULT, TankCounts.parse("x,0"));
        assertArrayEquals(TankCounts.DEFAULT, TankCounts.parse(null));
    }

    @Test
    void eachCountIsCraftedFromTheNextSmallerOneAndTheMissingSinglePorts() {
        int[][] steps = TankCounts.upgrades(new int[] { 1, 2, 4, 6, 8, 16 });

        assertArrayEquals(new int[] { 1, 0, 1 }, steps[0]);
        assertArrayEquals(new int[] { 2, 1, 1 }, steps[1]);
        assertArrayEquals(new int[] { 4, 2, 2 }, steps[2]);
        assertArrayEquals(new int[] { 16, 8, 8 }, steps[5]);
    }

    @Test
    void aStepNeedingMoreThanNineItemsHasNoRecipe() {
        int[][] steps = TankCounts.upgrades(new int[] { 16, 2 });

        assertEquals(1, steps.length);
        assertArrayEquals(new int[] { 2, 0, 2 }, steps[0]);
    }
}
