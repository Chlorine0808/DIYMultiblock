package chlorine.diymultiblock.common.init;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.common.block.BlockEnergyInputPort;
import chlorine.diymultiblock.common.block.BlockEnergyOutputPort;
import chlorine.diymultiblock.common.block.BlockFluidInputPort;
import chlorine.diymultiblock.common.block.BlockFluidOutputPort;
import chlorine.diymultiblock.common.block.BlockItemInputPort;
import chlorine.diymultiblock.common.block.BlockItemOutputPort;
import chlorine.diymultiblock.common.block.BlockMachineCasing;
import chlorine.diymultiblock.common.block.BlockMachineController;
import chlorine.diymultiblock.common.block.BlockRedstoneInputPort;
import chlorine.diymultiblock.common.block.BlockRedstoneOutputPort;
import chlorine.diymultiblock.core.block.BlockDMB;
import chlorine.diymultiblock.core.block.IBlock;
import chlorine.diymultiblock.util.Logger;

/**
 * Block registration for the Machinery module.
 * Uses enum pattern consistent with other modules.
 *
 * Optional mod blocks are initialized lazily in preInit() to avoid
 * ClassNotFoundException when the mod is not present.
 * Each mod's blocks are initialized in a separate helper class to ensure
 * the block classes are only loaded when the mod is present.
 */
public enum MachineryBlocks {

    // spotless: off

    // Core blocks (always available)
    CASING_PLAIN(BlockMachineCasing.create("plain")),
    CASING_REINFORCED(BlockMachineCasing.create("reinforced")),
    CASING_VENTED(BlockMachineCasing.create("vented")),
    CASING_CIRCUITRY(BlockMachineCasing.create("circuitry")),
    CASING_HEATPROOF(BlockMachineCasing.create("heatproof")),
    CASING_RUNE(BlockMachineCasing.create("rune")),
    MACHINE_CONTROLLER(BlockMachineController.create()),
    ITEM_INPUT_PORT(BlockItemInputPort.create()),
    ITEM_OUTPUT_PORT(BlockItemOutputPort.create()),
    FLUID_INPUT_PORT(BlockFluidInputPort.create()),
    FLUID_OUTPUT_PORT(BlockFluidOutputPort.create()),
    ENERGY_INPUT_PORT(BlockEnergyInputPort.create()),
    ENERGY_OUTPUT_PORT(BlockEnergyOutputPort.create()),
    REDSTONE_OUTPUT_PORT(BlockRedstoneOutputPort.create()),
    REDSTONE_INPUT_PORT(BlockRedstoneInputPort.create()),

    // Optional mod blocks (initialized in preInit via helper classes)
    ITEM_OUTPUT_PORT_ME,
    FLUID_OUTPUT_PORT_ME,
    MANA_INPUT_PORT,
    MANA_OUTPUT_PORT,
    GAS_INPUT_PORT,
    GAS_OUTPUT_PORT,
    VIS_INPUT_PORT,
    VIS_OUTPUT_PORT,
    ESSENTIA_INPUT_PORT,
    ESSENTIA_OUTPUT_PORT,
    ESSENTIA_INPUT_PORT_ME,
    VIS_BRIDGE,

    ;
    // spotless: on

    public static final MachineryBlocks[] VALUES = values();

    public static void preInit() {
        // Initialize all available blocks
        for (MachineryBlocks block : VALUES) {
            if (block.block == null) {
                continue;
            }
            try {
                block.block.init();
                Logger.info("Successfully initialized {}", block.name());
            } catch (Exception e) {
                Logger.error("Failed to initialize block: {}", block.name());
            }
        }
        MultiPortBlocks.preInit();
    }

    // ==================== Enum Fields and Methods ====================

    private boolean enabled;
    private IBlock block;

    MachineryBlocks() {
        this.enabled = false;
        this.block = null;
    }

    MachineryBlocks(BlockDMB block) {
        this.enabled = true;
        this.block = block;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Block getBlock() {
        return block.getBlock();
    }

    public Item getItem() {
        return block != null ? Item.getItemFromBlock(getBlock()) : null;
    }

    public void setBlock(BlockDMB block) {
        this.block = block;
    }

    public ItemStack newItemStack() {
        return newItemStack(1);
    }

    public ItemStack newItemStack(int count) {
        return newItemStack(count, 0);
    }

    public ItemStack newItemStack(int count, int meta) {
        return block != null ? new ItemStack(this.getBlock(), count, meta) : null;
    }

    public boolean isAvailable() {
        return block != null;
    }

}
