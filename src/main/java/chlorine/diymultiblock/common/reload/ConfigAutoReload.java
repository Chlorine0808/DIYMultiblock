package chlorine.diymultiblock.common.reload;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

import chlorine.diymultiblock.DIYMultiblock;
import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.common.command.LoadErrorReport;
import chlorine.diymultiblock.config.MachineryConfig;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;
import chlorine.diymultiblock.util.ShownPath;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Reloads the machinery on the server thread once the config files have been quiet, the way /dmb reload does.
 * The watcher thread only marks changes; this runs the reload from the server tick.
 */
public final class ConfigAutoReload {

    // Long enough for the editor's "save all" to finish writing every file before one reload.
    private static final long QUIET_MILLIS = 500;

    private static final Pattern FORMATTING_CODE = Pattern.compile("(?i)§[0-9a-fk-or]");

    private static int runs;

    private final ChangeBatch pending = new ChangeBatch(QUIET_MILLIS);
    private ConfigWatcher watcher;

    /** How many automatic reloads have run, failed ones included; the selftest waits for one after it writes a file. */
    public static int runs() {
        return runs;
    }

    /** Starts watching {@code dir} and listening to the server tick; does nothing when auto-reload is off. */
    public void start(Path dir) {
        stop();
        if (!MachineryConfig.autoReload) return;
        try {
            watcher = ConfigWatcher.start(dir, name -> pending.mark(name, now()));
            FMLCommonHandler.instance()
                .bus()
                .register(this);
        } catch (IOException e) {
            Logger.warn(
                "Could not watch {}; edited files apply on /dmb reload: {}",
                ShownPath.forLog(dir.toFile()),
                e.toString());
        }
    }

    public void stop() {
        if (watcher == null) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            watcher.close();
        } catch (IOException e) {
            Logger.warn("Could not stop watching the config: {}", e.toString());
        }
        watcher = null;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<String> changed = pending.drain(now());
        if (changed == null || !MachineryConfig.autoReload) return;
        reload(changed);
    }

    private void reload(List<String> changed) {
        MachineryModule module = DIYMultiblock.machinery;
        MinecraftServer server = MinecraftServer.getServer();
        if (module == null || server == null) return;
        runs++;
        String files = changed.isEmpty() ? "?" : ConfigChangeFilter.summary(changed);
        String message;
        boolean hasErrors = false;
        try {
            module.reload(new LogSender(server));
            int errors = LoadErrorReport.total();
            hasErrors = errors > 0;
            message = errors == 0
                ? EnumChatFormatting.GREEN + LangHelpers.localize("command.diymultiblock.autoreload", files)
                : EnumChatFormatting.YELLOW
                    + LangHelpers.localize("command.diymultiblock.autoreload_errors", files, errors);
        } catch (Exception e) {
            // The message can hold the server's absolute path; chat only points at the log.
            Logger.error("Reload after a change in " + files + " failed", e);
            message = EnumChatFormatting.RED + LangHelpers.localize("command.diymultiblock.autoreload_failed", files);
        }
        Logger.info(plain(message));
        announce(server, message, hasErrors);
    }

    private static void announce(MinecraftServer server, String message, boolean hasErrors) {
        if (!MachineryConfig.autoReloadAnnounce) return;
        for (Object o : server.getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) o;
            if (receivesAnnouncement(
                MachineryConfig.autoReloadAnnounceToAll,
                LoadErrorReport.mayRead(player),
                LoadErrorReport.isWorldOwner(player))) {
                IChatComponent line = new ChatComponentText(message);
                if (hasErrors && LoadErrorReport.mayRead(player)) line.appendText(" ")
                    .appendSibling(LoadErrorReport.listButton());
                player.addChatMessage(line);
            }
        }
    }

    /** Everyone when configured so; otherwise operators and the player who started the world, as for load errors. */
    static boolean receivesAnnouncement(boolean toAll, boolean isOperator, boolean isWorldOwner) {
        return toAll || isOperator || isWorldOwner;
    }

    /** Strips formatting codes; EnumChatFormatting.getTextWithoutFormattingCodes is client-only. */
    static String plain(String text) {
        return FORMATTING_CODE.matcher(text)
            .replaceAll("");
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    /** The sender of an automatic reload: the per-step lines go to the log, not to chat. */
    private static final class LogSender implements ICommandSender {

        private final MinecraftServer server;

        LogSender(MinecraftServer server) {
            this.server = server;
        }

        @Override
        public String getCommandSenderName() {
            return "DIY Multiblock! auto-reload";
        }

        @Override
        public IChatComponent func_145748_c_() {
            return new ChatComponentText(getCommandSenderName());
        }

        @Override
        public void addChatMessage(IChatComponent message) {
            Logger.info(plain(message.getUnformattedText()));
        }

        @Override
        public boolean canCommandSenderUseCommand(int level, String command) {
            return true;
        }

        @Override
        public ChunkCoordinates getPlayerCoordinates() {
            return new ChunkCoordinates(0, 0, 0);
        }

        @Override
        public World getEntityWorld() {
            return server.getEntityWorld();
        }
    }
}
