package chlorine.diymultiblock.api.recipe.io;

import net.minecraft.nbt.NBTTagCompound;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.expression.ExpressionsParser;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IAspectContainer;

public class VisInput extends AbstractModularRecipeInput {

    /** What an input without an "amount" asks for, in centi-vis; per tick unless "perTick" says otherwise. */
    static final int DEFAULT_AMOUNT = 10;

    private String aspectTag;

    public VisInput(String aspectTag, int amount) {
        this.aspectTag = aspectTag;
        this.amount = amount;
        this.amountExpr = new ConstantExpression(amount);
    }

    public String getAspectTag() {
        return aspectTag;
    }

    public int getAmount() {
        return amount;
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.VIS;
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
        return port.getPortType() == IPortType.Type.VIS && port instanceof IAspectContainer;
    }

    @Override
    Object claimKind(IModularPort port) {
        return aspectTag;
    }

    @Override
    protected long consume(IModularPort port, long remaining, boolean simulate, ConditionContext context) {
        Aspect aspect = Aspect.getAspect(aspectTag);
        if (aspect == null) return 0;

        IAspectContainer visPort = (IAspectContainer) port;
        int stored = visPort.containerContains(aspect);
        if (stored > 0) {
            int extract = (int) Math.min((long) stored, remaining);
            if (!simulate) {
                visPort.takeFromContainer(aspect, extract);
            }
            return (long) extract;
        }
        return 0;
    }

    @Override
    public void read(JsonObject json) {
        readPerTick(json, json.has("amount") ? 0 : 1);

        if (json.has("consume")) {
            this.consume = json.get("consume")
                .getAsBoolean();
        }

        this.aspectTag = json.get("vis")
            .getAsString();
        if (json.has("amount")) {
            this.amountExpr = ExpressionsParser.parse(json.get("amount"));
            if (amountExpr instanceof ConstantExpression) {
                this.amount = (int) amountExpr.evaluateDouble(null);
                if (amount <= 0) {
                    throw new IllegalArgumentException("A vis input needs an 'amount' of 1 or more: " + json);
                }
            }
        } else {
            this.amount = DEFAULT_AMOUNT;
            this.amountExpr = new ConstantExpression(DEFAULT_AMOUNT);
        }
    }

    @Override
    public void write(JsonObject json) {
        if (!consume) json.addProperty("consume", false);
        if (interval > 0) json.addProperty("perTick", interval);

        if (aspectTag != null) {
            json.addProperty("vis", aspectTag);
        }
        if (amountExpr instanceof ConstantExpression) {
            json.addProperty("amount", amount);
        } else {
            json.addProperty("amount", amountExpr.toString());
        }
    }

    @Override
    public boolean validate() {
        return aspectTag != null && !aspectTag.isEmpty() && hasAmount();
    }

    public static VisInput fromJson(JsonObject json) {
        VisInput input = new VisInput("", 0);
        input.read(json);
        return input.validate() ? input : null;
    }

    @Override
    public IRecipeInput copy() {
        return copy(1);
    }

    @Override
    public IRecipeInput copy(int multiplier) {
        VisInput result = new VisInput(aspectTag, Amounts.toInt((long) amount * multiplier));
        result.consume = this.consume;
        result.interval = this.interval;
        result.amountExpr = ArithmeticExpression.scaled(this.amountExpr, multiplier);
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "vis");
        nbt.setInteger("interval", interval);
        nbt.setBoolean("consume", consume);
        nbt.setString("aspect", aspectTag);
        nbt.setInteger("amount", amount);
        if (!(amountExpr instanceof ConstantExpression)) {
            nbt.setString("amountExpr", amountExpr.toString());
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");
        this.consume = nbt.getBoolean("consume");
        this.aspectTag = nbt.getString("aspect");
        this.amount = nbt.getInteger("amount");
        if (nbt.hasKey("amountExpr")) {
            this.amountExpr = ExpressionParser.parseExpression(nbt.getString("amountExpr"));
        } else {
            this.amountExpr = new ConstantExpression(amount);
        }
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }
}
