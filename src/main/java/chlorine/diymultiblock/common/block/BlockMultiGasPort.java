package chlorine.diymultiblock.common.block;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.gas.AbstractMultiGasPortTE;
import chlorine.diymultiblock.common.tile.gas.input.TEMultiGasInputPort;
import chlorine.diymultiblock.common.tile.gas.output.TEMultiGasOutputPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.core.gas.IGasHandler;
import chlorine.diymultiblock.integration.waila.WailaUtils;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.common.registry.GameRegistry;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * A gas input or output port with several tanks: one block per tank count in the config, named
 * {@code gas_input_x<tanks>}, with the tier as metadata.
 */
public class BlockMultiGasPort extends AbstractPortBlock<AbstractMultiGasPortTE> {

    /** Every block of one direction shares a tile entity id. */
    private static final Set<Class<?>> REGISTERED = new HashSet<>();

    private final boolean input;
    private final int tanks;

    public BlockMultiGasPort(boolean input, int tanks) {
        super(
            (input ? "gas_input_x" : "gas_output_x") + tanks,
            input ? TEMultiGasInputPort.class : TEMultiGasOutputPort.class);
        this.input = input;
        this.tanks = tanks;
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
        setBlockName(Reference.unlocalizedName(input ? "gas_input_multi" : "gas_output_multi"));
    }

    public int getTanks() {
        return tanks;
    }

    @Override
    protected void registerTileEntity() {
        if (REGISTERED.add(teClass)) {
            GameRegistry
                .registerTileEntity(teClass, Reference.tileEntityId(input ? "gas_input_multi" : "gas_output_multi"));
        }
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return input ? new TEMultiGasInputPort(meta, tanks) : new TEMultiGasOutputPort(meta, tanks);
    }

    @Override
    public String getOverlayPrefix() {
        return input ? "overlay_gasinput_multi_" : "overlay_gasoutput_multi_";
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockMultiGasPort.class;
    }

    @Override
    public void getWailaInfo(List<String> tooltip, ItemStack itemStack, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaInfo(tooltip, itemStack, accessor, config);
        TileEntity te = accessor.getTileEntity();
        if (te instanceof IGasHandler handler) {
            tooltip.addAll(WailaUtils.getGasTooltip(handler));
        }
    }

    @Override
    protected void addCapacityTooltip(List<String> list, int tier) {
        list.add(
            LangHelpers.localize(
                "tooltip.machinery.tank_capacity",
                tanks,
                String.format("%,d", MachineryConfig.getGasPortCapacity(tier)) + " mB"));
    }

    @Override
    public Type getPortType() {
        return Type.GAS;
    }

    @Override
    public Direction getPortDirection() {
        return input ? Direction.INPUT : Direction.OUTPUT;
    }

    /** Names the item with its tier and tank count. */
    public static class ItemBlockMultiGasPort extends AbstractPortItemBlock {

        public ItemBlockMultiGasPort(Block block) {
            super(block);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            String format = StatCollector.translateToLocal(getUnlocalizedName(stack) + ".name");
            int tanks = ((BlockMultiGasPort) field_150939_a).tanks;
            try {
                return String.format(format, stack.getItemDamage() + 1, tanks);
            } catch (Exception e) {
                return format;
            }
        }
    }
}
