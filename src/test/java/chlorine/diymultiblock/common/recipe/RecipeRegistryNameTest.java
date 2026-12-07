package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A recipe without a usable name was dropped: a missing name, or one of only Japanese letters, left an empty
 * registryName (run/docs_audit_2026-12-07.md DC8).
 */
class RecipeRegistryNameTest {

    private static List<String> names(String... jsons) {
        List<JsonObject> list = new ArrayList<>();
        for (String text : jsons) {
            list.add(
                new JsonParser().parse(text.replace('\'', '"'))
                    .getAsJsonObject());
        }
        MachineryRecipeLoader.assignRegistryNames(list);
        List<String> names = new ArrayList<>();
        for (JsonObject json : list) {
            names.add(
                json.get("registryName")
                    .getAsString());
        }
        return names;
    }

    @Test
    void registryNameIsKept() {
        assertEquals(List.of("mine"), names("{'registryName':'mine','name':'Other'}"));
    }

    @Test
    void nameIsMadeSafe() {
        assertEquals(List.of("iron_plate"), names("{'name':'Iron Plate!'}"));
    }

    @Test
    void japaneseNameIsKept() {
        assertEquals(List.of("鉄の板"), names("{'name':'鉄の板'}"));
    }

    @Test
    void missingNameComesFromGroupAndPosition() {
        assertEquals(
            List.of("crusher_1", "named", "crusher_3", "press_1"),
            names(
                "{'group':'crusher'}",
                "{'group':'crusher','name':'named'}",
                "{'group':'crusher'}",
                "{'group':'press'}"));
    }

    @Test
    void nameThatCleansToNothingIsGenerated() {
        assertEquals(List.of("crusher_1"), names("{'group':'crusher','name':'!!!'}"));
    }

    @Test
    void generatedNameAvoidsATakenOne() {
        assertEquals(
            List.of("crusher_2", "crusher_2_2"),
            names("{'group':'crusher','registryName':'crusher_2'}", "{'group':'crusher'}"));
    }
}
