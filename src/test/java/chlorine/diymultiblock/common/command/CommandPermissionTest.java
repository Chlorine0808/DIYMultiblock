package chlorine.diymultiblock.common.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.command.ICommandSender;

import org.junit.jupiter.api.Test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;

/**
 * In 1.7.10 EntityPlayerMP.canCommandSenderUseCommand refuses a non-operator every command but tell,
 * help and me, whatever the level. Asking it for a level-0 command dropped /dmb for every non-operator.
 */
class CommandPermissionTest {

    /** A player who is not an operator, as 1.7.10 answers for one. */
    private static final class NonOperator extends RecordingSender {

        @Override
        public boolean canCommandSenderUseCommand(int level, String command) {
            return false;
        }
    }

    private static CommandNode<ICommandSender> dmb() {
        CommandDispatcher<ICommandSender> dispatcher = new CommandDispatcher<>();
        ModCommands.roots()
            .forEach(dispatcher::register);
        return dispatcher.getRoot()
            .getChild("dmb");
    }

    @Test
    void nonOperatorCanUseTheRoot() {
        assertTrue(dmb().canUse(new NonOperator()));
    }

    @Test
    void nonOperatorCanUseALevelZeroSubcommand() {
        assertTrue(
            dmb().getChild("hand")
                .canUse(new NonOperator()));
    }

    @Test
    void nonOperatorCannotUseALevelTwoSubcommand() {
        assertFalse(
            dmb().getChild("reload")
                .canUse(new NonOperator()));
    }
}
