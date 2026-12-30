package chlorine.diymultiblock.api.recipe.expression;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * Expression representing a string literal value.
 */
public class StringLiteralExpression implements IExpression {

    private final String value;

    public StringLiteralExpression(String value) {
        this.value = value;
    }

    @Override
    public EvaluationValue evaluate(ConditionContext context) {
        return new EvaluationValue(value);
    }

    public String getStringValue() {
        return value;
    }

    /**
     * Written so that it parses back to the same string. The parser has no escapes, so the text is
     * quoted with whichever quote it does not hold; one that holds both is written as a joining of
     * pieces that each hold one, which evaluates to the same string.
     */
    @Override
    public String toString() {
        if (value.indexOf('"') < 0 || value.indexOf('\'') < 0) return quoted(value, '"');

        String text = null;
        int start = 0;
        boolean hasDouble = false, hasSingle = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ((c == '"' && hasSingle) || (c == '\'' && hasDouble)) {
                text = joined(text, value.substring(start, i));
                start = i;
                hasDouble = hasSingle = false;
            }
            if (c == '"') hasDouble = true;
            if (c == '\'') hasSingle = true;
        }
        return joined(text, value.substring(start));
    }

    /** The piece joined on the way {@link ArithmeticExpression} writes a '+', so it reads back the same. */
    private static String joined(String text, String piece) {
        String quotedPiece = quoted(piece, '"');
        return text == null ? quotedPiece : "(" + text + " + " + quotedPiece + ")";
    }

    /**
     * Quotes text for the parser: with the preferred quote, or the other one when the text holds the
     * preferred one. Text holding both cannot be quoted and keeps the preferred quote.
     */
    public static String quoted(String text, char preferred) {
        char other = preferred == '"' ? '\'' : '"';
        char quote = text.indexOf(preferred) >= 0 && text.indexOf(other) < 0 ? other : preferred;
        return quote + text + quote;
    }

    public static IExpression fromJson(JsonObject json) {
        return new StringLiteralExpression(
            json.get("value")
                .getAsString());
    }
}
