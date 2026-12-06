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
import chlorine.diymultiblock.common.tile.redstone.TERedstoneOutputPort;

/**
 * Redstone output port. Gives the vanilla weak signal on every face, and the strong signal too
 * when its {@code redstoneOutputs} entry says {@code strong}; wires from other mods that read
 * vanilla power see the same strength.
 */
public class BlockRedstoneOutputPort extends AbstractPortBlock<TERedstoneOutputPort> {

    protected BlockRedstoneOutputPort() {
        super(RegistryNames.REDSTONE_OUTPUT.name, TERedstoneOutputPort.class);
        setHardness(5.0F);
        setResistance(10.0F);
    }

    public static BlockRedstoneOutputPort create() {
        return new BlockRedstoneOutputPort();
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TERedstoneOutputPort(meta);
    }

    @Override
    public String getOverlayPrefix() {
        return TERedstoneOutputPort.OVERLAY;
    }

    /** One overlay for every tier: the tier only picks the casing. */
    @Override
    public void registerPortOverlays(IIconRegister reg) {
        IconRegistry.addIcon(
            TERedstoneOutputPort.OVERLAY,
            reg.registerIcon(Reference.PREFIX_MOD + "modularmachineryOverlay/" + TERedstoneOutputPort.OVERLAY));
        IconRegistry
            .addIcon("overlay_port_disabled", reg.registerIcon(Reference.PREFIX_MOD + "modular_machine_casing"));
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockRedstoneOutputPort.class;
    }

    @Override
    public Type getPortType() {
        return Type.REDSTONE;
    }

    @Override
    public Direction getPortDirection() {
        return Direction.OUTPUT;
    }

    @Override
    public boolean canProvidePower() {
        return true;
    }

    @Override
    public boolean canConnectRedstone(IBlockAccess world, int x, int y, int z, int side) {
        return true;
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TERedstoneOutputPort port ? port.getRedstoneLevel() : 0;
    }

    @Override
    public int isProvidingStrongPower(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TERedstoneOutputPort port && port.isStrong() ? port.getRedstoneLevel() : 0;
    }

    public static class ItemBlockRedstoneOutputPort extends AbstractPortItemBlock {

        public ItemBlockRedstoneOutputPort(Block block) {
            super(block);
        }

        /** The block registers one overlay without a tier number, so the inventory looks it up the same way. */
        @Override
        public IIcon getOverlayIcon(int tier) {
            return IconRegistry.getIcon(TERedstoneOutputPort.OVERLAY);
        }
    }
}
