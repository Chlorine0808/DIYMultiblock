package chlorine.diymultiblock.common.command;

import java.io.File;
import java.io.IOException;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.MachineryModule;
import chlorine.diymultiblock.Reference;
import chlorine.diymultiblock.common.scan.EnvironmentReport;
import chlorine.diymultiblock.common.scan.EnvironmentScan;
import chlorine.diymultiblock.util.LangHelpers;
import chlorine.diymultiblock.util.Logger;

/**
 * Saves the player's last scanner reading.
 * Builds: /&lt;root&gt; scan save
 */
public class CommandModularScan extends ModCommand {

    public static final String NAME = "scan";
    static final String DIR_NAME = "scans";

    public CommandModularScan() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        return super.make().then(
            LiteralArgumentBuilder.<ICommandSender>literal("save")
                // Writes a file on the server, so this is for operators.
                .requires(permission(2))
                .executes(this::save));
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        printErrorToChat(context.getSource(), LangHelpers.localize("command.diymultiblock.scan_usage", root(context)));
        return Command.SINGLE_SUCCESS;
    }

    private int save(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        if (!(sender instanceof EntityPlayer player)) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.hand_player_only"));
            return Command.SINGLE_SUCCESS;
        }
        List<String> entries = EnvironmentScan.last(player);
        if (entries == null) {
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.scan_nothing"));
            return Command.SINGLE_SUCCESS;
        }
        try {
            File file = EnvironmentReport.save(new File(MachineryModule.getConfigDir(), DIR_NAME), entries);
            // Relative to the game folder, so a server never shows its absolute path.
            String shown = "config/" + Reference.MOD_ID + "/" + DIR_NAME + "/" + file.getName();
            sender.addChatMessage(
                new ChatComponentText(
                    EnumChatFormatting.GREEN + "["
                        + Reference.MOD_NAME
                        + "] "
                        + LangHelpers.localize("command.diymultiblock.scan_saved", shown)));
        } catch (IOException e) {
            Logger.error("Failed to save the scan", e);
            printErrorToChat(sender, LangHelpers.localize("command.diymultiblock.scan_save_failed"));
        }
        return Command.SINGLE_SUCCESS;
    }
}
