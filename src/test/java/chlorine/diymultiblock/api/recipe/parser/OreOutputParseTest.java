package chlorine.diymultiblock.api.recipe.parser;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.io.IRecipeOutput;
import chlorine.diymultiblock.api.recipe.io.ItemOutput;

// ItemOutput already read "ore" through ItemJson, but no key sent an output there, so a forEach
// could not map ingot{m} to plate{m}.
class OreOutputParseTest {

    @Test
    void anOreOutputIsAnItemOutput() {
        JsonObject json = new JsonParser().parse("{\"ore\":\"plateIron\",\"amount\":2}")
            .getAsJsonObject();

        IRecipeOutput output = OutputParserRegistry.parse(json);

        assertInstanceOf(ItemOutput.class, output);
        assertTrue(output.validate());
    }
}
