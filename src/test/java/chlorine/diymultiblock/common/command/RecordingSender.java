package chlorine.diymultiblock.common.command;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

/** An operator console that keeps what it is told, without formatting codes. */
final class RecordingSender implements ICommandSender {

    final List<String> lines = new ArrayList<>();

    @Override
    public String getCommandSenderName() {
        return "recorder";
    }

    @Override
    public IChatComponent func_145748_c_() {
        return null;
    }

    @Override
    public void addChatMessage(IChatComponent message) {
        lines.add(EnumChatFormatting.getTextWithoutFormattingCodes(message.getUnformattedText()));
    }

    @Override
    public boolean canCommandSenderUseCommand(int level, String command) {
        return true;
    }

    @Override
    public ChunkCoordinates getPlayerCoordinates() {
        return new ChunkCoordinates(0, 0, 0);
    }

    @Override
    public World getEntityWorld() {
        return null;
    }
}
