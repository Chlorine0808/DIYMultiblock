package chlorine.diymultiblock.api.recipe.io;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.core.gas.IGasHandler;
import chlorine.diymultiblock.core.gas.IMultiGasHandler;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

public class GasInput extends AbstractModularRecipeInput {

    private String gasName;

    public GasInput(String gasName, int amount) {
        this.gasName = gasName;
        this.amount = amount;
        this.amountExpr = new ConstantExpression(amount);
    }

    public String getGasName() {
        return gasName;
    }

    public int getAmount() {
        return amount;
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.GAS;
    }

    @Override
    public long getRequiredAmount(ConditionContext context) {
        return evaluateAmount(context);
    }

    @Override
    public long getRequiredAmount() {
        return getRequiredAmount(null);
    }

    @Override
    protected boolean isCorrectPort(IModularPort port) {
        return port.getPortType() == IPortType.Type.GAS && port instanceof IGasHandler;
    }

    /** An input that names no gas draws whatever the port gives first. */
    @Override
    Object claimKind(IModularPort port) {
        if (gasName != null && !gasName.isEmpty()) return gasName;
        GasStack first = ((IGasHandler) port).drawGas(ForgeDirection.UNKNOWN, 1, false);
        return first != null && first.getGas() != null ? first.getGas()
            .getName() : null;
    }

    @Override
    protected long consume(IModularPort port, long remaining, boolean simulate, ConditionContext context) {
        IGasHandler gasPort = (IGasHandler) port;
        Gas named = gasName == null || gasName.isEmpty() ? null : GasRegistry.getGas(gasName);
        if (named != null && port instanceof IMultiGasHandler multi) {
            // A multi port holds several gases; ask for this one.
            GasStack wanted = new GasStack(named, Amounts.toInt(remaining));
            GasStack drawn = multi.drawGas(ForgeDirection.UNKNOWN, wanted, false);
            if (drawn == null || drawn.amount <= 0) return 0;
            if (!simulate) multi.drawGas(ForgeDirection.UNKNOWN, new GasStack(named, drawn.amount), true);
            return drawn.amount;
        }
        GasStack drawn = gasPort.drawGas(ForgeDirection.UNKNOWN, Amounts.toInt(remaining), false);
        if (drawn != null && drawn.amount > 0) {
            if (gasName == null || gasName.isEmpty()
                || drawn.getGas()
                    .getName()
                    .equals(gasName)) {
                if (!simulate) {
                    gasPort.drawGas(ForgeDirection.UNKNOWN, (int) drawn.amount, true);
                }
                return drawn.amount;
            }
        }
        return 0;
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) this.index = json.get("index")
            .getAsInt();

        if (json.has("consume")) {
            this.consume = json.get("consume")
                .getAsBoolean();
        }

        this.gasName = json.has("gas") ? json.get("gas")
            .getAsString() : null;
        if (json.has("amount")) {
            this.amountExpr = ExpressionsParser.parse(json.get("amount"));
            if (amountExpr instanceof ConstantExpression) {
                this.amount = (int) amountExpr.evaluateDouble(null);
            }
        }
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);
        if (!consume) json.addProperty("consume", false);
        if (interval > 0) json.addProperty("perTick", interval);

        if (gasName != null) {
            json.addProperty("gas", gasName);
        }
        if (amountExpr instanceof ConstantExpression) {
            json.addProperty("amount", amount);
        } else {
            json.addProperty("amount", amountExpr.toString());
        }
    }

    @Override
    public boolean validate() {
        return hasAmount();
    }

    public static GasInput fromJson(JsonObject json) {
        GasInput input = new GasInput(null, 0);
        input.read(json);
        return input.validate() ? input : null;
    }

    @Override
    public IRecipeInput copy() {
        return copy(1);
    }

    @Override
    public IRecipeInput copy(int multiplier) {
        GasInput result = new GasInput(gasName, Amounts.toInt((long) amount * multiplier));
        result.consume = this.consume;
        result.interval = this.interval;
        result.index = this.index;
        result.amountExpr = ArithmeticExpression.scaled(this.amountExpr, multiplier);
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "gas");
        nbt.setInteger("interval", interval);
        nbt.setBoolean("consume", consume);
        // setString rejects null; an unnamed (any-gas) input has no key.
        if (gasName != null) nbt.setString("gas", gasName);
        nbt.setInteger("amount", amount);
        if (!(amountExpr instanceof ConstantExpression)) {
            nbt.setString("amountExpr", amountExpr.toString());
        }
        nbt.setInteger("index", index);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");
        this.consume = nbt.getBoolean("consume");
        this.gasName = nbt.hasKey("gas") ? nbt.getString("gas") : null;
        this.amount = nbt.getInteger("amount");
        if (nbt.hasKey("amountExpr")) {
            this.amountExpr = ExpressionParser.parseExpression(nbt.getString("amountExpr"));
        } else {
            this.amountExpr = new ConstantExpression(amount);
        }
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }
}
