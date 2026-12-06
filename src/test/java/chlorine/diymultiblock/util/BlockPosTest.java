package chlorine.diymultiblock.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The ports look up their neighbours through offset, so it must step exactly one block. */
@DisplayName("BlockPos")
public class BlockPosTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = ForgeDirection.class, names = "UNKNOWN", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("offset steps one block towards the side")
    public void testOffset(ForgeDirection side) {
        BlockPos moved = new BlockPos(10, 64, -3).offset(side);

        assertEquals(10 + side.offsetX, moved.getX());
        assertEquals(64 + side.offsetY, moved.getY());
        assertEquals(-3 + side.offsetZ, moved.getZ());
    }

    @Test
    @DisplayName("offset towards UNKNOWN stays put")
    public void testOffsetUnknown() {
        assertEquals(new BlockPos(1, 2, 3), new BlockPos(1, 2, 3).offset(ForgeDirection.UNKNOWN));
    }

    @Test
    @DisplayName("equal coordinates make equal positions")
    public void testEquality() {
        assertEquals(new BlockPos(1, 2, 3), new BlockPos(1, 2, 3));
        assertEquals(new BlockPos(1, 2, 3).hashCode(), new BlockPos(1, 2, 3).hashCode());
        assertNotEquals(new BlockPos(1, 2, 3), new BlockPos(3, 2, 1));
    }
}
