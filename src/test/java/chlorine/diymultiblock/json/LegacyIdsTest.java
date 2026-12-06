package chlorine.diymultiblock.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/**
 * 改名前の ID（okmodular:・omoshiroikamo:）を書いた JSON を読み替えることの検証。
 *
 * modid を変えたので、OK Modular 時代の設定と、分離前の OmoshiroiKamo の machinery から移ってくる
 * 設定には旧 ID が残っている。読み替えないと構造やレシピが黙って壊れる。読み替えるたびに
 * 旧 ID ごとに 1 回だけ警告し、ファイルを直すよう新 ID を案内する（JsonKeyRenames と同じ方式）。
 */
@DisplayName("旧 ID の読み替え")
class LegacyIdsTest {

    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    void captureWarnings() {
        LegacyIds.resetWarnings();
        LegacyIds.sink = warnings::add;
    }

    @AfterEach
    void restore() {
        LegacyIds.resetWarnings();
    }

    @Test
    @DisplayName("modid だけ変わる ID は名前と meta を保つ")
    void modidOnly() {
        assertEquals("diymultiblock:casing_plain:3", LegacyIds.upgrade("okmodular:casing_plain:3"));
        assertEquals("diymultiblock:casing_reinforced:*", LegacyIds.upgrade("okmodular:casing_reinforced:*"));
        assertEquals("diymultiblock:wrench", LegacyIds.upgrade("okmodular:wrench"));
    }

    @Test
    @DisplayName("名前も変わる ID は新しい名前になる")
    void renamed() {
        assertEquals("diymultiblock:item_input:2", LegacyIds.upgrade("okmodular:modular_item_input:2"));
        assertEquals("diymultiblock:machine_controller", LegacyIds.upgrade("okmodular:modular_machine_controller"));
        assertEquals("diymultiblock:redstone_output", LegacyIds.upgrade("okmodular:modular_redstone_output"));
        assertEquals("diymultiblock:machine_blueprint", LegacyIds.upgrade("okmodular:machineBlueprint"));
    }

    @Test
    @DisplayName("流体ブロックは fluid_<素材> になる")
    void fluidBlocks() {
        assertEquals("diymultiblock:fluid_helium", LegacyIds.upgrade("okmodular:tile.gas.helium"));
        assertEquals("diymultiblock:fluid_oil:0", LegacyIds.upgrade("okmodular:tile.liquid.oil:0"));
    }

    @Test
    @DisplayName("omoshiroikamo: は machinery の ID だけを受ける")
    void omoshiroikamoMachineryOnly() {
        assertEquals("diymultiblock:item_output", LegacyIds.upgrade("omoshiroikamo:modular_item_output"));
        assertEquals("diymultiblock:casing_plain:4", LegacyIds.upgrade("omoshiroikamo:modular_machine_casing:4"));
        assertEquals("diymultiblock:structure_wand", LegacyIds.upgrade("omoshiroikamo:structure_wand"));
        // Blocks of OmoshiroiKamo's other modules stay where they are.
        assertEquals("omoshiroikamo:roost", LegacyIds.upgrade("omoshiroikamo:roost"));
    }

    @Test
    @DisplayName("表に無い ID は触らない")
    void othersUntouched() {
        assertEquals("minecraft:stone:1", LegacyIds.upgrade("minecraft:stone:1"));
        assertEquals("diymultiblock:item_input", LegacyIds.upgrade("diymultiblock:item_input"));
        assertEquals("air", LegacyIds.upgrade("air"));
        assertEquals("okmodularish:thing", LegacyIds.upgrade("okmodularish:thing"));
        assertTrue(warnings.isEmpty(), () -> "触っていないのに警告した: " + warnings);
    }

    @Test
    @DisplayName("文字列の中に埋まった ID も読み替える")
    void embedded() {
        assertEquals(
            "count('diymultiblock:item_input') > 1",
            LegacyIds.upgrade("count('okmodular:modular_item_input') > 1"));
    }

    @Test
    @DisplayName("JSON の値を深さによらず読み替え、キーは触らない")
    void walksJson() {
        JsonElement json = new JsonParser().parse(
            "{\"mappings\":{\"P\":\"okmodular:casing_plain:0\",\"okmodular:x\":[\"okmodular:modular_item_input\","
                + "{\"block\":\"omoshiroikamo:modular_energy_input\"}]},\"duration\":20}");
        LegacyIds.upgrade(json);
        assertEquals(
            "{\"mappings\":{\"P\":\"diymultiblock:casing_plain:0\",\"okmodular:x\":[\"diymultiblock:item_input\","
                + "{\"block\":\"diymultiblock:energy_input\"}]},\"duration\":20}",
            json.toString());
    }

    @Test
    @DisplayName("警告は旧 ID ごとに 1 回で、新 ID を案内する")
    void warnsOncePerOldId() {
        LegacyIds.upgrade("okmodular:modular_item_input:0");
        LegacyIds.upgrade("okmodular:modular_item_input:5");
        LegacyIds.upgrade("okmodular:casing_plain");
        assertEquals(2, warnings.size(), warnings::toString);
        assertTrue(
            warnings.get(0)
                .contains("diymultiblock:item_input"),
            warnings.get(0));

        LegacyIds.resetWarnings();
        LegacyIds.upgrade("okmodular:modular_item_input");
        assertEquals(3, warnings.size(), "reload の後はもう一度警告する");
    }
}
