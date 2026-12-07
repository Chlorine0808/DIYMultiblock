package chlorine.diymultiblock.common.tile.gas;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.enums.RedstoneMode;
import chlorine.diymultiblock.client.gui.widget.RedstoneModeWidget;
import chlorine.diymultiblock.client.gui.widget.TileWidget;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.common.tile.container.ContainerSlotWidgets;
import chlorine.diymultiblock.common.tile.container.GasContainers;
import chlorine.diymultiblock.common.tile.container.GasTankGrid;
import chlorine.diymultiblock.common.tile.container.MultiTanks;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IMultiGasHandler;
import chlorine.diymultiblock.core.gas.SmartGasTank;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;

/**
 * A gas port with several tanks, each holding one gas. Each tank holds what the single port of the same tier holds.
 * The inherited single tank stays empty.
 */
public abstract class AbstractMultiGasPortTE extends AbstractGasPortTE implements IMultiGasHandler {

    private static final MultiTanks.Stacks<GasStack> STACKS = new MultiTanks.Stacks<GasStack>() {

        @Override
        public boolean sameKind(GasStack a, GasStack b) {
            return a.getGas() == b.getGas();
        }

        @Override
        public int amount(GasStack s) {
            return s.amount;
        }

        @Override
        public GasStack withAmount(GasStack s, int amount) {
            return new GasStack(s.getGas(), amount);
        }
    };

    @NBTPersist("tank_count")
    protected int tankCount = 1;

    /** The tank an output port fills items from; -1 or an empty tank means the first one holding anything. */
    @NBTPersist("selected_tank")
    protected int selectedTank = -1;

    protected final List<SmartGasTank> tanks = new ArrayList<>();
    protected MultiTanks<GasStack> multi;

    protected AbstractMultiGasPortTE() {
        resize(1);
    }

    protected AbstractMultiGasPortTE(int tier, int tankCount) {
        this.tankCount = tankCount;
        resize(tankCount);
        setTier(tier);
    }

    private void resize(int count) {
        while (tanks.size() > count) tanks.remove(tanks.size() - 1);
        while (tanks.size() < count) {
            tanks.add(new SmartGasTank(1000) {

                @Override
                protected void onContentsChanged() {
                    super.onContentsChanged();
                    markDirty();
                }
            });
        }
        applyCapacity();
        List<MultiTanks.Tank<GasStack>> views = new ArrayList<>();
        for (SmartGasTank t : tanks) views.add(view(t));
        multi = new MultiTanks<>(views, STACKS);
    }

    private void applyCapacity() {
        int capacity = MachineryConfig.getGasPortCapacity(tier + 1);
        for (SmartGasTank t : tanks) t.setCapacity(capacity);
    }

    private MultiTanks.Tank<GasStack> view(SmartGasTank tank) {
        return new MultiTanks.Tank<GasStack>() {

            @Override
            public GasStack get() {
                return tank.getGas();
            }

            @Override
            public void set(GasStack contents) {
                tank.setGas(contents);
                markDirty();
            }

            @Override
            public int capacity() {
                return tank.getMaxGas();
            }
        };
    }

    @Override
    protected void updateTankCapacity() {
        super.updateTankCapacity();
        // Called from the superclass constructor path too, before the tank list exists.
        if (tanks != null) applyCapacity();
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
    public String getLocalizedName() {
        String format = StatCollector.translateToLocal(getUnlocalizedName() + ".name");
        return String.format(format, getTier() + 1, tankCount);
    }

    /** The overlay icon name, without the tier number. */
    protected abstract String overlayPrefix();

    @Override
    public IIcon getTexture(ForgeDirection side, int renderPass) {
        if (renderPass == 1) {
            return getSideIO(side) != EnumIO.NONE ? IconRegistry.getIcon(overlayPrefix() + (getTier() + 1)) : null;
        }
        return ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(getTier());
    }

    // ========== NBT ==========

    @Override
    public void writeCommon(NBTTagCompound root) {
        super.writeCommon(root);
        NBTTagList list = new NBTTagList();
        for (SmartGasTank t : tanks) {
            NBTTagCompound tag = new NBTTagCompound();
            GasStack held = t.getGas();
            if (held != null && held.amount > 0) held.write(tag);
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
                .setGas(tag.hasNoTags() ? null : GasStack.readFromNBT(tag));
        }
    }

    // ========== Gas handling over all tanks ==========

    private <T> T dirtyIf(T result, boolean moved, boolean doIt) {
        if (moved && doIt) tankDirty = true;
        return result;
    }

    @Override
    public boolean canReceiveGas(ForgeDirection from, Gas gas) {
        return canReceiveGas(from) && gas != null && multi.fill(new GasStack(gas, 1), false) > 0;
    }

    @Override
    public int receiveGas(ForgeDirection from, GasStack stack, boolean doTransfer) {
        return canReceiveGas(from) ? internalReceiveGas(stack, doTransfer) : 0;
    }

    @Override
    public boolean canDrawGas(ForgeDirection from, Gas gas) {
        return canDrawGas(from) && gas != null && multi.drain(new GasStack(gas, 1), false) != null;
    }

    /** Draws from the selected tank, or the first one holding anything. */
    @Override
    public GasStack drawGas(ForgeDirection from, int amount, boolean doTransfer) {
        return canDrawGas(from) ? internalDrawGas(amount, doTransfer) : null;
    }

    @Override
    public GasStack drawGas(ForgeDirection from, GasStack resource, boolean doTransfer) {
        if (!canDrawGas(from)) return null;
        GasStack res = multi.drain(resource, doTransfer);
        return dirtyIf(res, res != null && res.amount > 0, doTransfer);
    }

    @Override
    public GasStack internalDrawGas(int amount, boolean doTransfer) {
        GasStack res = multi.drain(amount, selectedTank, doTransfer);
        return dirtyIf(res, res != null && res.amount > 0, doTransfer);
    }

    @Override
    public int internalReceiveGas(GasStack stack, boolean doTransfer) {
        int res = multi.fill(stack, doTransfer);
        return dirtyIf(res, res > 0, doTransfer);
    }

    @Override
    public GasTankInfo[] getTankInfo(ForgeDirection from) {
        GasTankInfo[] info = new GasTankInfo[tanks.size()];
        for (int i = 0; i < info.length; i++) info[i] = tanks.get(i)
            .getInfo();
        return info;
    }

    @Override
    protected GasContainers.Source containerSource() {
        return new GasContainers.Source() {

            @Override
            public GasStack peek() {
                return multi.peek(selectedTank);
            }

            @Override
            public GasStack draw(int amount, boolean doDraw) {
                GasStack source = multi.peek(selectedTank);
                if (source == null) return null;
                GasStack res = multi.drain(new GasStack(source.getGas(), amount), doDraw);
                return dirtyIf(res, res != null && res.amount > 0, doDraw);
            }
        };
    }

    // ========== GUI ==========

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        ModularPanel panel = new ModularPanel("multi_gas_port");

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

        ContainerSlotWidgets.add(panel, syncManager, gasItemSlot, GasContainers::isContainer);

        IntSyncValue selected = null;
        if (getPortDirection() == Direction.OUTPUT) {
            selected = new IntSyncValue(this::getSelectedTank, this::setSelectedTank);
            selected.allowC2S();
            syncManager.syncValue("selectedTank", selected);
        }
        GasTankGrid.add(panel, syncManager, tanks.size(), tanks::get, selected);
        return panel;
    }
}
