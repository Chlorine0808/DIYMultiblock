package chlorine.diymultiblock.common.tile.fluid;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.EnumSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.slot.FluidSlot;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.enums.RedstoneMode;
import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.api.modular.IVisitablePort;
import chlorine.diymultiblock.api.recipe.visitor.IRecipeVisitor;
import chlorine.diymultiblock.client.gui.handler.ItemStackHandlerBase;
import chlorine.diymultiblock.client.gui.widget.RedstoneModeWidget;
import chlorine.diymultiblock.client.gui.widget.TileWidget;
import chlorine.diymultiblock.common.tile.container.ContainerClickFluidSlot;
import chlorine.diymultiblock.common.tile.container.ContainerSlotWidgets;
import chlorine.diymultiblock.common.tile.container.ContainerSlots;
import chlorine.diymultiblock.common.tile.container.FluidContainers;
import chlorine.diymultiblock.common.tile.container.TankClick;
import chlorine.diymultiblock.core.fluid.SmartTank;
import chlorine.diymultiblock.core.persist.nbt.NBTPersist;
import chlorine.diymultiblock.core.tileentity.AbstractTE;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public abstract class AbstractFluidPortTE extends AbstractTE
    implements IVisitablePort, IFluidHandler, IGuiHolder<PosGuiData>, ISidedInventory {

    @NBTPersist
    protected final EnumIO[] sides = new EnumIO[6];

    @NBTPersist
    protected SmartTank tank;
    protected boolean tankDirty = false;

    /** The fluid containers (buckets, cells) going in and coming out. */
    @NBTPersist("container_slots")
    protected ItemStackHandlerBase containerItems = new ItemStackHandlerBase(2);

    protected final ContainerSlots containers = new ContainerSlots(
        FluidContainers::isContainer,
        new ContainerSlots.Storage() {

            @Override
            public ItemStack get(int slot) {
                return containerItems.getStackInSlot(slot);
            }

            @Override
            public void set(int slot, ItemStack stack) {
                containerItems.setStackInSlot(slot, stack);
            }
        });

    public AbstractFluidPortTE(int fluidCapacity) {
        tank = new SmartTank(fluidCapacity) {

            @Override
            protected void onContentsChanged() {
                super.onContentsChanged();
                markDirty();
            }
        };
        Arrays.fill(sides, EnumIO.NONE);
        // Default IO is NONE, handled by Block.onBlockPlacedBy
    }

    public abstract int getTier();

    public abstract void setTier(int tier);

    public abstract EnumIO getIOLimit();

    @Override
    public Type getPortType() {
        return IPortType.Type.FLUID;
    }

    @Override
    public abstract Direction getPortDirection();

    @Override
    public String getLocalizedName() {
        return LangHelpers.localize(getUnlocalizedName() + ".tier_" + getTier() + ".name");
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
        sides[side.ordinal()] = state;
        forceRenderUpdate();
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        super.readCommon(root);
        if (containerItems.getSlots() != 2) containerItems.resize(2);
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public boolean processTasks(boolean redstoneCheckPassed) {
        if (usesContainerSlots() && shouldDoWorkThisTick(5) && moveContainers()) {
            tankDirty = true;
        }
        if (tankDirty && shouldDoWorkThisTick(20)) {
            tankDirty = false;
            return true;
        }
        return false;
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (!canFill(from)) {
            return 0;
        }
        int res = tank.fill(resource, doFill);
        if (res > 0 && doFill) {
            tankDirty = true;
        }
        return res;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (!canDrain(from)) {
            return null;
        }
        FluidStack res = tank.drain(resource, doDrain);
        if (res != null && res.amount > 0 && doDrain) {
            tankDirty = true;
        }
        return res;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        if (!canDrain(from)) {
            return null;
        }
        FluidStack res = tank.drain(maxDrain, doDrain);
        if (res != null && res.amount > 0 && doDrain) {
            tankDirty = true;
        }
        return res;
    }

    /** Whether this port shows and works the container slots; the ME port hands its fluid to the network. */
    protected boolean usesContainerSlots() {
        return true;
    }

    /** An input port empties containers into its tanks; an output port fills containers from them. */
    private boolean moveContainers() {
        if (getPortDirection() == Direction.OUTPUT) {
            FluidContainers.Source source = containerSource();
            return containers.step((one, doTransfer) -> FluidContainers.fillFrom(one, source, doTransfer));
        }
        FluidContainers.Sink sink = containerSink();
        return containers.step((one, doTransfer) -> FluidContainers.emptyInto(one, sink, doTransfer));
    }

    /** Where an input port's containers empty to. */
    /** One container clicked on the tank of the GUI; null when nothing moved. */
    public TankClick.Result clickTank(ItemStack held) {
        return TankClick.apply(held, tank);
    }

    protected FluidContainers.Sink containerSink() {
        return this::internalFill;
    }

    /** Where an output port's containers fill from. */
    protected FluidContainers.Source containerSource() {
        return new FluidContainers.Source() {

            @Override
            public FluidStack peek() {
                return tank.getFluid();
            }

            @Override
            public FluidStack drain(FluidStack resource, boolean doDrain) {
                return internalDrain(resource, doDrain);
            }
        };
    }

    public boolean canFill(ForgeDirection from) {
        return from == ForgeDirection.UNKNOWN || (canInput(from) && isRedstoneActive());
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return canFill(from) && fluid != null
            && (tank.getFluidAmount() > 0 && tank.getFluid()
                .getFluidID() == fluid.getID() || tank.getFluidAmount() == 0);
    }

    public boolean canDrain(ForgeDirection from) {
        return from == ForgeDirection.UNKNOWN || (canOutput(from) && isRedstoneActive());
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return canDrain(from) && tank.canDrainFluidType(fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    // ========== Internal Access for Machine Controller ==========

    public FluidStack internalDrain(FluidStack resource, boolean doDrain) {
        FluidStack res = tank.drain(resource, doDrain);
        if (res != null && res.amount > 0 && doDrain) {
            tankDirty = true;
        }
        return res;
    }

    public FluidStack internalDrain(int maxDrain, boolean doDrain) {
        FluidStack res = tank.drain(maxDrain, doDrain);
        if (res != null && res.amount > 0 && doDrain) {
            tankDirty = true;
        }
        return res;
    }

    public int internalFill(FluidStack resource, boolean doFill) {
        int res = tank.fill(resource, doFill);
        if (res > 0 && doFill) {
            tankDirty = true;
        }
        return res;
    }

    public FluidStack getStoredFluid() {
        return tank.getFluid();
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
        ModularPanel panel = new ModularPanel("fluid_port");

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

        panel.child(
            new FluidSlot().alignX(0.5f)
                .topRel(0.15f)
                .syncHandler(new ContainerClickFluidSlot(this.tank)));

        if (usesContainerSlots()) {
            ContainerSlotWidgets.add(panel, syncManager, containerItems, FluidContainers::isContainer);
        }

        return panel;
    }

    @Override
    public void accept(IRecipeVisitor visitor) {}

    // ========== ISidedInventory: hoppers put into the in slot and take from the out slot ==========

    private static final int[] NO_SLOTS = {};

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return usesContainerSlots() ? containers.accessibleSlots() : NO_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return usesContainerSlots() && containers.canInsertItem(slot, stack, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return usesContainerSlots() && containers.canExtractItem(slot, stack, side);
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
        return usesContainerSlots() && containers.isItemValid(slot, stack);
    }
}
