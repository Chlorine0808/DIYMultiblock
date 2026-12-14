package chlorine.diymultiblock.common.block;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.RegistryNames;
import chlorine.diymultiblock.client.util.IconRegistry;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.redstone.TERedstoneInputPort;

/** Redstone input port: takes the signal on every face; the machine reads the strongest as redstone_input. */
public class BlockRedstoneInputPort extends AbstractPortBlock<TERedstoneInputPort> {

    protected BlockRedstoneInputPort() {
        super(RegistryNames.REDSTONE_INPUT.name, TERedstoneInputPort.class);
        setHardness(5.0F);
        setResistance(10.0F);
    }

    public static BlockRedstoneInputPort create() {
        return new BlockRedstoneInputPort();
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TERedstoneInputPort(meta);
    }

    @Override
    public String getOverlayPrefix() {
        return TERedstoneInputPort.OVERLAY;
    }

    /** One overlay for every tier: the tier only picks the casing. */
    @Override
    public void registerPortOverlays(IIconRegister reg) {
        IconRegistry.addIcon(
            TERedstoneInputPort.OVERLAY,
            reg.registerIcon(Reference.PREFIX_MOD + "modularmachineryOverlay/" + TERedstoneInputPort.OVERLAY));
        IconRegistry
            .addIcon("overlay_port_disabled", reg.registerIcon(Reference.PREFIX_MOD + "modular_machine_casing"));
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockRedstoneInputPort.class;
    }

    @Override
    public Type getPortType() {
        return Type.REDSTONE;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.INPUT;
    }

    @Override
    public boolean canConnectRedstone(IBlockAccess world, int x, int y, int z, int side) {
        return true;
    }

    public static class ItemBlockRedstoneInputPort extends AbstractPortItemBlock {

        public ItemBlockRedstoneInputPort(Block block) {
            super(block);
        }

        /** The block registers one overlay without a tier number, so the inventory looks it up the same way. */
        @Override
        public IIcon getOverlayIcon(int tier) {
            return IconRegistry.getIcon(TERedstoneInputPort.OVERLAY);
        }
    }
}
