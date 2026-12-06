package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.command.ICommandSender;

import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;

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

    /**
     * ServerUtilities names a permission node for each literal it reaches from the root through
     * literals only, and throws on a literal it never named. A literal after an argument is never named.
     */
    @Test
    void noLiteralFollowsAnArgument() {
        List<String> found = new ArrayList<>();
        collectLiteralsBelowArguments(registered().getRoot(), "", false, found);
        assertEquals(List.of(), found);
    }

    private static void collectLiteralsBelowArguments(CommandNode<ICommandSender> node, String path,
        boolean belowArgument, List<String> found) {
        for (CommandNode<ICommandSender> child : node.getChildren()) {
            String childPath = path + " " + child.getUsageText();
            boolean literal = child instanceof LiteralCommandNode;
            if (literal && belowArgument) found.add(childPath.trim());
            collectLiteralsBelowArguments(child, childPath, belowArgument || !literal, found);
        }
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
