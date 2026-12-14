package chlorine.diymultiblock.api.recipe.decorator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.WeightedRandomDecorator.WeightedOutputEntry;
import chlorine.diymultiblock.api.recipe.io.StructureOutput;

/**
 * weighted_random takes structure outputs as it takes block outputs, which is the way to choose
 * one pattern per run without writing an alternatives pattern.
 */
@DisplayName("weighted_random over structure outputs")
public class WeightedStructureOutputTest {

    private static IModularRecipe inertRecipe() {
        return (IModularRecipe) Proxy.newProxyInstance(
            IModularRecipe.class.getClassLoader(),
            new Class<?>[] { IModularRecipe.class },
            (proxy, method, args) -> null);
    }

    @Test
    @DisplayName("Both structure entries are read as structure outputs with their weights")
    public void testParse() {
        JsonObject json = new JsonParser().parse(
            "{ \"type\": \"weighted_random\", \"outputs\": ["
                + " { \"weight\": 3, \"type\": \"structure\", \"pattern\": \"a\", \"symbol\": \"D\" },"
                + " { \"weight\": 1, \"type\": \"structure\", \"pattern\": \"b\", \"symbol\": \"D\", \"pick\": \"random\" } ] }")
            .getAsJsonObject();
        WeightedRandomDecorator decorator = (WeightedRandomDecorator) WeightedRandomDecorator
            .fromJson(inertRecipe(), json);

        List<WeightedOutputEntry> pool = decorator.getPool();
        assertEquals(2, pool.size());
        assertTrue(pool.get(0).output instanceof StructureOutput);
        assertEquals("a", ((StructureOutput) pool.get(0).output).getPatternName());
        assertEquals(3, pool.get(0).itemWeight);
        assertEquals(StructureOutput.Pick.RANDOM, ((StructureOutput) pool.get(1).output).getPick());
    }
}
