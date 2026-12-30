package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.item.output.TEItemOutputPortME;
import chlorine.diymultiblock.integration.waila.MeSlotLines;
import chlorine.diymultiblock.integration.waila.MeStatusLine;
import chlorine.diymultiblock.integration.waila.MeWaitingLines;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * ME Item Output Port - outputs items directly to AE2 ME Network.
 * Requires Applied Energistics 2 to be loaded.
 * Uses JSON model with base + overlay textures via GTNHLib.
 */
public class BlockItemOutputPortME extends AbstractPortBlock<TEItemOutputPortME> {

    protected BlockItemOutputPortME() {
        super(RegistryNames.ITEM_OUTPUT_ME.name, TEItemOutputPortME.class);
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
    }

    public static BlockItemOutputPortME create() {
        return new BlockItemOutputPortME();
    }

    @Override
    public String getOverlayPrefix() {
        return "overlay_itemoutput_me";
    }

    @Override
    public void registerPortOverlays(IIconRegister reg) {
        IconRegistry.addIcon(
            "overlay_itemoutput_me",
            reg.registerIcon(Reference.PREFIX_MOD + "modularmachineryOverlay/overlay_itemoutput_me"));
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockItemOutputPortME.class;
    }

    @Override
    public void getSubBlocks(Item itemIn, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(itemIn, 1, 0));
    }

    @Override
    protected void beforeTileDestroyed(World world, int x, int y, int z, TileEntity tile) {
        // Drop what waits before the NBT is taken, or the item carries a second copy of it.
        if (tile instanceof TEItemOutputPortME me) {
            me.dropCachedItems();
        }
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase player, ItemStack stack) {
        super.onBlockPlacedBy(world, x, y, z, player, stack);
        // What was too much to drop when the port was broken comes back with it.
        if (!world.isRemote && stack.hasTagCompound()
            && world.getTileEntity(x, y, z) instanceof TEItemOutputPortME me) {
            me.readWaiting(stack.getTagCompound());
        }
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        ItemStack stack = super.getPickBlock(target, world, x, y, z, player);
        // A middle-click copy must not carry the buffered items.
        if (stack != null && stack.hasTagCompound()) {
            stack.getTagCompound()
                .removeTag("cachedItems");
        }
        return stack;
    }

    @Override
    public void getWailaInfo(List<String> tooltip, ItemStack itemStack, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaInfo(tooltip, itemStack, accessor, config);
        TileEntity te = accessor.getTileEntity();
        if (te instanceof TEItemOutputPortME) {
            NBTTagCompound server = accessor.getNBTData();
            String color = MeStatusLine.online(server) ? "§a" : "§c";
            tooltip.add(color + StatCollector.translateToLocal(MeStatusLine.langKey(server)));
            tooltip.addAll(MeWaitingLines.lines(server));
            tooltip.addAll(MeSlotLines.lines(server));
        }
    }

    public static class ItemBlockItemOutputPortME extends AbstractPortItemBlock {

        public ItemBlockItemOutputPortME(Block block) {
            super(block);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return super.getUnlocalizedName() + ".me";
        }

        @Override
        public IIcon getOverlayIcon(int tier) {
            return IconRegistry.getIcon("overlay_itemoutput_me");
        }

        @Override
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean flag) {
            list.add("§7" + StatCollector.translateToLocal("tooltip.me_output.desc"));
            list.add("§e" + StatCollector.translateToLocal("tooltip.me_output.wip"));
            list.add("§c" + StatCollector.translateToLocal("tooltip.me_output.lag_warning"));
        }
    }

    @Override
    public Type getPortType() {
        return Type.ITEM;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }
}
