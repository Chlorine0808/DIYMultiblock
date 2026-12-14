package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.testsupport.TunableMachine;

/**
 * {@code redstone} is what the machine's output ports give out; {@code redstone_signal} is what
 * the controller receives (release_freeze F-2). The two names must keep separate sources.
 */
@DisplayName("redstone と redstone_signal の出どころ")
public class RedstoneNameSourceTest {

    @Test
    @DisplayName("redstone は出力ポート由来の機械プロパティ")
    public void redstoneComesFromTheOutputPorts() {
        assertInstanceOf(MachinePropertyExpression.class, ExpressionParser.parseExpression("redstone"));

        TunableMachine machine = new TunableMachine();
        machine.redstoneOutput = 11;
        assertEquals(
            11,
            ExpressionParser.parseExpression("redstone")
                .evaluateDouble(machine.context()));
    }

    @Test
    @DisplayName("redstone_signal はコントローラが受ける信号のまま")
    public void redstoneSignalStaysTheWorldProperty() {
        assertInstanceOf(WorldPropertyExpression.class, ExpressionParser.parseExpression("redstone_signal"));
    }

    @Test
    @DisplayName("redstone は資源種の一族を持たない")
    public void noResourceFamily() {
        for (String name : new String[] { "redstone_max", "redstone_f", "redstone_p", "redstone_stored" }) {
            assertFalse(
                MachinePropertyExpression.propertyNames()
                    .contains(name),
                name + " exists, but a signal has no capacity or amount held");
        }
    }
}
