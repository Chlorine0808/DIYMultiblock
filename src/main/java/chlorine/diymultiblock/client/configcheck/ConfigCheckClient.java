package chlorine.diymultiblock.client.configcheck;

import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import chlorine.diymultiblock.common.configcheck.ConfigCheck;
import chlorine.diymultiblock.common.configcheck.ConfigDiff;
import chlorine.diymultiblock.common.configcheck.FingerprintParts;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Compares the server's config list with this client's. At login a mismatch closes the connection here, so the
 * reason is worded in the client's own language; after a server reload it only warns in chat.
 */
@SideOnly(Side.CLIENT)
public final class ConfigCheckClient {

    /** Files named on the disconnect screen; the log gets all of them. */
    static final int SHOWN = 5;

    private static final FingerprintParts.Assembler parts = new FingerprintParts.Assembler();

    private ConfigCheckClient() {}

    /** On the main thread, one call per part. */
    public static void receive(int session, int index, int count, boolean reload, Map<String, Long> entries) {
        Map<String, Long> server = parts.accept(session, index, count, entries);
        if (server == null) return;
        ConfigDiff diff = ConfigDiff.between(server, ConfigCheck.current());
        if (diff.isEmpty()) {
            Logger.info(
                "[Config check] The server's config/diymultiblock matches this client's ({} entries)",
                server.size());
            return;
        }
        log(diff, reload);
        if (reload) warn(diff);
        else disconnect(diff);
    }

    private static void log(ConfigDiff diff, boolean reload) {
        Logger.warn(
            "[Config check] {} {} entries of config/diymultiblock differ from the server's:",
            reload ? "After the server's reload," : "At login,",
            diff.size());
        for (ConfigDiff.Entry e : diff.entries()) Logger.warn("[Config check]   {}: {}", e.kind, e.path);
    }

    private static void disconnect(ConfigDiff diff) {
        Minecraft mc = Minecraft.getMinecraft();
        NetHandlerPlayClient handler = mc.getNetHandler();
        if (handler == null) return;
        StringBuilder text = new StringBuilder();
        text.append(LangHelpers.localize("disconnect.diymultiblock.config_mismatch.title"));
        text.append("\n");
        List<ConfigDiff.Entry> entries = diff.entries();
        for (int i = 0; i < entries.size() && i < SHOWN; i++) {
            text.append("\n")
                .append(line(entries.get(i)));
        }
        if (entries.size() > SHOWN) {
            text.append("\n")
                .append(LangHelpers.localize("disconnect.diymultiblock.config_mismatch.more", entries.size() - SHOWN));
        }
        text.append("\n\n")
            .append(LangHelpers.localize("disconnect.diymultiblock.config_mismatch.fix"));
        // NetHandlerPlayClient.onDisconnect shows this on GuiDisconnected, as FML does when it refuses a mod list.
        handler.getNetworkManager()
            .closeChannel(new ChatComponentText(text.toString()));
    }

    private static String line(ConfigDiff.Entry e) {
        switch (e.kind) {
            case SERVER_ONLY:
                return LangHelpers.localize("disconnect.diymultiblock.config_mismatch.server_only", e.path);
            case CLIENT_ONLY:
                return LangHelpers.localize("disconnect.diymultiblock.config_mismatch.client_only", e.path);
            default:
                return LangHelpers.localize("disconnect.diymultiblock.config_mismatch.different", e.path);
        }
    }

    private static void warn(ConfigDiff diff) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        StringBuilder names = new StringBuilder();
        List<ConfigDiff.Entry> entries = diff.entries();
        for (int i = 0; i < entries.size() && i < SHOWN; i++) {
            if (i > 0) names.append(", ");
            names.append(entries.get(i).path);
        }
        if (entries.size() > SHOWN) names.append(" +")
            .append(entries.size() - SHOWN);
        mc.thePlayer.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW
                    + LangHelpers.localize("chat.diymultiblock.config_mismatch_reload", diff.size(), names)));
    }
}
