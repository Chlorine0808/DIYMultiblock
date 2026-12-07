package chlorine.diymultiblock.common.block;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidHandler;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.item.AbstractPortItemBlock;
import chlorine.diymultiblock.common.tile.fluid.AbstractMultiFluidPortTE;
import chlorine.diymultiblock.common.tile.fluid.input.TEMultiFluidInputPort;
import chlorine.diymultiblock.common.tile.fluid.output.TEMultiFluidOutputPort;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.integration.waila.WailaUtils;
import chlorine.diymultiblock.util.LangHelpers;
import cpw.mods.fml.common.registry.GameRegistry;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * A fluid input or output port with several tanks: one block per tank count in the config, named
 * {@code fluid_input_x<tanks>}, with the tier as metadata.
 */
public class BlockMultiFluidPort extends AbstractPortBlock<AbstractMultiFluidPortTE> {

    /** Every block of one direction shares a tile entity id. */
    private static final Set<Class<?>> REGISTERED = new HashSet<>();

    private final boolean input;
    private final int tanks;

    public BlockMultiFluidPort(boolean input, int tanks) {
        super(
            (input ? "fluid_input_x" : "fluid_output_x") + tanks,
            input ? TEMultiFluidInputPort.class : TEMultiFluidOutputPort.class);
        this.input = input;
        this.tanks = tanks;
        setHardness(5.0F);
        setResistance(10.0F);
        setTextureName("modularmachineryOverlay/base_modularports");
        setBlockName(Reference.unlocalizedName(input ? "fluid_input_multi" : "fluid_output_multi"));
    }

    public int getTanks() {
        return tanks;
    }

    @Override
    protected void registerTileEntity() {
        if (REGISTERED.add(teClass)) {
            GameRegistry.registerTileEntity(
                teClass,
                Reference.tileEntityId(input ? "fluid_input_multi" : "fluid_output_multi"));
        }
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return input ? new TEMultiFluidInputPort(meta, tanks) : new TEMultiFluidOutputPort(meta, tanks);
    }

    @Override
    public String getOverlayPrefix() {
        return input ? "overlay_fluidinput_multi_" : "overlay_fluidoutput_multi_";
    }

    @Override
    protected Class<? extends AbstractPortItemBlock> getItemBlockClass() {
        return ItemBlockMultiFluidPort.class;
    }

    @Override
    public void getWailaInfo(List<String> tooltip, ItemStack itemStack, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        super.getWailaInfo(tooltip, itemStack, accessor, config);
        TileEntity te = accessor.getTileEntity();
        if (te instanceof IFluidHandler handler) {
            tooltip.addAll(WailaUtils.getFluidTooltip(handler));
        }
    }

    @Override
    protected void addCapacityTooltip(List<String> list, int tier) {
        list.add(
            LangHelpers.localize(
                "tooltip.machinery.tank_capacity",
                tanks,
                String.format("%,d", MachineryConfig.getFluidPortCapacity(tier)) + " mB"));
    }

    @Override
    public Type getPortType() {
        return Type.FLUID;
    }

    @Override
    public Direction getPortDirection() {
        return input ? Direction.INPUT : Direction.OUTPUT;
    }

    /** Names the item with its tier and tank count. */
    public static class ItemBlockMultiFluidPort extends AbstractPortItemBlock {

        public ItemBlockMultiFluidPort(Block block) {
            super(block);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            String format = StatCollector.translateToLocal(getUnlocalizedName(stack) + ".name");
            int tanks = ((BlockMultiFluidPort) field_150939_a).tanks;
            try {
                return String.format(format, stack.getItemDamage() + 1, tanks);
            } catch (Exception e) {
                return format;
            }
        }
    }
}
