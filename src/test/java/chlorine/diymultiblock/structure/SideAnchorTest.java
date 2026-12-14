package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.core.StructureEntryBuilder;
import chlorine.diymultiblock.api.structure.core.StructureLayer;
import chlorine.diymultiblock.api.structure.core.TierStructureRef.OffsetPair;

/**
 * tierStructures の offsets（O10）：数は [右, 上, 奥]，anchor は副構造の記号．
 *
 * 副構造の「どのマス」が target に立つか（記号・Q・下の角）と，そのマスが機械の向きによらず
 * コントローラの正面から見た右・上・奥に来ることを，StructureLib の座標変換を通して縛る．
 */
@DisplayName("副構造の置き場所（offsets と anchor）")
public class SideAnchorTest {

    /** Three cells stacked: G on top, C in the middle, B at the bottom. */
    private static IStructureEntry tower() {
        return new StructureEntryBuilder().setName("Tower")
            .addLayer(new StructureLayer("top", Arrays.asList("G"), null))
            .addLayer(new StructureLayer("mid", Arrays.asList("C"), null))
            .addLayer(new StructureLayer("low", Arrays.asList("B"), null))
            .build();
    }

    /** Where the given cell of the side structure lands, relative to the controller. */
    private static int[] landing(ExtendedFacing facing, int[] base, int[] cell) {
        return StructureCellLocator.toWorld(facing, 0, 0, 0, base, cell[0], cell[1], cell[2]);
    }

    private static int[] spot(IStructureEntry side, int[] target, String anchor) {
        return SideAnchor.baseOffset(side, new OffsetPair(target, anchor));
    }

    @Test
    @DisplayName("anchor の記号のマスが target に立つ")
    public void testSymbolAnchor() {
        String[][] shape = SideAnchor.processedMinShape(tower());
        int[] c = SideAnchor.cell(shape, 'C');
        int[] base = spot(tower(), new int[] { 3, 0, 0 }, "C");
        // North-facing: the front looks north, so right is west.
        assertArrayEquals(new int[] { -3, 0, 0 }, landing(ExtendedFacing.of(ForgeDirection.NORTH), base, c));
    }

    @Test
    @DisplayName("anchor が無く Q も無ければ，一番下の層・左の列・手前の行の角が target に立つ")
    public void testCornerFallback() {
        String[][] shape = SideAnchor.processedMinShape(tower());
        int[] bottom = SideAnchor.cell(shape, 'B');
        assertArrayEquals(bottom, SideAnchor.cell(shape, null));

        IStructureEntry slab = new StructureEntryBuilder().setName("Slab")
            .addLayer(new StructureLayer("top", Arrays.asList("ab", "cd"), null))
            .addLayer(new StructureLayer("low", Arrays.asList("ef", "gh"), null))
            .build();
        String[][] s = SideAnchor.processedMinShape(slab);
        // Rows are written back first, so the front row is the last one.
        assertArrayEquals(SideAnchor.cell(s, 'g'), SideAnchor.cell(s, null));
    }

    @Test
    @DisplayName("anchor が無ければ副構造の Q が target に立ち，Q は形成で見ない")
    public void testQFallback() {
        IStructureEntry marked = new StructureEntryBuilder().setName("Marked")
            .addLayer(new StructureLayer("top", Arrays.asList("GG"), null))
            .addLayer(new StructureLayer("low", Arrays.asList("BQ"), null))
            .build();
        String[][] shape = SideAnchor.processedMinShape(marked);
        assertArrayEquals(SideAnchor.cell(shape, 'Q'), SideAnchor.cell(shape, null));
        assertArrayEquals(new String[][] { { "GG" }, { "B " } }, SideAnchor.sideShape(shape));
    }

    @Test
    @DisplayName("副構造に無い記号は置き場所にならない")
    public void testMissingSymbol() {
        assertNull(spot(tower(), new int[] { 0, 0, 0 }, "X"));
    }

    @Test
    @DisplayName("どの向きでも [右, 上, 奥] はコントローラの正面から見た向き")
    public void testFourFacings() {
        int[] target = { 1, 2, 3 };
        int[] base = spot(tower(), target, "C");
        int[] c = SideAnchor.cell(SideAnchor.processedMinShape(tower()), 'C');
        for (ForgeDirection front : new ForgeDirection[] { ForgeDirection.NORTH, ForgeDirection.EAST,
            ForgeDirection.SOUTH, ForgeDirection.WEST }) {
            // The viewer stands in front looking back at the machine: back is against the front,
            // and right is that view direction crossed with up.
            int[] back = { -front.offsetX, -front.offsetY, -front.offsetZ };
            int[] right = { -back[2], 0, back[0] };
            int[] expected = new int[3];
            for (int i = 0; i < 3; i++)
                expected[i] = right[i] * target[0] + (i == 1 ? target[1] : 0) + back[i] * target[2];
            assertArrayEquals(expected, landing(ExtendedFacing.of(front), base, c), front.name());
        }
    }
}
