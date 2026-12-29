package chlorine.diymultiblock.common.tile.item.output;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import appeng.api.networking.GridFlags;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.MachineSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.util.AECableType;
import appeng.api.util.DimensionalCoord;
import appeng.me.GridAccessException;
import appeng.me.helpers.AENetworkProxy;
import appeng.me.helpers.IGridProxyable;
import appeng.util.Platform;
import appeng.util.item.AEItemStack;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.api.enums.EnumIO;
import chlorine.diymultiblock.api.modular.port.IBulkOutputPort;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.block.AbstractPortBlock;
import chlorine.diymultiblock.common.tile.me.MeOutbox;
import chlorine.diymultiblock.integration.waila.IWailaNBTProvider;
import chlorine.diymultiblock.integration.waila.MeSlotLines;
import chlorine.diymultiblock.integration.waila.MeStatusLine;
import chlorine.diymultiblock.integration.waila.MeWaitingLines;
import chlorine.diymultiblock.util.InventoryHelpers;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

/**
 * ME Output Port - outputs items directly to AE2 ME Network.
 * Extends TEItemOutputPort and implements IGridProxyable for AE2 integration.
 * A linked port takes a payout of any size into its outbox, which goes to the network; see {@link MeOutbox}. The slots
 * are for the time without a link.
 */
public class TEItemOutputPortME extends TEItemOutputPort
    implements IGridProxyable, IActionHost, IWailaNBTProvider, IBulkOutputPort.Items {

    private static final int BUFFER_SLOTS = 63;

    /** The most stacks a broken port drops; the outbox can hold enough to freeze the server. */
    static final int MAX_DROPPED_STACKS = 512;

    private static final String WAITING_KEY = "cachedItems";

    /** The key the port's item name uses; the tile entity's inherited name key has no entry for an ME port. */
    private static final String NAME_KEY = "tile." + Reference.unlocalizedName(RegistryNames.ITEM_OUTPUT_ME.name)
        + ".me.name";

    private AENetworkProxy gridProxy;
    private BaseActionSource requestSource;
    /** Set once a break has handed the contents over, since a break asks twice. */
    private boolean contentsDropped = false;

    private boolean proxyReady = false;

    private final MeOutbox<ItemStack> outbox = new MeOutbox<>(new MeOutbox.Port<ItemStack>() {

        @Override
        public boolean isLinked() {
            return isActive();
        }

        @Override
        public long now() {
            return worldTick();
        }

        @Override
        public boolean sameKind(ItemStack a, ItemStack b) {
            return a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
        }

        @Override
        public long send(ItemStack kind, long amount) {
            return sendToNetwork(kind, amount);
        }

        @Override
        public void emptyOwnSpace() {
            for (int i = 0; i < getSizeInventory(); i++) {
                ItemStack stack = getStackInSlot(i);
                if (stack == null || stack.stackSize <= 0) continue;
                outbox.add(oneOf(stack), stack.stackSize);
                setInventorySlotContents(i, null);
            }
        }

        @Override
        public void changed() {
            markDirty();
        }
    });

    public TEItemOutputPortME() {
        super(BUFFER_SLOTS); // Has physical buffer slots for receiving items
    }

    @Override
    public int getTier() {
        return 0; // No tier for ME version
    }

    // ========== IGridProxyable Implementation ==========

    @Override
    public AENetworkProxy getProxy() {
        if (gridProxy == null && worldObj != null) {
            gridProxy = new AENetworkProxy(this, "proxy", getVisualItemStack(), true);
            gridProxy.setFlags(GridFlags.REQUIRE_CHANNEL);
            // Use complementOf to exclude UNKNOWN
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

    // ========== Item Handling ==========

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

    private static ItemStack oneOf(ItemStack stack) {
        ItemStack one = stack.copy();
        one.stackSize = 1;
        return one;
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
    public void takeItems(ItemStack kind, long amount) {
        outbox.add(oneOf(kind), amount);
    }

    // ========== ME Network Transfer ==========

    /** @return how much the network did not take */
    protected long sendToNetwork(ItemStack kind, long amount) {
        AENetworkProxy proxy = getProxy();
        try {
            IMEMonitor<IAEItemStack> storage = proxy.getStorage()
                .getItemInventory();
            IAEItemStack stack = AEItemStack.create(kind);
            stack.setStackSize(amount);
            IAEItemStack rest = Platform.poweredInsert(proxy.getEnergy(), storage, stack, getRequest());
            return rest == null ? 0 : rest.getStackSize();
        } catch (final GridAccessException e) {
            Logger.debug("ME Output Port: Grid access exception during send");
            return amount;
        }
    }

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
            Logger.info("ME Output Port: Proxy initialized");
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

    /**
     * WAILA reads the link state, the slots and what waits from the server: the grid is there, and the client slots are
     * not synced.
     */
    @Override
    public void getData(NBTTagCompound tag) {
        MeStatusLine.write(tag, isActive(), isPowered());
        MeSlotLines.write(tag, this);
        if (outbox.isStuck()) MeWaitingLines.writeItems(tag, outbox);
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
            NBTTagList items = new NBTTagList();
            outbox.forEach((kind, amount) -> {
                NBTTagCompound tag = new NBTTagCompound();
                kind.writeToNBT(tag);
                tag.setLong("count", amount);
                items.appendTag(tag);
            });
            root.setTag(WAITING_KEY, items);
        }

        // Save proxy state
        if (gridProxy != null) {
            gridProxy.writeToNBT(root);
        }
    }

    @Override
    public void readCommon(NBTTagCompound root) {
        super.readCommon(root);

        readWaiting(root);

        // Load proxy state
        if (getProxy() != null) {
            getProxy().readFromNBT(root);
        }
    }

    /** Fills the outbox from a saved port, or from the item of a broken one. */
    public void readWaiting(NBTTagCompound root) {
        outbox.clear();
        NBTTagList items = root.getTagList(WAITING_KEY, 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound tag = items.getCompoundTagAt(i);
            outbox.load(ItemStack.loadItemStackFromNBT(tag), tag.getLong("count"));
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

    /**
     * On being broken: hand what the network takes to it and drop the rest. What is past
     * {@link #MAX_DROPPED_STACKS} stays in the outbox, and so in the NBT of the port's item.
     */
    public void dropCachedItems() {
        if (worldObj == null || worldObj.isRemote || contentsDropped) return;
        contentsDropped = true;
        outbox.sendWaiting();
        for (ItemStack stack : takeForDrop(MAX_DROPPED_STACKS)) {
            InventoryHelpers.dropItems(worldObj, stack, getPos());
        }
    }

    List<ItemStack> takeForDrop(int maxStacks) {
        List<ItemStack> stacks = new ArrayList<>();
        while (stacks.size() < maxStacks && !outbox.isEmpty()) {
            outbox.takeFirst(kind -> Math.max(1, kind.getMaxStackSize()), (kind, amount) -> {
                ItemStack stack = kind.copy();
                stack.stackSize = (int) amount;
                stacks.add(stack);
            });
        }
        return stacks;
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
            return IconRegistry.getIcon("overlay_itemoutput_me");
        }
        return ((AbstractPortBlock<?>) getBlockType()).getBaseIcon(getTier());
    }
}
