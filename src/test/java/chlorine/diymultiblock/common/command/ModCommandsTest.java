package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Set;
import java.util.TreeSet;

import net.minecraft.command.ICommandSender;

import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;

/**
 * /dmb is the short form of /diymultiblock: every subcommand reachable under one is reachable under the
 * other, so a subcommand added to one tree cannot be forgotten on the other.
 */
class ModCommandsTest {

    private static CommandDispatcher<ICommandSender> registered() {
        CommandDispatcher<ICommandSender> dispatcher = new CommandDispatcher<>();
        ModCommands.roots()
            .forEach(dispatcher::register);
        return dispatcher;
    }

    private static Set<String> childNames(CommandNode<ICommandSender> node) {
        Set<String> names = new TreeSet<>();
        for (CommandNode<ICommandSender> child : node.getChildren()) {
            names.add(child.getName());
        }
        return names;
    }

    @Test
    void bothRootsAreRegistered() {
        CommandNode<ICommandSender> root = registered().getRoot();
        assertEquals(new TreeSet<>(java.util.Arrays.asList("diymultiblock", "dmb")), childNames(root));
    }

    @Test
    void shortRootHasTheSameSubcommandsAsTheFullRoot() {
        CommandNode<ICommandSender> root = registered().getRoot();
        CommandNode<ICommandSender> full = root.getChild("diymultiblock");
        CommandNode<ICommandSender> shortRoot = root.getChild("dmb");
        assertNotNull(full);
        assertNotNull(shortRoot);
        assertFalse(childNames(full).isEmpty(), "the full root has no subcommands");
        assertEquals(childNames(full), childNames(shortRoot));
    }

    @Test
    void shortRootRunsOnItsOwnLikeTheFullRoot() {
        CommandNode<ICommandSender> root = registered().getRoot();
        assertNotNull(
            root.getChild("dmb")
                .getCommand(),
            "/dmb alone should answer like /diymultiblock does");
    }
}
