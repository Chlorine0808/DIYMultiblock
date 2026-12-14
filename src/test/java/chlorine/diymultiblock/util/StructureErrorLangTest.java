package chlorine.diymultiblock.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Structure error keys must exist in both languages and take the same arguments. */
@DisplayName("構造のエラー文の lang")
class StructureErrorLangTest {

    private static final String PREFIX = "diymultiblock.structure.error.";
    private static final Pattern ARG = Pattern.compile("%s");

    @Test
    @DisplayName("ja_JP と en_US に同じキーがあり，%s の数が揃う")
    void bothLanguagesAgree() throws IOException {
        Map<String, String> en = errors("en_US");
        Map<String, String> ja = errors("ja_JP");
        assertFalse(en.isEmpty());
        assertEquals(en.keySet(), ja.keySet());
        for (String key : en.keySet()) {
            assertEquals(count(en.get(key)), count(ja.get(key)), key);
        }
    }

    private static Map<String, String> errors(String lang) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        try (InputStream in = StructureErrorLangTest.class
            .getResourceAsStream("/assets/diymultiblock/lang/" + lang + ".lang")) {
            assertTrue(in != null, lang);
            int n;
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
            for (String line : new String(buf.toByteArray(), StandardCharsets.UTF_8).split("\n")) {
                int eq = line.indexOf('=');
                if (line.startsWith(PREFIX) && eq > 0) out.put(
                    line.substring(0, eq),
                    line.substring(eq + 1)
                        .trim());
            }
        }
        return out;
    }

    private static int count(String text) {
        Matcher m = ARG.matcher(text);
        int n = 0;
        while (m.find()) n++;
        return n;
    }
}
