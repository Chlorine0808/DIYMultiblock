package chlorine.diymultiblock.client.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * NEI のハンドラ ID は NEI の設定（並びや非表示）に保存されるので、ほかの mod と重ならず、
 * 構造とレシピのあいだでも重ならない名前にする。
 */
@DisplayName("NEI のハンドラ ID")
class NEIHandlerIdsTest {

    @Test
    @DisplayName("構造のハンドラは diymultiblock_structure_ で始まる")
    void structure() {
        assertEquals("diymultiblock_structure_crusher", NEIHandlerIds.structure("crusher"));
    }

    @Test
    @DisplayName("レシピのハンドラは diymultiblock_recipe_ で始まる")
    void recipe() {
        assertEquals("diymultiblock_recipe_crusher", NEIHandlerIds.recipe("crusher"));
    }

    @Test
    @DisplayName("structure_ で始まるレシピのグループが構造の ID と重ならない")
    void recipeGroupCannotPoseAsStructure() {
        // The old ids were modular_structure_<s> and modular_<group>, so group structure_x equalled structure x.
        assertNotEquals(NEIHandlerIds.structure("x"), NEIHandlerIds.recipe("structure_x"));
    }

    @Test
    @DisplayName("構造 IO のページの ID は、io という名前の構造体と重ならない")
    void structureIoCannotPoseAsAStructure() {
        assertNotEquals(NEIHandlerIds.structure("io"), NEIHandlerIds.structureIo());
    }
}
