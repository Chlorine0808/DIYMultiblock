package chlorine.diymultiblock.api.recipe.io;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IRedstoneOutputPort;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.expression.IExpression;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;

/**
 * Gives a signal out of the machine's redstone output ports. Without perTick it is a pulse on
 * completion, which the port drops after {@code RedstoneSignal.EXPIRY_TICKS}; with perTick the
 * ports give it for as long as the recipe runs. A batch does not raise the strength.
 */
public class RedstoneOutput extends AbstractRecipeOutput implements IModularRecipeOutput {

    public static final String KEY = "redstone";

    private int index = -1;
    private boolean strong;
    private IExpression strength = new ConstantExpression(0);

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.REDSTONE;
    }

    @Override
    public int getIndex() {
        return index;
    }

    @Override
    public boolean isPerTick() {
        return interval > 0;
    }

    public boolean isStrong() {
        return strong;
    }

    @Override
    public boolean checkCapacity(List<IModularPort> ports, int multiplier, ConditionContext context) {
        for (IModularPort port : ports) {
            if (matches(port)) return true;
        }
        return false;
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        int level = Amounts.toInt(getRequiredAmount(context));
        for (IModularPort port : ports) {
            if (matches(port)) ((IRedstoneOutputPort) port).setRecipeRedstoneLevel(level, strong);
        }
    }

    private boolean matches(IModularPort port) {
        return port.getPortType() == IPortType.Type.REDSTONE && port instanceof IRedstoneOutputPort
            && (index == -1 || port.getAssignedIndex() == index);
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

    /** Settles the strength once at the start; the batch does not add to it. */
    @Override
    public void resolveAmount(ConditionContext context, int draws) {
        if (!(strength instanceof ConstantExpression) && context != null) {
            strength = new ConstantExpression(getRequiredAmount(context));
        }
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) index = json.get("index")
            .getAsInt();
        if (json.has("strong")) strong = json.get("strong")
            .getAsBoolean();
        if (json.has(KEY)) strength = ExpressionsParser.parse(json.get(KEY));
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);
        if (strength instanceof ConstantExpression) json.addProperty(KEY, getRequiredAmount());
        else json.addProperty(KEY, strength.toString());
        if (strong) json.addProperty("strong", true);
        if (interval != 0) json.addProperty("perTick", interval);
    }

    @Override
    public boolean validate() {
        return strength != null;
    }

    public static RedstoneOutput fromJson(JsonObject json) {
        RedstoneOutput output = new RedstoneOutput();
        output.read(json);
        return output.validate() ? output : null;
    }

    @Override
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        RedstoneOutput copy = new RedstoneOutput();
        copy.index = index;
        copy.strong = strong;
        copy.strength = strength;
        copy.interval = interval;
        return copy;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", KEY);
        nbt.setString("strength", strength.toString());
        nbt.setBoolean("strong", strong);
        nbt.setInteger("interval", interval);
        nbt.setInteger("index", index);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        strength = ExpressionParser.parseExpression(nbt.getString("strength"));
        strong = nbt.getBoolean("strong");
        interval = nbt.getInteger("interval");
        index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit((IModularRecipeOutput) this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.OUTPUT_FULL;
    }
}
