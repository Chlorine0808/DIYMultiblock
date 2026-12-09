package chlorine.diymultiblock.api.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import chlorine.diymultiblock.util.GameTranslator;

/**
 * The biome condition's NEI line, in the editor preview's shape (C14):
 * names and tags as written, then temp[min, max] and humid[min, max], an open end left blank.
 * Outside the game the leading word comes back as its lang key.
 */
class BiomeDescriptionTest {

    @Test
    void namesAndTagsFollowTheTranslatedWord() {
        assertEquals(
            "diymultiblock.condition.biome.base plains desert HOT",
            GameTranslator.resolve(
                new BiomeCondition(Arrays.asList("plains", "desert"), Collections.singletonList("HOT")).describe()));
    }

    @Test
    void rangesLeaveAnOpenEndBlank() {
        assertEquals(
            "diymultiblock.condition.biome.base temp[0.5, ] humid[, 0.3]",
            GameTranslator.resolve(
                new BiomeCondition(Collections.emptyList()).withTemp(0.5, null)
                    .withHumid(null, 0.3)
                    .describe()));
    }
}
