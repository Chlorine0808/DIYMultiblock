package chlorine.diymultiblock.common.command;

import java.util.Map;

import net.minecraft.command.ICommandSender;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;

import chlorine.diymultiblock.common.dump.RegistryDump;
import chlorine.diymultiblock.util.LangHelpers;

/** /dmb dump: writes the registries for the editor's ID completion. Leaves room for sub-nodes. */
public class CommandModularDump extends ModCommand {

    public static final String NAME = "dump";

    public CommandModularDump() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        ICommandSender sender = context.getSource();
        sendLocalizedMessage(sender, "command.diymultiblock.dump_start");
        Map<String, RegistryDump.FileResult> results = RegistryDump.run();
        int failures = 0;
        for (RegistryDump.FileResult result : results.values()) {
            failures += result.failures;
            if (result.written) {
                sendLocalizedMessage(
                    sender,
                    "command.diymultiblock.dump_file",
                    result.file,
                    result.entries,
                    result.failures);
            } else {
                printErrorToChat(
                    sender,
                    LangHelpers.localize("command.diymultiblock.dump_file_unwritten", result.file));
            }
        }
        sendLocalizedMessage(
            sender,
            "command.diymultiblock.dump_done",
            failures,
            RegistryDump.dumpDir()
                .getPath());
        return Command.SINGLE_SUCCESS;
    }
}
