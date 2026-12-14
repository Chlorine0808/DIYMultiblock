package chlorine.diymultiblock.client.nei.modular.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.util.EnumChatFormatting;

import org.junit.jupiter.api.Test;

/**
 * The tooltip notes on an NEI item or fluid, for the marks the editor's preview puts on
 * its labels (C14): "/t", "/20t" and "(catalyst)". Outside the game a note is its lang key.
 */
class IoNotesTest {

    private static final String G = EnumChatFormatting.GRAY.toString();

    @Test
    void aPlainOnceConsumedInputHasNoNotes() {
        assertEquals(Collections.emptyList(), IoNotes.of(0, true));
    }

    @Test
    void everyTickAndNotConsumedAreBothNoted() {
        assertEquals(
            Arrays.asList(G + "diymultiblock.nei.per_tick", G + "diymultiblock.nei.catalyst"),
            IoNotes.of(1, false));
    }

    @Test
    void aLongerIntervalIsNotedAsSuch() {
        assertEquals(Collections.singletonList(G + "diymultiblock.nei.per_interval"), IoNotes.of(20, true));
    }
}
