package chlorine.diymultiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * ブロックとアイテムの翻訳キーが modid を挟み、両言語に揃っていることの検証。
 *
 * 翻訳キーは全 mod で 1 つの名前空間を共有する。modular_ を外した登録名（item_input など）を
 * そのままキーにすると、ほかの mod の tile.item_input.name と重なりうる。そのため
 * キーは tile.diymultiblock.item_input.name の形にする（run/rename_table.md §4）。
 * キーが無くても例外は出ず、生のキーが画面に出るだけなので、ここで突き合わせる。
 */
@DisplayName("ブロックとアイテムの翻訳キー")
public class RegistryLangCoverageTest {

    private static final String[] LANGUAGES = { "en_US", "ja_JP" };

    @Test
    @DisplayName("翻訳名は modid を挟む")
    public void test翻訳名はmodidを挟む() {
        assertEquals("diymultiblock.item_input", Reference.unlocalizedName("item_input"));
    }

    @Test
    @DisplayName("すべてのブロックに両言語の名前がある")
    public void testブロックの名前がある() throws IOException {
        for (String language : LANGUAGES) {
            Map<String, String> entries = load(language);
            List<String> missing = new ArrayList<>();
            for (RegistryNames block : RegistryNames.values()) {
                String key = blockKey(block.name);
                if (!entries.containsKey(key)) missing.add(key);
            }
            assertTrue(missing.isEmpty(), () -> language + ".lang に無い: " + missing);
        }
    }

    @Test
    @DisplayName("tile. と item. のキーはすべて modid を挟む")
    public void testキーは名前空間に入っている() throws IOException {
        for (String language : LANGUAGES) {
            List<String> bare = load(language).keySet()
                .stream()
                .filter(k -> k.startsWith("tile.") || k.startsWith("item."))
                .filter(k -> !k.startsWith("tile.diymultiblock.") && !k.startsWith("item.diymultiblock."))
                .collect(Collectors.toList());
            assertTrue(bare.isEmpty(), () -> language + ".lang に modid の無いキー: " + bare);
        }
    }

    @Test
    @DisplayName("両言語の tile. と item. のキーが同じ")
    public void test両言語のキーが同じ() throws IOException {
        assertEquals(registryKeys("en_US"), registryKeys("ja_JP"));
    }

    // ME ports name the stack with a ".me" suffix (their ItemBlock appends it).
    private static String blockKey(String name) {
        String base = "tile." + Reference.unlocalizedName(name);
        return name.endsWith("_me") ? base + ".me.name" : base + ".name";
    }

    private static Set<String> registryKeys(String language) throws IOException {
        return load(language).keySet()
            .stream()
            .filter(k -> k.startsWith("tile.") || k.startsWith("item."))
            .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Map<String, String> load(String language) throws IOException {
        String path = "/assets/diymultiblock/lang/" + language + ".lang";
        Map<String, String> entries = new TreeMap<>();
        try (InputStream in = RegistryLangCoverageTest.class.getResourceAsStream(path)) {
            assertNotNull(in, () -> path + " が読めない");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int split = line.indexOf('=');
                if (split <= 0) continue;
                entries.put(line.substring(0, split), line.substring(split + 1));
            }
        }
        return entries;
    }
}
