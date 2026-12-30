package chlorine.diymultiblock.api.recipe.io;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.condition.ConditionContext;
import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort.Room;
import chlorine.diymultiblock.api.recipe.core.RecipeTickResult;
import chlorine.diymultiblock.api.recipe.expression.ArithmeticExpression;
import chlorine.diymultiblock.api.recipe.expression.ExpressionParser;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.util.Logger;

public class FluidOutput extends AbstractModularRecipeOutput {

    private String fluidName;

    public FluidOutput(String fluidName, int amount) {
        this.fluidName = fluidName;
        this.amount = amount;
    }

    public String getFluidName() {
        return fluidName;
    }

    public int getAmount() {
        return amount;
    }

    public FluidStack getOutput() {
        return FluidRegistry.getFluidStack(fluidName, amount);
    }

    public FluidStack getFluid() {
        return getOutput();
    }

    @Override
    public IPortType.Type getPortType() {
        return IPortType.Type.FLUID;
    }

    @Override
    public void apply(List<IModularPort> ports, int multiplier, ConditionContext context) {
        long remaining = Amounts.times(getRequiredAmount(context), multiplier);
        FluidStack output = FluidRegistry.getFluidStack(fluidName, Amounts.toInt(remaining));
        if (output == null) return;

        for (IModularPort port : ports) {
            if (port.getPortType() != IPortType.Type.FLUID) continue;
            if (port.getPortDirection() != IPortType.Direction.OUTPUT
                && port.getPortDirection() != IPortType.Direction.BOTH) continue;

            if (getIndex() != -1 && port.getAssignedIndex() != getIndex()) continue;

            if (!(port instanceof IFluidHandler)) continue;

            if (port instanceof IBulkOutputPort.Fluids bulk && bulk.lastRoom() != Room.OWN_SPACE) {
                if (bulk.lastRoom() == Room.NONE) continue;
                bulk.takeFluid(output, remaining);
                break;
            }

            // The port picks its tanks: a multi port spreads one fluid over several.
            FluidStack toFill = output.copy();
            toFill.amount = Amounts.toInt(remaining);
            remaining -= ((IFluidHandler) port).fill(ForgeDirection.UNKNOWN, toFill, true);
            if (remaining <= 0) break;
        }
    }

    @Override
    protected boolean isCorrectPort(IModularPort port) {
        return port.getPortType() == IPortType.Type.FLUID && port instanceof IFluidHandler;
    }

    @Override
    long claimFrom(IModularPort port, long wanted, ConditionContext context, PortClaims claims) {
        FluidStack output = getOutput();
        if (output == null) return wanted;
        if (port instanceof IBulkOutputPort.Fluids bulk) {
            Room room = bulk.askRoom();
            if (room != Room.OWN_SPACE) return room == Room.ANY ? wanted : 0;
        }
        List<PortClaims.Tank> tanks = claims.tanks(port);
        if (tanks == null) {
            tanks = claims.setTanks(port, new ArrayList<>());
            FluidTankInfo[] infos = ((IFluidHandler) port).getTankInfo(ForgeDirection.UNKNOWN);
            if (infos != null) {
                for (FluidTankInfo info : infos) {
                    tanks.add(
                        new PortClaims.Tank(info.fluid, info.fluid != null ? info.fluid.amount : 0, info.capacity));
                }
            }
        }
        return PortClaims.pour(tanks, output, wanted);
    }

    @Override
    protected long getPortCapacity(IModularPort port) {
        if (!(port instanceof IFluidHandler)) return 0;
        if (port instanceof IBulkOutputPort.Fluids bulk) {
            Room room = bulk.askRoom();
            if (room != Room.OWN_SPACE) return room == Room.ANY ? Long.MAX_VALUE : 0;
        }
        IFluidHandler fluidPort = (IFluidHandler) port;
        FluidTankInfo[] tankInfo = fluidPort.getTankInfo(ForgeDirection.UNKNOWN);
        FluidStack output = getOutput();

        if (tankInfo != null && tankInfo.length > 0) {
            long totalAvailable = 0;
            for (FluidTankInfo info : tankInfo) {
                FluidStack stored = info.fluid;
                if (stored == null || output == null || stored.isFluidEqual(output)) {
                    int currentAmount = stored != null ? stored.amount : 0;
                    int space = info.capacity - currentAmount;
                    if (space > 0) totalAvailable += space;
                }
            }
            return totalAvailable;
        }
        return 0;
    }

    @Override
    void settleAmount(long total) {
        super.settleAmount(total);
        this.amountExpr = pastInt(total);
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
        this.fluidName = json.get("fluid")
            .getAsString();

        if (json.has("amount")) {
            JsonElement amountElement = json.get("amount");
            if (amountElement.isJsonPrimitive() && amountElement.getAsJsonPrimitive()
                .isString()) {
                this.amountExpr = ExpressionParser.parseExpression(amountElement.getAsString());
                this.amount = 1000; // Fallback
            } else {
                this.amount = amountElement.getAsInt();
                this.amountExpr = null;
            }
        } else {
            this.amount = 1000;
            this.amountExpr = null;
        }
    }

    @Override
    public void write(JsonObject json) {
        if (index != -1) json.addProperty("index", index);
        json.addProperty("fluid", fluidName);
        if (amountExpr != null) {
            json.addProperty("amount", amountExpr.toString());
        } else {
            json.addProperty("amount", amount);
        }
        if (interval > 0) json.addProperty("perTick", interval);
    }

    @Override
    public boolean validate() {
        // No behaviour change: read() parks 1000 in amount when the amount is an expression,
        // so this one happened to survive. Left spelled by hand it invites the copy back.
        return fluidName != null && !fluidName.isEmpty() && hasAmount();
    }

    public static FluidOutput fromJson(JsonObject json) {
        FluidOutput output = new FluidOutput("", 0);
        output.read(json);
        return output;
    }

    @Override
    public IRecipeOutput copy() {
        return copy(1);
    }

    @Override
    public IRecipeOutput copy(int multiplier) {
        long scaled = Amounts.times(amount, multiplier);
        FluidOutput result = new FluidOutput(fluidName, Amounts.toInt(scaled));
        result.amountExpr = amountExpr != null ? ArithmeticExpression.scaled(amountExpr, multiplier) : pastInt(scaled);
        result.interval = this.interval;
        result.index = this.index;
        return result;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        nbt.setString("id", "fluid");
        nbt.setInteger("interval", interval);
        nbt.setString("fluid", fluidName);
        nbt.setInteger("amount", amount);
        nbt.setInteger("index", index);
        if (amountExpr != null) nbt.setString("amountExpr", amountExpr.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.interval = nbt.getInteger("interval");
        this.fluidName = nbt.getString("fluid");
        this.amount = nbt.getInteger("amount");
        this.index = nbt.hasKey("index") ? nbt.getInteger("index") : -1;
        if (nbt.hasKey("amountExpr")) {
            try {
                this.amountExpr = ExpressionParser.parseExpression(nbt.getString("amountExpr"));
            } catch (Exception e) {
                Logger.error("Failed to restore fluid amount expression: " + e.getMessage());
            }
        }
    }

    @Override
    public void accept(IRecipeVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public RecipeTickResult getFailureResult(boolean perTick) {
        return RecipeTickResult.OUTPUT_FULL;
    }
}
