package chlorine.diymultiblock.common.configcheck;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import chlorine.diymultiblock.common.network.PacketConfigCheck;
import chlorine.diymultiblock.common.network.PacketHandler;
import chlorine.diymultiblock.config.MachineryConfig;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Holds the hashes of the config files this side loaded and sends the server's to each client. One holder per JVM, so
 * a single player world and a LAN host compare a list with itself.
 */
public final class ConfigCheck {

    private static volatile SortedMap<String, Long> files = Collections.unmodifiableSortedMap(new TreeMap<>());
    private static final AtomicInteger sessions = new AtomicInteger();
    /** An entry only the server claims to have; the multiplayer selftest sets it to see a client refused. */
    private static volatile String selftestExtra;

    private ConfigCheck() {}

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new ConfigCheck());
    }

    /** After the files are loaded: at startup and after every reload. */
    public static void rebuild(File configDir) {
        files = ConfigScope.scan(configDir, MachineryConfig.structureIoDirectory);
    }

    /** What this side compares: the files as last loaded, and the general.cfg values as of now. */
    public static SortedMap<String, Long> current() {
        return ConfigScope.fingerprint(files);
    }

    /** From now on the server's list also names {@code path}, so every client that logs in is refused. */
    public static void addToSentListForSelftest(String path) {
        selftestExtra = path;
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player.worldObj.isRemote || !(event.player instanceof EntityPlayerMP player)) return;
        send(Collections.singletonList(player), false);
    }

    /** Sends the reloaded list to everyone; a client that no longer matches is warned, not dropped. */
    public static void afterReload() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) return;
        @SuppressWarnings("unchecked")
        List<EntityPlayerMP> players = server.getConfigurationManager().playerEntityList;
        send(players, true);
    }

    /** Nothing is sent while the check is off; a client compares only when the list arrives. */
    private static void send(List<EntityPlayerMP> players, boolean reload) {
        if (!MachineryConfig.checkClientConfig || players.isEmpty()) return;
        SortedMap<String, Long> list = current();
        String extra = selftestExtra;
        if (extra != null) list.put(extra, 0L);
        List<Map<String, Long>> parts = FingerprintParts.split(list, FingerprintParts.PART_BYTES);
        for (EntityPlayerMP player : players) {
            int session = sessions.incrementAndGet();
            for (int i = 0; i < parts.size(); i++) {
                PacketHandler.sendTo(new PacketConfigCheck(session, i, parts.size(), reload, parts.get(i)), player);
            }
        }
    }
}
