package chlorine.diymultiblock.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.essentia.input.TEEssentiaInputPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.util.LangHelpers;

/**
 * Essentia Input Port block with unified 16-tier system.
 * Uses a single TE class (TEEssentiaInputPort) with tier field instead of per-tier TE classes.
 */
public class BlockEssentiaInputPort extends AbstractPortBlock<TEEssentiaInputPort> {

    protected BlockEssentiaInputPort() {
        super(RegistryNames.ESSENTIA_INPUT.name, TEEssentiaInputPort.class);
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
    }

    @Override
    public boolean canRenderInPass(int pass) {
        super.canRenderInPass(pass); // keep render-pass thread local in sync
        return pass == 0; // suppress block render pass 1; TESR handles overlay
    }

    public static BlockEssentiaInputPort create() {
        return new BlockEssentiaInputPort();
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        // Create unified TE with tier set from metadata
        return new TEEssentiaInputPort(meta);
    }

    @Override
    public String getOverlayPrefix() {
        return "overlay_essentiainput_";
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockEssentiaInputPort.class;
    }

    @Override
    public Type getPortType() {
        return Type.ESSENTIA;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.INPUT;
    }

    @Override
    protected void addCapacityTooltip(List<String> list, int tier) {
        list.add(
            LangHelpers.localize(
                "tooltip.machinery.capacity",
                String.format("%,d", MachineryConfig.getEssentiaPortCapacity(tier)) + " Essentia / type"));
    }

    public static class ItemBlockEssentiaInputPort extends AbstractPortItemBlock {

        public ItemBlockEssentiaInputPort(Block block) {
            super(block);
        }

        @Override
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> list, boolean flag) {
            super.addInformation(stack, player, list, flag);
        }
    }
}
