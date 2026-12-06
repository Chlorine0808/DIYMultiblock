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

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.api.modular.PortColor;
import chlorine.diymultiblock.core.item.ItemDMB;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Paints ports without spending dye: right-click a block to paint it, sneak to wash it, right-click
 * the air to pick the next colour (sneak for the previous one).
 */
public class ItemPortPainter extends ItemDMB {

    private static final String COLOR = "color";
    /** What Block#recolourBlock takes to strip the colour. */
    private static final int STRIP = 16;
    private static final int DYES = 16;

    private IIcon tip;

    public ItemPortPainter() {
        super("port_painter");
        setMaxStackSize(1);
        setHasSubtypes(false);
    }

    static PortColor colorOf(ItemStack stack) {
        if (stack.stackTagCompound == null) return PortColor.WHITE;
        PortColor color = PortColor.fromName(stack.stackTagCompound.getString(COLOR));
        return color.isColored() ? color : PortColor.WHITE;
    }

    /** Moves the held colour by {@code by} places among the sixteen dyes, wrapping around. */
    static void step(ItemStack stack, int by) {
        // PortColor declares the dyes in wool order, so the position is the colour index.
        PortColor next = PortColor.fromColorIndex(Math.floorMod(colorOf(stack).ordinal() + by, DYES));
        if (stack.stackTagCompound == null) stack.setTagCompound(new NBTTagCompound());
        stack.stackTagCompound.setString(COLOR, next.name());
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        // The client must answer false: PlayerControllerMP sends the click to the server only after
        // onItemUseFirst returns false, and the server is where the block is painted.
        if (world.isRemote) return false;
        Block block = world.getBlock(x, y, z);
        int colour = player.isSneaking() ? STRIP : colorOf(stack).ordinal();
        block.recolourBlock(world, x, y, z, ForgeDirection.getOrientation(side), colour);
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            step(stack, player.isSneaking() ? -1 : 1);
            player.addChatComponentMessage(
                new ChatComponentTranslation(
                    "chat.diymultiblock.port_painter_color",
                    LangHelpers.localize(colorOf(stack).getUnlocalizedName())));
        }
        return stack;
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
