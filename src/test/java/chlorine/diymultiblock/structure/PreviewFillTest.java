package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.junit.jupiter.api.Test;

import com.gtnewhorizon.structurelib.structure.IStructureElement;

/**
 * The NEI preview of a structure with a block no item places, such as a redstone wire, left out every cell
 * after it, because StructureLib's survival build ends there. The fill goes on past such a cell.
 */
class PreviewFillTest {

    private final List<Integer> placed = new ArrayList<>();

    private IStructureElement<Object> cell(RuntimeException failure) {
        return new IStructureElement<Object>() {

            @Override
            public boolean check(Object t, World world, int x, int y, int z) {
                return false;
            }

            @Override
            public boolean spawnHint(Object t, World world, int x, int y, int z, ItemStack trigger) {
                return false;
            }

            @Override
            public boolean placeBlock(Object t, World world, int x, int y, int z, ItemStack trigger) {
                if (failure != null) throw failure;
                placed.add(x);
                return false;
            }
        };
    }

    private PreviewFill<Object> over(Integer... standing) {
        return new PreviewFill<>(
            new Object(),
            null,
            (world, x, y, z) -> !Arrays.asList(standing)
                .contains(x));
    }

    @Test
    void onlyEmptyCellsAreSet() {
        PreviewFill<Object> fill = over(1);
        for (int x = 0; x < 3; x++) assertTrue(fill.visit(cell(null), null, x, 0, 0, x, 0, 0));
        assertEquals(Arrays.asList(0, 2), placed);
    }

    @Test
    void aBlockThatFailsDoesNotEndTheWalk() {
        PreviewFill<Object> fill = over();
        assertTrue(fill.visit(cell(new IllegalStateException("no world for me")), null, 0, 0, 0, 0, 0, 0));
        assertTrue(fill.visit(cell(null), null, 1, 0, 0, 1, 0, 0));
        assertEquals(Arrays.asList(1), placed);
    }

    @Test
    void aTileThatFailsDoesNotKeepTheOthersFromTicking() {
        int[] ticks = { 0 };
        TileEntity failing = new TileEntity() {

            @Override
            public void updateEntity() {
                throw new NullPointerException("no energy net here");
            }
        };
        TileEntity ticking = new TileEntity() {

            @Override
            public void updateEntity() {
                ticks[0]++;
            }
        };
        PreviewFill.updateTiles(Arrays.asList(failing, ticking));
        assertEquals(1, ticks[0]);
    }
}
