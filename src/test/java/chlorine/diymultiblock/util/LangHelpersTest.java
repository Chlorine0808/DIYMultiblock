package chlorine.diymultiblock.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("訳が無いときは英語の文で組み立てる")
class LangHelpersTest {

    @Test
    @DisplayName("lang に無いキーは英語の文に引数を入れて返す")
    void fallsBackToEnglish() {
        assertEquals(
            "Layer 2 has no rows",
            LangHelpers.localizeOr("diymultiblock.test.no_such_key", "Layer %s has no rows", 2));
    }
}
