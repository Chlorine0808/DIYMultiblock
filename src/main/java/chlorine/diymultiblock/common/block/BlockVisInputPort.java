package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.vis.input.TEVisInputPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * Vis Input Port block with unified 16-tier system.
 * Uses a single TE class (TEVisInputPort) with tier field instead of per-tier TE classes.
 */
public class BlockVisInputPort extends AbstractPortBlock<TEVisInputPort> {

    protected BlockVisInputPort() {
        super(RegistryNames.VIS_INPUT.name, TEVisInputPort.class);
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
    }

    public static BlockVisInputPort create() {
        return new BlockVisInputPort();
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        // Create unified TE with tier set from metadata
        return new TEVisInputPort(meta);
    }

    @Override
    public String getOverlayPrefix() {
        return "overlay_visinput_";
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockVisInputPort.class;
    }

    @Override
    public Type getPortType() {
        return Type.VIS;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.INPUT;
    }

    @Override
    protected void addCapacityTooltip(List<String> list, int tier) {
        int capacity = MachineryConfig.getVisPortCapacity(tier);
        list.add(
            LangHelpers.localize(
                "tooltip.machinery.capacity",
                String.format("%,d", capacity) + " Vis / " + String.format("%,d", capacity * 10) + " cV"));
    }

    public static class ItemBlockVisInputPort extends AbstractPortItemBlock {

        public ItemBlockVisInputPort(Block block) {
            super(block);
        }

        @Override
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean flag) {
            super.addInformation(stack, player, list, flag);
        }
    }
}
