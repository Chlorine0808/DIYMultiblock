package chlorine.diymultiblock.common.command;

import net.minecraft.command.ICommandSender;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

/**
 * Structure wand subcommand handler.
 * Builds: /&lt;modid&gt; wand save &lt;name&gt;
 */
public class CommandModularWand extends ModCommand {

    public static final String NAME = "wand";

    public CommandModularWand() {
        super(NAME);
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public LiteralArgumentBuilder<ICommandSender> make() {
        return super.make().then(new CommandModularWandSave().make());
    }
}
