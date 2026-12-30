package chlorine.diymultiblock.common.tile.gas;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.DoubleValue;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ProgressWidget;
import com.cleanroommc.modularui.widgets.layout.Column;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.enums.RedstoneMode;
import chlorine.diymultiblock.api.modular.IVisitablePort;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.client.gui.DMBGuiTextures;
import chlorine.diymultiblock.client.gui.handler.ItemStackHandlerBase;
import chlorine.diymultiblock.client.gui.widget.RedstoneModeWidget;
import chlorine.diymultiblock.client.gui.widget.TileWidget;
import chlorine.diymultiblock.common.tile.container.ContainerSlotWidgets;
import chlorine.diymultiblock.common.tile.container.ContainerSlots;
import chlorine.diymultiblock.common.tile.container.GasContainers;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.gas.GasTankInfo;
import chlorine.diymultiblock.core.gas.IGasHandler;
import chlorine.diymultiblock.core.gas.SmartGasTank;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import chlorine.diymultiblock.core.tileentity.AbstractTE;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.ITubeConnection;

/*
 * Mekanism Handle Push/Pull itself so skip Auto PushPull
 */
public abstract class AbstractGasPortTE extends AbstractTE
    implements IVisitablePort, IGasHandler, ITubeConnection, IGuiHolder<PosGuiData>, ISidedInventory {

    @NBTPersist
    protected int tier = 0; // 0-15 (display: 1-16)

    @NBTPersist
    protected final EnumIO[] sides = new EnumIO[6];

    @NBTPersist
    protected final SmartGasTank tank;
    protected boolean tankDirty = false;

    /**
     * The gas items (canisters, Mekanism tanks) going in and coming out. The key predates the second slot: an old
     * save's single item lands in the in slot.
     */
    @NBTPersist("gas_item_slot")
    protected ItemStackHandlerBase gasItemSlot = new ItemStackHandlerBase(2);

    protected final ContainerSlots containers = new ContainerSlots(
        GasContainers::isContainer,
        new ContainerSlots.Storage() {

            @Override
            public ItemStack get(int slot) {
                return gasItemSlot.getStackInSlot(slot);
            }

            @Override
            public void set(int slot, ItemStack stack) {
                gasItemSlot.setStackInSlot(slot, stack);
            }
        });

    public AbstractGasPortTE() {
        // Capacity will be set by setTier() in onBlockPlacedBy or readCommon
        tank = new SmartGasTank(1000) {

            @Override
            protected void onContentsChanged() {
                super.onContentsChanged();
                markDirty();
            }
        };
        Arrays.fill(sides, EnumIO.NONE);
        // Default IO is NONE, handled by Block.onBlockPlacedBy
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public void setTier(int tier) {
        if (this.tier != tier) {
            this.tier = tier;
            updateTankCapacity();
            markDirty();
        }
    }

    /**
     * Update tank capacity based on current tier.
     * Called when tier changes or after NBT load.
     */
    protected void updateTankCapacity() {
        int newCapacity = MachineryConfig.getGasPortCapacity(tier + 1);
        tank.setCapacity(newCapacity);
    }

    public abstract EnumIO getIOLimit();

    @Override
    public Type getPortType() {
        return Type.GAS;
    }

    @Override
    public abstract Direction getPortDirection();

    @Override
    public String getLocalizedName() {
        String unlocalizedName = getUnlocalizedName() + ".name";
        String format = StatCollector.translateToLocal(unlocalizedName);
        return String.format(format, getTier() + 1);
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public EnumIO getSideIO(ForgeDirection side) {
        if (side == ForgeDirection.UNKNOWN || side.ordinal() >= 6) {
            return EnumIO.NONE;
        }
        return sides[side.ordinal()];
    }

    @Override
    public void setSideIO(ForgeDirection side, EnumIO state) {
        if (side == ForgeDirection.UNKNOWN || side.ordinal() >= 6) {
            return;
        }
        sides[side.ordinal()] = state;
        forceRenderUpdate();
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        if (root.hasKey("tier")) {
            this.tier = root.getInteger("tier");
            updateTankCapacity();
        }
        super.readCommon(root);
        if (gasItemSlot.getSlots() != 2) gasItemSlot.resize(2);
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        if (shouldDoWorkThisTick(5) && moveContainers()) {
            tankDirty = true;
            markDirty();
        }
        if (tankDirty && shouldDoWorkThisTick(20)) {
            tankDirty = false;
            return true;
        }
        return false;
    }

    /** An input port empties items into its tank; an output port fills items from its tank. */
    private boolean moveContainers() {
        if (getPortDirection() == Direction.OUTPUT) {
            GasContainers.Source source = containerSource();
            return containers.step((one, doTransfer) -> GasContainers.fillFrom(one, source, doTransfer));
        }
        GasContainers.Sink sink = containerSink();
        return containers.step((one, doTransfer) -> GasContainers.emptyInto(one, sink, doTransfer));
    }

    /** Where an input port's items empty to. */
    protected GasContainers.Sink containerSink() {
        return this::internalReceiveGas;
    }

    /** Where an output port's items fill from. */
    protected GasContainers.Source containerSource() {
        return new GasContainers.Source() {

            @Override
            public GasStack peek() {
                return tank.getGas();
            }

            @Override
            public GasStack draw(int amount, boolean doDraw) {
                return internalDrawGas(amount, doDraw);
            }
        };
    }

    public boolean canReceiveGas(ForgeDirection from) {
        return from == ForgeDirection.UNKNOWN || (canInput(from) && isRedstoneActive());
    }

    @Override
    public boolean canReceiveGas(ForgeDirection from, Gas gas) {
        return canReceiveGas(from) && tank.canReceive(gas);
    }

    @Override
    public int receiveGas(ForgeDirection forgeDirection, GasStack gasStack, boolean doTransfer) {
        if (!canReceiveGas(forgeDirection)) {
            return 0;
        }
        int res = tank.receive(gasStack, doTransfer);
        if (res > 0 && doTransfer) {
            tankDirty = true;
        }
        return res;
    }

    public boolean canDrawGas(ForgeDirection from) {
        return from == ForgeDirection.UNKNOWN || (canOutput(from) && isRedstoneActive());
    }

    @Override
    public boolean canDrawGas(ForgeDirection from, Gas gas) {
        return canDrawGas(from) && tank.canDraw(gas);
    }

    @Override
    public GasStack drawGas(ForgeDirection forgeDirection, int amount, boolean doTransfer) {
        if (!canDrawGas(forgeDirection)) {
            return null;
        }
        GasStack res = tank.draw(amount, doTransfer);
        if (res != null && res.amount > 0 && doTransfer) {
            tankDirty = true;
        }
        return res;
    }

    public GasStack internalDrawGas(int amount, boolean doTransfer) {
        GasStack res = tank.draw(amount, doTransfer);
        if (res != null && res.amount > 0 && doTransfer) {
            tankDirty = true;
        }
        return res;
    }

    public int internalReceiveGas(GasStack gasStack, boolean doTransfer) {
        int res = tank.receive(gasStack, doTransfer);
        if (res > 0 && doTransfer) {
            tankDirty = true;
        }
        return res;
    }

    @Override
    public int receiveGas(ForgeDirection from, GasStack gasStack) {
        return this.receiveGas(from, gasStack, true);
    }

    @Override
    public GasStack drawGas(ForgeDirection from, int amount) {
        return this.drawGas(from, amount, true);
    }

    @Override
    public GasTankInfo[] getTankInfo(ForgeDirection from) {
        return new GasTankInfo[] { tank.getInfo() };
    }

    // ITubeConnection - allows Mekanism cables to connect
    @Override
    public boolean canTubeConnect(ForgeDirection side) {
        return getSideIO(side) != EnumIO.NONE;
    }

    @Override
    public boolean onBlockActivated(World world, EntityPlayer player, ForgeDirection side, float hitX, float hitY,
        float hitZ) {
        openGui(player);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(PosGuiData data, ModularPanel mainPanel) {
        return new ModularScreen(Reference.MOD_ID, mainPanel);
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        ModularPanel panel = new ModularPanel("gas_port");

        EnumSyncValue<RedstoneMode, ?> redstoneSyncer = new EnumSyncValue<>(
            RedstoneMode.class,
            this::getRedstoneMode,
            this::setRedstoneMode);
        redstoneSyncer.allowC2S();
        syncManager.syncValue("redstoneSyncer", redstoneSyncer);

        IntSyncValue gasSyncer = new IntSyncValue(tank::getStored, tank::setAmount);
        syncManager.syncValue("gasSyncer", gasSyncer);
        syncManager.syncValue("maxGasSyncer", new IntSyncValue(tank::getMaxGas));

        panel.child(
            new RedstoneModeWidget(redstoneSyncer).pos(-20, 2)
                .size(18)
                .excludeAreaInRecipeViewer());

        panel.child(new TileWidget(this.getLocalizedName()));

        panel.child(
            IKey.lang(data.getPlayer().inventory.getInventoryName())
                .asWidget()
                .pos(8, 72));

        Column column = (Column) new Column().coverChildren()
            .childPadding(2)
            .alignX(0.5f)
            .topRel(0.15f);

        column.child(
            new ProgressWidget().value(new DoubleValue((double) this.tank.getStored() / this.tank.getMaxGas()))
                .texture(DMBGuiTextures.BASIC_BAR, 64)
                .size(64, 16));

        column.child(
            IKey.dynamic(() -> this.tank.getStored() + "/" + this.tank.getMaxGas())
                .asWidget());

        column.child(
            IKey.dynamic(
                () -> this.tank.getGas() != null ? this.tank.getGas()
                    .getGas()
                    .getLocalizedName() : "")
                .asWidget());

        panel.child(column);

        ContainerSlotWidgets.add(panel, syncManager, gasItemSlot, GasContainers::isContainer);

        syncManager.bindPlayerInventory(data.getPlayer());
        panel.bindPlayerInventory();

        return panel;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {}

    // ========== ISidedInventory: hoppers put into the in slot and take from the out slot ==========

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return containers.accessibleSlots();
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return containers.canInsertItem(slot, stack, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return containers.canExtractItem(slot, stack, side);
    }

    @Override
    public int getSizeInventory() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return containers.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack taken = containers.decrStackSize(slot, amount);
        if (taken != null) markDirty();
        return taken;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        containers.setStackInSlot(slot, stack);
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return getLocalizedName();
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return canInteractWith(player);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return containers.isItemValid(slot, stack);
    }
}
