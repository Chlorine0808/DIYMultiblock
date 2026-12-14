package chlorine.diymultiblock.api.recipe.io;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IRedstoneInputPort;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;

/**
 * Needs the strongest signal on the machine's redstone input ports to reach a strength.
 * Without perTick it is checked when the recipe starts; with perTick also while it runs, and the
 * machine waits while the signal is too weak. Nothing is used up, and a batch does not raise it.
 */
public class RedstoneInput extends AbstractRecipeInput implements IModularRecipeInput {

    public static final String KEY = "redstone";

    private int index = -1;
    private IExpression strength = new ConstantExpression(0);

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.REDSTONE;
    }

    @Override
    public int getIndex() {
        return index;
    }

    /** Only a perTick input is checked again while running, and the engine re-checks inputs that are not consumed. */
    @Override
    public boolean isConsume() {
        return !isPerTick();
    }

    @Override
    public boolean process(List<IModularPort> ports, int multiplier, boolean simulate, ConditionContext context) {
        int strongest = -1;
        for (IModularPort port : ports) {
            if (port.getPortType() != IPortType.Type.REDSTONE || !(port instanceof IRedstoneInputPort in)) continue;
            if (index != -1 && port.getAssignedIndex() != index) continue;
            strongest = Math.max(strongest, in.getReceivedLevel());
        }
        return strongest >= 0 && strongest >= getRequiredAmount(context);
    }

    /** The strength as written: a number, or an expression the machine evaluates. */
    public String getStrengthText() {
        return strength.toString();
    }

    @Override
    public long getRequiredAmount(ConditionContext context) {
        if (!(strength instanceof ConstantExpression) && context == null) return 0;
        return Math.max(0, Math.min(15, (long) strength.evaluateDouble(context)));
    }

    @Override
    public long getRequiredAmount() {
        return getRequiredAmount(null);
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) index = json.get("index")
            .getAsInt();
        if (json.has(KEY)) strength = ExpressionsParser.parse(json.get(KEY));
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);
        if (strength instanceof ConstantExpression) json.addProperty(KEY, getRequiredAmount());
        else json.addProperty(KEY, strength.toString());
        if (interval != 0) json.addProperty("perTick", interval);
    }

    @Override
    public boolean validate() {
        return strength != null;
    }

    public static RedstoneInput fromJson(JsonObject json) {
        RedstoneInput input = new RedstoneInput();
        input.read(json);
        return input.validate() ? input : null;
    }

    @Override
    public IRecipeInput copy() {
        return copy(1);
    }

    /** The strength is a level, so the batch leaves it alone. */
    @Override
    public IRecipeInput copy(int multiplier) {
        RedstoneInput copy = new RedstoneInput();
        copy.index = index;
        copy.strength = strength;
        copy.interval = interval;
        return copy;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", KEY);
        nbt.setString("strength", strength.toString());
        nbt.setInteger("interval", interval);
        nbt.setInteger("index", index);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        strength = ExpressionParser.parseExpression(nbt.getString("strength"));
        interval = nbt.getInteger("interval");
        index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit((IModularRecipeInput) this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.NO_INPUT;
    }
}
