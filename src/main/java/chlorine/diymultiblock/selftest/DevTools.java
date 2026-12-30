package chlorine.diymultiblock.selftest;

import java.io.File;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;

import chlorine.diymultiblock.client.nei.NeiShots;
import chlorine.diymultiblock.client.selftest.MultiplayerClient;
import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The mod's only way into the selftest and the NEI screenshots. build.gradle leaves this package,
 * {@code client.selftest} and {@link NeiShots} out of the jar unless a run asks for them, so callers check
 * {@code DIYMultiblock.DEV_TOOLS} first.
 */
public final class DevTools {

    private DevTools() {}

    public static void preInit() {
        SelfTest.onPreInit();
    }

    public static void clientPreInit(boolean neiLoaded) {
        if (MultiplayerClient.enabled()) registerMultiplayerClient();
        if (neiLoaded && NeiShots.enabled()) FMLCommonHandler.instance()
            .bus()
            .register(new NeiShots());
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

    public static void serverStarted(MinecraftServer server) {
        SelfTest.onServerStarted(server);
    }

    /** The folder the multiplayer check's client reads instead of {@code normal}. */
    public static File configDir(File normal) {
        String dir = System.getProperty(MultiplayerFacts.CONFIG_DIR_PROPERTY);
        return dir != null && !dir.isEmpty() ? new File(dir) : normal;
    }
}
