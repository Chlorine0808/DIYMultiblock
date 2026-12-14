package chlorine.diymultiblock.common.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * A recipe with "forEach" becomes one recipe per combination of its variables (decisions E1-E7 of
 * design_decisions_post_release_2 and F1-F5 of design_decisions_post_release_10). The ore dictionary is handed in
 * as a list of names, so the expansion is tested without the game.
 */
class RecipeForEachTest {

    private static final Supplier<List<String>> ORES = () -> Arrays
        .asList("ingotIron", "ingotGold", "ingotCopper", "plateIron", "plateGold", "gearIron", "dustIron");

    private static JsonObject obj(String json) {
        return new JsonParser().parse(json.replace('\'', '"'))
            .getAsJsonObject();
    }

    private static List<String> names(RecipeForEach.Result result) {
        return result.recipes.stream()
            .map(
                r -> r.get("registryName")
                    .getAsString())
            .collect(Collectors.toList());
    }

    private static String ore(JsonObject recipe) {
        return recipe.getAsJsonArray("inputs")
            .get(0)
            .getAsJsonObject()
            .get("ore")
            .getAsString();
    }

    @Test
    void aListMakesOneRecipePerValueNamedAfterIt() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'press', 'forEach': { 'm': ['Iron', 'Gold'] }, 'inputs': [ { 'ore': 'plate{m}' } ] }"),
            ORES);

        assertEquals(Arrays.asList("press_Iron", "press_Gold"), names(result));
        assertEquals("plateGold", ore(result.recipes.get(1)));
        assertFalse(
            result.recipes.get(0)
                .has("forEach"));
        assertTrue(result.errors.isEmpty());
    }

    @Test
    void twoVariablesMakeEveryCombinationInTheOrderWritten() {
        RecipeForEach.Result result = RecipeForEach
            .expand(obj("{ 'registryName': 'r', 'forEach': { 'm': ['Iron', 'Gold'], 't': [1, 2] } }"), ORES);

        assertEquals(Arrays.asList("r_Iron_1", "r_Iron_2", "r_Gold_1", "r_Gold_2"), names(result));
    }

    @Test
    void aPatternGivesTheOreNamesAndAMaterialGivesWhatTheStarMatched() {
        RecipeForEach.Result names = RecipeForEach
            .expand(obj("{ 'registryName': 'r', 'forEach': { 'o': 'ingot*' }, 'name': '{o}' }"), ORES);
        RecipeForEach.Result materials = RecipeForEach
            .expand(obj("{ 'registryName': 'r', 'forEach': { 'm': { 'material': 'ingot*' } }, 'name': '{m}' }"), ORES);

        assertEquals(Arrays.asList("r_ingotCopper", "r_ingotGold", "r_ingotIron"), names(names));
        assertEquals(
            "Copper",
            materials.recipes.get(0)
                .get("name")
                .getAsString());
    }

    @Test
    void aCombinationWhoseOreNameIsMissingIsSkippedAndSaid() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'forEach': { 'm': { 'material': 'ingot*' } },"
                    + " 'inputs': [ { 'ore': 'plate{m}' } ] }"),
            ORES);

        assertEquals(Arrays.asList("r_Gold", "r_Iron"), names(result));
        assertEquals(1, result.skipped.size());
        assertTrue(
            result.skipped.get(0)
                .contains("plateCopper"),
            result.skipped.toString());
        assertTrue(result.errors.isEmpty());
    }

    @Test
    void anOreNameWithAlternativesNeedsOnlyOneOfThem() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'forEach': { 'm': ['Iron', 'Gold'] }, 'inputs': [ { 'ore': 'gear{m}|dust{m}' } ] }"),
            ORES);

        assertEquals(Arrays.asList("r_Iron"), names(result));
    }

    @Test
    void anOreNameWrittenWithoutAReferenceIsNotChecked() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj("{ 'registryName': 'r', 'forEach': { 'm': ['A'] }, 'inputs': [ { 'ore': 'plateNone' } ] }"),
            ORES);

        assertEquals(1, result.recipes.size());
    }

    @Test
    void exceptLeavesOutTheValuesNamed() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'forEach': { 'm': ['Iron', 'Gold', 'Tin'], 't': [1, 2] }, 'except': ['Gold', 2] }"),
            ORES);

        assertEquals(Arrays.asList("r_Iron_1", "r_Tin_1"), names(result));
    }

    @Test
    void overridesReplaceKeysForEveryValueTheyNameAndLaterOnesWin() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'duration': 100, 'forEach': { 'm': ['Iron', 'Gold', 'Platinum'] },"
                    + " 'overrides': [ { 'for': ['Gold', 'Platinum'], 'duration': 400 },"
                    + " { 'for': 'Platinum', 'duration': 800, 'name': 'p{m}' } ] }"),
            ORES);

        assertEquals(
            Arrays.asList(100, 400, 800),
            result.recipes.stream()
                .map(
                    r -> r.get("duration")
                        .getAsInt())
                .collect(Collectors.toList()));
        assertEquals(
            "pPlatinum",
            result.recipes.get(2)
                .get("name")
                .getAsString());
        assertFalse(
            result.recipes.get(0)
                .has("overrides"));
    }

    @Test
    void overridesAlsoTakeAnObjectKeyedByValue() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'duration': 1, 'forEach': { 'm': ['A', 'B'] }, 'overrides': { 'B': { 'duration': 2 } } }"),
            ORES);

        assertEquals(
            2,
            result.recipes.get(1)
                .get("duration")
                .getAsInt());
    }

    @Test
    void aReferenceThatIsTheWholeStringKeepsANumberANumber() {
        JsonObject recipe = RecipeForEach.expand(
            obj("{ 'registryName': 'r', 'forEach': { 't': [3] }, 'duration': '{t}', 'name': 'T{t}' }"),
            ORES).recipes.get(0);

        assertTrue(
            recipe.get("duration")
                .getAsJsonPrimitive()
                .isNumber());
        assertEquals(
            "T3",
            recipe.get("name")
                .getAsString());
    }

    @Test
    void anUnknownReferenceIsAnErrorAtItsKeyAndMakesNothing() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj("{ 'registryName': 'r', 'forEach': { 'm': ['A'] }, 'inputs': [ { 'ore': 'plate{n}' } ] }"),
            ORES);

        assertTrue(result.recipes.isEmpty());
        assertEquals(1, result.errors.size());
        assertEquals("inputs[0].ore", result.errors.get(0).key);
        assertTrue(result.errors.get(0).message.contains("{n}"), result.errors.get(0).message);
    }

    @Test
    void bracesThatAreNotAReferenceAreLeftAlone() {
        JsonObject recipe = RecipeForEach.expand(
            obj("{ 'registryName': 'r', 'forEach': { 'm': ['A'] }, 'nbt': '{display:{Name:\\'x\\'}}' }"),
            ORES).recipes.get(0);

        assertEquals(
            "{display:{Name:\"x\"}}",
            recipe.get("nbt")
                .getAsString());
    }

    @Test
    void anOverrideForAValueNoVariableTakesIsAnErrorButTheRestIsMade() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'forEach': { 'm': ['A', 'B'] }, 'overrides': [ { 'for': ['A', 'C'], 'x': 1 } ] }"),
            ORES);

        assertEquals(2, result.recipes.size());
        assertEquals(1, result.errors.size());
        assertEquals("overrides[0].for", result.errors.get(0).key);
    }

    @Test
    void anOverrideForAMaterialThisPackLacksIsNoError() {
        RecipeForEach.Result result = RecipeForEach.expand(
            obj(
                "{ 'registryName': 'r', 'forEach': { 'm': { 'material': 'ingot*' } },"
                    + " 'overrides': [ { 'for': ['Gold', 'Platinum'], 'x': 1 } ] }"),
            ORES);

        assertEquals(3, result.recipes.size());
        assertTrue(result.errors.isEmpty(), result.errors.toString());
    }

    @Test
    void aMaterialPatternNeedsExactlyOneStar() {
        RecipeForEach.Result result = RecipeForEach
            .expand(obj("{ 'registryName': 'r', 'forEach': { 'm': { 'material': '*ingot*' } } }"), ORES);

        assertTrue(result.recipes.isEmpty());
        assertEquals("forEach.m", result.errors.get(0).key);
    }

    @Test
    void aBadVariableNameIsAnError() {
        RecipeForEach.Result result = RecipeForEach
            .expand(obj("{ 'registryName': 'r', 'forEach': { 'a-b': ['A'] } }"), ORES);

        assertTrue(result.recipes.isEmpty());
        assertEquals("forEach.a-b", result.errors.get(0).key);
    }

    @Test
    void theOreDictionaryIsNotAskedWhenNothingNeedsIt() {
        Supplier<List<String>> refuse = () -> { throw new AssertionError("asked the ore dictionary"); };

        assertEquals(
            1,
            RecipeForEach
                .expand(obj("{ 'registryName': 'r', 'forEach': { 'm': ['A'] }, 'name': '{m}' }"), refuse).recipes
                    .size());
    }
}
