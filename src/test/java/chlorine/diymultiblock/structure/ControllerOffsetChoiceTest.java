package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/**
 * The hologram, the auto-build and NEI took an offset of {0,0,0} from Q as "not registered" and fell back to
 * controllerOffset or {0,0,1}, so a structure with Q at the shape's corner was built one block off
 * (run/docs_audit_2026-12-07.md DC9).
 */
class ControllerOffsetChoiceTest {

    @Test
    void theOffsetFromQWinsEvenAtTheCorner() {
        assertArrayEquals(
            new int[] { 0, 0, 0 },
            CustomStructureRegistry.chooseOffset(new int[] { 0, 0, 0 }, new int[] { 1, 2, 3 }, new int[] { 0, 0, 1 }));
    }

    @Test
    void controllerOffsetIsUsedOnlyWithoutAShapeFromQ() {
        assertArrayEquals(
            new int[] { 1, 2, 3 },
            CustomStructureRegistry.chooseOffset(null, new int[] { 1, 2, 3 }, new int[] { 0, 0, 1 }));
        assertArrayEquals(
            new int[] { 0, 0, 1 },
            CustomStructureRegistry.chooseOffset(null, null, new int[] { 0, 0, 1 }));
    }
}
