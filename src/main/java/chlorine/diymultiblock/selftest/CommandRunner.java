package chlorine.diymultiblock.selftest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;

/**
 * Runs a chat command through the server's command manager, as an operator would type it, so the
 * permission checks other mods hook into brigadier run too.
 */
final class CommandRunner {

    private CommandRunner() {}

    /**
     * @return the chat lines the command answered with
     * @throws IllegalStateException when the command failed as a whole (unknown, refused or thrown)
     */
    static List<String> run(WorldServer world, UUID owner, String line) {
        Sender sender = new Sender(world, owner);
        MinecraftServer.getServer()
            .getCommandManager()
            .executeCommand(sender, line);
        for (IChatComponent message : sender.messages) {
            if (message instanceof ChatComponentTranslation t && t.getKey()
                .startsWith("commands.generic.")) {
                throw new IllegalStateException(
                    "command \"" + line + "\" failed: " + t.getKey() + " " + message.getUnformattedText());
            }
        }
        List<String> lines = new ArrayList<>();
        for (IChatComponent message : sender.messages) lines.add(message.getUnformattedText());
        return lines;
    }

    private static final class Sender extends FakePlayer {

        final List<IChatComponent> messages = new ArrayList<>();

        Sender(WorldServer world, UUID owner) {
            super(world, new GameProfile(owner, "[DMB selftest]"));
        }

        @Override
        public boolean canCommandSenderUseCommand(int level, String command) {
            return true;
        }

        @Override
        public void addChatMessage(IChatComponent message) {
            messages.add(message);
        }
    }
}
