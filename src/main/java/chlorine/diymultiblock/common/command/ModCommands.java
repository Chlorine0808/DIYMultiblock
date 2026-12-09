package chlorine.diymultiblock.common.command;

import java.util.Arrays;
import java.util.List;

import net.minecraft.command.ICommandSender;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import chlorine.diymultiblock.Reference;

/** The command trees: /diymultiblock and its short form /dmb, built alike. */
public final class ModCommands {

    public static final String SHORT_ROOT = "dmb";

    private ModCommands() {}

    public static List<LiteralArgumentBuilder<ICommandSender>> roots() {
        return Arrays.asList(tree(Reference.MOD_ID), tree(SHORT_ROOT));
    }

    // A second tree instead of a brigadier redirect: GTNHLib bridges each root to a vanilla command,
    // and a redirect node has no children of its own to bridge or tab-complete.
    private static LiteralArgumentBuilder<ICommandSender> tree(String rootName) {
        return new ModCommand(rootName).make()
            .then(new CommandModularReload().make())
            .then(new CommandModularErrors().make())
            .then(new CommandModularList().make())
            .then(new CommandModularWand().make())
            .then(new CommandModularHand().make())
            .then(new CommandModularNbt().make())
            .then(new CommandModularScan().make())
            .then(new CommandModularRecipe().make())
            .then(new CommandModularDump().make());
    }
}
