package chlorine.diymultiblock.common.fluid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.block.BlockFluidBase;
import chlorine.diymultiblock.common.block.BlockLiquidBase;
import chlorine.diymultiblock.common.item.ItemBlockFluid;
import chlorine.diymultiblock.common.world.gen.SimpleMinableWorldGenerator;
import chlorine.diymultiblock.common.world.gen.WorldGenGasPocket;
import chlorine.diymultiblock.common.world.gen.WorldGenMinableExtended;
import chlorine.diymultiblock.config.WorldGenConfig;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Registration class for all fluid materials.
 * All fluids use BlockLiquidBase (vanilla water-style flow).
 * Flow direction is determined by density: positive = down, negative = up.
 */
public class ModFluidGases {

    public static final Map<EnumFluidMaterial, Fluid> FLUIDS = new HashMap<>();
    public static final Map<EnumFluidMaterial, BlockFluidBase> BLOCKS = new HashMap<>();

    public static void preInit() {
        for (EnumFluidMaterial mat : EnumFluidMaterial.values()) {
            // 1. Fluid registration
            Fluid fluid = new FluidDMB(mat).setDensity(mat.getDensity())
                .setTemperature(mat.getTemperature())
                .setGaseous(mat.isGaseous())
                .setViscosity(mat.getViscosity());

            if (!FluidRegistry.registerFluid(fluid)) {
                fluid = FluidRegistry.getFluid(mat.getName());
                Logger.info("Using existing fluid for " + mat.getName());
            }
            FLUIDS.put(mat, fluid);

            // 2. Block registration
            // No gas/liquid in the name: fixing a material's state must not change its block's id.
            String blockName = "fluid_" + mat.getName();
            BlockFluidBase block = (BlockFluidBase) new BlockLiquidBase(fluid, null).setMaterial(mat)
                .setQuantaPerBlock(mat.getQuantaPerBlock())
                .setDrag(mat.getDrag())
                .setBlockName(Reference.unlocalizedName(blockName));

            GameRegistry.registerBlock(block, ItemBlockFluid.class, blockName);
            BLOCKS.put(mat, block);

            // 3. Forge's fluid block links itself to a fluid that has no block yet, so by now the
            // fluid is either ours or was already placed by another mod. Only the latter is news.
            if (fluid.getBlock() != block) {
                Logger.info("Fluid " + mat.getName() + " already has a block from another mod.");
            }
        }

        registerWorldGen();
    }

    private static void registerWorldGen() {
        List<WorldGenMinableExtended> generators = new ArrayList<>();

        addGasPocket(generators, EnumFluidMaterial.HELIUM, WorldGenConfig.helium);
        addGasPocket(generators, EnumFluidMaterial.CHLORINE, WorldGenConfig.chlorine);
        addGasPocket(generators, EnumFluidMaterial.FLUORINE, WorldGenConfig.fluorine);

        if (!generators.isEmpty()) {
            GameRegistry.registerWorldGenerator(new SimpleMinableWorldGenerator(generators), 10);
        }
    }

    private static void addGasPocket(List<WorldGenMinableExtended> generators, EnumFluidMaterial mat,
        WorldGenConfig.GasPocketGenSettings cfg) {
        if (!cfg.enable) return;

        BlockFluidBase block = BLOCKS.get(mat);
        if (block == null) return;

        generators.add(new WorldGenGasPocket(block, cfg.pocketSize, cfg.pocketsPerChunk, cfg.minHeight, cfg.maxHeight));
    }
}
