package chlorine.diymultiblock.api.recipe.io;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.decorator.BonusBlockOutputDecorator;
import chlorine.diymultiblock.api.recipe.decorator.PerPositionProbabilityDecorator;
import chlorine.diymultiblock.api.recipe.decorator.RandomBlockOutputDecorator;

/**
 * A block output's meta must be a number. "modid:name:*" used to load and then threw a NumberFormatException
 * from the tick that finished the recipe, and the saved "output pending" state made every restart throw again.
 * The wildcard only means something for replace, BlockInput and StructureOutput. A negative meta means nothing
 * either, and is refused with it.
 */
class BlockOutputMetaRejectTest {

    private static JsonObject json(String text) {
        return new JsonParser().parse(text)
            .getAsJsonObject();
    }

    private static String output(String block) {
        return "{ \"symbol\": \"L\", \"block\": \"" + block + "\" }";
    }

    @Test
    void aWildcardMetaIsRefusedAtLoad() {
        IllegalArgumentException e = assertThrows(
            IllegalArgumentException.class,
            () -> BlockOutput.fromJson(json(output("minecraft:wool:*"))));

        assertTrue(
            e.getMessage()
                .contains("minecraft:wool:*"),
            e.getMessage());
    }

    @Test
    void anyNonNumericMetaIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> BlockOutput.fromJson(json(output("minecraft:wool:red"))));
    }

    @Test
    void aNegativeMetaIsRefused() {
        IllegalArgumentException e = assertThrows(
            IllegalArgumentException.class,
            () -> BlockOutput.fromJson(json(output("minecraft:wool:-1"))));

        assertTrue(
            e.getMessage()
                .contains("minecraft:wool:-1"),
            e.getMessage());
    }

    @Test
    void numericAndMissingMetaStillLoad() {
        assertDoesNotThrow(() -> BlockOutput.fromJson(json(output("minecraft:wool:5"))));
        assertDoesNotThrow(() -> BlockOutput.fromJson(json(output("minecraft:wool:0"))));
        assertDoesNotThrow(() -> BlockOutput.fromJson(json(output("minecraft:wool"))));
    }

    @Test
    void anOutputWithNoBlockStillLoads() {
        assertDoesNotThrow(
            () -> BlockOutput.fromJson(json("{ \"symbol\": \"L\", \"replace\": \"minecraft:wool:*\" }")));
    }

    @Test
    void randomBlockOutputRefusesItInsideItsOutputs() {
        assertThrows(
            IllegalArgumentException.class,
            () -> RandomBlockOutputDecorator
                .fromJson(null, json("{ \"symbol\": \"L\", \"outputs\": [ { \"block\": \"minecraft:wool:*\" } ] }")));
    }

    @Test
    void perPositionProbabilityRefusesItInsideItsOutput() {
        assertThrows(
            IllegalArgumentException.class,
            () -> PerPositionProbabilityDecorator.fromJson(
                null,
                json("{ \"chance\": 0.5, \"symbol\": \"L\", \"output\": " + output("minecraft:wool:*") + " }")));
    }

    @Test
    void bonusBlockOutputRefusesItInsideItsOutputs() {
        assertThrows(
            IllegalArgumentException.class,
            () -> BonusBlockOutputDecorator.fromJson(
                null,
                json(
                    "{ \"chance\": 0.5, \"outputs\": [ { \"type\": \"block\", \"symbol\": \"L\", \"block\": \"minecraft:wool:*\" } ] }")));
    }
}
