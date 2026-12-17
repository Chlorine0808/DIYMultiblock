package chlorine.diymultiblock.api.recipe.io;

import net.minecraft.nbt.NBTBase;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.recipe.expression.EvaluationValue;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.expression.INBTWriteExpression;

/** How item and block inputs read the lines of their "nbt" key. */
final class NbtLines {

    private NbtLines() {}

    /**
     * Whether an nbt line accepts its target. An assignment is not a question, so it always does;
     * anything else holds unless it is false or 0, read from NBT or not.
     */
    static boolean holds(IExpression line, ConditionContext context) {
        if (line instanceof INBTWriteExpression) return true;
        EvaluationValue value = line.evaluate(context);
        if (value.isNbt() && value.asNbt() instanceof NBTBase.NBTPrimitive) return value.asDouble() != 0;
        return value.isBoolean() ? value.asBoolean() : !value.isZero();
    }
}
