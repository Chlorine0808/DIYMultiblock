package chlorine.diymultiblock.api.recipe.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

import chlorine.diymultiblock.api.recipe.core.IModularRecipe;
import chlorine.diymultiblock.api.recipe.core.ModularRecipe;
import chlorine.diymultiblock.api.recipe.decorator.ChanceRecipeDecorator;
import chlorine.diymultiblock.api.recipe.expression.ConstantExpression;

/** {@code onStart} / {@code onComplete} on a recipe. See the machine-variables spec §3.6. */
@DisplayName("レシピの onStart / onComplete")
public class RecipeVariableActionsParseTest {

    private static ModularRecipe.Builder base() {
        return ModularRecipe.builder()
            .registryName("t")
            .recipeGroup("g");
    }

    @Test
    @DisplayName("文字列 1 個でも配列でも読める")
    public void readsStringOrArray() {
        ModularRecipe.Builder builder = base();
        RecipeParserRegistry.parse(builder, "onStart", new JsonParser().parse("\"var('heat') += 10\""));
        RecipeParserRegistry
            .parse(builder, "onComplete", new JsonParser().parse("[\"var('runs') += 1\", \"var('heat') = 0\"]"));
        ModularRecipe recipe = builder.build();

        assertEquals(
            1,
            recipe.getStartActions()
                .size());
        assertEquals(
            2,
            recipe.getCompleteActions()
                .size());
    }

    @Test
    @DisplayName("書かなければ空")
    public void emptyByDefault() {
        ModularRecipe recipe = base().build();
        assertTrue(
            recipe.getStartActions()
                .isEmpty());
        assertTrue(
            recipe.getCompleteActions()
                .isEmpty());
    }

    @Test
    @DisplayName("デコレータを被せても見える")
    public void visibleThroughDecorators() {
        ModularRecipe.Builder builder = base();
        RecipeParserRegistry.parse(builder, "onComplete", new JsonParser().parse("\"var('runs') += 1\""));
        IModularRecipe decorated = new ChanceRecipeDecorator(builder.build(), new ConstantExpression(0.5));
        assertEquals(
            1,
            decorated.getCompleteActions()
                .size());
    }
}
