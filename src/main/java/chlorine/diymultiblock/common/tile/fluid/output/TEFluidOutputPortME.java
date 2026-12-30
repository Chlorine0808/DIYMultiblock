package chlorine.diymultiblock.common.tile.fluid.output;

import java.util.EnumSet;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import appeng.api.networking.GridFlags;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.MachineSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.util.AECableType;
import appeng.api.util.DimensionalCoord;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.IGridProxyable;
import appeng.util.Platform;
import appeng.util.item.AEFluidStack;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.common.tile.fluid.AbstractFluidPortTE;
import chlorine.diymultiblock.common.tile.me.MeOutbox;
import chlorine.diymultiblock.integration.waila.IWailaNBTProvider;
import chlorine.diymultiblock.integration.waila.MeStatusLine;
import chlorine.diymultiblock.integration.waila.MeWaitingLines;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

/**
 * ME Fluid Output Port - outputs fluids directly to AE2 ME Network.
 * Extends AbstractFluidPortTE directly (not part of tier system).
 * Implements IGridProxyable for AE2 integration.
 * A linked port takes a payout of any size into its outbox, which goes to the network; see {@link MeOutbox}. The tank
 * is for the time without a link, and for whatever calls {@link #fill}.
 */
public class TEFluidOutputPortME extends AbstractFluidPortTE
    implements IGridProxyable, IActionHost, IWailaNBTProvider, IBulkOutputPort.Fluids {

    private static final int TANK_CAPACITY = 16000; // 16 buckets

    /** The key the port's item name uses; the tile entity's inherited name key has no entry for an ME port. */
    private static final String NAME_KEY = "tile." + Reference.unlocalizedName(RegistryNames.FLUID_OUTPUT_ME.name)
        + ".me.name";

    private AENetworkProxy gridProxy;
    private BaseActionSource requestSource;
    private boolean proxyReady = false;

    private final MeOutbox<FluidStack> outbox = new MeOutbox<>(new MeOutbox.Port<FluidStack>() {

        @Override
        public boolean isLinked() {
            return isActive();
        }

        @Override
        public long now() {
            return worldTick();
        }

        @Override
        public boolean sameKind(FluidStack a, FluidStack b) {
            return a.isFluidEqual(b);
        }

        @Override
        public long send(FluidStack kind, long amount) {
            return sendToNetwork(kind, amount);
        }

        @Override
        public void emptyOwnSpace() {
            FluidStack held = tank.getFluid();
            if (held == null || held.amount <= 0) return;
            outbox.add(held.copy(), held.amount);
            tank.setFluid(null);
        }

        @Override
        public void changed() {
            markDirty();
        }
    });

    public TEFluidOutputPortME() {
        super(TANK_CAPACITY);
    }

    @Override
    public int getTier() {
        return 0; // No tier for ME version
    }

    @Override
    public void setTier(int tier) {
        // ME version does not use tier system - ignore
    }

    @Override
    public EnumIO getIOLimit() {
        return EnumIO.OUTPUT;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    @Override
    protected boolean usesContainerSlots() {
        return false;
    }

    // ========== IGridProxyable Implementation ==========

    @Override
    public AENetworkProxy getProxy() {
        if (gridProxy == null && worldObj != null) {
            gridProxy = new AENetworkProxy(this, "proxy", getVisualItemStack(), true);
            gridProxy.setFlags(GridFlags.REQUIRE_CHANNEL);
            gridProxy.setValidSides(EnumSet.complementOf(EnumSet.of(ForgeDirection.UNKNOWN)));
        }
        return gridProxy;
    }

    @Override
    public DimensionalCoord getLocation() {
        return new DimensionalCoord(this);
    }

    @Override
    public void gridChanged() {
        // Called when the grid changes - no special handling needed
    }

    @Override
    public AECableType getCableConnectionType(ForgeDirection dir) {
        return AECableType.SMART;
    }

    @Override
    public void securityBreak() {
        // Security violation - drop the block
        worldObj.func_147480_a(xCoord, yCoord, zCoord, true); // destroyBlock
    }

    @Override
    public IGridNode getGridNode(ForgeDirection dir) {
        AENetworkProxy proxy = getProxy();
        return proxy != null ? proxy.getNode() : null;
    }

    // ========== IActionHost Implementation ==========

    @Override
    public IGridNode getActionableNode() {
        AENetworkProxy proxy = getProxy();
        return proxy != null ? proxy.getNode() : null;
    }

    // ========== Fluid Handling ==========

    /**
     * Returns an ItemStack for visual representation in AE2 interfaces.
     */
    protected ItemStack getVisualItemStack() {
        if (getBlockType() != null) {
            return new ItemStack(getBlockType(), 1, getBlockMetadata());
        }
        return new ItemStack(Blocks.stone);
    }

    protected BaseActionSource getRequest() {
        if (requestSource == null) {
            requestSource = new MachineSource(this);
        }
        return requestSource;
    }

    protected long worldTick() {
        return worldObj == null ? 0 : worldObj.getTotalWorldTime();
    }

    @Override
    public Room askRoom() {
        return outbox.askRoom();
    }

    @Override
    public Room lastRoom() {
        return outbox.lastRoom();
    }

    @Override
    public void takeFluid(FluidStack kind, long amount) {
        outbox.add(kind.copy(), amount);
    }

    // ========== ME Network Transfer ==========

    /** @return how much the network did not take */
    protected long sendToNetwork(FluidStack kind, long amount) {
        AENetworkProxy proxy = getProxy();
        try {
            IMEMonitor<IAEFluidStack> storage = proxy.getStorage()
                .getFluidInventory();
            IAEFluidStack stack = AEFluidStack.create(kind);
            stack.setStackSize(amount);
            IAEFluidStack rest = Platform.poweredInsert(proxy.getEnergy(), storage, stack, getRequest());
            return rest == null ? 0 : rest.getStackSize();
        } catch (final GridAccessException e) {
            Logger.debug("ME Fluid Output Port: Grid access exception during send");
            return amount;
        }
    }

    @Override
    public boolean isActive() {
        // The grid lives on the server; WAILA gets the state from getData.
        if (worldObj != null && worldObj.isRemote) return false;
        AENetworkProxy proxy = getProxy();
        return proxy != null && proxy.isActive();
    }

    public boolean isPowered() {
        if (worldObj != null && worldObj.isRemote) return false;
        AENetworkProxy proxy = getProxy();
        return proxy != null && proxy.isPowered();
    }

    // ========== Tick Processing ==========

    @Override
    public void doUpdate() {
        super.doUpdate();

        if (worldObj.isRemote) return;

        // Initialize proxy on first tick
        if (!proxyReady && getProxy() != null) {
            getProxy().onReady();
            proxyReady = true;
            Logger.info("ME Fluid Output Port: Proxy initialized");
        }
    }

    @Override
    public boolean processTasks(boolean redstoneChecksPassed) {
        // Only process every 10 ticks to reduce overhead
        if (!shouldDoWorkThisTick(10)) {
            return false;
        }

        transferToMe();

        return false;
    }

    void transferToMe() {
        outbox.transfer();
    }

    /** On being mined: hand what the network takes to it, and empty the tank and outbox of the rest. */
    public void discardContents() {
        if (worldObj == null || worldObj.isRemote) return;
        transferToMe();
        tank.setFluid(null);
        outbox.clear();
    }

    /** WAILA reads the link state and what waits from the server, where the grid is. */
    @Override
    public void getData(NBTTagCompound tag) {
        MeStatusLine.write(tag, isActive(), isPowered());
        if (outbox.isStuck()) MeWaitingLines.writeFluids(tag, outbox);
    }

    @Override
    public String getLocalizedName() {
        return LangHelpers.localize(NAME_KEY);
    }

    // ========== NBT Handling ==========

    @Override
    public void writeCommon(NBTTagCompound root) {
        super.writeCommon(root);

        if (!outbox.isEmpty()) {
            NBTTagList fluids = new NBTTagList();
            outbox.forEach((kind, amount) -> {
                NBTTagCompound tag = new NBTTagCompound();
                kind.writeToNBT(tag);
                tag.setLong("count", amount);
                fluids.appendTag(tag);
            });
            root.setTag("cachedFluids", fluids);
        }

        // Save proxy state
        if (gridProxy != null) {
            gridProxy.writeToNBT(root);
        }
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        super.readCommon(root);

        outbox.clear();
        NBTTagList fluids = root.getTagList("cachedFluids", 10);
        for (int i = 0; i < fluids.tagCount(); i++) {
            NBTTagCompound tag = fluids.getCompoundTagAt(i);
            outbox.load(FluidStack.loadFluidStackFromNBT(tag), tag.getLong("count"));
        }

        // Load proxy state
        if (getProxy() != null) {
            getProxy().readFromNBT(root);
        }
    }

    // ========== Lifecycle ==========

    @Override
    public void validate() {
        super.validate();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (gridProxy != null) {
            gridProxy.invalidate();
        }
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (gridProxy != null) {
            gridProxy.onChunkUnload();
        }
    }

    @Override
    public EnumIO getSideIO(ForgeDirection side) {
        return EnumIO.OUTPUT;
    }

    @Override
    public void setSideIO(ForgeDirection side, EnumIO state) {
        // Disable IO configuration for ME ports
    }

    @Override
    public void toggleSide(ForgeDirection side) {
        // Disable IO configuration for ME ports
    }

    @Override
    public IIcon getTexture(ForgeDirection side, int renderPass) {
        if (renderPass == 0) {
            return ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(getTier());
        }
        if (renderPass == 1) {
            return IconRegistry.getIcon("overlay_fluidoutput_me");
        }
        return ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(getTier());
    }
}
