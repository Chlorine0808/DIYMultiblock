package chlorine.diymultiblock.selftest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.common.tile.container.ContainerSlots;
import chlorine.diymultiblock.common.tile.container.TankClick;
import chlorine.diymultiblock.common.tile.fluid.AbstractFluidPortTE;
import chlorine.diymultiblock.common.tile.fluid.AbstractMultiFluidPortTE;
import chlorine.diymultiblock.common.tile.gas.AbstractMultiGasPortTE;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IGasHandler;
import chlorine.diymultiblock.selftest.judge.Observation;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasItem;

/**
 * Reaches one fluid or gas port of the machine: puts containers into its in slot, and records its slots and tanks
 * under a label as numbers for nbtValue.
 *
 * Args: {@code port} ("fluid" or "gas"), {@code input} (default true), {@code index} (default 0).
 */
final class PortProbe {

    private PortProbe() {}

    /**
     * Puts {@code count} of {@code item} into the in slot, each holding {@code fluid} or {@code gas} if given. With
     * {@code tankFluid} or {@code tankGas} and {@code tankAmount} the port's tanks are filled first.
     */
    static void putContainer(MachineRig rig, JsonObject a) {
        IInventory port = port(rig, a);
        fillTanks(port, a);
        port.setInventorySlotContents(ContainerSlots.IN, container(a));
    }

    /**
     * Clicks a single fluid port's tank with one container, given as for {@link #putContainer}, and leaves what the
     * click made of it in the out slot. A click that moves nothing leaves the slot empty.
     */
    static void clickTank(MachineRig rig, JsonObject a) {
        IInventory port = port(rig, a);
        fillTanks(port, a);
        if (!(port instanceof AbstractFluidPortTE fluids) || port instanceof AbstractMultiFluidPortTE) {
            throw new IllegalStateException(port + " is not a single fluid port");
        }
        TankClick.Result result = fluids.clickTank(container(a));
        port.setInventorySlotContents(ContainerSlots.OUT, result == null ? null : result.product);
    }

    private static ItemStack container(JsonObject a) {
        ItemStack stack = MachineRig.stack(
            a.get("item")
                .getAsString(),
            1);
        int amount = a.has("amount") ? a.get("amount")
            .getAsInt() : 0;
        if (a.has("fluid")) {
            FluidStack fluid = FluidRegistry.getFluidStack(
                a.get("fluid")
                    .getAsString(),
                amount);
            if (fluid == null || !(stack.getItem() instanceof IFluidContainerItem item)) {
                throw new IllegalArgumentException("cannot fill " + stack + " with " + a.get("fluid"));
            }
            item.fill(stack, fluid, true);
        }
        if (a.has("gas")) {
            Gas gas = GasRegistry.getGas(
                a.get("gas")
                    .getAsString());
            if (gas == null || !(stack.getItem() instanceof IGasItem item)) {
                throw new IllegalArgumentException("cannot fill " + stack + " with " + a.get("gas"));
            }
            item.setGas(stack, new GasStack(gas, amount));
        }
        stack.stackSize = a.has("count") ? a.get("count")
            .getAsInt() : 1;
        return stack;
    }

    /** Picks the multi output port's source tank, {@code tank}, as a click in its GUI does. */
    static void selectTank(MachineRig rig, JsonObject a) {
        IInventory port = port(rig, a);
        int tank = a.get("tank")
            .getAsInt();
        if (port instanceof AbstractMultiFluidPortTE fluids) {
            fluids.setSelectedTank(tank);
        } else if (port instanceof AbstractMultiGasPortTE gases) {
            gases.setSelectedTank(tank);
        } else {
            throw new IllegalStateException(port + " has no tanks to pick from");
        }
    }

    private static void fillTanks(IInventory port, JsonObject a) {
        if (!a.has("tankAmount")) return;
        int amount = a.get("tankAmount")
            .getAsInt();
        int filled;
        if (a.has("tankFluid")) {
            FluidStack fluid = FluidRegistry.getFluidStack(
                a.get("tankFluid")
                    .getAsString(),
                amount);
            if (fluid == null) throw new IllegalArgumentException("unknown fluid " + a.get("tankFluid"));
            filled = ((IFluidHandler) port).fill(ForgeDirection.UNKNOWN, fluid, true);
        } else {
            Gas gas = GasRegistry.getGas(
                a.get("tankGas")
                    .getAsString());
            if (gas == null) throw new IllegalArgumentException("unknown gas " + a.get("tankGas"));
            filled = ((IGasHandler) port).receiveGas(ForgeDirection.UNKNOWN, new GasStack(gas, amount), true);
        }
        if (filled < amount) throw new IllegalStateException("only " + filled + " of " + amount + " fit the tanks");
    }

    /**
     * Records {@code in.count}, {@code out.count}, {@code out.<item id>}, {@code tanks}, {@code tank<i>.amount},
     * {@code tank<i>.<content>} and {@code total.<content>}.
     */
    static void record(MachineRig rig, JsonObject a, String label, Observation obs) {
        IInventory port = port(rig, a);
        Map<String, String> out = new LinkedHashMap<>();
        slot(out, "in", port.getStackInSlot(ContainerSlots.IN));
        slot(out, "out", port.getStackInSlot(ContainerSlots.OUT));
        if (port instanceof IFluidHandler fluids) {
            FluidTankInfo[] tanks = fluids.getTankInfo(ForgeDirection.UNKNOWN);
            out.put("tanks", Integer.toString(tanks.length));
            for (int i = 0; i < tanks.length; i++) {
                FluidStack f = tanks[i].fluid;
                tank(
                    out,
                    i,
                    f == null ? null
                        : f.getFluid()
                            .getName(),
                    f == null ? 0 : f.amount);
            }
        } else if (port instanceof IGasHandler gases) {
            GasTankInfo[] tanks = gases.getTankInfo(ForgeDirection.UNKNOWN);
            out.put("tanks", Integer.toString(tanks.length));
            for (int i = 0; i < tanks.length; i++) {
                GasStack g = tanks[i].gas;
                tank(
                    out,
                    i,
                    g == null ? null
                        : g.getGas()
                            .getName(),
                    g == null ? 0 : g.amount);
            }
        }
        obs.nbt.put(label, out);
    }

    private static void slot(Map<String, String> out, String name, ItemStack stack) {
        out.put(name + ".count", Integer.toString(stack == null ? 0 : stack.stackSize));
        if (stack != null) out.put(name + "." + MachineRig.idOf(stack), Integer.toString(stack.stackSize));
    }

    private static void tank(Map<String, String> out, int i, String content, int amount) {
        out.put("tank" + i + ".amount", Integer.toString(amount));
        if (content == null || amount <= 0) return;
        out.put("tank" + i + "." + content, Integer.toString(amount));
        String total = "total." + content;
        out.put(total, Integer.toString(Integer.parseInt(out.getOrDefault(total, "0")) + amount));
    }

    private static IInventory port(MachineRig rig, JsonObject a) {
        IPortType.Type type = "gas".equals(
            a.get("port")
                .getAsString()) ? IPortType.Type.GAS : IPortType.Type.FLUID;
        boolean input = !a.has("input") || a.get("input")
            .getAsBoolean();
        int index = a.has("index") ? a.get("index")
            .getAsInt() : 0;
        List<IInventory> ports = rig.ports(input, type, IInventory.class);
        if (index >= ports.size()) {
            throw new IllegalStateException(
                "the machine has no " + type + (input ? " input" : " output") + " #" + index);
        }
        return ports.get(index);
    }
}
