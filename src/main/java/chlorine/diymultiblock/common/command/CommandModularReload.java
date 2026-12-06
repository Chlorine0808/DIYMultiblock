package chlorine.diymultiblock.common.command;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.DIYMultiblock;
import chlorine.diymultiblock.MachineryModule;

public class CommandModularReload extends ModCommand {

    public static final String NAME = "reload";

    public CommandModularReload() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        sender.addChatMessage(
            new ChatComponentText(EnumChatFormatting.YELLOW + "[DIY Multiblock!] Reloading modular..."));

        MachineryModule machineryModule = DIYMultiblock.machinery;
        if (machineryModule == null) {
            sender.addChatMessage(new ChatComponentText(EnumChatFormatting.RED + "[Modular] Module is disabled."));
            return Command.SINGLE_SUCCESS;
        }

        try {
            machineryModule.reload(sender);
        } catch (Exception e) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.RED + "[Modular] Reload failed: " + e.getMessage()));
            return Command.SINGLE_SUCCESS;
        }

        if (LoadErrorReport.total() == 0) {
            sender.addChatMessage(
                new ChatComponentText(EnumChatFormatting.GREEN + "[DIY Multiblock!] Modular reload completed!"));
        }
        return Command.SINGLE_SUCCESS;
    }
}
