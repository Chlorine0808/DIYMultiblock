package chlorine.diymultiblock.common.command;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.DIYMultiblock;
import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

public class CommandModularReload extends ModCommand {

    public static final String NAME = "reload";

    public CommandModularReload() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    /** Operators; on a world with an owner (LAN included) the owner alone, and only with cheats. */
    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        return LiteralArgumentBuilder.<ICommandSender>literal(getCommandName())
            .requires(LoadErrorReport::mayReload)
            .executes(this);
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        sender.addChatMessage(
            new ChatComponentText(
                EnumChatFormatting.YELLOW + LangHelpers.localize("command.diymultiblock.reload_start")));

        MachineryModule machineryModule = DIYMultiblock.machinery;
        if (machineryModule == null) {
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.RED + LangHelpers.localize("command.diymultiblock.reload_disabled")));
            return Command.SINGLE_SUCCESS;
        }

        try {
            machineryModule.reload(sender);
        } catch (Exception e) {
            // The message can hold the server's absolute path; chat only points at the log.
            Logger.error("/dmb reload failed", e);
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.RED + LangHelpers.localize("command.diymultiblock.reload_failed")));
            return Command.SINGLE_SUCCESS;
        }

        if (LoadErrorReport.total() == 0) {
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.GREEN + LangHelpers.localize("command.diymultiblock.reload_done")));
        }
        return Command.SINGLE_SUCCESS;
    }
}
