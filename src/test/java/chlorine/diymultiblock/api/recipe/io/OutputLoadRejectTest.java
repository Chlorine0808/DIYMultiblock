package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.decorator.BonusBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.PerPositionProbabilityDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RandomBlockOutputDecorator;

/**
 * Missing or empty fields used to reach errors.txt as a bare "null" (NPE) or an index error, or load and throw
 * from the tick that finished the recipe. Each is refused at load with a sentence naming the field.
 */
class OutputLoadRejectTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    private static void assertRefused(String mention, Runnable load) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, load::run);
        assertNotNull(e.getMessage());
        assertTrue(
            e.getMessage()
                .contains(mention),
            e.getMessage());
    }

    @Test
    void perPositionProbabilityNeedsChance() {
        assertRefused(
            "chance",
            () -> PerPositionProbabilityDecorator.fromJson(
                null,
                json("{ \"symbol\": \"L\", \"output\": { \"symbol\": \"L\", \"block\": \"minecraft:stone\" } }")));
    }

    @Test
    void perPositionProbabilityRefusesNullChance() {
        assertRefused(
            "chance",
            () -> PerPositionProbabilityDecorator.fromJson(
                null,
                json(
                    "{ \"chance\": null, \"symbol\": \"L\", \"output\": { \"symbol\": \"L\", \"block\": \"minecraft:stone\" } }")));
    }

    @Test
    void bonusBlockOutputNeedsChance() {
        assertRefused(
            "chance",
            () -> BonusBlockOutputDecorator.fromJson(
                null,
                json(
                    "{ \"outputs\": [ { \"type\": \"block\", \"symbol\": \"L\", \"block\": \"minecraft:stone\" } ] }")));
    }

    @Test
    void bonusBlockOutputRefusesNullChance() {
        assertRefused(
            "chance",
            () -> BonusBlockOutputDecorator.fromJson(
                null,
                json(
                    "{ \"chance\": null, \"outputs\": [ { \"type\": \"block\", \"symbol\": \"L\", \"block\": \"minecraft:stone\" } ] }")));
    }

    @Test
    void blockOutputNeedsSymbol() {
        assertRefused("symbol", () -> BlockOutput.fromJson(json("{ \"block\": \"minecraft:stone\" }")));
    }

    @Test
    void blockOutputRefusesNullAmount() {
        assertRefused(
            "amount",
            () -> BlockOutput
                .fromJson(json("{ \"symbol\": \"L\", \"block\": \"minecraft:stone\", \"amount\": null }")));
    }

    @Test
    void randomBlockOutputRefusesEmptySymbol() {
        assertRefused(
            "symbol",
            () -> RandomBlockOutputDecorator
                .fromJson(null, json("{ \"symbol\": \"\", \"outputs\": [ { \"block\": \"minecraft:stone\" } ] }")));
    }
}
