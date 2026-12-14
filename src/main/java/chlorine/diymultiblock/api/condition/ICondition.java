package chlorine.diymultiblock.api.condition;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.text.LangText;

/**
 * Interface for conditions that must be met for a process (e.g., breeding,
 * recipe) to execute.
 */
public interface ICondition {

    /**
     * Checks if the condition is met in the given context.
     * 
     * @param context The context providing world and position information.
     * @return true if met, false otherwise.
     */
    boolean isMet(ConditionContext context);

    /**
     * What the condition asks for, as lang keys and arguments: the side that shows it
     * puts it into words, so a client reads it in its own language.
     */
    LangText describe();

    /**
     * Serializes this condition to a JsonObject.
     * 
     * @param json The target JSON object.
     */
    void write(JsonObject json);
}
