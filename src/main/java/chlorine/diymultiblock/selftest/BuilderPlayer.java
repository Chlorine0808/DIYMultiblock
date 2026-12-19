package chlorine.diymultiblock.selftest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;

/**
 * The player of a selftest survival build: carries the items in its own inventory, as a real builder does, and keeps
 * what the build says to it, one list per click. A shared fake player would drop the chat and keep the buckets of an
 * earlier build.
 */
final class BuilderPlayer extends FakePlayer {

    private static final GameProfile PROFILE = new GameProfile(
        UUID.fromString("5e1f7e57-0000-4000-8000-0000000b0110"),
        "[DMB selftest builder]");

    /** One list per click; {@link #nextClick} opens the next. */
    final List<List<String>> clicks = new ArrayList<>();

    BuilderPlayer(WorldServer world) {
        super(world, PROFILE);
    }

    void nextClick() {
        clicks.add(new ArrayList<>());
    }

    @Override
    public void addChatMessage(IChatComponent message) {
        record(message);
    }

    @Override
    public void addChatComponentMessage(IChatComponent message) {
        record(message);
    }

    private void record(IChatComponent message) {
        if (clicks.isEmpty()) nextClick();
        clicks.get(clicks.size() - 1)
            .add(message.getUnformattedText());
    }
}
