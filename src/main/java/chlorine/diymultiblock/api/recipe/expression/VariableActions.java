package chlorine.diymultiblock.api.recipe.expression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import com.google.gson.JsonElement;

import chlorine.diymultiblock.api.condition.ConditionContext;

/**
 * Reads the assignment lists {@code onStart}, {@code onComplete} and {@code periodic.actions}: one
 * string or an array of them, each a {@code var()} assignment.
 */
public final class VariableActions {

    private VariableActions() {}

    /** Lines that are not a {@code var()} assignment are dropped and reported. */
    public static List<VariableAssignment> parse(JsonElement element, String where, Consumer<String> warn) {
        if (element == null || element.isJsonNull()) return Collections.emptyList();

        List<JsonElement> lines = new ArrayList<>();
        if (element.isJsonArray()) {
            for (JsonElement line : element.getAsJsonArray()) lines.add(line);
        } else {
            lines.add(element);
        }

        List<VariableAssignment> actions = new ArrayList<>();
        for (JsonElement line : lines) {
            if (!line.isJsonPrimitive() || !line.getAsJsonPrimitive()
                .isString()) {
                warn.accept(where + ": expected a string such as \"var('heat') += 1\", got " + line);
                continue;
            }
            String script = line.getAsString();
            try {
                Object parsed = new ExpressionParser(script).parse();
                if (parsed instanceof VariableAssignment assignment) {
                    actions.add(assignment);
                } else {
                    warn.accept(where + ": \"" + script + "\" is not an assignment to var('...'); ignored");
                }
            } catch (RuntimeException e) {
                warn.accept(where + ": \"" + script + "\" does not parse: " + e.getMessage());
            }
        }
        return Collections.unmodifiableList(actions);
    }

    public static void run(List<VariableAssignment> actions, ConditionContext context) {
        for (VariableAssignment action : actions) action.execute(context);
    }
}
