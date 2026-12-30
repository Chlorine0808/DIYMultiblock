package chlorine.diymultiblock.selftest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;

import chlorine.diymultiblock.api.modular.IModularPort;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.text.LangText;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.init.MachineryItems;
import chlorine.diymultiblock.common.integration.structurelib.MachineControllerInfoContainer;
import chlorine.diymultiblock.common.item.ItemMachineBlueprint;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.common.tile.energy.AbstractEnergyIOPortTE;
import chlorine.diymultiblock.common.tile.essentia.AbstractEssentiaPortTE;
import chlorine.diymultiblock.common.tile.fluid.AbstractFluidPortTE;
import chlorine.diymultiblock.common.tile.gas.AbstractGasPortTE;
import chlorine.diymultiblock.common.tile.item.AbstractItemIOPortTE;
import chlorine.diymultiblock.common.tile.mana.AbstractManaPortTE;
import chlorine.diymultiblock.selftest.scenario.InputSpec;
import chlorine.diymultiblock.selftest.scenario.MachineSpec;
import chlorine.diymultiblock.structure.BuildSettings;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureCellLocator;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.StructureSlices;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import thaumcraft.api.aspects.Aspect;

/** Builds a scenario's machine at its site with the controller on the origin, and fills or empties its ports. */
final class MachineRig {

    final TestSites.Site site;
    final MachineSpec spec;
    private TEMachineController controller;
    /** The last condition failure seen while sampling; the machine forgets it once a recipe runs. */
    LangText lastConditionFailure;
    /** Port positions seen while formed, so ports can still be read after a recipe breaks the structure. */
    private final Map<String, List<int[]>> portCells = new HashMap<>();
    /** The player of a survival build, holding what it did not place; null for a machine placed outright. */
    final BuilderPlayer builder;

    private MachineRig(TestSites.Site site, MachineSpec spec, TEMachineController controller, BuilderPlayer builder) {
        this.site = site;
        this.spec = spec;
        this.controller = controller;
        this.builder = builder;
    }

    static MachineRig build(TestSites.Site site, MachineSpec spec) {
        IStructureEntry entry = StructureManager.getInstance()
            .getCustomStructure(spec.structure);
        if (entry == null) throw new IllegalStateException("unknown structure \"" + spec.structure + "\"");

        site.world.setBlock(site.x, site.y, site.z, MachineryBlocks.MACHINE_CONTROLLER.getBlock(), 0, 3);
        TEMachineController te = controllerAt(site);
        ExtendedFacing facing = ExtendedFacing
            .of(ForgeDirection.valueOf(spec.facing), Rotation.valueOf(spec.rotation), Flip.valueOf(spec.flip));
        te.setExtendedFacing(facing);
        ItemStack blueprint = ItemMachineBlueprint
            .createBlueprint(MachineryItems.MACHINE_BLUEPRINT.getItem(), spec.structure);
        te.getInventory()
            .setStackInSlot(TEMachineController.BLUEPRINT_SLOT, blueprint);
        ItemStack trigger = blueprint.copy();
        chooseTierEverywhere(trigger, entry, spec.blueprintCount);
        BuilderPlayer builder = null;
        if (spec.survival) {
            if (spec.standingTier > 0) {
                ItemStack earlier = blueprint.copy();
                chooseTierEverywhere(earlier, entry, spec.standingTier);
                new MachineControllerInfoContainer().construct(earlier, false, te, facing);
            }
            chooseRepeats(trigger, entry, spec.slices);
            placeCells(site, spec, entry, facing, spec.standing);
            builder = survivalBuild(site, te, trigger, facing, spec);
        } else if (spec.slices.length > 0) {
            buildSlices(te, trigger, spec);
        } else {
            new MachineControllerInfoContainer().construct(trigger, false, te, facing);
        }

        // The build places the first option of each symbol; cells overrides choose another.
        placeCells(site, spec, entry, facing, spec.cells);
        te.getStructureAgent()
            .forceStructureCheck();
        MachineRig rig = new MachineRig(site, spec, te, builder);
        rig.rememberPorts();
        return rig;
    }

    /** Chooses {@code tier} for every tiered component in the blueprint's build NBT, as its GUI would. */
    private static void chooseTierEverywhere(ItemStack blueprint, IStructureEntry entry, int tier) {
        BuildSettings settings = BuildSettings.fromNbt(null);
        for (String component : BuildSettings.ranges(entry).tiers.keySet()) {
            settings.setTier(component, tier);
        }
        blueprint.getTagCompound()
            .setTag(
                BuildSettings.NBT_KEY,
                settings.clampTo(entry)
                    .toNbt());
    }

    /** Chooses each repeat's count, in slice order, in the blueprint's build NBT, as its GUI would. */
    private static void chooseRepeats(ItemStack blueprint, IStructureEntry entry, int[] counts) {
        if (counts.length == 0) return;
        BuildSettings settings = ItemMachineBlueprint.getBuildSettings(blueprint);
        List<StructureSlices.Slice> slices = StructureSlices.slices(entry.getLayers());
        for (int i = 0; i < slices.size() && i < counts.length; i++) {
            settings.setRepeat(slices.get(i).name, counts[i]);
        }
        ItemMachineBlueprint.setBuildSettings(blueprint, settings.clampTo(entry));
    }

    /**
     * Builds the piece with each repeat standing its {@code spec.slices} count; the blueprint builds the shortest.
     */
    private static void buildSlices(TEMachineController te, ItemStack trigger, MachineSpec spec) {
        String piece = StructureSlices.pieceName(spec.structure, spec.slices);
        int[] offset = CustomStructureRegistry.getControllerOffset(piece);
        CustomStructureRegistry.getDefinition(spec.structure)
            .buildOrHints(
                te,
                trigger,
                piece,
                te.getWorldObj(),
                te.getExtendedFacing(),
                te.xCoord,
                te.yCoord,
                te.zCoord,
                offset[0],
                offset[1],
                offset[2],
                false);
    }

    private static void placeCells(TestSites.Site site, MachineSpec spec, IStructureEntry entry, ExtendedFacing facing,
        Map<String, String> cells) {
        String piece = spec.slices.length > 0 ? StructureSlices.pieceName(spec.structure, spec.slices) : spec.structure;
        String[][] shape = StructureSlices.expand(entry.getLayers(), spec.slices);
        int[] offset = CustomStructureRegistry.getControllerOffset(piece);
        for (Map.Entry<String, String> cell : cells.entrySet()) {
            BlockId id = BlockId.parse(cell.getValue());
            Block block = block(id.name);
            for (int[] abc : ShapeCells.resolve(shape, entry.getDefaultFacing(), cell.getKey())) {
                int[] p = StructureCellLocator.toWorld(facing, site.x, site.y, site.z, offset, abc[0], abc[1], abc[2]);
                site.world.setBlock(p[0], p[1], p[2], block, id.meta, 3);
            }
        }
    }

    /**
     * Builds as a survival player does: a fake player places blocks taken from the carried items in its inventory, one
     * click per round.
     */
    private static BuilderPlayer survivalBuild(TestSites.Site site, TEMachineController te, ItemStack trigger,
        ExtendedFacing facing, MachineSpec spec) {
        List<InputSpec> carry = spec.carry;
        List<ItemStack> stacks = new ArrayList<>();
        for (InputSpec in : carry) {
            ItemStack proto = stack(in.id, 1);
            for (int left = in.amount; left > 0; left -= proto.getMaxStackSize()) {
                ItemStack s = proto.copy();
                s.stackSize = Math.min(left, proto.getMaxStackSize());
                stacks.add(s);
            }
        }
        BuilderPlayer actor = new BuilderPlayer((WorldServer) site.world);
        if (stacks.size() > actor.inventory.mainInventory.length) {
            throw new IllegalStateException(stacks.size() + " carried stacks do not fit a player's inventory");
        }
        for (int i = 0; i < stacks.size(); i++) actor.inventory.mainInventory[i] = stacks.get(i);
        ISurvivalBuildEnvironment env = ISurvivalBuildEnvironment.create(IItemSource.fromPlayer(actor), actor);
        MachineControllerInfoContainer info = new MachineControllerInfoContainer();
        for (int round = 0; round < spec.survivalRounds; round++) {
            actor.nextClick();
            if (info.survivalConstruct(trigger, spec.survivalBudget, env, te, facing) <= 0) break;
        }
        return actor;
    }

    /** What the survival builder holds, by item id; empty for a machine placed outright. */
    Map<String, Integer> carried() {
        Map<String, Integer> out = new HashMap<>();
        if (builder == null) return out;
        for (ItemStack s : builder.inventory.mainInventory) {
            if (s != null && s.stackSize > 0) out.merge(idOf(s), s.stackSize, Integer::sum);
        }
        return out;
    }

    private void rememberPorts() {
        for (boolean input : new boolean[] { true, false }) {
            for (IPortType.Type type : IPortType.Type.values()) {
                List<int[]> cells = new ArrayList<>();
                for (IModularPort p : input ? controller.getInputPorts(type) : controller.getOutputPorts(type)) {
                    if (p instanceof TileEntity t) cells.add(new int[] { t.xCoord, t.yCoord, t.zCoord });
                }
                portCells.put(input + ":" + type, cells);
            }
        }
    }

    TEMachineController controller() {
        return controller;
    }

    /** Picks up the controller TileEntity again; a chunk reload replaces it with a new object. */
    void reattach() {
        controller = controllerAt(site);
    }

    void insert(List<InputSpec> inputs) {
        for (InputSpec in : inputs) {
            switch (in.kind) {
                case ITEM:
                    insertItem(in.id, in.amount, in.name);
                    break;
                case FLUID:
                    insertFluid(in.id, in.amount);
                    break;
                case ENERGY:
                    insertEnergy(in.amount);
                    break;
                case MANA:
                    insertMana(in.amount);
                    break;
                case GAS:
                    insertGas(in.id, in.amount);
                    break;
                case ESSENTIA:
                    insertEssentia(in.id, in.amount);
                    break;
                default:
                    throw new IllegalArgumentException("unknown input kind " + in.kind);
            }
        }
    }

    /**
     * Fills the slots of the item output ports with full stacks of the item, in port order, except the last
     * {@code leave} slots, which stay as they are.
     */
    void fillOutputs(String item, int leave) {
        ItemStack proto = stack(item, 1);
        List<AbstractItemIOPortTE> itemPorts = ports(false, IPortType.Type.ITEM, AbstractItemIOPortTE.class);
        int total = 0;
        for (AbstractItemIOPortTE port : itemPorts) total += port.getSizeInventory();
        int toFill = Math.max(0, total - leave);
        for (AbstractItemIOPortTE port : itemPorts) {
            int limit = Math.min(proto.getMaxStackSize(), port.getInventoryStackLimit());
            for (int slot = 0; slot < port.getSizeInventory() && toFill > 0; slot++, toFill--) {
                ItemStack s = proto.copy();
                s.stackSize = limit;
                port.setInventorySlotContents(slot, s);
            }
        }
    }

    /** Puts one stack into the first empty slot of the item output ports. */
    void putOutput(String item, int amount) {
        for (AbstractItemIOPortTE port : ports(false, IPortType.Type.ITEM, AbstractItemIOPortTE.class)) {
            for (int slot = 0; slot < port.getSizeInventory(); slot++) {
                if (port.getStackInSlot(slot) != null) continue;
                port.setInventorySlotContents(slot, stack(item, amount));
                return;
            }
        }
        throw new IllegalStateException(item + " did not fit the item outputs");
    }

    /** The NBT of the first stack in the item output ports, flattened; empty when there is no stack or no NBT. */
    Map<String, String> firstOutputNbt() {
        for (AbstractItemIOPortTE port : ports(false, IPortType.Type.ITEM, AbstractItemIOPortTE.class)) {
            for (int slot = 0; slot < port.getSizeInventory(); slot++) {
                ItemStack stack = port.getStackInSlot(slot);
                if (stack != null)
                    return stack.hasTagCompound() ? NbtFlat.flatten(stack.getTagCompound()) : new HashMap<>();
            }
        }
        return new HashMap<>();
    }

    void clearInputs() {
        for (AbstractItemIOPortTE port : ports(true, IPortType.Type.ITEM, AbstractItemIOPortTE.class)) {
            for (int slot = 0; slot < port.getSizeInventory(); slot++) port.setInventorySlotContents(slot, null);
        }
        for (AbstractFluidPortTE port : ports(true, IPortType.Type.FLUID, AbstractFluidPortTE.class)) {
            port.internalDrain(Integer.MAX_VALUE, true);
        }
    }

    void clearOutputs() {
        for (AbstractItemIOPortTE port : ports(false, IPortType.Type.ITEM, AbstractItemIOPortTE.class)) {
            for (int slot = 0; slot < port.getSizeInventory(); slot++) port.setInventorySlotContents(slot, null);
        }
        for (AbstractFluidPortTE port : ports(false, IPortType.Type.FLUID, AbstractFluidPortTE.class)) {
            port.internalDrain(Integer.MAX_VALUE, true);
        }
    }

    /**
     * The machine's ports of one direction and type. A formed machine lists them itself; once
     * unformed (a block output can overwrite its own structure) the ports seen at build time are
     * read from the world, since their contents stay in the port blocks.
     */
    <T> List<T> ports(boolean input, IPortType.Type type, Class<T> cls) {
        List<T> out = new ArrayList<>();
        List<IModularPort> listed = input ? controller.getInputPorts(type) : controller.getOutputPorts(type);
        if (!listed.isEmpty()) {
            for (IModularPort p : listed) if (cls.isInstance(p)) out.add(cls.cast(p));
            return out;
        }
        for (int[] c : portCells.getOrDefault(input + ":" + type, new ArrayList<>())) {
            TileEntity t = site.world.getTileEntity(c[0], c[1], c[2]);
            if (cls.isInstance(t)) out.add(cls.cast(t));
        }
        return out;
    }

    World world() {
        return site.world;
    }

    /** Where the first port of this kind and direction stood when the machine was built, or null. */
    int[] firstPortCell(boolean input, IPortType.Type type) {
        List<int[]> cells = portCells.get(input + ":" + type);
        return cells == null || cells.isEmpty() ? null : cells.get(0);
    }

    private void insertItem(String item, int amount, String name) {
        ItemStack proto = stack(item, 1);
        if (name != null) proto.setStackDisplayName(name);
        int remaining = amount;
        for (AbstractItemIOPortTE port : ports(true, IPortType.Type.ITEM, AbstractItemIOPortTE.class)) {
            int limit = Math.min(proto.getMaxStackSize(), port.getInventoryStackLimit());
            for (int slot = 0; slot < port.getSizeInventory() && remaining > 0; slot++) {
                ItemStack existing = port.getStackInSlot(slot);
                if (existing == null) {
                    ItemStack s = proto.copy();
                    s.stackSize = Math.min(remaining, limit);
                    port.setInventorySlotContents(slot, s);
                    remaining -= s.stackSize;
                } else if (existing.isItemEqual(proto) && ItemStack.areItemStackTagsEqual(existing, proto)
                    && existing.stackSize < limit) {
                        int n = Math.min(remaining, limit - existing.stackSize);
                        ItemStack s = existing.copy();
                        s.stackSize += n;
                        port.setInventorySlotContents(slot, s);
                        remaining -= n;
                    }
            }
        }
        if (remaining > 0) throw new IllegalStateException(remaining + " of " + item + " did not fit the item inputs");
    }

    private void insertFluid(String fluid, int amount) {
        FluidStack proto = FluidRegistry.getFluidStack(fluid, amount);
        if (proto == null) throw new IllegalArgumentException("unknown fluid \"" + fluid + "\"");
        int remaining = amount;
        for (AbstractFluidPortTE port : ports(true, IPortType.Type.FLUID, AbstractFluidPortTE.class)) {
            if (remaining <= 0) break;
            remaining -= port.fill(ForgeDirection.UNKNOWN, new FluidStack(proto, remaining), true);
        }
        if (remaining > 0)
            throw new IllegalStateException(remaining + " mB of " + fluid + " did not fit the fluid inputs");
    }

    private void insertEnergy(int amount) {
        int remaining = amount;
        for (AbstractEnergyIOPortTE port : ports(true, IPortType.Type.ENERGY, AbstractEnergyIOPortTE.class)) {
            int room = port.getMaxEnergyStored() - port.getEnergyStored();
            int n = Math.min(room, remaining);
            port.setEnergyStored(port.getEnergyStored() + n);
            remaining -= n;
        }
        if (remaining > 0) throw new IllegalStateException(remaining + " RF did not fit the energy inputs");
    }

    private void insertMana(int amount) {
        int remaining = amount;
        for (AbstractManaPortTE port : ports(true, IPortType.Type.MANA, AbstractManaPortTE.class)) {
            int n = Math.min(port.getAvailableSpaceForMana(), remaining);
            port.moveMana(n);
            remaining -= n;
        }
        if (remaining > 0) throw new IllegalStateException(remaining + " mana did not fit the mana inputs");
    }

    private void insertGas(String name, int amount) {
        Gas gas = GasRegistry.getGas(name);
        if (gas == null) throw new IllegalArgumentException("unknown gas \"" + name + "\"");
        int remaining = amount;
        for (AbstractGasPortTE port : ports(true, IPortType.Type.GAS, AbstractGasPortTE.class)) {
            if (remaining <= 0) break;
            remaining -= port.internalReceiveGas(new GasStack(gas, remaining), true);
        }
        if (remaining > 0)
            throw new IllegalStateException(remaining + " mB of " + name + " did not fit the gas inputs");
    }

    private void insertEssentia(String tag, int amount) {
        Aspect aspect = Aspect.getAspect(tag);
        if (aspect == null) throw new IllegalArgumentException("unknown aspect \"" + tag + "\"");
        int remaining = amount;
        for (AbstractEssentiaPortTE port : ports(true, IPortType.Type.ESSENTIA, AbstractEssentiaPortTE.class)) {
            if (remaining <= 0) break;
            remaining = port.addToContainer(aspect, remaining);
        }
        if (remaining > 0) throw new IllegalStateException(remaining + " " + tag + " did not fit the essentia inputs");
    }

    private static TEMachineController controllerAt(TestSites.Site site) {
        TileEntity te = site.world.getTileEntity(site.x, site.y, site.z);
        if (!(te instanceof TEMachineController)) {
            throw new IllegalStateException(
                "no machine controller at the site origin (" + site.x
                    + ","
                    + site.y
                    + ","
                    + site.z
                    + " holds "
                    + idOf(site.world.getBlock(site.x, site.y, site.z), 0)
                    + ", tile "
                    + te
                    + ")");
        }
        return (TEMachineController) te;
    }

    static Block block(String name) {
        Block b = Block.getBlockFromName(name);
        if (b == null) throw new IllegalArgumentException("unknown block \"" + name + "\"");
        return b;
    }

    static ItemStack stack(String id, int amount) {
        BlockId parsed = BlockId.parse(id);
        Item item = (Item) Item.itemRegistry.getObject(parsed.name);
        if (item == null) throw new IllegalArgumentException("unknown item \"" + parsed.name + "\"");
        return new ItemStack(item, amount, parsed.meta);
    }

    static String idOf(Block block, int meta) {
        return BlockId.format(Block.blockRegistry.getNameForObject(block), meta);
    }

    static String idOf(ItemStack stack) {
        return BlockId.format(Item.itemRegistry.getNameForObject(stack.getItem()), stack.getItemDamage());
    }
}
