package chlorine.diymultiblock.api.recipe.expression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * A running recipe stores its expressions as {@code toString()} text in NBT and parses that text
 * back on load. So text written out has to read back as the same expression: the same text again,
 * and the same value. A form that does not read back makes an NBT line vanish with a warning, or
 * makes the controller fail to load at all.
 * <p>
 * The functions are taken from the registry rather than listed here, so one registered later is
 * covered without touching this file. Each is called with every short combination of a few
 * representative arguments; the combinations the function refuses are skipped, and every name has
 * to accept at least one.
 * <p>
 * Values are compared in a context with no world and no machine. Functions that read either answer
 * a fixed value or throw there, so for them the check is the text and the class, not the value.
 */
@DisplayName("Expressions written out read back as the same expression")
public class ExpressionRoundTripTest {

    private static final List<String> ARGUMENT_POOL = Arrays
        .asList("2", "0.5", "'input'", "'minecraft:stone'", "'heat'", "'S'", "['minecraft:stone', 'minecraft:dirt']");

    private static final int MAX_ARGUMENTS = 3;

    /** No world, no machine, a fixed seed: what can be answered without either is answered the same twice. */
    private static final ConditionContext NO_WORLD = new ConditionContext(null, 3, 64, 5, null, 12345L);

    @Test
    @DisplayName("Every registered function reads back with all of its arguments")
    void everyRegisteredFunctionReadsBack() {
        List<String> failures = new ArrayList<>();
        List<String> neverAccepted = new ArrayList<>();

        for (String name : ExpressionRegistry.functionNames()) {
            int accepted = 0;
            for (List<String> args : argumentLists()) {
                String source = name + "(" + String.join(", ", args) + ")";
                IExpression parsed;
                try {
                    parsed = ExpressionParser.parseExpression(source);
                } catch (RuntimeException refused) {
                    continue;
                }
                accepted++;

                String problem = roundTripProblem(parsed);
                if (problem == null) problem = argumentsKeptProblem(name, args, parsed);
                if (problem != null) failures.add(source + ": " + problem);
            }
            if (accepted == 0) neverAccepted.add(name);
        }

        assertTrue(neverAccepted.isEmpty(), "No argument form was accepted, so nothing was checked: " + neverAccepted);
        assertTrue(failures.isEmpty(), failures.size() + " calls did not read back:\n" + String.join("\n", failures));
    }

    @ParameterizedTest
    @ValueSource(doubles = { 0.0005, 1e-9, -0.0005, 12345678.5, 5, -5, 0, 0.1, 1e20, 123456789012.25, Math.PI })
    @DisplayName("A number is written without an exponent and reads back as the same number")
    void numberReadsBack(double value) {
        String text = new ConstantExpression(value).toString();

        assertFalse(text.contains("E") || text.contains("e"), "written with an exponent: " + text);
        assertEquals(
            value,
            ExpressionParser.parseExpression(text)
                .evaluateDouble(NO_WORLD));
    }

    @Test
    @DisplayName("A whole number is written without a decimal point")
    void wholeNumberHasNoPoint() {
        assertEquals("5", new ConstantExpression(5).toString());
        assertEquals("100000000000000000000", new ConstantExpression(1e20).toString());
    }

    @ParameterizedTest
    @ValueSource(strings = { "plain", "say \"hi\"", "it's", "a'b\"c", "\"'", "" })
    @DisplayName("A string reads back as the same string, whatever quotes it holds")
    void stringReadsBack(String value) {
        IExpression literal = new StringLiteralExpression(value);
        String text = literal.toString();

        IExpression parsed = ExpressionParser.parseExpression(text);
        assertEquals(
            value,
            parsed.evaluate(NO_WORLD)
                .asString());
        assertEquals(text, parsed.toString());
    }

    @ParameterizedTest
    @ValueSource(
        strings = { "1 + 2 * 3", "(1 + 2) * 3", "10 - 4 - 3", "10 % 3", "2 ^ 3 ^ 2", "-2 ^ 2", "2 ** 3", "2 ^^ 3",
            "1 / 0.0005", "-0.0005 * tier", "tier >= 5 ? 2 : 1", "!(1 > 2)", "1 < 2 && 2 < 3 || 0", "(1 < 2) + 1",
            "(1 < 2) == 1", "(1 < 2) * (3 > 2) + 0.5", "'a' + \"b\"", "'say \"hi\"' + 1", "nbt('speed') = 0.0005",
            "nbt('k') = (1 < 2)", "nbt('k') += 2", "nbt('a.b.c') -= 0.25", "nbt('k') = 'say \"hi\"'",
            "var('heat') *= 1.5", "var('heat') / 0.0001", "nbt('S', 'a.b')", "has_nbt('k') && nbt('k') <= 100", "127b",
            "1.5f", "[1, 2, 'x']", "tier.casing", "pi * e", "moon", "can_see_sky", "slice_count", "random() < 0.25",
            "nbt(\"it's\")", "nbt(\"it's\") = 1", "has_nbt(\"it's\")", "nbt(\"'\", 'k')", "slice_count(\"it's\")" })
    @DisplayName("Operators and NBT lines read back as the same expression")
    void operatorReadsBack(String source) {
        String problem = roundTripProblem(ExpressionParser.parseExpression(source));

        assertEquals(null, problem, source);
    }

    @Test
    @DisplayName("count_blocks() without a distance is refused when read")
    void countBlocksNeedsDistance() {
        assertThrows(RecipeScriptException.class, () -> ExpressionParser.parseExpression("count_blocks()"));
    }

    /** Null when the expression reads back as itself; otherwise what went wrong. */
    private static String roundTripProblem(IExpression expression) {
        String text;
        try {
            text = expression.toString();
        } catch (RuntimeException e) {
            return "toString threw " + e;
        }

        IExpression reread;
        try {
            reread = ExpressionParser.parseExpression(text);
        } catch (RuntimeException e) {
            return "written as " + text + ", which does not parse: " + e.getMessage();
        }

        if (!text.equals(reread.toString())) {
            return "written as " + text + ", read back as " + reread;
        }
        if (expression.getClass() != reread.getClass() && !isAnonymous(expression)) {
            return "read back as " + reread.getClass()
                .getSimpleName()
                + " instead of "
                + expression.getClass()
                    .getSimpleName();
        }
        String before = outcome(expression);
        String after = outcome(reread);
        if (!before.equals(after)) {
            return "written as " + text + ", evaluated to " + before + " before and " + after + " after";
        }
        return null;
    }

    /**
     * Null when the call writes every argument it was given; otherwise what went missing.
     * <p>
     * A call that drops an argument still reads back as itself, so the round trip alone does not see
     * it: count_blocks(2, 'minecraft:stone') written as count_blocks(2) parses, but counts every block.
     */
    private static String argumentsKeptProblem(String name, List<String> args, IExpression parsed) {
        List<String> written = new ArrayList<>();
        for (String arg : args) {
            written.add(
                ExpressionParser.parseExpression(arg)
                    .toString());
        }
        String expected = unquoted(name + "(" + String.join(", ", written) + ")");
        String actual = unquoted(parsed.toString());
        return expected.equals(actual) ? null : "written as " + parsed + ", which is not " + expected;
    }

    /** Both quote characters as one, since a literal may be written with either. */
    private static String unquoted(String text) {
        return text.replace('\'', '"');
    }

    private static boolean isAnonymous(IExpression expression) {
        return expression.getClass()
            .isAnonymousClass();
    }

    /** The value, or the exception, so that two evaluations can be compared either way. */
    private static String outcome(IExpression expression) {
        try {
            return "value " + expression.evaluate(NO_WORLD);
        } catch (RuntimeException e) {
            return "throws " + e.getClass()
                .getSimpleName();
        }
    }

    private static List<List<String>> argumentLists() {
        List<List<String>> lists = new ArrayList<>();
        lists.add(new ArrayList<>());
        List<List<String>> previous = lists;
        for (int count = 1; count <= MAX_ARGUMENTS; count++) {
            List<List<String>> next = new ArrayList<>();
            for (List<String> shorter : previous) {
                for (String arg : ARGUMENT_POOL) {
                    List<String> longer = new ArrayList<>(shorter);
                    longer.add(arg);
                    next.add(longer);
                }
            }
            lists.addAll(next);
            previous = next;
        }
        return lists;
    }
}
