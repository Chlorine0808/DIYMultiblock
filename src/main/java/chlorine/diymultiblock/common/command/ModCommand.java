package chlorine.diymultiblock.common.command;

import java.util.function.Predicate;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.util.LangHelpers;

/** A literal under /diymultiblock, or one of the roots themselves (see {@link ModCommands}). */
public class ModCommand implements Command<ICommandSender> {

    private final String commandName;

    public ModCommand(String commandName) {
        this.commandName = commandName;
    }

    public String getCommandName() {
        return commandName;
    }

    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        printLineToChat(
            context.getSource(),
            EnumChatFormatting.GREEN + "["
                + Reference.MOD_NAME
                + "] "
                + EnumChatFormatting.RESET
                + LangHelpers.localize("command.diymultiblock.root_hint", root(context)));
        return Command.SINGLE_SUCCESS;
    }

    public LiteralArgumentBuilder<ICommandSender> make() {
        return LiteralArgumentBuilder.<ICommandSender>literal(getCommandName())
            .requires(permission(getRequiredPermissionLevel()))
            .executes(this);
    }

    /**
     * Level 0 never asks the sender: in 1.7.10 a non-operator player refuses every level, so asking would
     * hide even the root from them.
     */
    protected static Predicate<ICommandSender> permission(int level) {
        if (level <= 0) return sender -> true;
        return sender -> sender.canCommandSenderUseCommand(level, Reference.MOD_ID);
    }

    /** The root the player typed, with its slash: /diymultiblock or /dmb. */
    protected static String root(CommandContext<ICommandSender> context) {
        return "/" + context.getNodes()
            .get(0)
            .getNode()
            .getName();
    }

    protected void printLineToChat(ICommandSender sender, String line) {
        sender.addChatMessage(new ChatComponentText(line));
    }

    protected void printErrorToChat(ICommandSender sender, String line) {
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + line));
    }

    protected void sendLocalizedMessage(ICommandSender sender, String key, Object... params) {
        printLineToChat(sender, LangHelpers.localize(key, params));
    }
}
