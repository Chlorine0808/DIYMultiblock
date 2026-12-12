package chlorine.diymultiblock.api.condition;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.WorldPropertyExpression;
import chlorine.diymultiblock.api.text.LangText;

/** Words for a comparison of one world value with a number, such as "夜" for is_night == 1 (NR-13). */
public final class WorldValueWords {

    private static final String KEY = "diymultiblock.condition.world.";

    private static final Set<String> TRUE_OR_FALSE = Collections.unmodifiableSet(
        new LinkedHashSet<>(
            Arrays.asList("is_day", "is_night", "is_raining", "is_thundering", "can_see_sky", "can_see_void")));

    // recipe_tick, progress_tick and redstone_signal read the machine, and the seeds are no state
    // of the world a player can see, so they keep the expression.
    private static final Set<String> NUMBERS = Collections.unmodifiableSet(
        new LinkedHashSet<>(
            Arrays.asList(
                "day",
                "total_days",
                "time",
                "tick",
                "moon_phase",
                "dimension",
                "x",
                "y",
                "z",
                "light",
                "light_block",
                "light_sky",
                "temp",
                "humidity")));

    private WorldValueWords() {}

    public static Set<String> trueOrFalseNames() {
        return TRUE_OR_FALSE;
    }

    public static Set<String> numberNames() {
        return NUMBERS;
    }

    /** The words, or null when the comparison is not one world value against a number. */
    public static LangText of(IExpression left, String operator, IExpression right) {
        if (left instanceof ConstantExpression && right instanceof WorldPropertyExpression) {
            return of(right, mirrored(operator), left);
        }
        if (!(left instanceof WorldPropertyExpression) || !(right instanceof ConstantExpression)) return null;
        String name = left.toString();
        String number = right.toString();
        if (TRUE_OR_FALSE.contains(name)) {
            boolean equal = operator.equals("==");
            if (!equal && !operator.equals("!=")) return null;
            if (!number.equals("0") && !number.equals("1")) return null;
            boolean holds = equal == number.equals("1");
            return LangText.key(KEY + name + (holds ? "" : ".not"));
        }
        if (NUMBERS.contains(name)) return LangText.concat(LangText.key(KEY + name), " " + operator + " " + number);
        return null;
    }

    /** The operator that keeps the meaning when the two sides swap places. */
    private static String mirrored(String operator) {
        switch (operator) {
            case ">":
                return "<";
            case "<":
                return ">";
            case ">=":
                return "<=";
            case "<=":
                return ">=";
            default:
                return operator;
        }
    }
}
