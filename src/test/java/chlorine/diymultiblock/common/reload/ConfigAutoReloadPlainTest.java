package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.EnumChatFormatting;

import org.junit.jupiter.api.Test;

/**
 * The auto-reload log line drops chat formatting without EnumChatFormatting's client-only stripper, which crashed the
 * dedicated server on the first reload (selftest, 2026-12-07).
 */
class ConfigAutoReloadPlainTest {

    @Test
    void stripsColoursAndStyles() {
        String text = EnumChatFormatting.GREEN + "Reloaded "
            + EnumChatFormatting.BOLD
            + "a.json"
            + EnumChatFormatting.RESET;

        assertEquals("Reloaded a.json", ConfigAutoReload.plain(text));
    }

    @Test
    void keepsTextWithoutCodes() {
        assertEquals("50% done", ConfigAutoReload.plain("50% done"));
    }
}
