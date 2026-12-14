package chlorine.diymultiblock.common.integration;

import net.minecraft.inventory.IInventory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import chlorine.diymultiblock.api.modular.IPortType;
import chlorine.diymultiblock.common.block.BlockEssentiaInputPort;
import chlorine.diymultiblock.common.block.BlockEssentiaInputPortME;
import chlorine.diymultiblock.common.block.BlockEssentiaOutputPort;
import chlorine.diymultiblock.common.block.BlockFluidOutputPortME;
import chlorine.diymultiblock.common.block.BlockGasInputPort;
import chlorine.diymultiblock.common.block.BlockGasOutputPort;
import chlorine.diymultiblock.common.block.BlockItemOutputPortME;
import chlorine.diymultiblock.common.block.BlockManaInputPort;
import chlorine.diymultiblock.common.block.BlockManaOutputPort;
import chlorine.diymultiblock.common.block.BlockMultiGasPort;
import chlorine.diymultiblock.common.block.BlockVisBridge;
import chlorine.diymultiblock.common.block.BlockVisInputPort;
import chlorine.diymultiblock.common.block.BlockVisOutputPort;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.init.MultiPortBlocks;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.common.tile.proxy.ExternalEnergyProxy;
import chlorine.diymultiblock.common.tile.proxy.ExternalEssentiaProxy;
import chlorine.diymultiblock.common.tile.proxy.ExternalFluidProxy;
import chlorine.diymultiblock.common.tile.proxy.ExternalGasProxy;
import chlorine.diymultiblock.common.tile.proxy.ExternalItemProxy;
import chlorine.diymultiblock.common.tile.proxy.ExternalManaProxy;
import chlorine.diymultiblock.core.energy.IDMBEnergyTile;
import chlorine.diymultiblock.core.energy.capability.EnergyIntegrationRegistry;
import chlorine.diymultiblock.core.energy.capability.IEnergyIntegrationDelegate;
import chlorine.diymultiblock.core.gas.IGasHandler;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.util.Mods;
// import chlorine.diymultiblock.common.tile.proxy.ExternalVisProxy;

/**
 * Centrally manages external mod integrations for the Machinery module.
 * Registers blocks and proxy factories based on loaded mods.
 */
public class MachineryIntegration {

    public static void preInit() {
        // Register base machinery proxies (Item, Fluid)
        registerBaseProxies();

        // Register mod-specific components (Blocks and Proxies)
        if (Mods.AppliedEnergistics2.isLoaded()) {
            AE2Integration.init();
        }
        if (Mods.AE2FluidCrafting.isLoaded()) {
            AE2FluidIntegration.init();
        }
        if (Mods.EnderIO.isLoaded()) {
            EnderIOIntegration.init();
        }
        if (Mods.Mekanism.isLoaded()) {
            MekanismIntegration.init();
        }
        if (Mods.Botania.isLoaded()) {
            BotaniaIntegration.init();
        }
        if (Mods.Thaumcraft.isLoaded()) {
            ThaumcraftIntegration.init();
        }
        if (Mods.ThaumicEnergistics.isLoaded()) {
            ThaumicEnergisticsIntegration.init();
        }
    }

    private static void registerBaseProxies() {
        // Item Proxy
        BlockResolver.registerProxyFactory(IPortType.Type.ITEM, (controller, coords, tile, io) -> {
            if (tile instanceof IInventory) {
                return new ExternalItemProxy((TEMachineController) controller, coords, io);
            }
            return null;
        });

        // Fluid Proxy (Forge standard)
        BlockResolver.registerProxyFactory(IPortType.Type.FLUID, (controller, coords, tile, io) -> {
            if (tile instanceof IFluidHandler) {
                return new ExternalFluidProxy((TEMachineController) controller, coords, io);
            }
            return null;
        });

        // Energy Proxy (unified DMBEnergy system)
        BlockResolver.registerProxyFactory(IPortType.Type.ENERGY, (controller, coords, tile, io) -> {
            if (tile instanceof IDMBEnergyTile || tile instanceof cofh.api.energy.IEnergyReceiver
                || tile instanceof cofh.api.energy.IEnergyProvider) {
                return new ExternalEnergyProxy((TEMachineController) controller, coords, io);
            }
            return null;
        });
    }

    // ==================== Mod-Specific Integration Helpers ====================
    // Facilitates lazy class loading to prevent NoClassDefFoundError.

    private static class AE2Integration {

        static void init() {
            MachineryBlocks.ITEM_OUTPUT_PORT_ME.setBlock(BlockItemOutputPortME.create());
        }
    }

    private static class AE2FluidIntegration {

        static void init() {
            MachineryBlocks.FLUID_OUTPUT_PORT_ME.setBlock(BlockFluidOutputPortME.create());
        }
    }

    private static class MekanismIntegration {

        static void init() {
            MachineryBlocks.GAS_INPUT_PORT.setBlock(BlockGasInputPort.create());
            MachineryBlocks.GAS_OUTPUT_PORT.setBlock(BlockGasOutputPort.create());
            MultiPortBlocks.registerAll("gas_input", tanks -> new BlockMultiGasPort(true, tanks));
            MultiPortBlocks.registerAll("gas_output", tanks -> new BlockMultiGasPort(false, tanks));

            // Gas Proxy (Mekanism integration)
            BlockResolver.registerProxyFactory(IPortType.Type.GAS, (controller, coords, tile, io) -> {
                if (tile instanceof IGasHandler) {
                    return new ExternalGasProxy((TEMachineController) controller, coords, io);
                }
                return null;
            });
        }
    }

    private static class BotaniaIntegration {

        static void init() {
            MachineryBlocks.MANA_INPUT_PORT.setBlock(BlockManaInputPort.create());
            MachineryBlocks.MANA_OUTPUT_PORT.setBlock(BlockManaOutputPort.create());

            // Mana Proxy (Botania integration)
            BlockResolver.registerProxyFactory(IPortType.Type.MANA, (controller, coords, tile, io) -> {
                if (tile instanceof vazkii.botania.api.mana.IManaPool) {
                    return new ExternalManaProxy((TEMachineController) controller, coords, io);
                }
                return null;
            });
        }
    }

    private static class ThaumcraftIntegration {

        static void init() {
            MachineryBlocks.VIS_INPUT_PORT.setBlock(BlockVisInputPort.create());
            MachineryBlocks.VIS_OUTPUT_PORT.setBlock(BlockVisOutputPort.create());
            MachineryBlocks.ESSENTIA_INPUT_PORT.setBlock(BlockEssentiaInputPort.create());
            MachineryBlocks.ESSENTIA_OUTPUT_PORT.setBlock(BlockEssentiaOutputPort.create());
            BlockVisBridge.create();

            // Essentia Proxy (Thaumcraft integration)
            BlockResolver.registerProxyFactory(IPortType.Type.ESSENTIA, (controller, coords, tile, io) -> {
                if (tile instanceof thaumcraft.api.aspects.IAspectContainer) {
                    return new ExternalEssentiaProxy((TEMachineController) controller, coords, io);
                }
                return null;
            });

            // Vis Proxy is not implemented yet (requires custom logic)
            // BlockResolver.registerProxyFactory(
            // IPortType.Type.VIS,
            // (controller, coords, tile, io) -> new ExternalVisProxy(controller, coords, io));
        }
    }

    private static class EnderIOIntegration {

        static void init() {
            // Register EnderIO energy integration delegate
            EnergyIntegrationRegistry.registerDelegate(new EnderIOEnergyDelegate());
        }

        /**
         * Energy integration delegate for EnderIO.
         * Bridges ExternalEnergyProxy to EnderIO's native energy API.
         */
        private static class EnderIOEnergyDelegate implements IEnergyIntegrationDelegate {

            @Override
            public Integer tryExtract(Object te, ForgeDirection side, int amount, boolean simulate) {
                return chlorine.diymultiblock.core.energy.capability.enderio.EnderIOIntegration
                    .tryExtract(te, side, amount, simulate);
            }

            @Override
            public Integer tryReceive(Object te, ForgeDirection side, int amount, boolean simulate) {
                return chlorine.diymultiblock.core.energy.capability.enderio.EnderIOIntegration
                    .tryReceive(te, side, amount, simulate);
            }

            @Override
            public Integer getEnergyStored(Object te) {
                return chlorine.diymultiblock.core.energy.capability.enderio.EnderIOIntegration.getEnergyStored(te);
            }

            @Override
            public Integer getMaxEnergyStored(Object te) {
                return chlorine.diymultiblock.core.energy.capability.enderio.EnderIOIntegration.getMaxEnergyStored(te);
            }

            @Override
            public int getPriority() {
                return 10; // Higher than CoFH RF (0), lower than IDMBEnergy (implicit 100)
            }
        }
    }

    private static class ThaumicEnergisticsIntegration {

        static void init() {
            MachineryBlocks.ESSENTIA_INPUT_PORT_ME.setBlock(BlockEssentiaInputPortME.create());
        }
    }
}
