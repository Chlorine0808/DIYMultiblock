package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** min and max read every argument; they used to stop after two (run/docs_audit_2026-12-07.md DC11). */
class MinMaxArgumentsTest {

    private static double evaluate(String expression) {
        return ExpressionParser.parseExpression(expression)
            .evaluateDouble(StubMachineContext.withMachine());
    }

    @Test
    void minReadsEveryArgument() {
        assertEquals(1, evaluate("min(5, 3, 1)"));
    }

    @Test
    void maxReadsEveryArgument() {
        assertEquals(9, evaluate("max(2, 4, 9, 6)"));
    }

    @Test
    void twoArgumentsWorkAsBefore() {
        assertEquals(3, evaluate("min(5, 3)"));
        assertEquals(5, evaluate("max(5, 3)"));
    }
}
