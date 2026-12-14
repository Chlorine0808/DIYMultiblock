package chlorine.diymultiblock.common.reload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class ConfigChangeFilterTest {

    @Test
    void jsonFilesAnywhereBelowTheRootAreReloadable() {
        assertTrue(ConfigChangeFilter.isReloadable("recipes/foo.json"));
        assertTrue(ConfigChangeFilter.isReloadable("recipes/captured/foo.JSON"));
        assertTrue(ConfigChangeFilter.isReloadable("tiers.json"));
    }

    @Test
    void theDumpFolderIsIgnoredBecauseTheGameWritesThere() {
        assertFalse(ConfigChangeFilter.isReloadable("dump/items.json"));
        assertFalse(ConfigChangeFilter.isReloadable("dump/load_errors.json"));
        assertTrue(ConfigChangeFilter.isReloadable("dumpster/a.json"));
    }

    @Test
    void theDumpFolderItselfIsNotWatched() {
        assertTrue(ConfigChangeFilter.isIgnoredFolder("dump"));
        assertTrue(ConfigChangeFilter.isIgnoredFolder("dump/sub"));
        assertFalse(ConfigChangeFilter.isIgnoredFolder("recipes"));
        assertFalse(ConfigChangeFilter.isIgnoredFolder("dumpster"));
    }

    @Test
    void otherFilesAreIgnored() {
        assertFalse(ConfigChangeFilter.isReloadable("recipes/errors.txt"));
        assertFalse(ConfigChangeFilter.isReloadable("structures/a.json.bak"));
        assertFalse(ConfigChangeFilter.isReloadable("editor.html"));
    }

    @Test
    void theSummaryListsFewNamesAndCountsTheRest() {
        assertEquals("a.json", ConfigChangeFilter.summary(Arrays.asList("a.json")));
        assertEquals("a.json, b.json, c.json", ConfigChangeFilter.summary(Arrays.asList("a.json", "b.json", "c.json")));
        assertEquals(
            "a.json, b.json, c.json +2 more",
            ConfigChangeFilter.summary(Arrays.asList("a.json", "b.json", "c.json", "d.json", "e.json")));
    }
}
