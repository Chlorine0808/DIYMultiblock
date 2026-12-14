package chlorine.diymultiblock;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;

import chlorine.diymultiblock.api.condition.Conditions;
import chlorine.diymultiblock.common.command.LoadErrorLoginNotice;
import chlorine.diymultiblock.common.command.LoadErrorReport;
import chlorine.diymultiblock.common.config.DefaultConfigWriter;
import chlorine.diymultiblock.common.configcheck.ConfigCheck;
import chlorine.diymultiblock.common.dump.LoadErrorDump;
import chlorine.diymultiblock.common.fluid.EnumFluidMaterial;
import chlorine.diymultiblock.common.fluid.ModFluidGases;
import chlorine.diymultiblock.common.init.MachineryBlocks;
import chlorine.diymultiblock.common.init.MachineryItems;
import chlorine.diymultiblock.common.init.MachineryOreDict;
import chlorine.diymultiblock.common.init.MachineryRecipes;
import chlorine.diymultiblock.common.init.MultiPortBlocks;
import chlorine.diymultiblock.common.integration.MachineryIntegration;
import chlorine.diymultiblock.common.integration.structurelib.MachineControllerInfoContainer;
import chlorine.diymultiblock.common.item.ItemFluidCanister;
import chlorine.diymultiblock.common.lang.PackLang;
import chlorine.diymultiblock.common.network.PacketHandler;
import chlorine.diymultiblock.common.network.PacketReloadLang;
import chlorine.diymultiblock.common.network.PacketReloadNEI;
import chlorine.diymultiblock.common.recipe.RecipeLoader;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraftManager;
import chlorine.diymultiblock.common.tier.TierConfigLoader;
import chlorine.diymultiblock.common.tile.StructureTintCache;
import chlorine.diymultiblock.common.tile.TEMachineController;
import chlorine.diymultiblock.core.event.MemoryEventHandler;
import chlorine.diymultiblock.json.LegacyIds;
import chlorine.diymultiblock.selftest.MultiplayerFacts;
import chlorine.diymultiblock.structure.BlockResolver;
import chlorine.diymultiblock.structure.CustomStructureRegistry;
import chlorine.diymultiblock.structure.StructureManager;
import chlorine.diymultiblock.structure.pattern.StructurePatternLoader;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Loads and reloads the machinery: blocks, structures, tiers, patterns and recipes. */
public class MachineryModule {

    private static File configDir;
    private static List<String> cachedGroupNames = new ArrayList<>();

    /**
     * This mod's config root, already resolved (e.g. {@code config/diymultiblock}) --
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

    public void preInit(FMLPreInitializationEvent event) {
        // Resolve this mod's config root exactly once. Everything downstream appends leaf names to it.
        configDir = new File(event.getModConfigurationDirectory(), Reference.CONFIG_DIR);
        String selftestDir = System.getProperty(MultiplayerFacts.CONFIG_DIR_PROPERTY);
        if (selftestDir != null && !selftestDir.isEmpty()) configDir = new File(selftestDir);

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
        // Writes the example machines into a config that did not exist, before anything reads it.
        StructureManager.setDefaultStructureGenerator(DefaultConfigWriter::writeOnFirstLaunch);
        StructureManager.getInstance()
            .initialize(configDir);

        ModFluidGases.preInit();
        MachineryIntegration.preInit();
        MachineryBlocks.preInit();
        BlockResolver.registerHintBlock(MachineryBlocks.CASING_PLAIN.getBlock());
        CustomStructureRegistry.registerControllerBlock(MachineryBlocks.MACHINE_CONTROLLER.getBlock());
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
        LoadErrorLoginNotice.register();
        ConfigCheck.register();

        // Pre-scan recipe group names so NEI can register handlers
        // before RecipeLoader.loadAll() runs in loadComplete
        cachedGroupNames = RecipeLoader.scanGroupNames(configDir);
    }

    public void init(FMLInitializationEvent event) {
        // Blocks, items and ore names all exist by now; they are registered in preInit.
        MachineryRecipes.init();
        MultiPortBlocks.initRecipes();
    }

    public void postInit(FMLPostInitializationEvent event) {
        TierConfigLoader.INSTANCE.load(configDir);
        // Before the recipes: a `structure` input names a pattern, and resolving that name
        // against an empty registry would report every recipe as pointing at nothing.
        StructurePatternLoader.getInstance()
            .loadAll(configDir);
        LoadErrorDump.writeCurrent();
    }

    /**
     * Recipes load once every mod's postInit is over: a recipe's forEach runs over the ore
     * dictionary, which other mods may still be filling during postInit.
     */
    public void loadComplete() {
        RecipeLoader.getInstance()
            .loadAll(configDir);
        LoadErrorDump.writeCurrent();
        applyServerPackLang();
        // Every loader has read its files by now; a remote client keeps this list until it restarts.
        ConfigCheck.rebuild(configDir);
    }

    /**
     * A dedicated server lays the pack's lang over its own en_US, for the text it still words
     * itself. A client does that for itself, integrated server included: they share one table.
     */
    private static void applyServerPackLang() {
        if (FMLCommonHandler.instance()
            .getSide()
            .isServer()) PackLang.apply(configDir, "en_US");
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

    public void reload(ICommandSender sender) throws Exception {
        LegacyIds.resetWarnings();

        reloadStep(
            sender,
            LangHelpers.localize("command.diymultiblock.reload_part.structures"),
            StructureManager.getInstance()::reload);
        reloadStep(
            sender,
            LangHelpers.localize("command.diymultiblock.reload_part.tiers"),
            TierConfigLoader.INSTANCE::reload);
        reloadStep(
            sender,
            LangHelpers.localize("command.diymultiblock.reload_part.patterns"),
            () -> StructurePatternLoader.getInstance()
                .loadAll(configDir));
        // After the patterns, for the reason postInit loads them in that order.
        reloadStep(sender, LangHelpers.localize("command.diymultiblock.reload_part.recipes"), () -> {
            RecipeLoader.getInstance()
                .reload(configDir);
            PacketHandler.sendToAll(new PacketReloadNEI());
        });
        reloadStep(sender, LangHelpers.localize("command.diymultiblock.reload_part.lang"), () -> {
            applyServerPackLang();
            PacketHandler.sendToAll(new PacketReloadLang());
        });

        LoadErrorDump.writeCurrent();
        // Each loader wrote errors.txt beside its JSON; a step that threw has already said so above.
        LoadErrorReport.notice(sender);
        ConfigCheck.rebuild(configDir);
        ConfigCheck.afterReload();
    }

    private interface ReloadStep {

        void run() throws Exception;
    }

    private static void reloadStep(ICommandSender sender, String name, ReloadStep step) {
        try {
            step.run();
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.GREEN + LangHelpers.localize("command.diymultiblock.reload_part_done", name)));
        } catch (Exception e) {
            Logger.error("Reloading " + name + " failed", e);
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.RED + LangHelpers.localize("command.diymultiblock.reload_part_failed", name)));
        }
    }
}
