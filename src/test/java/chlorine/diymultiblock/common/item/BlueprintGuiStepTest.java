package chlorine.diymultiblock.common.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * BG2/BG3: the build GUI's value showed 0 or 7 for a moment when < or > was pressed at the end of
 * its range, because the button sent the unclamped value and only the server clamped it. The step
 * and the slider now settle on a value inside the range before anything is shown or sent.
 */
class BlueprintGuiStepTest {

    @Test
    void aStepPastEitherEndStaysAtThatEnd() {
        assertEquals(6, BlueprintGui.stepped(6, 1, 1, 6));
        assertEquals(1, BlueprintGui.stepped(1, -1, 1, 6));
        assertEquals(4, BlueprintGui.stepped(3, 1, 1, 6));
    }

    @Test
    void aSliderPositionRoundsToTheNearestValueInsideTheRange() {
        assertEquals(3, BlueprintGui.fromSlider(2.6, 1, 6));
        assertEquals(2, BlueprintGui.fromSlider(2.4, 1, 6));
        assertEquals(6, BlueprintGui.fromSlider(6.7, 1, 6));
        assertEquals(1, BlueprintGui.fromSlider(0.2, 1, 6));
    }
}
