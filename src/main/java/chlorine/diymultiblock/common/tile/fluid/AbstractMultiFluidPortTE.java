package chlorine.diymultiblock.common.tile.fluid;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.value.sync.SyncHandlers;

import chlorine.diymultiblock.api.enums.RedstoneMode;
import chlorine.diymultiblock.client.gui.widget.RedstoneModeWidget;
import chlorine.diymultiblock.client.gui.widget.TileWidget;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.common.tile.container.ContainerSlotWidgets;
import chlorine.diymultiblock.common.tile.container.FluidContainers;
import chlorine.diymultiblock.common.tile.container.MultiTanks;
import chlorine.diymultiblock.common.tile.container.TankGrid;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.fluid.SmartTank;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;

/**
 * A fluid port with several tanks, each holding one fluid. Each tank holds what the single port of the same tier
 * holds. The inherited single tank stays empty.
 */
public abstract class AbstractMultiFluidPortTE extends AbstractFluidPortTE {

    private static final MultiTanks.Stacks<FluidStack> STACKS = new MultiTanks.Stacks<FluidStack>() {

        @Override
        public boolean sameKind(FluidStack a, FluidStack b) {
            return a.isFluidEqual(b);
        }

        @Override
        public int amount(FluidStack s) {
            return s.amount;
        }

        @Override
        public FluidStack withAmount(FluidStack s, int amount) {
            return new FluidStack(s, amount);
        }
    };

    @NBTPersist
    protected int tier = 0;

    @NBTPersist("tank_count")
    protected int tankCount = 1;

    /** The tank an output port fills containers from; -1 or an empty tank means the first one holding anything. */
    @NBTPersist("selected_tank")
    protected int selectedTank = -1;

    protected final List<SmartTank> tanks = new ArrayList<>();
    protected MultiTanks<FluidStack> multi;

    protected AbstractMultiFluidPortTE() {
        super(1000);
        resize(1);
    }

    protected AbstractMultiFluidPortTE(int tier, int tankCount) {
        super(1000);
        this.tier = tier;
        this.tankCount = tankCount;
        resize(tankCount);
    }

    /** Keeps the tanks that still fit; a lowered count drops the rest. */
    private void resize(int count) {
        int capacity = MachineryConfig.getFluidPortCapacity(tier + 1);
        while (tanks.size() > count) tanks.remove(tanks.size() - 1);
        while (tanks.size() < count) {
            tanks.add(new SmartTank(capacity) {

                @Override
                protected void onContentsChanged() {
                    super.onContentsChanged();
                    markDirty();
                }
            });
        }
        for (SmartTank t : tanks) {
            if (t.getCapacity() != capacity) t.setCapacity(capacity);
        }
        List<MultiTanks.Tank<FluidStack>> views = new ArrayList<>();
        for (SmartTank t : tanks) views.add(view(t));
        multi = new MultiTanks<>(views, STACKS);
    }

    private MultiTanks.Tank<FluidStack> view(SmartTank tank) {
        return new MultiTanks.Tank<FluidStack>() {

            @Override
            public FluidStack get() {
                return tank.getFluid();
            }

            @Override
            public void set(FluidStack contents) {
                tank.setFluid(contents);
                markDirty();
            }

            @Override
            public int capacity() {
                return tank.getCapacity();
            }
        };
    }

    public int getTankCount() {
        return tankCount;
    }

    public void setTankCount(int count) {
        if (count != tankCount || tanks.size() != count) {
            tankCount = count;
            resize(count);
            markDirty();
        }
    }

    public int getSelectedTank() {
        return selectedTank;
    }

    public void setSelectedTank(int selected) {
        selectedTank = selected >= 0 && selected < tankCount ? selected : -1;
        markDirty();
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public void setTier(int tier) {
        if (this.tier != tier) {
            this.tier = tier;
            resize(tankCount);
            markDirty();
        }
    }

    @Override
    public String getLocalizedName() {
        String format = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        return String.format(format, getTier() + 1, tankCount);
    }

    /** The overlay icon name, without the tier number. */
    protected abstract String overlayPrefix();

    @Override
    public IIcon getTexture(ForgeDirection side, int renderPass) {
        IIcon base = ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(getTier());
        if (renderPass == 1) {
            return getSideIO(side) != chlorine.diymultiblock.api.enums.EnumIO.NONE
                ? IconRegistry.getIcon(overlayPrefix() + (getTier() + 1))
                : null;
        }
        return base;
    }

    // ========== NBT ==========

    @Override
    public void writeCommon(NBTTagCompound root) {
        super.writeCommon(root);
        NBTTagList list = new NBTTagList();
        for (SmartTank t : tanks) {
            NBTTagCompound tag = new NBTTagCompound();
            if (t.getFluid() != null) t.getFluid()
                .writeToNBT(tag);
            list.appendTag(tag);
        }
        root.setTag("tanks", list);
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        super.readCommon(root);
        resize(Math.max(1, tankCount));
        NBTTagList list = root.getTagList("tanks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < tanks.size(); i++) {
            NBTTagCompound tag = i < list.tagCount() ? list.getCompoundTagAt(i) : new NBTTagCompound();
            tanks.get(i)
                .setFluid(tag.hasNoTags() ? null : FluidStack.loadFluidStackFromNBT(tag));
        }
    }

    // ========== Fluid handling over all tanks ==========

    private <T> T dirtyIf(T result, boolean moved, boolean doIt) {
        if (moved && doIt) tankDirty = true;
        return result;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return canFill(from) ? internalFill(resource, doFill) : 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return canDrain(from) ? internalDrain(resource, doDrain) : null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return canDrain(from) ? internalDrain(maxDrain, doDrain) : null;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return canFill(from) && fluid != null && multi.fill(new FluidStack(fluid, 1), false) > 0;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return canDrain(from) && fluid != null && multi.drain(new FluidStack(fluid, 1), false) != null;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        FluidTankInfo[] info = new FluidTankInfo[tanks.size()];
        for (int i = 0; i < info.length; i++) info[i] = tanks.get(i)
            .getInfo();
        return info;
    }

    @Override
    public FluidStack internalDrain(FluidStack resource, boolean doDrain) {
        FluidStack res = multi.drain(resource, doDrain);
        return dirtyIf(res, res != null && res.amount > 0, doDrain);
    }

    /** Drains from the selected tank, or the first one holding anything. */
    @Override
    public FluidStack internalDrain(int maxDrain, boolean doDrain) {
        FluidStack res = multi.drain(maxDrain, selectedTank, doDrain);
        return dirtyIf(res, res != null && res.amount > 0, doDrain);
    }

    @Override
    public int internalFill(FluidStack resource, boolean doFill) {
        int res = multi.fill(resource, doFill);
        return dirtyIf(res, res > 0, doFill);
    }

    @Override
    public FluidStack getStoredFluid() {
        return multi.peek(selectedTank);
    }

    @Override
    protected FluidContainers.Source containerSource() {
        return new FluidContainers.Source() {

            @Override
            public FluidStack peek() {
                return multi.peek(selectedTank);
            }

            @Override
            public FluidStack drain(FluidStack resource, boolean doDrain) {
                return internalDrain(resource, doDrain);
            }
        };
    }

    // ========== GUI ==========

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        ModularPanel panel = new ModularPanel("multi_fluid_port");

        EnumSyncValue<RedstoneMode, ?> redstoneSyncer = new EnumSyncValue<>(
            RedstoneMode.class,
            this::getRedstoneMode,
            this::setRedstoneMode);
        redstoneSyncer.allowC2S();
        syncManager.syncValue("redstoneSyncer", redstoneSyncer);

        panel.child(
            new RedstoneModeWidget(redstoneSyncer).pos(-20, 2)
                .size(18)
                .excludeAreaInRecipeViewer());
        panel.child(new TileWidget(this.getLocalizedName()));
        panel.child(
            IKey.lang(data.getPlayer().inventory.getInventoryName())
                .asWidget()
                .pos(8, 72));

        syncManager.bindPlayerInventory(data.getPlayer());
        panel.bindPlayerInventory();

        ContainerSlotWidgets.add(panel, syncManager, containerItems, FluidContainers::isContainer);

        IntSyncValue selected = null;
        if (getPortDirection() == Direction.OUTPUT) {
            selected = new IntSyncValue(this::getSelectedTank, this::setSelectedTank);
            selected.allowC2S();
            syncManager.syncValue("selectedTank", selected);
        }
        TankGrid.addFluidTanks(panel, tanks.size(), i -> SyncHandlers.fluidSlot(tanks.get(i)), selected);
        return panel;
    }
}
