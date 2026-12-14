package chlorine.diymultiblock.common.command;

import net.minecraft.command.ICommandSender;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

/** {@code /dmb errors}: the last load's errors in chat, then where each errors.txt is. */
public class CommandModularErrors extends ModCommand {

    public static final String NAME = "errors";

    public CommandModularErrors() {
        super(NAME);
    }

    /** Operators, and the player of a single player world without cheats, who also gets the login notice. */
    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        return LiteralArgumentBuilder.<ICommandSender>literal(getCommandName())
            .requires(LoadErrorReport::mayRead)
            .executes(this);
    }

    @Override
    public int run(CommandContext<ICommandSender> context) {
        LoadErrorReport.list(context.getSource());
        return Command.SINGLE_SUCCESS;
    }
}
