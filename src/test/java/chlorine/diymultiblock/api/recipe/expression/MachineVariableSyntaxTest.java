package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.testsupport.TunableMachine;

/**
 * {@code var('name')} reads and assigns a machine variable. See the machine-variables spec §3.2.
 */
@DisplayName("var() の構文")
public class MachineVariableSyntaxTest {

    private final TunableMachine machine = new TunableMachine();

    private ConditionContext declared(String name, double initial) {
        machine.variables.reconcile(Collections.singletonMap(name, initial));
        return machine.context();
    }

    private static void run(String script, ConditionContext context) {
        new ExpressionParser(script).parseAction()
            .execute(context);
    }

    @Test
    @DisplayName("var('x') は機械の変数を読む")
    public void readsTheMachineVariable() {
        ConditionContext context = declared("heat", 7);
        assertEquals(
            14,
            ExpressionParser.parseExpression("var('heat') * 2")
                .evaluateDouble(context));
    }

    @Test
    @DisplayName("機械の無い文脈では 0")
    public void zeroWithoutMachine() {
        assertEquals(
            0,
            ExpressionParser.parseExpression("var('heat')")
                .evaluateDouble(null));
        assertEquals(
            0,
            ExpressionParser.parseExpression("var('heat')")
                .evaluateDouble(new ConditionContext(null, 0, 0, 0)));
    }

    @Test
    @DisplayName("= と複合代入")
    public void assignmentOperators() {
        ConditionContext context = declared("heat", 10);
        run("var('heat') += 5", context);
        assertEquals(15, machine.variables.get("heat"));
        run("var('heat') -= 3", context);
        run("var('heat') *= 2", context);
        run("var('heat') /= 4", context);
        assertEquals(6, machine.variables.get("heat"));
        run("var('heat') = var('heat') + tier", context);
        assertEquals(7, machine.variables.get("heat"));
    }

    @Test
    @DisplayName("0 で割る複合代入は値を変えない（nbt() の /= と同じ）")
    public void divideByZeroKeepsValue() {
        ConditionContext context = declared("heat", 9);
        run("var('heat') /= 0", context);
        assertEquals(9, machine.variables.get("heat"));
    }

    @Test
    @DisplayName("代入の直後に読むと新しい値（キャッシュしない）")
    public void readAfterWriteInOneContext() {
        ConditionContext context = declared("heat", 1);
        assertEquals(
            1,
            ExpressionParser.parseExpression("var('heat')")
                .evaluateDouble(context));
        run("var('heat') = 4", context);
        assertEquals(
            4,
            ExpressionParser.parseExpression("var('heat')")
                .evaluateDouble(context));
    }

    @Test
    @DisplayName("文字列に戻すと同じ式としてパースできる")
    public void toStringParsesBack() {
        Object parsed = new ExpressionParser("var('heat') += 2").parse();
        assertEquals("var('heat') += 2", parsed.toString());
        assertEquals(
            "var('heat')",
            ExpressionParser.parseExpression("var('heat')")
                .toString());
    }

    @Test
    @DisplayName("名前は文字列リテラル 1 個で，綴りの規則に従う")
    public void rejectsMalformedCalls() {
        assertThrows(RecipeScriptException.class, () -> ExpressionParser.parseExpression("var()"));
        assertThrows(RecipeScriptException.class, () -> ExpressionParser.parseExpression("var(heat)"));
        assertThrows(RecipeScriptException.class, () -> ExpressionParser.parseExpression("var('Heat')"));
        assertThrows(RecipeScriptException.class, () -> ExpressionParser.parseExpression("var('net:heat')"));
        RecipeScriptException twoArgs = assertThrows(
            RecipeScriptException.class,
            () -> ExpressionParser.parseExpression("var('net', 'heat')"));
        assertTrue(
            twoArgs.getMessage()
                .contains("reserved"));
    }
}
