package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.Test;

/**
 * The scanner reports its outcome as lang keys, so the chat text follows the player's language.
 * A missing key shows up in chat as the raw key, so both lang files must hold every one.
 */
class ScanResultLangTest {

    private static final String[] KEYS = { StructureScanner.KEY_SAVED, StructureScanner.KEY_SAVED_WITH_OVERFLOW,
        StructureScanner.KEY_WRITE_FAILED };

    @Test
    void everyOutcomeKeyHasTextInBothLanguages() throws IOException {
        for (String language : new String[] { "en_US", "ja_JP" }) {
            Properties lang = load(language);
            for (String key : KEYS) {
                String text = lang.getProperty(key);
                assertTrue(text != null, language + ".lang has no '" + key + "'");
                assertFalse(text.isEmpty(), language + ".lang has an empty '" + key + "'");
            }
        }
    }

    private static Properties load(String language) throws IOException {
        Properties props = new Properties();
        try (InputStream in = ScanResultLangTest.class
            .getResourceAsStream("/assets/diymultiblock/lang/" + language + ".lang")) {
            props.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return props;
    }
}
