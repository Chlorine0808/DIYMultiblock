package chlorine.diymultiblock.common.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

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
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Mods;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Paints ports without spending dye: right-click a block to paint it, sneak to wash it. Right-click the air to pick a
 * colour (or washing) from a grid; sneak to step to the next colour instead.
 */
public class ItemPortPainter extends ItemDMB implements IGuiHolder<PlayerInventoryGuiData> {

    private static final String COLOR = "color";
    private static final int DYES = 16;
    private static final int GRID_COLUMNS = 4;

    private IIcon tip;

    public ItemPortPainter() {
        super("port_painter");
        setMaxStackSize(1);
        setHasSubtypes(false);
    }

    /** The held colour; {@link PortColor#NONE} means the painter washes. A new painter holds white. */
    static PortColor colorOf(ItemStack stack) {
        if (stack.stackTagCompound == null || !stack.stackTagCompound.hasKey(COLOR)) return PortColor.WHITE;
        return PortColor.fromName(stack.stackTagCompound.getString(COLOR));
    }

    static void select(ItemStack stack, PortColor color) {
        if (stack.stackTagCompound == null) stack.setTagCompound(new NBTTagCompound());
        stack.stackTagCompound.setString(COLOR, color.name());
    }

    /**
     * Moves the held colour by {@code by} places among the sixteen dyes, wrapping around; washing sits before white.
     */
    static void step(ItemStack stack, int by) {
        PortColor held = colorOf(stack);
        // PortColor declares the dyes in wool order, so the position is the colour index.
        int from = held.isColored() ? held.ordinal() : by > 0 ? -1 : DYES;
        select(stack, PortColor.fromColorIndex(Math.floorMod(from + by, DYES)));
    }

    /** The colour index a click hands to Block#recolourBlock; NONE's index strips the colour. */
    static int paintIndex(ItemStack stack, boolean sneaking) {
        return sneaking ? PortColor.NONE.toColorIndex() : colorOf(stack).toColorIndex();
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        // The client must answer false: PlayerControllerMP sends the click to the server only after
        // onItemUseFirst returns false, and the server is where the block is painted.
        if (world.isRemote) return false;
        ForgeDirection face = ForgeDirection.getOrientation(side);
        int colour = paintIndex(stack, player.isSneaking());
        // AE2's Color Applicator also asks the tile first and the block second.
        if (Mods.AppliedEnergistics2.isLoaded()
            && AE2Painting.recolour(world.getTileEntity(x, y, z), face, colour, player)) {
            return true;
        }
        Block block = world.getBlock(x, y, z);
        block.recolourBlock(world, x, y, z, face, colour);
        return true;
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

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        if (!player.isSneaking()) {
            GuiFactories.playerInventory()
                .openFromMainHand(player);
            return stack;
        }
        step(stack, 1);
        player.addChatComponentMessage(
            new ChatComponentTranslation(
                "chat.diymultiblock.port_painter_color",
                LangHelpers.localize(colorOf(stack).getUnlocalizedName())));
        return stack;
    }

    @Override
    public ModularScreen createScreen(PlayerInventoryGuiData data, ModularPanel mainPanel) {
        return new ModularScreen(Reference.MOD_ID, mainPanel);
    }

    /** Sixteen dyes in a 4 x 4 grid and washing below; a click picks and closes. */
    @Override
    public ModularPanel buildUI(PlayerInventoryGuiData data, PanelSyncManager syncManager, UISettings settings) {
        IntSyncValue picked = new IntSyncValue(
            () -> colorOf(data.getUsedItemStack()).ordinal(),
            index -> select(data.getUsedItemStack(), PortColor.values()[index]));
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
                .tooltipStatic(t -> t.addLine(IKey.lang(color.getUnlocalizedName())))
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
