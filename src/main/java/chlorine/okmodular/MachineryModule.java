package chlorine.okmodular;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import chlorine.okmodular.api.condition.Conditions;
import chlorine.okmodular.common.command.LoadErrorReport;
import chlorine.okmodular.common.config.DefaultConfigWriter;
import chlorine.okmodular.common.fluid.EnumFluidMaterial;
import chlorine.okmodular.common.fluid.ModFluidGases;
import chlorine.okmodular.common.init.MachineryBlocks;
import chlorine.okmodular.common.init.MachineryItems;
import chlorine.okmodular.common.init.MachineryOreDict;
import chlorine.okmodular.common.init.MachineryRecipes;
import chlorine.okmodular.common.integration.MachineryIntegration;
import chlorine.okmodular.common.integration.structurelib.MachineControllerInfoContainer;
import chlorine.okmodular.common.item.ItemFluidCanister;
import chlorine.okmodular.common.network.PacketHandler;
import chlorine.okmodular.common.network.PacketReloadNEI;
import chlorine.okmodular.common.recipe.RecipeLoader;
import chlorine.okmodular.common.recipe.capture.RecipeDraftManager;
import chlorine.okmodular.common.tier.TierConfigLoader;
import chlorine.okmodular.common.tile.StructureTintCache;
import chlorine.okmodular.common.tile.TEMachineController;
import chlorine.okmodular.core.event.MemoryEventHandler;
import chlorine.okmodular.structure.BlockResolver;
import chlorine.okmodular.structure.CustomStructureRegistry;
import chlorine.okmodular.structure.StructureManager;
import chlorine.okmodular.structure.pattern.StructurePatternLoader;
import chlorine.okmodular.util.MinecraftHelpers;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import ruiseki.okcore.init.ModModuleBase;
import ruiseki.okcore.proxy.ICommonProxy;

public class MachineryModule extends ModModuleBase {

    private static File configDir;
    private static List<String> cachedGroupNames = new ArrayList<>();

    /** Module identifier. Not a command literal any more - see {@link #constructModuleCommand}. */
    public static final String NAME = "modular";

    public MachineryModule() {
        super(OKModular.instance, NAME);
    }

    /**
     * This mod's config root, already resolved (e.g. {@code config/okmodular}) --
     * <b>not</b> Minecraft's {@code config/}. Append leaf names directly; do not prepend
     * {@link Reference#CONFIG_DIR} again.
     */
    public static File getConfigDir() {
        return configDir;
    }

    /**
     * Get cached recipe group names, scanned during preInit.
     * Available before RecipeLoader.loadAll() completes.
     */
    public static List<String> getCachedGroupNames() {
        return cachedGroupNames;
    }

    @Override
    protected ICommonProxy createProxy() {
        try {
            if (MinecraftHelpers.isClientSide()) {
                return new MachineryClient();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return new MachineryCommon();
    }

    @Override
    public boolean isEnable() {
        return true;
    }

    /**
     * No module subtree: this mod is the machinery mod, so a `modular` level under /okmodular would
     * only repeat the mod's own name. {@link OKModular#constructBaseCommand} attaches the
     * subcommands to the root instead.
     */
    @Override
    protected LiteralArgumentBuilder<ICommandSender> constructModuleCommand(MinecraftServer server) {
        return null;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        // Resolve this mod's config root exactly once. Everything downstream appends leaf names to it.
        configDir = new File(event.getModConfigurationDirectory(), Reference.CONFIG_DIR);

        // Condition parsers, before anything reads JSON. Without this the registry is empty
        // and every condition in every recipe and structure is dropped with "Unknown or
        // non-inferable condition type" - which is exactly what was happening. Nothing
        // called this, so weather, biome, time and expression conditions had never once
        // taken effect.
        //
        // It has to be an explicit call. RecipeParserRegistry gets away with a static
        // initialiser because parsing references that class, but nothing references
        // Conditions, so its class would never load and its static block would never run.
        Conditions.registerDefaults();

        // Structure engine wiring.
        // The config root is this mod's ID, matching RecipeLoader and TierConfigLoader.
        StructureManager.setReloadCallback(CustomStructureRegistry::registerAll);
        // Writes the example machines into a fresh config before anything reads it.
        StructureManager.setDefaultStructureGenerator(DefaultConfigWriter::writeMissing);
        StructureManager.getInstance()
            .initialize(configDir);

        ModFluidGases.preInit();
        MachineryIntegration.preInit();
        MachineryBlocks.preInit();
        BlockResolver.registerHintBlock(MachineryBlocks.CASING_PLAIN.getBlock());
        CustomStructureRegistry.registerControllerBlock(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
        // Fallback for the 'F' symbol when a structure declares no mapping for it.
        CustomStructureRegistry.registerDefaultStructureBlock(MachineryBlocks.CASING_PLAIN.getBlock());
        MachineryItems.preInit();
        MachineryOreDict.init();

        for (EnumFluidMaterial mat : EnumFluidMaterial.values()) {
            ItemFluidCanister.registerFluidColor(mat.getName(), mat.getColor());
        }
        MemoryEventHandler.registerOnWorldUnload(world -> StructureTintCache.clearDimension(world));
        MemoryEventHandler.registerOnClientDisconnect(StructureTintCache::clearAll);
        // Subscribe the handler itself, otherwise the callbacks above can never fire.
        MemoryEventHandler.INSTANCE.register();
        RecipeDraftManager.getInstance()
            .register();

        // Pre-scan recipe group names so NEI can register handlers
        // before RecipeLoader.loadAll() runs in postInit
        cachedGroupNames = RecipeLoader.scanGroupNames(configDir);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        // Blocks, items and ore names all exist by now; they are registered in preInit.
        MachineryRecipes.init();
    }

    @Override
    public void postInit(FMLPostInitializationEvent event) {
        TierConfigLoader.INSTANCE.load(configDir);
        // Before the recipes: a `structure` input names a pattern, and resolving that name
        // against an empty registry would report every recipe as pointing at nothing.
        StructurePatternLoader.getInstance()
            .loadAll(configDir);
        RecipeLoader.getInstance()
            .loadAll(configDir);
    }

    /**
     * Register machinery structures with StructureLib, then register the
     * {@link IMultiblockInfoContainer} for the controller so StructureLib can
     * render machine previews in NEI.
     */
    public static void postInitStructures() {
        CustomStructureRegistry.registerAll();
        IMultiblockInfoContainer.registerTileClass(TEMachineController.class, new MachineControllerInfoContainer());
    }

    @Override
    public void reload(ICommandSender sender) throws Exception {
        boolean hasErrors = false;

        try {
            StructureManager.getInstance()
                .reload();
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "  [Modular] Structures reloaded"));
        } catch (Exception e) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.RED + "  [Modular] Structures failed: " + e.getMessage()));
            hasErrors = true;
        }

        try {
            TierConfigLoader.INSTANCE.reload();
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "  [Modular] Tier config reloaded"));
        } catch (Exception e) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.RED + "  [Modular] Tier config failed: " + e.getMessage()));
            hasErrors = true;
        }

        try {
            StructurePatternLoader.getInstance()
                .loadAll(configDir);
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.GREEN + "  [Modular] Structure IO patterns reloaded"));
        } catch (Exception e) {
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.RED + "  [Modular] Structure IO patterns failed: " + e.getMessage()));
            hasErrors = true;
        }

        // After the patterns, for the reason postInit loads them in that order.
        try {
            RecipeLoader.getInstance()
                .reload(configDir);
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GREEN + "  [Modular] Recipes reloaded"));
            PacketHandler.sendToAll(new PacketReloadNEI());
        } catch (Exception e) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.RED + "  [Modular] Recipes failed: " + e.getMessage()));
            hasErrors = true;
        }

        // Each loader wrote errors.txt beside its JSON; a step that threw has already said so above.
        LoadErrorReport.toChat(sender);
    }
}
