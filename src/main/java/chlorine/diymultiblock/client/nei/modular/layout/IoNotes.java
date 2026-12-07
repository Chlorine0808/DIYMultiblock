package chlorine.diymultiblock.client.nei.modular.layout;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/** Tooltip notes for an NEI item or fluid: how often it is paid and whether it is kept. */
public final class IoNotes {

    private IoNotes() {}

    public static List<String> of(int interval, boolean consume) {
        List<String> notes = new ArrayList<>();
        if (interval == 1) notes.add(note("diymultiblock.nei.per_tick"));
        else if (interval > 1) notes.add(note("diymultiblock.nei.per_interval", interval));
        if (!consume) notes.add(note("diymultiblock.nei.catalyst"));
        return notes;
    }

    private static String note(String key, Object... args) {
        return EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(key, args);
    }
}
