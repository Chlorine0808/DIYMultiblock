package chlorine.diymultiblock.common.command;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.util.LangHelpers;

/** A literal under /diymultiblock, or the root itself when named after the mod. */
public class ModCommand implements Command<ICommandSender> {

    private final String commandName;

    public ModCommand(String commandName) {
        this.commandName = commandName;
    }

    /** The /diymultiblock root. */
    public static ModCommand root() {
        return new ModCommand(Reference.MOD_ID);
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
                + "Use subcommands to continue.");
        return Command.SINGLE_SUCCESS;
    }

    public LiteralArgumentBuilder<ICommandSender> make() {
        return LiteralArgumentBuilder.<ICommandSender>literal(getCommandName())
            .requires(sender -> sender.canCommandSenderUseCommand(getRequiredPermissionLevel(), Reference.MOD_ID))
            .executes(this);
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
