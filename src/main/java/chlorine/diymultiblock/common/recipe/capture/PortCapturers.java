package chlorine.diymultiblock.common.recipe.capture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import net.minecraftforge.oredict.OreDictionary;

import com.google.gson.JsonObject;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.recipe.io.FluidInput;
import chlorine.diymultiblock.api.recipe.io.FluidOutput;
import chlorine.diymultiblock.api.recipe.io.ItemInput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IGasHandler;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import vazkii.botania.api.mana.IManaPool;

/** Capturers by port type. Types without one are skipped when capturing. */
public final class PortCapturers {

    private static final Map<IPortType.Type, PortCapturer> CAPTURERS = new LinkedHashMap<>();

    // Ports of the mod-backed kinds exist only with their mod, so these never touch a missing API.
    static {
        register(IPortType.Type.ITEM, PortCapturers::captureItems);
        register(IPortType.Type.FLUID, PortCapturers::captureFluids);
        register(IPortType.Type.MANA, PortCapturers::captureMana);
        register(IPortType.Type.GAS, PortCapturers::captureGas);
        register(IPortType.Type.ESSENTIA, (port, output) -> captureAspects(port, output, "essentia"));
        register(IPortType.Type.VIS, (port, output) -> captureAspects(port, output, "vis"));
    }

    private PortCapturers() {}

    public static void register(IPortType.Type type, PortCapturer capturer) {
        CAPTURERS.put(type, capturer);
    }

    public static Map<IPortType.Type, PortCapturer> all() {
        return Collections.unmodifiableMap(CAPTURERS);
    }

    private static List<DraftEntry> captureItems(IModularPort port, boolean output) {
        List<DraftEntry> entries = new ArrayList<>();
        if (!(port instanceof IInventory inventory)) return entries;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack == null || stack.stackSize <= 0) continue;
            JsonObject json = new JsonObject();
            if (output) new ItemOutput(stack.copy()).write(json);
            else new ItemInput(stack.copy()).write(json);
            NBTTagCompound tag = stack.getTagCompound();
            List<String> nbt = tag != null ? NbtAssignments.of(tag) : null;
            entries.add(DraftEntry.item(json, nbt, tag != null && nbt == null, oreNames(stack)));
        }
        return entries;
    }

    private static List<String> oreNames(ItemStack stack) {
        List<String> names = new ArrayList<>();
        for (int id : OreDictionary.getOreIDs(stack)) names.add(OreDictionary.getOreName(id));
        return names;
    }

    private static List<DraftEntry> captureFluids(IModularPort port, boolean output) {
        List<DraftEntry> entries = new ArrayList<>();
        if (!(port instanceof IFluidHandler handler)) return entries;
        FluidTankInfo[] tanks = handler.getTankInfo(ForgeDirection.UNKNOWN);
        if (tanks == null) return entries;
        for (FluidTankInfo tank : tanks) {
            FluidStack fluid = tank.fluid;
            if (fluid == null || fluid.getFluid() == null || fluid.amount <= 0) continue;
            JsonObject json = new JsonObject();
            if (output) new FluidOutput(
                fluid.getFluid()
                    .getName(),
                fluid.amount).write(json);
            else new FluidInput(fluid.copy()).write(json);
            entries.add(DraftEntry.of(json));
        }
        return entries;
    }

    private static List<DraftEntry> captureMana(IModularPort port, boolean output) {
        List<DraftEntry> entries = new ArrayList<>();
        if (!(port instanceof IManaPool pool) || pool.getCurrentMana() <= 0) return entries;
        entries.add(DraftEntry.of(ResourceEntries.json("mana", null, pool.getCurrentMana(), false, output)));
        return entries;
    }

    private static List<DraftEntry> captureGas(IModularPort port, boolean output) {
        List<DraftEntry> entries = new ArrayList<>();
        if (!(port instanceof IGasHandler handler)) return entries;
        GasTankInfo[] tanks = handler.getTankInfo(ForgeDirection.UNKNOWN);
        if (tanks == null) return entries;
        for (GasTankInfo tank : tanks) {
            if (tank.gas == null || tank.gas.getGas() == null || tank.gas.amount <= 0) continue;
            String name = tank.gas.getGas()
                .getName();
            entries.add(DraftEntry.of(ResourceEntries.json("gas", name, tank.gas.amount, false, output)));
        }
        return entries;
    }

    /** One entry per aspect held; essentia and vis ports are both aspect containers. */
    private static List<DraftEntry> captureAspects(IModularPort port, boolean output, String kind) {
        List<DraftEntry> entries = new ArrayList<>();
        if (!(port instanceof IAspectContainer container)) return entries;
        AspectList held = container.getAspects();
        if (held == null) return entries;
        for (Aspect aspect : held.getAspects()) {
            if (aspect == null || held.getAmount(aspect) <= 0) continue;
            entries
                .add(DraftEntry.of(ResourceEntries.json(kind, aspect.getTag(), held.getAmount(aspect), false, output)));
        }
        return entries;
    }
}
