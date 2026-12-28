package chlorine.diymultiblock.client.nei.modular.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.client.nei.modular.layout.RecipePageLayout.Cell;
import chlorine.diymultiblock.client.nei.modular.layout.RecipePageLayout.Result;
import chlorine.diymultiblock.client.nei.modular.layout.RecipePageLayout.Side;
import chlorine.diymultiblock.client.nei.modular.layout.RecipePageLayout.Spec;

/**
 * The horizontal NEI recipe page (N1): inputs on the left, the arrow in the middle, outputs
 * on the right, each side wrapping at three columns, information lines underneath.
 */
class RecipePageLayoutTest {

    private static List<Cell> slots(int n) {
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < n; i++) cells.add(Cell.slot());
        return cells;
    }

    private static Spec spec(int inputs, int outputs) {
        Spec spec = new Spec();
        spec.inputs = new Side(slots(inputs));
        spec.outputs = new Side(slots(outputs));
        return spec;
    }

    @Test
    void inputsStartAtTheLeftAndWrapAfterThreeColumns() {
        Result r = RecipePageLayout.layout(spec(5, 1));
        Point first = r.inputs.cells.get(0).at;
        assertEquals(first.y, r.inputs.cells.get(2).at.y, "the third slot shares the first row");
        assertEquals(first.x + 2 * RecipePageLayout.SLOT, r.inputs.cells.get(2).at.x);
        assertEquals(first.x, r.inputs.cells.get(3).at.x, "the fourth slot starts a new row");
        assertEquals(first.y + RecipePageLayout.SLOT, r.inputs.cells.get(3).at.y);
    }

    @Test
    void outputsEndAtTheRightEdge() {
        Result r = RecipePageLayout.layout(spec(1, 2));
        Point last = r.outputs.cells.get(1).at;
        assertEquals(RecipePageLayout.WIDTH, last.x + RecipePageLayout.SLOT);
    }

    @Test
    void theArrowSitsBetweenTheTwoSides() {
        Result r = RecipePageLayout.layout(spec(3, 3));
        int leftEdge = r.inputs.cells.get(2).at.x + RecipePageLayout.SLOT;
        int rightEdge = r.outputs.cells.get(0).at.x;
        assertTrue(r.arrow.x >= leftEdge && r.arrow.x + r.arrow.width <= rightEdge, r.arrow + " overlaps a side");
    }

    @Test
    void aTallSideMakesTheBodyTaller() {
        int oneRow = RecipePageLayout.layout(spec(3, 1)).height;
        int threeRows = RecipePageLayout.layout(spec(9, 1)).height;
        assertEquals(oneRow + 2 * RecipePageLayout.SLOT, threeRows);
    }

    @Test
    void aBigCellTakesTwoColumnsAndTwoRows() {
        Spec spec = new Spec();
        spec.inputs = new Side(Arrays.asList(Cell.slot(), Cell.big(), Cell.slot()));
        spec.outputs = new Side(slots(1));
        Result r = RecipePageLayout.layout(spec);
        Point slot = r.inputs.cells.get(0).at;
        Point big = r.inputs.cells.get(1).at;
        Point after = r.inputs.cells.get(2).at;
        assertEquals(slot.x + RecipePageLayout.SLOT, big.x, "the big cell fits beside the first slot");
        assertEquals(slot.y, big.y);
        assertEquals(slot.x, after.x, "the next slot fills the hole under the first");
        assertEquals(slot.y + RecipePageLayout.SLOT, after.y);
    }

    @Test
    void theEnergyBarStandsOutsideTheItems() {
        Spec spec = spec(2, 2);
        spec.inputs.energyBar = true;
        spec.outputs.energyBar = true;
        Result r = RecipePageLayout.layout(spec);
        assertTrue(r.inputs.energyBarAt.x + r.inputs.energyBarAt.width <= r.inputs.cells.get(0).at.x);
        assertEquals(0, r.inputs.energyBarAt.x);
        assertTrue(r.outputs.energyBarAt.x >= r.outputs.cells.get(1).at.x + RecipePageLayout.SLOT);
        assertEquals(RecipePageLayout.WIDTH, r.outputs.energyBarAt.x + r.outputs.energyBarAt.width);
    }

    @Test
    void noEnergyMeansNoBar() {
        assertNull(RecipePageLayout.layout(spec(1, 1)).inputs.energyBarAt);
    }

    @Test
    void theManaBarRunsUnderItsSide() {
        Spec spec = spec(4, 1);
        spec.inputs.manaBar = true;
        Result r = RecipePageLayout.layout(spec);
        Rectangle mana = r.inputs.manaBarAt;
        assertTrue(mana.y >= r.inputs.cells.get(3).at.y + RecipePageLayout.SLOT);
        assertEquals(r.inputs.cells.get(0).at.x, mana.x);
    }

    @Test
    void infoLinesStackUnderTheBody() {
        Spec spec = spec(1, 1);
        spec.infoLines = Arrays.asList(10, 20);
        Result r = RecipePageLayout.layout(spec);
        assertEquals(2, r.infoLines.size());
        assertTrue(r.infoLines.get(0) >= r.arrow.y + r.arrow.height);
        assertEquals(r.infoLines.get(0) + 10, (int) r.infoLines.get(1));
        assertEquals(r.infoLines.get(1) + 20 + RecipePageLayout.PADDING, r.height);
    }

    @Test
    void theWorkTextSitsUnderTheArrowWhenItFits() {
        Spec spec = spec(1, 1);
        spec.workTextWidth = 30;
        Result r = RecipePageLayout.layout(spec);
        assertFalse(r.workTextInInfo);
        assertTrue(r.workText.y >= r.arrow.y + r.arrow.height);
    }

    @Test
    void aWideWorkTextMovesIntoTheInformation() {
        Spec spec = spec(3, 3);
        spec.workTextWidth = 200;
        spec.infoLines = Arrays.asList(10);
        Result r = RecipePageLayout.layout(spec);
        assertTrue(r.workTextInInfo);
        assertEquals(r.workText.y + 10, (int) r.infoLines.get(0), "the work line comes first");
    }

    @Test
    void theNameLeavesRoomForTheTierButtonsAndMachines() {
        Spec spec = spec(1, 1);
        spec.nameWidth = 300;
        spec.tierControlsWidth = 30;
        spec.machineIcons = 2;
        Result r = RecipePageLayout.layout(spec);
        assertTrue(r.name.x + r.name.width <= r.tierControls.x);
        assertTrue(r.tierControls.x + r.tierControls.width <= r.machines.get(0).x);
        assertEquals(RecipePageLayout.WIDTH, r.machines.get(1).x + r.machines.get(1).width);
    }

    @Test
    void manyMachinesGoOnTheirOwnRow() {
        Spec spec = spec(1, 1);
        spec.nameWidth = 80;
        spec.machineIcons = 12;
        Result r = RecipePageLayout.layout(spec);
        assertTrue(r.machines.get(0).y > r.name.y, "the machines moved under the name");
        assertEquals(80, r.name.width, "the name keeps its full width");
        assertTrue(r.inputs.cells.get(0).at.y >= r.machines.get(11).y + r.machines.get(11).height);
    }

    @Test
    void roomIsKeptAboveTheArrowForATimeline() {
        Spec without = spec(1, 1);
        Spec with = spec(1, 1);
        with.timelineHeight = 8;
        Result a = RecipePageLayout.layout(without);
        Result b = RecipePageLayout.layout(with);
        assertEquals(a.arrow.y + 8, b.arrow.y);
        assertEquals(b.arrow.y - 8, b.timeline.y);
    }

    @Test
    void neiButtonsStayBelowTheOutputs() {
        for (int outputs : new int[] { 1, 4, 7 }) {
            Spec spec = spec(1, outputs);
            spec.outputs.manaBar = true;
            spec.neiButtons = true;
            Result r = RecipePageLayout.layout(spec);
            Rectangle side = r.outputs.bounds;
            assertTrue(
                side.y + side.height <= r.height - RecipePageLayout.NEI_BUTTONS_HEIGHT,
                outputs + " outputs reach into the buttons");
        }
    }

    @Test
    void aRecipeWithRoomForTheButtonsStaysAsTall() {
        Spec without = spec(3, 1);
        Spec with = spec(3, 1);
        without.workTextWidth = with.workTextWidth = 40;
        without.infoLines = with.infoLines = Arrays.asList(10);
        with.neiButtons = true;
        assertEquals(RecipePageLayout.layout(without).height, RecipePageLayout.layout(with).height);
    }
}
