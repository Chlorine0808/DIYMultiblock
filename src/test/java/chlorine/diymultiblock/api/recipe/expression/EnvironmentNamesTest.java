package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

// The environment scanner lists what the registry offers, so every name it shows can be copied
// into an expression, and the names that only mean something on a machine stay out.
class EnvironmentNamesTest {

    @Test
    void everyNameParsesAsAWorldProperty() {
        List<String> names = ExpressionRegistry.environmentNames();

        assertFalse(names.isEmpty());
        for (String name : names) {
            assertInstanceOf(WorldPropertyExpression.class, ExpressionParser.parseExpression(name), name);
        }
    }

    @Test
    void namesThatNeedAMachineAreLeftOut() {
        List<String> names = ExpressionRegistry.environmentNames();

        for (String machineOnly : new String[] { "recipe_tick", "progress_tick", "redstone_signal", "seed",
            "random_seed" }) {
            assertFalse(names.contains(machineOnly), machineOnly);
        }
    }

    @Test
    void theNamesAreSorted() {
        List<String> names = ExpressionRegistry.environmentNames();
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(null);

        assertTrue(names.equals(sorted), names.toString());
    }
}
