package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.fluid.output.TEFluidOutputPortME;
import chlorine.diymultiblock.integration.waila.MeStatusLine;
import chlorine.diymultiblock.integration.waila.MeWaitingLines;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * ME Fluid Output Port - outputs fluids directly to AE2 ME Network.
 * Requires Applied Energistics 2 to be loaded.
 * Uses JSON model with base + overlay textures via GTNHLib.
 */
public class BlockFluidOutputPortME extends AbstractPortBlock<TEFluidOutputPortME> {

    protected BlockFluidOutputPortME() {
        super(RegistryNames.FLUID_OUTPUT_ME.name, TEFluidOutputPortME.class);
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
    }

    public static BlockFluidOutputPortME create() {
        return new BlockFluidOutputPortME();
    }

    @Override
    public String getOverlayPrefix() {
        return "overlay_fluidoutput_me";
    }

    @Override
    public void registerPortOverlays(IIconRegister reg) {
        IconRegistry.addIcon(
            "overlay_fluidoutput_me",
            reg.registerIcon(Reference.PREFIX_MOD + "modularmachineryOverlay/overlay_fluidoutput_me"));
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockFluidOutputPortME.class;
    }

    @Override
    public void getSubBlocks(Item itemIn, CreativeTabs tab, List<ItemStack> list) {
        // Only one tier for ME version
        list.add(new ItemStack(itemIn, 1, 0));
    }

    @Override
    protected void beforeTileDestroyed(World world, int x, int y, int z, TileEntity tile) {
        // Whatever the network cannot take is lost: a port that kept its fluid would be a free tank.
        if (tile instanceof TEFluidOutputPortME me) {
            me.discardContents();
        }
    }

    @Override
    public void getWailaInfo(List<String> tooltip, ItemStack itemStack, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        // The clear drops what other providers contributed, so the base class runs after
        // it rather than before - otherwise the shared lines (painted colour, per-side
        // IO) would be wiped along with them.
        tooltip.clear();
        super.getWailaInfo(tooltip, itemStack, accessor, config);

        TileEntity te = accessor.getTileEntity();
        if (te instanceof TEFluidOutputPortME) {
            NBTTagCompound server = accessor.getNBTData();
            String color = MeStatusLine.online(server) ? "§a" : "§c";
            tooltip.add(color + StatCollector.translateToLocal(MeStatusLine.langKey(server)));
            tooltip.addAll(MeWaitingLines.lines(server));
        }
    }

    @Override
    public Type getPortType() {
        return Type.FLUID;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    public static class ItemBlockFluidOutputPortME extends AbstractPortItemBlock {

        public ItemBlockFluidOutputPortME(Block block) {
            super(block);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return super.getUnlocalizedName() + ".me";
        }

        @Override
        public IIcon getOverlayIcon(int tier) {
            return IconRegistry.getIcon("overlay_fluidoutput_me");
        }

        @Override
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean flag) {
            list.add("§7" + StatCollector.translateToLocal("tooltip.me_fluid_output.desc"));
            list.add("§e" + StatCollector.translateToLocal("tooltip.me_output.wip"));
            list.add("§c" + StatCollector.translateToLocal("tooltip.me_output.lag_warning"));
        }
    }
}
