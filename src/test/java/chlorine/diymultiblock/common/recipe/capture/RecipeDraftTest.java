package chlorine.diymultiblock.common.recipe.capture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.BonusOutputDecorator;
import chlorine.diymultiblock.api.recipe.io.EnergyInput;
import chlorine.diymultiblock.api.recipe.io.IModularRecipeInput;
import chlorine.diymultiblock.api.recipe.io.IRecipeInput;
import chlorine.diymultiblock.api.recipe.parser.DecoratorParser;
import chlorine.diymultiblock.api.recipe.parser.RecipeParserRegistry;

/**
 * The draft holds plain JSON entries, so these tests need no item or fluid registry.
 * Items and fluids are covered by the in-game selftest.
 */
public class RecipeDraftTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text.replace('\'', '"'))
            .getAsJsonObject();
    }

    private static long amountOf(RecipeDraft draft, int number) {
        return draft.entry(number)
            .get("amount")
            .getAsLong();
    }

    @Test
    public void sameItemTwiceMergesIntoOneEntry() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'minecraft:stone','amount':3}"));
        draft.addInput(json("{'item':'minecraft:stone'}"));

        assertEquals(1, draft.size());
        assertEquals(4, amountOf(draft, 1));
    }

    @Test
    public void differentMetaStaysApart() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'minecraft:wool','meta':1}"));
        draft.addInput(json("{'item':'minecraft:wool'}"));

        assertEquals(2, draft.size());
    }

    @Test
    public void fluidsMergeByName() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'fluid':'water','amount':1000}"));
        draft.addInput(json("{'fluid':'water','amount':1000}"));

        assertEquals(1, draft.size());
        assertEquals(2000, amountOf(draft, 1));
    }

    // Mana writes its amount under "mana", not "amount".
    @Test
    public void manaMergesAndEditsUnderItsOwnKey() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'mana':300}"));
        draft.addInput(json("{'mana':200}"));

        assertEquals(1, draft.size());
        assertEquals(json("{'mana':500}"), draft.entry(1));

        draft.setAmount(1, 50);

        assertEquals(json("{'mana':50}"), draft.entry(1));
    }

    /**
     * Two full tanks pass the int range (run/ingame_check_result_2026-12-08.md H2-11). The sum is written as an
     * expression, which a recipe counts in long.
     */
    @Test
    public void mergeThatPassesIntWritesTheSumAsAnExpression() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'fluid':'water','amount':2000000000}"));
        draft.addInput(json("{'fluid':'water','amount':2000000000}"));
        draft.addInput(json("{'fluid':'water','amount':1}"));

        assertEquals(json("{'fluid':'water','amount':'4000000001'}"), draft.entry(1));
    }

    @Test
    public void numbersRunThroughInputsThenOutputs() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addInput(json("{'item':'b'}"));
        draft.addOutput(json("{'item':'c'}"));

        assertFalse(draft.isOutput(2));
        assertTrue(draft.isOutput(3));
        draft.setAmount(3, 7);
        assertEquals(7, amountOf(draft, 3));
        assertEquals(1, amountOf(draft, 2));
    }

    @Test
    public void removeShiftsLaterNumbers() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addInput(json("{'item':'b'}"));
        draft.addOutput(json("{'item':'c'}"));

        draft.remove(1);

        assertEquals(
            "b",
            draft.entry(1)
                .get("item")
                .getAsString());
        assertEquals(
            "c",
            draft.entry(2)
                .get("item")
                .getAsString());
        assertTrue(draft.isOutput(2));
    }

    // Chat buttons carry the revision, so a button from an older list cannot hit a shifted entry.
    @Test
    public void revisionChangesWhenNumbersShiftAndDiffersBetweenDrafts() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addInput(json("{'item':'b'}"));
        int listed = draft.getRevision();

        draft.setAmount(1, 5);
        draft.setDuration(40);
        draft.setEnergy(10, true);
        assertEquals(listed, draft.getRevision(), "edits that keep the numbers keep the revision");

        draft.remove(1);
        assertFalse(listed == draft.getRevision(), "remove shifts the numbers");

        RecipeDraft next = new RecipeDraft("g", 20);
        assertFalse(draft.getRevision() == next.getRevision(), "a new capture is a new list");
    }

    @Test
    public void badNumbersAndAmountsAreRefusedAndChangeNothing() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addOutput(json("{'item':'c'}"));
        JsonObject before = draft.toRecipeJson();

        assertThrows(IllegalArgumentException.class, () -> draft.setAmount(0, 1));
        assertThrows(IllegalArgumentException.class, () -> draft.setAmount(draft.size() + 1, 1));
        assertThrows(IllegalArgumentException.class, () -> draft.setAmount(1, 0));
        assertThrows(IllegalArgumentException.class, () -> draft.setAmount(1, -5));
        assertThrows(IllegalArgumentException.class, () -> draft.remove(-1));
        assertThrows(IllegalArgumentException.class, () -> draft.remove(draft.size() + 1));
        assertThrows(IllegalArgumentException.class, () -> draft.entry(0));
        assertThrows(IllegalArgumentException.class, () -> draft.setDuration(0));
        assertThrows(IllegalArgumentException.class, () -> draft.setEnergy(-1, true));

        assertEquals(before, draft.toRecipeJson());
    }

    @Test
    public void entryReturnsACopy() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));

        draft.entry(1)
            .addProperty("amount", 99);

        assertEquals(1, amountOf(draft, 1));
    }

    @Test
    public void itemAmountAbove64IsKept() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));

        draft.setAmount(1, 200);

        assertEquals(
            200,
            draft.toRecipeJson()
                .getAsJsonArray("inputs")
                .get(0)
                .getAsJsonObject()
                .get("amount")
                .getAsLong());
    }

    @Test
    public void energyIsLastInputAndZeroClearsIt() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addOutput(json("{'item':'c'}"));

        draft.setEnergy(100, true);

        JsonObject expected = new JsonObject();
        new EnergyInput(100, true).write(expected);
        JsonArray inputs = draft.toRecipeJson()
            .getAsJsonArray("inputs");
        assertEquals(2, inputs.size());
        assertEquals(expected, inputs.get(1));
        assertEquals(2, draft.size());

        draft.setEnergy(0, false);

        assertEquals(
            1,
            draft.toRecipeJson()
                .getAsJsonArray("inputs")
                .size());
        assertEquals(0, draft.getEnergy());
    }

    @Test
    public void energyOnlyDraftRefusesToSerialize() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.setEnergy(100, true);
        draft.remove(1);

        assertFalse(draft.hasEntries());
        assertThrows(IllegalStateException.class, draft::toRecipeJson);
    }

    @Test
    public void emptyDraftRefusesToSerialize() {
        assertThrows(IllegalStateException.class, () -> new RecipeDraft("g", 20).toRecipeJson());
    }

    @Test
    public void roundTripThroughTheParser() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addOutput(json("{'item':'minecraft:stone'}"));
        draft.setEnergy(50, true);
        draft.setDuration(40);

        JsonObject json = draft.toRecipeJson();
        ModularRecipe.Builder builder = ModularRecipe.builder()
            .recipeGroup("g")
            .registryName("x");
        for (Map.Entry<String, JsonElement> e : new ArrayList<>(json.entrySet())) {
            RecipeParserRegistry.parse(builder, e.getKey(), e.getValue());
        }
        IModularRecipe recipe = builder.build();

        assertEquals(40, recipe.getDuration());
        IRecipeInput input = recipe.getInputs()
            .get(0);
        assertTrue(input instanceof EnergyInput);
        assertEquals(50, ((EnergyInput) input).getAmount());
        assertTrue(input.isPerTick());
    }

    private static IModularRecipe parse(JsonObject json) {
        ModularRecipe.Builder builder = ModularRecipe.builder()
            .recipeGroup("g")
            .registryName("x");
        for (Map.Entry<String, JsonElement> e : new ArrayList<>(json.entrySet())) {
            if (!e.getKey()
                .equals("decorators")) RecipeParserRegistry.parse(builder, e.getKey(), e.getValue());
        }
        return DecoratorParser.parse(builder.build(), json.get("decorators"));
    }

    // Each chance output gets its own bonus, so outputs are drawn independently.
    @Test
    public void chanceOutputsMoveToOneBonusEach() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'mana':10}"));
        draft.addOutput(json("{'mana':100}"));
        draft.addOutput(json("{'gas':'hydrogen','amount':5}"));
        draft.setChance(2, 0.25);
        draft.setChance(3, 0.5);

        JsonObject json = draft.toRecipeJson();

        assertEquals(
            0,
            json.getAsJsonArray("outputs")
                .size());
        assertEquals(
            new JsonParser().parse(
                ("[{'type':'bonus','chance':0.25,'outputs':[{'mana':100}]},"
                    + "{'type':'bonus','chance':0.5,'outputs':[{'gas':'hydrogen','amount':5}]}]").replace('\'', '"')),
            json.get("decorators"));
        assertTrue(parse(json) instanceof BonusOutputDecorator);
    }

    @Test
    public void chanceOfOneIsAPlainOutputAgain() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addOutput(json("{'mana':100}"));
        draft.setChance(1, 0.5);
        draft.setChance(1, 1);

        JsonObject json = draft.toRecipeJson();

        assertFalse(json.has("decorators"));
        assertEquals(
            1,
            json.getAsJsonArray("outputs")
                .size());
        assertEquals(1.0, draft.getChance(1));
    }

    @Test
    public void chanceIsRefusedOnInputsAndOutsideTheRange() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'mana':10}"));
        draft.addOutput(json("{'mana':100}"));

        assertThrows(IllegalArgumentException.class, () -> draft.setChance(1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> draft.setChance(2, 0));
        assertThrows(IllegalArgumentException.class, () -> draft.setChance(2, 1.5));
        assertThrows(IllegalArgumentException.class, () -> draft.setChance(2, Double.NaN));
        assertEquals(1.0, draft.getChance(2));
    }

    @Test
    public void outputsWithDifferentChancesDoNotMerge() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addOutput(json("{'mana':100}"));
        draft.setChance(1, 0.5);
        draft.addOutput(json("{'mana':100}"));

        assertEquals(2, draft.size());
    }

    @Test
    public void catalystTogglesConsumeOnInputsOnly() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addOutput(json("{'item':'c'}"));

        draft.toggleCatalyst(1);
        assertEquals(json("{'item':'a','amount':1,'consume':false}"), draft.entry(1));

        draft.toggleCatalyst(1);
        assertEquals(json("{'item':'a','amount':1}"), draft.entry(1));

        assertThrows(IllegalArgumentException.class, () -> draft.toggleCatalyst(2));
    }

    private static final List<String> TICKET = List.of("nbt('display.Name') = 'Ticket'");

    private static DraftEntry ticket() {
        return DraftEntry.item(json("{'item':'minecraft:paper','meta':2}"), TICKET, false, List.of("paperAny"));
    }

    @Test
    public void capturedNbtIsMatchedExactlyByDefault() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(ticket());

        JsonObject entry = draft.entry(1);
        assertEquals(
            "exact",
            entry.get("nbtMatch")
                .getAsString());
        assertEquals(
            1,
            entry.getAsJsonArray("nbt")
                .size());
        assertEquals("exact", draft.getNbtMode(1));
    }

    @Test
    public void nbtModesRewriteNbtAndNbtMatch() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(ticket());
        draft.addOutput(ticket());

        draft.setNbtMode(1, "ignore");
        assertEquals(json("{'item':'minecraft:paper','meta':2,'amount':1}"), draft.entry(1));
        draft.setNbtMode(1, "none");
        assertEquals(json("{'item':'minecraft:paper','meta':2,'amount':1,'nbtMatch':'none'}"), draft.entry(1));
        draft.setNbtMode(1, "exact");
        assertEquals(ticket().json(), draft.entry(1));

        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(2, "none"));
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(1, "partial"));
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(9, "ignore"));
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(0, "ignore"));
    }

    @Test
    public void exactNeedsCapturedNbt() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(DraftEntry.item(json("{'item':'a'}"), null, true, List.of()));
        draft.addInput(json("{'fluid':'water'}"));

        assertTrue(draft.isNbtUnwritable(1));
        assertEquals("ignore", draft.getNbtMode(1));
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(1, "exact"));
        draft.setNbtMode(1, "none");
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(2, "none"));
    }

    /** run/ingame_check_release_2026-12-06.md H9: an enchanted sword was refused as if it had no NBT. */
    @Test
    public void exactOnUnwritableNbtSaysTheNbtCannotBeWritten() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(DraftEntry.item(json("{'item':'a'}"), null, true, List.of()));
        draft.addInput(DraftEntry.item(json("{'item':'b'}"), null, false, List.of()));

        String unwritable = assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(1, "exact"))
            .getMessage();
        String none = assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(2, "exact")).getMessage();

        assertTrue(unwritable.contains("cannot be written"), unwritable);
        assertTrue(none.contains("no NBT"), none);
    }

    @Test
    public void oreReplacesTheItemAndItsNbtAndCanBeUndone() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(ticket());
        draft.setAmount(1, 3);
        draft.toggleCatalyst(1);

        draft.setOre(1, "paperAny");
        assertEquals(json("{'ore':'paperAny','amount':3,'consume':false}"), draft.entry(1));
        assertEquals("paperAny", draft.getOre(1));
        assertThrows(IllegalArgumentException.class, () -> draft.setNbtMode(1, "ignore"));

        draft.setOre(1, null);
        JsonObject back = ticket().json();
        back.addProperty("amount", 3);
        back.addProperty("consume", false);
        assertEquals(back, draft.entry(1));
        assertEquals(List.of("paperAny"), draft.getOreNames(1));
    }

    @Test
    public void oreIsForItemInputsOnly() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'fluid':'water'}"));
        draft.addOutput(ticket());

        assertThrows(IllegalArgumentException.class, () -> draft.setOre(1, "x"));
        assertThrows(IllegalArgumentException.class, () -> draft.setOre(2, "x"));
    }

    @Test
    public void addAppendsMergesAndShiftsTheRevision() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.addInput(json("{'item':'a'}"));
        draft.addOutput(json("{'item':'c'}"));
        int listed = draft.getRevision();

        draft.add(false, ResourceEntries.json("mana", null, 100, false, false));
        draft.add(false, ResourceEntries.json("mana", null, 50, false, false));

        assertEquals(3, draft.size());
        assertFalse(draft.isOutput(2), "an added input goes before the outputs");
        assertEquals(json("{'mana':150}"), draft.entry(2));
        assertFalse(listed == draft.getRevision());
    }

    // The keys must be the ones the recipe parsers read.
    @Test
    public void addedKindsRoundTripThroughTheParser() {
        RecipeDraft draft = new RecipeDraft("g", 20);
        draft.add(false, ResourceEntries.json("mana", null, 100, true, false));
        draft.add(false, ResourceEntries.json("gas", "hydrogen", 5, false, false));
        draft.add(false, ResourceEntries.json("essentia", "ignis", 8, false, false));
        draft.add(false, ResourceEntries.json("vis", "aer", 2, true, false));
        draft.add(true, ResourceEntries.json("mana", null, 10, false, true));

        IModularRecipe recipe = parse(draft.toRecipeJson());

        List<String> kinds = new ArrayList<>();
        for (IRecipeInput input : recipe.getInputs()) {
            kinds.add(((IModularRecipeInput) input).getPortType() + (input.isPerTick() ? "/t" : ""));
        }
        assertEquals(List.of("MANA/t", "GAS", "ESSENTIA", "VIS/t"), kinds);
        assertEquals(
            1,
            recipe.getOutputs()
                .size());
    }
}
