package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.essentia.output.TEEssentiaOutputPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * Essentia Output Port block with unified 16-tier system.
 * Uses a single TE class (TEEssentiaOutputPort) with tier field instead of per-tier TE classes.
 */
public class BlockEssentiaOutputPort extends AbstractPortBlock<TEEssentiaOutputPort> {

    protected BlockEssentiaOutputPort() {
        super(RegistryNames.ESSENTIA_OUTPUT.name, TEEssentiaOutputPort.class);
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
    }

    @Override
    public boolean canRenderInPass(int pass) {
        super.canRenderInPass(pass); // keep render-pass thread local in sync
        return pass == 0; // suppress block render pass 1; TESR handles overlay
    }

    public static BlockEssentiaOutputPort create() {
        return new BlockEssentiaOutputPort();
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        // Create unified TE with tier set from metadata
        return new TEEssentiaOutputPort(meta);
    }

    @Override
    public String getOverlayPrefix() {
        return "overlay_essentiaoutput_";
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockEssentiaOutputPort.class;
    }

    @Override
    public Type getPortType() {
        return Type.ESSENTIA;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    @Override
    protected void addCapacityTooltip(List<String> list, int tier) {
        list.add(
            LangHelpers.localize(
                "tooltip.machinery.capacity",
                String.format("%,d", MachineryConfig.getEssentiaPortCapacity(tier)) + " Essentia / type"));
    }

    public static class ItemBlockEssentiaOutputPort extends AbstractPortItemBlock {

        public ItemBlockEssentiaOutputPort(Block block) {
            super(block);
        }

        @Override
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean flag) {
            super.addInformation(stack, player, list, flag);
        }
    }
}
