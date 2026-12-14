package chlorine.diymultiblock.common.init;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import chlorine.diymultiblock.common.block.BlockMultiFluidPort;
import chlorine.diymultiblock.common.tier.TierManager;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.config.TankCounts;
import chlorine.diymultiblock.core.block.BlockDMB;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

/** The multi fluid and gas ports: an input and an output block for each tank count in the config. */
public final class MultiPortBlocks {

    private static final List<BlockDMB> BLOCKS = new ArrayList<>();
    /** By kind ("fluid_input" and so on), then tank count. */
    private static final Map<String, Map<Integer, Block>> BY_KIND = new HashMap<>();

    private MultiPortBlocks() {}

    public static List<BlockDMB> all() {
        return Collections.unmodifiableList(BLOCKS);
    }

    static void preInit() {
        registerAll("fluid_input", tanks -> new BlockMultiFluidPort(true, tanks));
        registerAll("fluid_output", tanks -> new BlockMultiFluidPort(false, tanks));
    }

    /** One block of {@code kind} per configured tank count; the gas ports come through the Mekanism integration. */
    public static void registerAll(String kind, IntFunction<BlockDMB> factory) {
        for (int tanks : MachineryConfig.getMultiPortTankCounts()) register(kind, tanks, factory.apply(tanks));
    }

    static void register(String kind, int tanks, BlockDMB block) {
        block.init();
        BY_KIND.computeIfAbsent(kind, k -> new HashMap<>())
            .put(tanks, block);
        BLOCKS.add(block);
        Logger.info("Successfully initialized {}", block.getUnlocalizedName());
    }

    /**
     * Shapeless recipes, tier by tier: a port of N tanks from the port of the next smaller count and the single ports
     * that make up the difference.
     */
    public static void initRecipes() {
        addRecipes("fluid_input", MachineryBlocks.FLUID_INPUT_PORT);
        addRecipes("fluid_output", MachineryBlocks.FLUID_OUTPUT_PORT);
        addRecipes("gas_input", MachineryBlocks.GAS_INPUT_PORT);
        addRecipes("gas_output", MachineryBlocks.GAS_OUTPUT_PORT);
    }

    static void addRecipes(String kind, MachineryBlocks single) {
        Map<Integer, Block> blocks = BY_KIND.get(kind);
        if (blocks == null || !single.isAvailable()) return;
        int tiers = TierManager.getEnabledTierCount();
        for (int[] step : TankCounts.upgrades(MachineryConfig.getMultiPortTankCounts())) {
            for (int tier = 0; tier < tiers; tier++) {
                List<Object> ingredients = new ArrayList<>();
                if (step[1] > 0) ingredients.add(new ItemStack(blocks.get(step[1]), 1, tier));
                for (int i = 0; i < step[2]; i++) ingredients.add(new ItemStack(single.getBlock(), 1, tier));
                GameRegistry.addShapelessRecipe(new ItemStack(blocks.get(step[0]), 1, tier), ingredients.toArray());
            }
        }
    }
}
