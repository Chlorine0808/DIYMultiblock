package chlorine.diymultiblock.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.structure.core.IStructureEntry;
import chlorine.diymultiblock.api.structure.io.StructureJsonReader;

/**
 * A misspelled slice_count('body') read 0 without a word (S2). It is only a mistake when no machine that can run the
 * recipe has the name: recipes are shared by structures, and one of them having it is enough.
 */
class SliceNameCheckTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text.replace('`', '"'))
            .getAsJsonObject();
    }

    private static IStructureEntry structure(String name, String extra, String layers) {
        return StructureJsonReader
            .readFile(json("{`name`:`" + name + "`," + extra + "`layers`:[" + layers + ",{`rows`:[`Q`]}]}")).structures
                .get(name);
    }

    private static final String BODY = "{`name`:`body`,`rows`:[`A`],`repeat`:{`min`:1,`max`:3}}";
    private static final String UNNAMED = "{`rows`:[`A`],`repeat`:{`min`:1,`max`:3}}";
    private static final String PLAIN = "{`rows`:[`A`]}";

    private static final IStructureEntry TOWER = structure("tower", "`recipeGroup`:`G`,", BODY);
    private static final IStructureEntry FLAT = structure("flat", "`recipeGroup`:`G`,", PLAIN);

    private static Map<String, String> inRecipe(String amount, String group, IStructureEntry... structures) {
        Collection<IStructureEntry> all = Arrays.asList(structures);
        return SliceNameCheck.unknownInRecipe(json("{`outputs`:[{`item`:`x`,`amount`:`" + amount + "`}]}"), group, all);
    }

    @Test
    void aNameNoStructureOfTheGroupHasIsFoundWithItsKey() {
        assertEquals(
            Collections.singletonMap("bdy", "outputs[0].amount"),
            inRecipe("1 + slice_count('bdy') * 2", "G", TOWER, FLAT));
    }

    @Test
    void oneStructureWithTheNameIsEnough() {
        assertEquals(Collections.emptyMap(), inRecipe("slice_count('body')", "G", FLAT, TOWER));
        assertEquals(Collections.emptyMap(), inRecipe("slice_count('body')", "g", TOWER));
        assertEquals(Collections.emptyMap(), inRecipe("slice_count", "G", FLAT));
    }

    @Test
    void aGroupWithoutAMachineSaysNothing() {
        assertEquals(Collections.emptyMap(), inRecipe("slice_count('bdy')", "other", TOWER));
        IStructureEntry side = StructureJsonReader
            .readFile(json("{`name`:`side`,`layers`:[{`rows`:[`A`]}]}")).structures.get("side");
        assertEquals(Collections.emptyMap(), inRecipe("slice_count('bdy')", "default", side));
    }

    @Test
    void anUnnamedRepeatGoesByItsLayer() {
        IStructureEntry unnamed = structure("u", "", UNNAMED);
        assertEquals(Collections.emptyMap(), inRecipe("slice_count('layer 0')", "default", unnamed));
        assertEquals(
            Collections.singletonMap("layer 1", "outputs[0].amount"),
            inRecipe("slice_count('layer 1')", "default", unnamed));
    }

    @Test
    void aMentionInACommentIsNoCall() {
        JsonObject recipe = json("{`_comment`:`slice_count('bdy')`,`name`:`slice_count('bdy')`}");
        assertEquals(
            Collections.emptyMap(),
            SliceNameCheck.unknownInRecipe(recipe, "G", Collections.singletonList(FLAT)));
    }

    @Test
    void aStructureIsHeldToItsOwnNames() {
        List<String> keys = Arrays.asList("speedMultiplier", "batchMax");
        for (String key : keys) {
            assertEquals(
                Collections.singletonMap("bdy", key),
                SliceNameCheck.unknownInStructure(structure("s", "`" + key + "`:`1 + slice_count('bdy')`,", BODY)));
        }
        assertEquals(
            Collections.emptyMap(),
            SliceNameCheck.unknownInStructure(structure("s", "`speedMultiplier`:`slice_count('body')`,", BODY)));
        assertEquals(
            Collections.singletonMap("bdy", "periodic[0].actions[0]"),
            SliceNameCheck.unknownInStructure(
                structure(
                    "s",
                    "`variables`:{`v`:0},`periodic`:[{`interval`:20,`actions`:[`var('v') = slice_count('bdy')`]}],",
                    BODY)));
    }
}
