package chlorine.diymultiblock;

import java.io.File;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.gtnhlib.brigadier.BrigadierApi;
import com.gtnewhorizon.gtnhlib.client.model.loading.ModelRegistry;
import com.gtnewhorizon.gtnhlib.config.ConfigException;

import chlorine.diymultiblock.client.nei.NEIConfig;
import chlorine.diymultiblock.client.nei.NeiShots;
import chlorine.diymultiblock.client.selftest.MultiplayerClient;
import chlorine.diymultiblock.common.command.ModCommands;
import chlorine.diymultiblock.common.config.DefaultConfigWriter;
import chlorine.diymultiblock.common.dump.RegistryDump;
import chlorine.diymultiblock.common.recipe.capture.RecipeDraftManager;
import chlorine.diymultiblock.common.reload.ConfigAutoReload;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.config.WorldGenConfig;
import chlorine.diymultiblock.integration.waila.BlockProvider;
import chlorine.diymultiblock.selftest.LogCapture;
import chlorine.diymultiblock.selftest.SelfTest;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.MinecraftHelpers;
import chlorine.diymultiblock.util.Mods;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLConstructionEvent;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;

/**
 * DIY Multiblock!: modular multiblock machinery, split out of Omoshiroi Kamo.
 * <p>
 * Each phase runs the machinery module first and the proxy after it, the order
 * OKCore's ModBase used when this class extended it.
 */
@Mod(
    modid = Reference.MOD_ID,
    name = Reference.MOD_NAME,
    version = Reference.VERSION,
    dependencies = Reference.DEPENDENCIES,
    guiFactory = Reference.GUI_FACTORY)
public class DIYMultiblock {

    static {
        // Registering the config files creates config/diymultiblock/, so look first.
        DefaultConfigWriter.noteConfigState(
            new File(
                Loader.instance()
                    .getConfigDir(),
                Reference.CONFIG_DIR));
        try {
            MachineryConfig.registerConfig();
            WorldGenConfig.registerConfig();
        } catch (ConfigException e) {
            throw new RuntimeException(e);
        }
    }

    @SidedProxy(serverSide = Reference.PROXY_COMMON, clientSide = Reference.PROXY_CLIENT)
    public static MachineryCommon proxy;

    @Instance(Reference.MOD_ID)
    public static DIYMultiblock instance;

    /** The machinery module, set at construction. */
    public static MachineryModule machinery;

    private final ConfigAutoReload autoReload = new ConfigAutoReload();

    @EventHandler
    public void onConstruction(FMLConstructionEvent event) {
        machinery = new MachineryModule();
    }

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // Capture first: the module's preInit already reads the recipe files and logs their warnings.
        SelfTest.onPreInit();
        machinery.preInit(event);
        proxy.registerEventHooks();
        if (MinecraftHelpers.isClientSide()) {
            if (MultiplayerClient.enabled()) registerMultiplayerClient();
            ModelRegistry.registerModid(Reference.MOD_ID);
            if (Mods.NotEnoughItems.isLoaded()) {
                NEIConfig config = new NEIConfig();
                MinecraftForge.EVENT_BUS.register(config);
                config.loadConfig();
                if (NeiShots.enabled()) FMLCommonHandler.instance()
                    .bus()
                    .register(new NeiShots());
            }
        }
    }

    /** The client half of {@code runServer -Pselftest -Pselftest.client}; it counts its own packet errors too. */
    private static void registerMultiplayerClient() {
        LogCapture.install();
        MultiplayerClient client = new MultiplayerClient();
        FMLCommonHandler.instance()
            .bus()
            .register(client);
        MinecraftForge.EVENT_BUS.register(client);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        machinery.init(event);
        proxy.registerRenderers();
        proxy.registerPacketHandlers();
        // Without this, every getWailaInfo this mod writes is unreachable: the split brought
        // the interfaces across but left the provider that hands them to WAILA behind.
        if (Mods.Waila.isLoaded()) {
            BlockProvider.init();
        }
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        machinery.postInit(event);
        // Register machinery structures with StructureLib.
        MachineryModule.postInitStructures();
        if (MinecraftHelpers.isClientSide() && Mods.NotEnoughItems.isLoaded()) {
            NEIConfig.registerStructurePreviews();
        }
    }

    @EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        machinery.loadComplete();
        // Every mod has registered by now; the editor reads these files for ID completion.
        try {
            RegistryDump.run();
        } catch (Throwable t) {
            Logger.log(org.apache.logging.log4j.Level.WARN, "Registry dump failed", t);
        }
    }

    @EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        ModCommands.roots()
            .forEach(BrigadierApi.getCommandDispatcher()::register);
    }

    @EventHandler
    public void onServerStarted(FMLServerStartedEvent event) {
        if (machinery != null && MachineryModule.getConfigDir() != null) {
            autoReload.start(
                MachineryModule.getConfigDir()
                    .toPath());
        }
        SelfTest.onServerStarted(MinecraftServer.getServer());
    }

    @EventHandler
    public void onServerStopped(FMLServerStoppedEvent event) {
        autoReload.stop();
        RecipeDraftManager.getInstance()
            .clearAll();
    }
}
