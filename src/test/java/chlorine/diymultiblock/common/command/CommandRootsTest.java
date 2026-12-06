package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.command.ICommandSender;

import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;

/**
 * Types the same subcommands under /diymultiblock and /dmb (run/ingame_check_release.md G3: the two
 * answered differently) and reads /dmb recipe's usage, one subcommand per line (G4).
 */
class CommandRootsTest {

    private static final String FULL = "diymultiblock";
    private static final String SHORT = ModCommands.SHORT_ROOT;

    private static CommandDispatcher<ICommandSender> dispatcher() {
        CommandDispatcher<ICommandSender> dispatcher = new CommandDispatcher<>();
        ModCommands.roots()
            .forEach(dispatcher::register);
        return dispatcher;
    }

    private static List<String> answer(String line) throws CommandSyntaxException {
        RecordingSender sender = new RecordingSender();
        dispatcher().execute(line, sender);
        return sender.lines;
    }

    @Test
    void bothRootsAnswerAlikeApartFromTheirOwnName() throws CommandSyntaxException {
        for (String sub : new String[] { "", " recipe", " recipe show", " recipe save", " recipe discard", " wand",
            " wand save", " hand", " nbt", " nbt hand", " nbt look" }) {
            List<String> full = answer(FULL + sub);
            List<String> shortForm = new ArrayList<>();
            for (String line : answer(SHORT + sub)) shortForm.add(line.replace("/" + SHORT + " ", "/" + FULL + " "));
            assertEquals(full, shortForm, "/" + SHORT + sub + " answers unlike /" + FULL + sub);
        }
    }

    @Test
    void recipeUsageListsEverySubcommandOnItsOwnLineUnderTheRootTyped() throws CommandSyntaxException {
        for (String root : new String[] { FULL, SHORT }) {
            String prefix = "/" + root + " recipe ";
            Set<String> listed = new TreeSet<>();
            for (String line : answer(root + " recipe")) {
                if (!line.startsWith(prefix)) continue;
                listed.add(
                    line.substring(prefix.length())
                        .split(" ")[0]);
            }
            assertEquals(recipeSubcommands(), listed, "/" + root + " recipe");
        }
    }

    @Test
    void recipeUsageStartsWithAHeaderLine() throws CommandSyntaxException {
        List<String> lines = answer(SHORT + " recipe");
        assertTrue(lines.size() > 1);
        assertTrue(
            !lines.get(0)
                .startsWith("/"),
            "the first line introduces the list: " + lines.get(0));
    }

    /** What a player types after recipe; "at" only carries the chat buttons' revision. */
    private static Set<String> recipeSubcommands() {
        CommandNode<ICommandSender> recipe = dispatcher().getRoot()
            .getChild(FULL)
            .getChild(CommandModularRecipe.NAME);
        Set<String> names = new TreeSet<>();
        for (CommandNode<ICommandSender> child : recipe.getChildren()) {
            if (child instanceof LiteralCommandNode && !child.getName()
                .equals("at")) names.add(child.getName());
        }
        return names;
    }
}
