package chlorine.diymultiblock.common.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.drawable.Rectangle;
import com.cleanroommc.modularui.factory.GuiFactories;
import com.cleanroommc.modularui.factory.PlayerInventoryGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.IntSyncValue;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.cleanroommc.modularui.widgets.ButtonWidget;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.common.integration.AE2Painting;
import chlorine.diymultiblock.common.network.PacketActionBar;
import chlorine.diymultiblock.common.network.PacketHandler;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Mods;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Paints ports with stored dye: right-click a block to paint it, sneak to wash it. Right-click the air to pick a colour
 * (or washing) from a grid. Dye comes from dye items in the inventory or from dye fluid.
 */
public class ItemPortPainter extends ItemDMB implements IGuiHolder<PlayerInventoryGuiData>, IFluidContainerItem {

    private static final String COLOR = "color";
    private static final int DYES = 16;
    private static final int GRID_COLUMNS = 4;
    private static final String IC2_CABLE = "IC2:blockCable";

    private IIcon tip;

    public ItemPortPainter() {
        super("port_painter");
        setMaxStackSize(1);
        setHasSubtypes(false);
    }

    /** The held colour; {@link PortColor#NONE} means the painter washes. A new painter, or none, holds white. */
    static PortColor colorOf(ItemStack stack) {
        if (stack == null || stack.stackTagCompound == null || !stack.stackTagCompound.hasKey(COLOR))
            return PortColor.WHITE;
        return PortColor.fromName(stack.stackTagCompound.getString(COLOR));
    }

    static void select(ItemStack stack, PortColor color) {
        if (stack == null) return;
        if (stack.stackTagCompound == null) stack.setTagCompound(new NBTTagCompound());
        stack.stackTagCompound.setString(COLOR, color.name());
    }

    /** The colour index a click hands to Block#recolourBlock; NONE's index strips the colour. */
    static int paintIndex(ItemStack stack, boolean sneaking) {
        return sneaking ? PortColor.NONE.toColorIndex() : colorOf(stack).toColorIndex();
    }

    /**
     * As {@link #paintIndex(ItemStack, boolean)}, for the block with this registry name. An IC2 cable keeps 15 minus
     * the index, and 0 is its plain cable, so it is washed with black.
     */
    static int paintIndex(ItemStack stack, boolean sneaking, String blockId) {
        int index = paintIndex(stack, sneaking);
        if (index == PortColor.NONE.toColorIndex() && IC2_CABLE.equals(blockId)) return PortColor.BLACK.toColorIndex();
        return index;
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        // The client must answer false: PlayerControllerMP sends the click to the server only after
        // onItemUseFirst returns false, and the server is where the block is painted.
        if (world.isRemote) return false;
        ForgeDirection face = ForgeDirection.getOrientation(side);
        Block block = world.getBlock(x, y, z);
        int colour = paintIndex(stack, player.isSneaking(), Block.blockRegistry.getNameForObject(block));
        PortColor paid = player.capabilities.isCreativeMode || player.isSneaking() ? PortColor.NONE : colorOf(stack);
        if (paid.isColored() && !PainterDye.ready(stack, paid, () -> pullDyeItem(player, paid))) {
            if (player instanceof EntityPlayerMP) PacketHandler.sendTo(
                new PacketActionBar(
                    new ChatComponentTranslation(
                        "chat.diymultiblock.port_painter_no_dye",
                        new ChatComponentTranslation(paid.getUnlocalizedName()))),
                (EntityPlayerMP) player);
            sendInventory(player);
            return true;
        }
        if (paint(world, x, y, z, face, block, colour, player) && paid.isColored()) PainterDye.spend(stack, paid);
        sendInventory(player);
        return true;
    }

    /**
     * Sends the dye item taken and the painter's stored dye now. After a block click the server checks the inventory
     * with isChangingQuantityOnly set, which drops the slot updates, so the client kept showing the old counts.
     */
    private static void sendInventory(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) player.inventoryContainer.detectAndSendChanges();
    }

    /** Paints the block; answers whether anything changed. */
    private static boolean paint(World world, int x, int y, int z, ForgeDirection face, Block block, int colour,
        EntityPlayer player) {
        // AE2's Color Applicator also asks the tile first and the block second.
        if (Mods.AppliedEnergistics2.isLoaded()
            && AE2Painting.recolour(world.getTileEntity(x, y, z), face, colour, player)) {
            return true;
        }
        DyedBlockPaint.Result dyed = DyedBlockPaint
            .repaint(Block.blockRegistry.getNameForObject(block), world.getBlockMetadata(x, y, z), colour);
        if (dyed != null) {
            Block target = Block.getBlockFromName(dyed.blockId);
            return target != null && world.setBlock(x, y, z, target, dyed.meta, 3);
        }
        return block.recolourBlock(world, x, y, z, face, colour);
    }

    /** Takes one dye item of this colour from the player's inventory. */
    private static boolean pullDyeItem(EntityPlayer player, PortColor color) {
        ItemStack[] inventory = player.inventory.mainInventory;
        for (int i = 0; i < inventory.length; i++) {
            if (PortColor.fromDye(inventory[i]) != color) continue;
            player.inventory.decrStackSize(i, 1);
            return true;
        }
        return false;
    }

    /**
     * Ends a block click on the client. Without this a block whose activation answers false (a redstone port, an IC2
     * cable) lets the click fall through to {@link #onItemRightClick}, and the colour grid opens on top of the paint.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return true;
    }

    /** The dye of the picked colour; washing holds none. */
    @Override
    public FluidStack getFluid(ItemStack container) {
        PortColor color = colorOf(container);
        int amount = PainterDye.amount(container, color);
        if (amount <= 0) return null;
        return FluidRegistry.getFluidStack(PainterDye.fluidName(color), amount);
    }

    @Override
    public int getCapacity(ItemStack container) {
        return PainterDye.capacity();
    }

    /** Takes dye fluid of any colour into that colour's store. */
    @Override
    public int fill(ItemStack container, FluidStack resource, boolean doFill) {
        if (resource == null || resource.getFluid() == null) return 0;
        PortColor color = PainterDye.colourOfFluid(
            resource.getFluid()
                .getName());
        return color == null ? 0 : PainterDye.fill(container, color, resource.amount, doFill);
    }

    @Override
    public FluidStack drain(ItemStack container, int maxDrain, boolean doDrain) {
        PortColor color = colorOf(container);
        String name = PainterDye.fluidName(color);
        if (name == null || !FluidRegistry.isFluidRegistered(name)) return null;
        int drained = PainterDye.drain(container, color, maxDrain, doDrain);
        return drained <= 0 ? null : FluidRegistry.getFluidStack(name, drained);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            GuiFactories.playerInventory()
                .openFromMainHand(player);
        }
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(PlayerInventoryGuiData data, ModularPanel mainPanel) {
        return new ModularScreen(Reference.MOD_ID, mainPanel);
    }

    /**
     * The painter in the slot the grid was opened from, or null once it is gone or another item took its place. The
     * container syncs its values once more before {@link UISettings#canInteractWith} closes it, so every use checks.
     */
    private static ItemStack held(PlayerInventoryGuiData data) {
        ItemStack stack = data.getUsedItemStack();
        return stack != null && stack.getItem() instanceof ItemPortPainter ? stack : null;
    }

    /** Sixteen dyes in a 4 x 4 grid and washing below; a click picks and closes. */
    @Override
    public ModularPanel buildUI(PlayerInventoryGuiData data, PanelSyncManager syncManager, UISettings settings) {
        settings.canInteractWith(player -> player == data.getPlayer() && held(data) != null);
        IntSyncValue picked = new IntSyncValue(() -> colorOf(held(data)).ordinal(), index -> {
            // C2S value: a forged client can send any int.
            if (index >= 0 && index < PortColor.values().length) {
                select(held(data), PortColor.values()[index]);
            }
        });
        picked.allowC2S();
        syncManager.syncValue("picked", picked);

        int cell = 20;
        ModularPanel panel = new ModularPanel("port_painter").size(GRID_COLUMNS * cell + 14, 5 * cell + 24);
        panel.child(
            IKey.lang("item.diymultiblock.port_painter.name")
                .asWidget()
                .pos(7, 6));
        for (PortColor color : PortColor.values()) {
            int i = color.ordinal();
            int x = 7 + (color.isColored() ? i % GRID_COLUMNS : 0) * cell;
            int y = 18 + (color.isColored() ? i / GRID_COLUMNS : DYES / GRID_COLUMNS) * cell;
            int argb = 0xFF000000 | color.getRgb();
            ButtonWidget<?> button = new ButtonWidget<>().size(color.isColored() ? 18 : GRID_COLUMNS * cell - 2, 18)
                .pos(x, y)
                .overlay(
                    color.isColored() ? new Rectangle().color(argb, argb, argb, argb)
                        : IKey.lang("gui.diymultiblock.port_painter_wash"))
                .tooltipDynamic(t -> {
                    t.addLine(IKey.lang(color.getUnlocalizedName()));
                    ItemStack painter = held(data);
                    if (color.isColored() && painter != null) {
                        t.addLine(
                            IKey.lang(
                                "tooltip.diymultiblock.port_painter_dye",
                                PainterDye.amount(painter, color),
                                PainterDye.capacity()));
                    }
                })
                .onMousePressed(mouse -> {
                    picked.setValue(i);
                    panel.closeIfOpen();
                    return true;
                });
            panel.child(button);
        }
        return panel;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean advanced) {
        list.add(
            LangHelpers.localize(
                "tooltip.diymultiblock.port_color",
                LangHelpers.localize(colorOf(stack).getUnlocalizedName())));
        if (colorOf(stack).isColored()) {
            list.add(
                LangHelpers.localize(
                    "tooltip.diymultiblock.port_painter_dye",
                    PainterDye.amount(stack, colorOf(stack)),
                    PainterDye.capacity()));
        }
        list.add(LangHelpers.localize("tooltip.diymultiblock.port_painter_usage"));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon(Reference.PREFIX_MOD + "modular/port_painter");
        tip = register.registerIcon(Reference.PREFIX_MOD + "modular/port_painter_tip");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 1 ? tip : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return pass == 1 ? colorOf(stack).tintOr(0xFFFFFF) : 0xFFFFFF;
    }
}
