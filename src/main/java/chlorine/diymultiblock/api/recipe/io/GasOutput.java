package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.List;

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
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IGasHandler;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;

public class GasOutput extends AbstractModularRecipeOutput {

    private String gasName;

    public GasOutput(String gasName, int amount) {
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
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        Gas gas = GasRegistry.getGas(gasName);
        if (gas == null) return;

        long remaining = Amounts.times(getRequiredAmount(context), multiplier);

        for (IModularPort port : ports) {
            if (port.getPortType() != IPortType.Type.GAS) continue;
            if (port.getPortDirection() != IPortType.Direction.OUTPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;

            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;

            if (!(port instanceof IGasHandler)) continue;

            IGasHandler gasPort = (IGasHandler) port;
            GasStack insertStack = new GasStack(gas, Amounts.toInt(remaining));
            int accepted = gasPort.receiveGas(ForgeDirection.UNKNOWN, insertStack, true);
            remaining -= accepted;
            if (remaining <= 0) break;
        }
    }

    @Override
    protected boolean isCorrectPort(IModularPort port) {
        return port.getPortType() == IPortType.Type.GAS && port instanceof IGasHandler;
    }

    @Override
    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        Gas gas = gasName == null ? null : GasRegistry.getGas(gasName);
        if (gas == null) return wanted;
        List<PortClaims.Tank> tanks = claims.tanks(port);
        if (tanks == null) {
            tanks = claims.setTanks(port, new ArrayList<>());
            GasTankInfo[] infos = ((IGasHandler) port).getTankInfo(ForgeDirection.UNKNOWN);
            if (infos == null || infos.length == 0) {
                // A machine of another mod lists no tanks; what it would take is all we can know.
                long room = simulatedRoom(port, gas);
                if (room > 0) tanks.add(new PortClaims.Tank(null, 0, room));
            } else {
                for (GasTankInfo info : infos) {
                    boolean holds = info.gas != null;
                    tanks.add(
                        new PortClaims.Tank(
                            holds ? info.gas.getGas() : null,
                            holds ? info.gas.amount : 0,
                            info.capacity));
                }
            }
        }
        return PortClaims.pour(tanks, gas, wanted);
    }

    @Override
    protected long getPortCapacity(IModularPort port) {
        IGasHandler gasPort = (IGasHandler) port;
        GasTankInfo[] tankInfo = gasPort.getTankInfo(ForgeDirection.UNKNOWN);
        if (tankInfo != null && tankInfo.length > 0) {
            long totalAvailable = 0;
            Gas gas = gasName == null ? null : GasRegistry.getGas(gasName);
            for (GasTankInfo info : tankInfo) {
                // A tank holding another gas has no room for this one.
                if (gas != null && info.gas != null && info.gas.amount > 0 && info.gas.getGas() != gas) continue;
                int stored = info.gas != null ? info.gas.amount : 0;
                int space = info.capacity - stored;
                if (space > 0) totalAvailable += space;
            }
            return totalAvailable;
        }
        Gas gas = gasName == null ? null : GasRegistry.getGas(gasName);
        return gas == null ? 0 : simulatedRoom(port, gas);
    }

    /** How much of the gas the port would take, by a receive that changes nothing. */
    private static long simulatedRoom(IModularPort port, Gas gas) {
        try {
            return Math.max(
                0,
                ((IGasHandler) port).receiveGas(ForgeDirection.UNKNOWN, new GasStack(gas, Integer.MAX_VALUE), false));
        } catch (RuntimeException e) {
            return 0;
        }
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
    public void read(JsonObject json) {
        readPerTick(json, 0);
        if (json.has("index")) this.index = json.get("index")
            .getAsInt();
        this.gasName = json.get("gas")
            .getAsString();
        if (json.has("amount")) {
            this.amountExpr = ExpressionsParser.parse(json.get("amount"));
            if (amountExpr instanceof ConstantExpression) {
                this.amount = (int) amountExpr.evaluateDouble(null);
            }
        } else {
            this.amount = 1000;
            this.amountExpr = new ConstantExpression(1000);
        }
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);
        json.addProperty("gas", gasName);
        if (amountExpr == null || amountExpr instanceof ConstantExpression) {
            json.addProperty("amount", amount);
        } else {
            json.addProperty("amount", amountExpr.toString());
        }
        if (interval > 0) json.addProperty("perTick", interval);
    }

    @Override
    public boolean validate() {
        return gasName != null && !gasName.isEmpty() && hasAmount();
    }

    public static GasOutput fromJson(JsonObject json) {
        GasOutput output = new GasOutput("", 0);
        output.read(json);
        return output.validate() ? output : null;
    }

    @Override
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        GasOutput result = new GasOutput(gasName, Amounts.toInt((long) amount * multiplier));
        result.interval = this.interval;
        result.index = this.index;
        result.amountExpr = ArithmeticExpression.scaled(this.amountExpr, multiplier);
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "gas");
        nbt.setInteger("interval", interval);
        nbt.setString("gas", gasName);
        nbt.setInteger("amount", amount);
        if (amountExpr != null && !(amountExpr instanceof ConstantExpression)) {
            nbt.setString("amountExpr", amountExpr.toString());
        }
        nbt.setInteger("index", index);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");
        this.gasName = nbt.getString("gas");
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
